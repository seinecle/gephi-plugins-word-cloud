#!/usr/bin/env python3
"""Explicit allowlist only; private storage, QA agents/profiles and source prompt never ship."""
from pathlib import Path
import hashlib, shutil, zipfile
root=Path(__file__).resolve().parents[1]
out=root/'target/deliverables';out.mkdir(parents=True,exist_ok=True)
artifacts=[root/'modules/Text2Gephi/target/nbm/text2gephi-0.2.1.nbm',root/'server/target/routing-server-0.2.1.jar']
for p in artifacts:shutil.copy2(p,out/p.name)
entries={p.name:p for p in artifacts}
for relative in ['README.md','LICENSE','server/config.example.properties','server/THIRD_PARTY_NOTICES.md','modules/Text2Gephi/THIRD_PARTY_NOTICES.md','shared/src/main/resources/firststeps/NETWORKX-LICENSE.txt']:
 entries[relative]=root/relative
for directory in ['docs','server/deploy']:
 for p in (root/directory).rglob('*'):
  if p.is_file():entries[str(p.relative_to(root))]=p
bundle=out/'gephi-first-steps-0.2.1.zip'
with zipfile.ZipFile(bundle,'w',zipfile.ZIP_DEFLATED) as z:
 for name,p in sorted(entries.items()):
  assert not name.startswith('private/') and '/private/' not in name
  z.write(p,name)
lines=[]
for p in [out/a.name for a in artifacts]+[bundle]:lines.append(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name)
(out/'SHA256SUMS').write_text('\n'.join(lines)+'\n')
print('Packaged Gephi assistant for your first steps: 2 independent artifacts, docs/templates/notices; no private/QA data')
