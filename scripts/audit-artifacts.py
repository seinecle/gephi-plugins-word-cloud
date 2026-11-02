#!/usr/bin/env python3
"""Audit actual private values without displaying them; do not distribute private input."""
from pathlib import Path
import io, json, os, re, stat, struct, subprocess, zipfile
root=Path(__file__).resolve().parents[1]
os.chdir(root)
private=root/'private/private.properties'
values=[]
if private.exists():
    assert stat.S_IMODE(private.stat().st_mode)==0o600
    assert stat.S_IMODE(private.parent.stat().st_mode)==0o700
    for line in private.read_text().splitlines():
        if not line.strip() or line.lstrip().startswith(('#','!')): continue
        pair=re.split(r'(?<!\\)[=:]',line,maxsplit=1)
        if len(pair)!=2: continue
        raw=pair[1].strip()
        decoded=re.sub(r'\\u([0-9a-fA-F]{4})',lambda m:chr(int(m[1],16)),raw)
        decoded=re.sub(r'\\(.)',lambda m:{'n':'\n','r':'\r','t':'\t','f':'\f'}.get(m[1],m[1]),decoded)
        for v in (raw,decoded):
            if v: values.append(v.encode())
tracked=subprocess.check_output(['git','ls-files','-z']).split(b'\0')
assert not any(p.startswith(b'private/') for p in tracked)
subprocess.run(['git','check-ignore','-q','private/private.properties'],check=True)
paths=subprocess.check_output(['git','ls-files','-z','--cached','--others','--exclude-standard']).split(b'\0')
count=0;entries=0
# Only aggregate pass/fail: no match, value, filename, or exception text emitted.
def scan(data):
    global count
    count+=1
    if any(v in data for v in values): raise RuntimeError()
def archive(data,depth=0):
    global entries
    assert depth<5
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for entry in z.infolist():
            assert not entry.filename.startswith('private/') and '/private/' not in entry.filename
            if entry.is_dir(): continue
            payload=z.read(entry);entries+=1;scan(payload)
            if entry.filename.endswith(('.jar','.nbm')): archive(payload,depth+1)
try:
    for raw in paths:
        if raw:
            p=Path(os.fsdecode(raw))
            if p.is_file(): scan(p.read_bytes())
    nbm=Path('modules/Text2Gephi/target/nbm/text2gephi-0.2.1.nbm')
    jar=Path('server/target/routing-server-0.2.1.jar')
    for p in (nbm,jar): scan(p.read_bytes());archive(p.read_bytes())
    bundle=Path("target/deliverables/gephi-first-steps-0.2.1.zip")
    if bundle.exists(): scan(bundle.read_bytes());archive(bundle.read_bytes())
    with zipfile.ZipFile(nbm) as z:
        module=next(n for n in z.namelist() if n.endswith('/org-gephi-plugins-text2gephi.jar'))
        with zipfile.ZipFile(io.BytesIO(z.read(module))) as plugin:
            for name in ['META-INF/LICENSE','META-INF/THIRD_PARTY_NOTICES.md','firststeps/NETWORKX-LICENSE.txt','firststeps/workflow.json','firststeps/resources.json','firststeps/lesmis.json']:
                assert name in plugin.namelist()
            notice=plugin.read('META-INF/THIRD_PARTY_NOTICES.md').decode()
            assert 'Matt Artz' in notice and 'Clément Levallois' in notice
            assert struct.unpack('>H',plugin.read('org/gephi/plugins/aiassistant/firststeps/FirstStepsPanel.class')[6:8])[0]==61
            assert json.loads(plugin.read('firststeps/workflow.json'))['version']=='firststeps-1'
    with zipfile.ZipFile(jar) as z:
        for name in ['META-INF/LICENSE','META-INF/THIRD_PARTY_NOTICES.md','firststeps/NETWORKX-LICENSE.txt','firststeps/workflow.json']:
            assert name in z.namelist()
        assert struct.unpack('>H',z.read('org/gephi/firststeps/server/Main.class')[6:8])[0]==61
    with zipfile.ZipFile(nbm) as z, zipfile.ZipFile(jar) as server:
        module=next(n for n in z.namelist() if n.endswith('/org-gephi-plugins-text2gephi.jar'))
        with zipfile.ZipFile(io.BytesIO(z.read(module))) as plugin:
            for suffix in ['', '_en', '_fr', '_zh', '_zh_CN', '_it', '_de']:
                shared='org/gephi/firststeps/Bundle'+suffix+'.properties'
                assert plugin.read(shared)==server.read(shared)==(root/'shared/src/main/resources'/shared).read_bytes()
                for directory in ['org/gephi/plugins/aiassistant', 'org/gephi/plugins/aiassistant/ui', 'org/gephi/plugins/aiassistant/firststeps']:
                    resource=directory+'/Bundle'+suffix+'.properties'
                    assert plugin.read(resource)==(root/'modules/Text2Gephi/src/main/resources'/resource).read_bytes()
    for parent in [Path('target/qa'),Path('modules/Text2Gephi/target/surefire-reports'),Path('server/target/surefire-reports')]:
        for p in parent.rglob('*'):
            if p.is_file() and p.suffix in ('.log','.txt','.xml','.json'): scan(p.read_bytes())
    for p in Path('/tmp').glob('gephi-*.log'): scan(p.read_bytes())
    print(f'PASS: private excluded, restrictive permissions, secret-value scan {count} buffers, {entries} archive entries; packaged notices/resources and Java 17 bytecode')
except Exception:
    print('FAIL: confidential artifact audit; inspect locally without printing private values')
    raise SystemExit(1)
