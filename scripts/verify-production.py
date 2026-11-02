#!/usr/bin/env python3
"""No new paid inference: cached request, maintenance gate and invalid protocol probes.

Run as root to inspect canonical accounting and the unit's mount namespace, not secrets.
"""
from pathlib import Path
import datetime, hashlib, json, os, pwd, sqlite3, subprocess, time, urllib.request, urllib.error, uuid
from zoneinfo import ZoneInfo

root=Path(__file__).resolve().parents[1]
assert os.geteuid()==0
public='https://nocodefunctions.com'
unit='gephi-firststeps-routing.service'
runtime=root/'private/runtime/routing'
report={'checks':[]}
day=datetime.datetime.now(ZoneInfo('Europe/Paris')).date().isoformat()
def check(condition,label):
    assert condition,label
    report['checks'].append(label)
def request(path,body=None,headers=None,method=None):
    try:
        with urllib.request.urlopen(urllib.request.Request(public+path,data=body,headers=headers or {},method=method),timeout=20) as r:
            return r.status,r.read(),dict(r.headers)
    except urllib.error.HTTPError as e:return e.code,e.read(),dict(e.headers)
def payload(id):
    return json.dumps({'requestId':id,'workflowVersion':'firststeps-1','stepId':'start','locale':'fr',
            'text':"Mon réseau est déjà ouvert dans Gephi, je voudrais l'explorer.",'context':{}},ensure_ascii=False).encode()
def ledger():return sqlite3.connect((runtime/'budget.sqlite').as_uri()+'?mode=ro',uri=True)
live=json.loads((root/'target/qa/deployment-live-intent.json').read_text())
check(live['status']=='OK' and live['intent']=='explore','actual plugin client / public TLS / real JEV returned explore')
rid=live['requestId']
with ledger() as c:
    row=c.execute('SELECT state,units,input_tokens FROM requests WHERE id=?',(rid,)).fetchone()
    original_counts=c.execute('SELECT COUNT(*),SUM(units) FROM requests').fetchone()
    check(row is not None and row[0]=='COMPLETED' and row[1]==3_000_000 and 0<=row[2]<=65_536,'one real attempt completed, full USD .003 retained, bounded usage stored')
report['real_request']={'requestId':rid,'status':live['status'],'intent':live['intent'],'confidence':live['confidence'],
                        'reserved_nanodollars':row[1],'input_tokens':row[2]}
headers={'Content-Type':'application/json'}
time.sleep(6.5)
code,body,_=request('/v1/intent',payload(rid),headers)
check(code==200 and json.loads(body)==live,'duplicate public request returns exact cached result without dispatch')
kill=runtime/'routing.disabled'
check(not kill.exists(),'no prior anomaly/maintenance kill switch')
time.sleep(6.5)
maintenance=b'DEPLOYMENT_GATE_CHECK\n'
with kill.open('xb') as f:f.write(maintenance)
kill.chmod(0o600)
try:
    code,body,_=request('/v1/intent',payload(str(uuid.uuid4())),headers)
    check(code==503 and json.loads(body)['status']=='CONFIGURATION_ERROR','public maintenance gate rejects before paid reservation')
finally:
    if kill.read_bytes()==maintenance:kill.unlink()
time.sleep(6.5)
code,body,_=request('/v1/intent',b'{"unknown":"field"}',headers)
check(code==400,'unknown schema rejected before provider')
time.sleep(6.5)
code,body,_=request('/v1/intent',b'x'*16_385,headers)
check(code==413,'public body over 16KiB rejected')
code,body,_=request('/v1/intent',method='GET')
check(code in (403,404,405),'non-POST public inference denied')
time.sleep(20) # fully refill the server's 3-token IP burst before invalid-only checks
burst=[]
for i in range(6):
    code,body,h=request('/v1/intent',b'{}',dict(headers,**{'X-Real-IP':f'198.51.100.{i+1}','X-Forwarded-For':f'198.51.100.{i+1}'}))
    burst.append(code)
    if code==429:
        check(json.loads(body)['status']=='RATE_LIMITED','rate limit is safe structured JSON')
check(429 in burst and all(x in (400,429) for x in burst),'spoofed IP headers cannot bypass actual-client burst limiter; no paid stress')
report['invalid_burst_http_codes']=burst
code,body,_=request('/gephiassistant/health')
check(code==200 and json.loads(body)=={'status':'ok'},'public health exposes only safe status')
code,body,_=request('/gephiassistant/')
check(code==200 and b'Gephi assistant for your first steps' in body,'public download page works')
code,body,h=request('/gephiassistant/text2gephi-0.2.0.nbm')
local=Path('/opt/gephi-firststeps/current/public/text2gephi-0.2.0.nbm').read_bytes()
check(code==200 and hashlib.sha256(body).digest()==hashlib.sha256(local).digest(),'downloaded NBM byte-identical to tested Java17 artifact')
for path in ('private/private.properties','runtime/budget.sqlite','.git/config','routing-server-0.2.0.jar'):
    code,_,_=request('/gephiassistant/'+path)
    check(code==404,'unlisted private/repository/server path denied: '+path)
with ledger() as c:
    check(c.execute('SELECT COUNT(*),SUM(units) FROM requests').fetchone()==original_counts,'cache/gate/schema/body/rate tests added no accounting records or charges')
    before=c.execute("SELECT COALESCE(SUM(units),0) FROM charges WHERE day=?",(day,)).fetchone()[0]
subprocess.run(['systemctl','restart',unit],check=True)
for _ in range(50):
    try:
        code,body,_=request('/gephiassistant/health')
        if code==200 and json.loads(body)=={'status':'ok'}:break
    except Exception:pass
    time.sleep(.2)
else:raise RuntimeError('Post-restart public health unavailable')
pid=int(subprocess.check_output(['systemctl','show',unit,'--property=MainPID','--value']))
original=runtime/'budget.sqlite'
mounted=Path(f'/proc/{pid}/root/var/lib/gephi-firststeps-routing/budget.sqlite')
check(os.stat(original).st_ino==os.stat(mounted).st_ino and os.stat(original).st_dev==os.stat(mounted).st_dev,'unit bind mount references the original ledger inode/device')
credential=Path(f'/proc/{pid}/root/run/credentials/{unit}/typesafe.properties')
check(credential.stat().st_mode&0o077==0,'systemd credential is not group/world readable')
check((root/'private/private.properties').stat().st_mode&0o777==0o600,'original key remains mode0600, original private path inaccessible to service user')
check(subprocess.run(['sudo','-n','-u','gephi-firststeps','test','-r',str(root/'private/private.properties')]).returncode!=0,'dedicated account cannot read original home credential directly')
check(subprocess.run(['sudo','-n','-u','www-data','test','-r',str(original)]).returncode!=0,'nginx account cannot read canonical ledger')
time.sleep(6.5)
code,body,_=request('/v1/intent',payload(rid),headers)
check(code==200 and json.loads(body)==live,'restart preserves cached decision and idempotency')
with ledger() as c:
    check(c.execute('SELECT COUNT(*),SUM(units) FROM requests').fetchone()==original_counts,'restart/cache preserves all prior accounting without a new dispatch')
    check(c.execute('PRAGMA integrity_check').fetchone()[0]=='ok','canonical SQLite integrity ok')
    after=c.execute("SELECT COALESCE(SUM(units),0) FROM charges WHERE day=?",(day,)).fetchone()[0]
check(before==after,'daily conservative charges unchanged through restart')
report['daily_reserved_nanodollars']=after
report['service_pid']=pid
check(subprocess.check_output(['systemctl','is-enabled',unit],text=True).strip()=='enabled','service enabled at boot')
check(subprocess.check_output(['systemctl','is-active',unit],text=True).strip()=='active','service active after restart')
code,body,_=request('/')
check(code==200 and body==Path('/tmp/gephi-ncf-before.html').read_bytes(),'unrelated nocodefunctions homepage byte-identical')
code,body,_=request('/entourages/health')
check(code==200 and json.loads(body)['status']=='UP','unrelated Entourages health stays UP')
path=root/'target/qa/deployment-verification.json';path.write_text(json.dumps(report,indent=2)+'\n')
account=pwd.getpwnam('waouh');os.chown(path,account.pw_uid,account.pw_gid)
print(json.dumps(report,indent=2))
