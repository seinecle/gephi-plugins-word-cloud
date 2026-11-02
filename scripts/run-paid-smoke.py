#!/usr/bin/env python3
"""Optional operator QA. Six attempts maximum through the real plugin and canonical ledger.

Not packaged. Never reads credentials, retries requests, or resets accounting.
Requires explicit CLI acceptance in addition to the server's billing policy.
"""
from pathlib import Path
import argparse, datetime, json, os, socket, sqlite3, subprocess, time
from zoneinfo import ZoneInfo

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--accept-six-paid-attempts', action='store_true', required=True)
parser.parse_args()
private = root / 'private'
runtime = private / 'runtime/routing'
config = private / 'routing.properties'
database = runtime / 'budget.sqlite'
policy = 'published-tariff-conservative-v1'
props = {}
for line in config.read_text().splitlines():
    if '=' in line and not line.lstrip().startswith(('#', '!')):
        k, v = line.split('=', 1)
        props[k.strip()] = v.strip()
if (props.get('billing.policy') != policy or props.get('port') != '9065'
        or Path(props.get('runtime.directory', '')).resolve() != runtime.resolve()):
    raise SystemExit('Canonical operator config and accepted billing policy required')
if (runtime / 'routing.disabled').exists():
    raise SystemExit('Kill switch present: review cause; no smoke attempted')
with socket.socket() as s:
    if s.connect_ex(('127.0.0.1', 9065)) == 0:
        raise SystemExit('Port already owned; no second operator server started')

def connect():
    return sqlite3.connect(database.as_uri() + '?mode=ro', uri=True)

day = datetime.datetime.now(ZoneInfo('Europe/Paris')).date().isoformat()
with connect() as db:
    before = db.execute('SELECT COALESCE(SUM(units),0) FROM charges WHERE day=?', (day,)).fetchone()[0]
    pending = db.execute("SELECT COALESCE(SUM(units),0) FROM requests WHERE state IN ('DISPATCHED','UNCERTAIN') AND id NOT IN (SELECT id FROM charges WHERE day=?)", (day,)).fetchone()[0]
if before + pending + 18_000_000 > 1_000_000_000:
    raise SystemExit('Insufficient conservative daily capacity for six attempts')

out = root / 'target/qa'
out.mkdir(parents=True, exist_ok=True)
java = Path('/usr/lib/jvm/temurin-17-jdk-amd64/bin/java')
javac = java.with_name('javac')
plugin = root / 'modules/Text2Gephi/target/text2gephi-0.2.1.jar'
server = root / 'server/target/routing-server-0.2.1.jar'
if not plugin.is_file() or not server.is_file():
    raise SystemExit('Build both independent artifacts first')
classes = out / 'paid-smoke-classes'
classes.mkdir(exist_ok=True)
cp = os.pathsep.join(map(str, [plugin, server]))
subprocess.run([str(javac), '--release', '17', '-cp', cp, '-d', str(classes),
                str(root / 'scripts/qa/PaidSmokeProbe.java')], check=True)
rows = []
started = datetime.datetime.now(datetime.timezone.utc).isoformat()
with (out / 'paid-smoke-server.log').open('w') as log:
    proc = subprocess.Popen([str(java), '-Drouting.config=' + str(config), '-jar', str(server)], cwd=root, stdout=log, stderr=log)
    try:
        for _ in range(50):
            if proc.poll() is not None:
                raise RuntimeError('Operator server exited before smoke')
            with socket.socket() as s:
                ready = s.connect_ex(('127.0.0.1', 9065)) == 0
            if ready:
                break
            time.sleep(.1)
        else:
            raise RuntimeError('Operator server did not become ready')
        probe = subprocess.run([str(java), '-cp', str(classes) + os.pathsep + cp,
                               'PaidSmokeProbe', '--accept-six-paid-attempts'], capture_output=True, text=True, timeout=120)
        rows = [json.loads(line) for line in probe.stdout.splitlines() if line.strip()]
        if probe.returncode:
            print('Probe failed; no automatic retry; inspect scoped ledger records')
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=10)
        except subprocess.TimeoutExpired:
            proc.kill(); proc.wait()
with connect() as db:
    after = db.execute('SELECT COALESCE(SUM(units),0) FROM charges WHERE day=?', (day,)).fetchone()[0]
    for row in rows:
        values = db.execute('SELECT state,units,input_tokens FROM requests WHERE id=?', (row['response']['requestId'],)).fetchone()
        row['ledger'] = dict(zip(('state', 'reserved_nanodollars', 'input_tokens'), values)) if values else None
report = {'started_utc': started, 'policy': policy, 'day_Europe_Paris': day, 'requests_maximum': 6,
          'before_nanodollars': before, 'after_nanodollars': after, 'reserved_delta_nanodollars': after-before,
          'server_stopped': proc.poll() is not None, 'fixtures': rows,
          'all_six_matched': len(rows)==6 and all(row['matches'] for row in rows)}
path = out / 'paid-smoke-report.json'
path.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n')
print(json.dumps(report, ensure_ascii=False, indent=2))
if not report['all_six_matched']:
    raise SystemExit(1)
