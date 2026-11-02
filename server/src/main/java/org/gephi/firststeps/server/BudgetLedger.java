package org.gephi.firststeps.server;

import java.nio.file.*;
import java.nio.channels.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Integer nanodollars; every reservation is committed before dispatch ownership is granted. */
public final class BudgetLedger implements AutoCloseable {
    public static final long CAP=1_000_000_000L;
    public static final ZoneId ZONE=ZoneId.of("Europe/Paris");
    public record Admission(String status,String result) {}
    private final Path database; private final Clock clock;
    private final FileChannel singleton; private final FileLock lock;
    public BudgetLedger(Path directory,Clock clock)throws Exception {
        this.clock=clock;Files.createDirectories(directory);Files.setPosixFilePermissions(directory,java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
        Path lockPath=directory.resolve("service.lock");
        singleton=FileChannel.open(lockPath,Set.of(StandardOpenOption.CREATE,StandardOpenOption.WRITE),java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));
        Files.setPosixFilePermissions(lockPath,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        FileLock l;
        try{l=singleton.tryLock();}catch(Exception e){singleton.close();throw new IllegalStateException("SINGLETON_REQUIRED");}
        if(l==null){singleton.close();throw new IllegalStateException("SINGLETON_REQUIRED");} lock=l;
        database=directory.resolve("budget.sqlite");
        // Restrict before SQLite creates WAL/SHM sidecars (they inherit the database mode).
        try{if(!Files.exists(database))Files.createFile(database,java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));Files.setPosixFilePermissions(database,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));}catch(Exception e){close();throw e;}
        try(Connection c=connect();Statement s=c.createStatement()){
            s.execute("PRAGMA journal_mode=WAL");s.execute("PRAGMA synchronous=FULL");
            s.execute("CREATE TABLE IF NOT EXISTS requests(id TEXT PRIMARY KEY, fingerprint TEXT NOT NULL, day TEXT NOT NULL, units INTEGER NOT NULL CHECK(units>0), state TEXT NOT NULL, result TEXT, created TEXT NOT NULL)");
            boolean hasUsage=false;try(ResultSet columns=s.executeQuery("PRAGMA table_info(requests)")){while(columns.next())if("input_tokens".equals(columns.getString("name")))hasUsage=true;}
            if(!hasUsage)s.execute("ALTER TABLE requests ADD COLUMN input_tokens INTEGER");
            s.execute("CREATE TABLE IF NOT EXISTS charges(id TEXT NOT NULL, day TEXT NOT NULL, units INTEGER NOT NULL CHECK(units>0), PRIMARY KEY(id,day))");
        }catch(Exception e){close();throw e;}
        Files.setPosixFilePermissions(database,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
    }
    private Connection connect()throws SQLException{
        Connection c=DriverManager.getConnection("jdbc:sqlite:"+database);try(Statement s=c.createStatement()){s.execute("PRAGMA busy_timeout=5000");s.execute("PRAGMA synchronous=FULL");}return c;
    }
    public String day(){return LocalDate.now(clock.withZone(ZONE)).toString();}
    public String resetAt(){return LocalDate.now(clock.withZone(ZONE)).plusDays(1).atStartOfDay(ZONE).toInstant().toString();}
    public boolean nearReset(){return Duration.between(clock.instant(),Instant.parse(resetAt())).getSeconds()<=30;}
    @FunctionalInterface private interface Transaction<T>{T run(Connection c)throws Exception;}
    private <T>T tx(Transaction<T> operation)throws Exception{
        try(Connection c=connect();Statement s=c.createStatement()){
            s.execute("BEGIN IMMEDIATE");try{T result=operation.run(c);s.execute("COMMIT");return result;}catch(Exception e){s.execute("ROLLBACK");throw e;}
        }
    }
    /** Outstanding possibly billed calls consume capacity on every subsequent day, until definitively completed. */
    private void carry(Connection c,String day)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO charges SELECT id,?,units FROM requests WHERE state IN ('DISPATCHED','UNCERTAIN')")){p.setString(1,day);p.executeUpdate();}
    }
    private long used(Connection c,String day)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("SELECT COALESCE(SUM(units),0) FROM charges WHERE day=?")){p.setString(1,day);try(ResultSet r=p.executeQuery()){r.next();return r.getLong(1);}}
    }
    public Admission reserve(String id,String fingerprint,long units)throws Exception{
        if(units<=0||units>CAP)throw new IllegalArgumentException("UNSAFE_RESERVATION");
        return tx(c->{String today=day();carry(c,today);
            try(PreparedStatement prune=c.prepareStatement("UPDATE requests SET result=NULL,fingerprint='expired' WHERE created < ? AND state IN ('COMPLETED','NOT_DISPATCHED')")){prune.setString(1,clock.instant().minus(Duration.ofDays(30)).toString());prune.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("SELECT fingerprint,state,result FROM requests WHERE id=?")){
                p.setString(1,id);try(ResultSet r=p.executeQuery()){if(r.next()){
                    if(!fingerprint.equals(r.getString(1)))return new Admission("ID_CONFLICT",null);
                    return new Admission(r.getString(3)==null?"IN_PROGRESS":"CACHED",r.getString(3));
                }}
            }
            if(used(c,today)>CAP-units)return new Admission("DAILY_BUDGET_EXHAUSTED",null);
            try(PreparedStatement p=c.prepareStatement("INSERT INTO requests(id,fingerprint,day,units,state,result,created) VALUES(?,?,?,?, 'RESERVED',NULL,?)")){p.setString(1,id);p.setString(2,fingerprint);p.setString(3,today);p.setLong(4,units);p.setString(5,clock.instant().toString());p.executeUpdate();}
            charge(c,id,today,units);return new Admission("ADMITTED",null);
        });
    }
    private static void charge(Connection c,String id,String day,long units)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO charges VALUES(?,?,?)")){p.setString(1,id);p.setString(2,day);p.setLong(3,units);p.executeUpdate();}
    }
    public boolean dispatch(String id)throws Exception{
        return tx(c->{String today=day();carry(c,today);
            try(PreparedStatement p=c.prepareStatement("SELECT state,day,units FROM requests WHERE id=?")){p.setString(1,id);try(ResultSet r=p.executeQuery()){
                if(!r.next()||!r.getString(1).equals("RESERVED"))return false;
                String old=r.getString(2);long units=r.getLong(3);
                // Undispatched capacity is not a charge. Expire/reacquire when day changed.
                if(!today.equals(old)) {
                    if(used(c,today)>CAP-units)return false;
                    try(PreparedStatement del=c.prepareStatement("DELETE FROM charges WHERE id=?")){del.setString(1,id);del.executeUpdate();}
                    charge(c,id,today,units);
                }
                if(nearReset())return false;
                try(PreparedStatement u=c.prepareStatement("UPDATE requests SET state='DISPATCHED',day=? WHERE id=? AND state='RESERVED'")){u.setString(1,today);u.setString(2,id);return u.executeUpdate()==1;}
            }}
        });
    }
    /** No refunds: prototype retains its full conservative upper bound even on successful responses. */
    public void finish(String id,String result,boolean uncertain)throws Exception{finish(id,result,uncertain,null);}
    public void finish(String id,String result,boolean uncertain,Long inputTokens)throws Exception{
        if(inputTokens!=null&&(inputTokens<0||inputTokens>Integer.MAX_VALUE))throw new IllegalArgumentException("INVALID_USAGE_METADATA");
        tx(c->{carry(c,day());try(PreparedStatement p=c.prepareStatement("UPDATE requests SET state=?, result=?, input_tokens=? WHERE id=? AND state='DISPATCHED'")){p.setString(1,uncertain?"UNCERTAIN":"COMPLETED");p.setString(2,result);if(inputTokens==null)p.setNull(3,Types.INTEGER);else p.setLong(3,inputTokens);p.setString(4,id);if(p.executeUpdate()!=1)throw new IllegalStateException("INVALID_SETTLEMENT");}return null;});
    }
    public void abandonUndispatched(String id,String result)throws Exception{
        tx(c->{try(PreparedStatement p=c.prepareStatement("UPDATE requests SET state='NOT_DISPATCHED',result=? WHERE id=? AND state='RESERVED'")){p.setString(1,result);p.setString(2,id);if(p.executeUpdate()==1)try(PreparedStatement d=c.prepareStatement("DELETE FROM charges WHERE id=?")){d.setString(1,id);d.executeUpdate();}}return null;});
    }
    public long usedToday()throws Exception{return tx(c->{carry(c,day());return used(c,day());});}
    @Override public void close()throws java.io.IOException{lock.release();singleton.close();}
}
