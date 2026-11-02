package org.gephi.firststeps.server;

import java.time.*;
import java.util.*;

/** Token buckets: 10/min/IP, burst 3; 60/min globally, burst 10; bounded IP memory. */
public final class RateGate {
    private static final class Bucket { double tokens;long time;Bucket(double tokens,long time){this.tokens=tokens;this.time=time;} }
    private final Clock clock;private final Map<String,Bucket> ips=new HashMap<>();private final Bucket global;
    public RateGate(Clock clock){this.clock=clock;global=new Bucket(10,clock.millis());}
    private boolean consume(Bucket b,int burst,double perMinute){long now=clock.millis();b.tokens=Math.min(burst,b.tokens+Math.max(0,now-b.time)*perMinute/60000.0);b.time=now;if(b.tokens<1)return false;b.tokens--;return true;}
    public synchronized boolean admit(String ip){
        long now=clock.millis();ips.entrySet().removeIf(e->now-e.getValue().time>600000);
        if(!ips.containsKey(ip)&&ips.size()>=4096)return false;
        if(!consume(global,10,60))return false;
        return consume(ips.computeIfAbsent(ip,k->new Bucket(3,now)),3,10);
    }
}
