#!/usr/bin/env python3
"""Small docs-only helper. Runtime/build artifacts do not require Python."""
import json
from pathlib import Path
import sys
root=Path(__file__).resolve().parents[1]
w=json.loads((root/'shared/src/main/resources/firststeps/workflow.json').read_text())
ids={s['id'] for s in w['steps']}
assert len(ids)==len(w['steps'])
assert all(c['target'] in ids for s in w['steps'] for c in s['choices'])
lines=['# Implemented workflow — '+w['version'],'','Generated from workflow.json; Java Workflow validator checks references, translations and paths. Back, help, change goal and recheck are shared local controls, not Undo. No automatic mutations.','']
for title,group in [('Starting journeys and creation',{'start','empty','open','create','texts','table','online','bibliographic','onlineEnd','manual','example','importCheck','csvHelp','handoff'}),('Common exploration',{'understand','menu','layout','sizes','communities','readability','readResult','export','finish'})]:
 lines+=['## '+title,'','```mermaid','flowchart TD']
 seen=set()
 for step in w['steps']:
  if step['id'] not in group: continue
  for c in step['choices']:
   edge=(step['id'],c['target'])
   if edge in seen or edge[0]==edge[1]: continue
   seen.add(edge)
   lines.append(f'  {edge[0]} --> {edge[1]}')
 lines+=['```','']
lines+=['## Exact choice/action transitions','','<details><summary>Full checked transition graph</summary>','','```mermaid','flowchart TD']
for step in w['steps']:
 for c in step['choices']:
  label=c['id']+(' / '+c['action'] if c['action'] else '')
  lines.append(f'  {step["id"]} -->|"{label}"| {c["target"]}')
lines+=['```','','</details>','','Mutation failure/cancellation/recovery stays on the originating card unless a verified result permits the target. Empty inspection routes to empty; native import remains pending until a different nonempty destination and explicit report review. External handoffs persist locally.','']
p=root/'docs/workflow.md';text='\n'.join(lines)
if '--check' in sys.argv:
 assert p.read_text()==text,'Diagram drift; regenerate'
else:p.write_text(text)
