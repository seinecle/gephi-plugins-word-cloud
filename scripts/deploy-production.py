#!/usr/bin/env python3
"""Scoped first installation: root-run, existing HTTPS vhost, original persistent ledger.

Never prints or copies the TypeSafe key. PID1's LoadCredential reads the original.
An installation failure restores nginx and original accounting ownership.
"""
from pathlib import Path
import datetime, fcntl, hashlib, json, os, pwd, shutil, sqlite3, subprocess, time, urllib.request

root=Path(__file__).resolve().parents[1]
if os.geteuid()!=0: raise SystemExit('Run through sudo; no credentials in arguments')
unit='gephi-firststeps-routing.service'
runtime=root/'private/runtime/routing'
secret=root/'private/private.properties'
config=Path('/etc/gephi-firststeps/routing.properties')
unit_path=Path('/etc/systemd/system')/unit
vhost=Path('/etc/nginx/conf.d/nocodefunctions-prod.conf')
zones=Path('/etc/nginx/conf.d/gephi-firststeps-zones.conf')
locations=Path('/etc/nginx/snippets/gephi-firststeps.locations.conf')
base=Path('/opt/gephi-firststeps')
for path in (config,unit_path,zones,locations,base/'current'):
    if path.exists() or path.is_symlink(): raise SystemExit('Existing deployment detected; refuse first-install overwrite')
assert not (runtime/'routing.disabled').exists()
assert secret.stat().st_mode&0o777==0o600
original_secret=hashlib.sha256(secret.read_bytes()).digest() # only equality, never output
stamp=datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%dT%H%M%SZ')
backup=root/'private/deployment-backups'/stamp
backup.mkdir(parents=True,mode=0o700);backup.parent.chmod(0o700)
os.chmod(backup,0o700)
original_vhost=vhost.read_bytes();(backup/'nocodefunctions-prod.conf').write_bytes(original_vhost)
original_owners={str(runtime):[runtime.stat().st_uid,runtime.stat().st_gid]}
for p in runtime.iterdir():
    if p.is_file(): original_owners[str(p)]=[p.stat().st_uid,p.stat().st_gid]
lock=(runtime/'service.lock').open('a+b');fcntl.flock(lock,fcntl.LOCK_EX|fcntl.LOCK_NB)
with sqlite3.connect((runtime/'budget.sqlite').as_uri()+'?mode=ro',uri=True) as source, sqlite3.connect(backup/'budget.sqlite') as target:
    source.backup(target)
    assert source.execute('PRAGMA integrity_check').fetchone()[0]=='ok'
shutil.copy2(runtime/'fingerprint.key',backup/'fingerprint.key')
for p in backup.iterdir(): p.chmod(0o600)

def run(*args): subprocess.run(args,check=True)
try:
    try: account=pwd.getpwnam('gephi-firststeps')
    except KeyError:
        run('useradd','--system','--user-group','--home-dir','/nonexistent','--shell','/usr/sbin/nologin','gephi-firststeps')
        account=pwd.getpwnam('gephi-firststeps')
    assert account.pw_shell=='/usr/sbin/nologin'
    for name in original_owners: os.chown(name,account.pw_uid,account.pw_gid)
    runtime.chmod(0o700)
    digest=hashlib.sha256((root/'server/target/routing-server-0.2.1.jar').read_bytes()).hexdigest()[:12]
    release=base/'releases'/(stamp+'-'+digest)
    public=release/'public';public.mkdir(parents=True,mode=0o755)
    shutil.copy2(root/'server/target/routing-server-0.2.1.jar',release/'routing-server-0.2.1.jar')
    shutil.copy2(root/'modules/Text2Gephi/target/nbm/text2gephi-0.2.1.nbm',public/'text2gephi-0.2.1.nbm')
    (public/'index.html').write_text('''<!doctype html>
<html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Gephi assistant for your first steps</title>
<body><main><h1>Gephi assistant for your first steps</h1>
<p>Un parcours guidé pour explorer, ouvrir ou créer votre premier réseau dans Gephi.</p>
<p><a href="text2gephi-0.2.1.nbm" download>Télécharger le plugin pour Gephi 0.11.1 (.nbm)</a></p>
<p>Dans Gephi : Tools / Outils → Plugins → Downloaded / Téléchargés → Add Plugins, puis sélectionner le fichier NBM. Après installation, ouvrir l’assistant depuis Window / Fenêtre.</p>
<p>Les boutons et les opérations sur le graphe fonctionnent hors ligne. Seules les réponses écrites explicitement envoyées passent par notre service vers TypeSafe. Aucune clé ni connexion à fournir.</p>
<p>L’aide par texte est financée par l’opérateur et soumise à un plafond local global de 1 USD par jour. Si elle est indisponible, les boutons restent utilisables.</p>
<p><a href="gephi-first-steps-0.2.1.zip">Paquet complet et documentation</a> · <a href="SHA256SUMS">Empreintes SHA-256</a></p>
<p>Inspiré par l’idée et le travail original de <a href="https://github.com/MattArtzAnthro/gephi-ai">Matt Artz</a>. Cette implémentation guidée pour débutants : Clément Levallois. Aucune approbation implicite de cette direction par Matt. <a href="https://seinecle.github.io/gephi-tutorials/">Gephi Tutorials</a>.</p>
</main></body></html>''')
    for p in (release/'routing-server-0.2.1.jar',public/'text2gephi-0.2.1.nbm'): p.chmod(0o444)
    (base/'current.next').symlink_to(release);os.replace(base/'current.next',base/'current')
    config.parent.mkdir(mode=0o755,exist_ok=True)
    shutil.copy2(root/'server/deploy/production.properties',config);config.chmod(0o644)
    shutil.copy2(root/'server/deploy/gephi-firststeps-routing.service',unit_path);unit_path.chmod(0o644)
    shutil.copy2(root/'server/deploy/nginx-production-zones.conf',zones);zones.chmod(0o644)
    locations.parent.mkdir(exist_ok=True)
    shutil.copy2(root/'server/deploy/nginx-production.locations.conf',locations);locations.chmod(0o644)
    needle=b'    # Enforce modern TLS\n'
    include=b'    include /etc/nginx/snippets/gephi-firststeps.locations.conf;\n\n'
    assert original_vhost.count(needle)==1 and b'gephi-firststeps' not in original_vhost
    changed=original_vhost.replace(needle,include+needle)
    assert changed.replace(include,b'',1)==original_vhost
    vhost.write_bytes(changed)
    run('systemd-analyze','verify',str(unit_path))
    run('nginx','-t')
    lock.close()
    run('systemctl','daemon-reload');run('systemctl','enable','--now',unit)
    for _ in range(50):
        try:
            with urllib.request.urlopen('http://127.0.0.1:9065/health',timeout=2) as r: assert json.load(r)=={'status':'ok'}
            break
        except Exception: time.sleep(.2)
    else: raise RuntimeError('Local service did not become healthy')
    run('systemctl','reload','nginx')
    # reload is asynchronous: old workers can briefly serve the pre-install vhost.
    # Poll only non-paid health, never repeat an inference request.
    for _ in range(30):
        try:
            with urllib.request.urlopen('https://nocodefunctions.com/gephiassistant/health',timeout=5) as r:
                assert json.load(r)=={'status':'ok'}
            break
        except Exception: time.sleep(.5)
    else: raise RuntimeError('Public HTTPS health did not become ready')
    assert hashlib.sha256(secret.read_bytes()).digest()==original_secret
    record={'release':str(release),'backup':str(backup),'unit':unit,'endpoint':'https://nocodefunctions.com/v1/intent',
            'public':'https://nocodefunctions.com/gephiassistant/','canonical_ledger':str(runtime/'budget.sqlite'),
            'service_ledger_alias':'/var/lib/gephi-firststeps-routing/budget.sqlite','original_owners':original_owners,
            'nginx_only_addition':include.decode().strip(),'status':'installed-and-healthy'}
    (backup/'installation.json').write_text(json.dumps(record,indent=2)+'\n');(backup/'installation.json').chmod(0o600)
    output=root/'target/qa/deployment-install.json';output.write_text(json.dumps(record,indent=2)+'\n')
    os.chown(output,pwd.getpwnam('waouh').pw_uid,pwd.getpwnam('waouh').pw_gid)
    print(json.dumps({k:v for k,v in record.items() if k!='original_owners'},indent=2))
except Exception:
    subprocess.run(['systemctl','disable','--now',unit],check=False)
    vhost.write_bytes(original_vhost)
    for p in (zones,locations,unit_path,config): p.unlink(missing_ok=True)
    (base/'current').unlink(missing_ok=True)
    subprocess.run(['systemctl','daemon-reload'],check=False)
    if subprocess.run(['nginx','-t']).returncode==0: subprocess.run(['systemctl','reload','nginx'],check=False)
    for name,(uid,gid) in original_owners.items(): os.chown(name,uid,gid)
    # Never restore an old ledger over potentially dispatched calls.
    print('Installation failed; scoped nginx/service changes rolled back, live accounting retained')
    raise
finally:
    if not lock.closed: lock.close()
