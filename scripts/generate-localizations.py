#!/usr/bin/env python3
"""Authored UTF-8 source -> standard native Java/NetBeans bundles. No runtime Python."""
from pathlib import Path
import json, re, sys
root=Path(__file__).resolve().parents[1]
ui=json.loads((root/'scripts/i18n/ui-translations.json').read_text())
other=json.loads((root/'scripts/i18n/workflow-translations.json').read_text())
w=json.loads((root/'shared/src/main/resources/firststeps/workflow.json').read_text())
languages=['en','fr','zh','it','de']
assert set(ui)==set(languages)
keys=set(ui['en'])
for lang in languages:
    assert set(ui[lang])==keys
    assert all(isinstance(v,str) and v.strip() for v in ui[lang].values())
workflow={lang:{} for lang in languages}
for lang in languages:
    if lang not in ('en','fr'):assert set(other[lang])=={s['id'] for s in w['steps']}
    for s in w['steps']:
        copy=s['content'][lang] if lang in ('en','fr') else other[lang][s['id']]
        for k in ('title','text','why'):workflow[lang]['step.'+s['id']+'.'+k]=copy[k]
        labels={c['id']:c['label'][lang] for c in s['choices']} if lang in ('en','fr') else copy['choices']
        assert set(labels)=={c['id'] for c in s['choices']}
        for k,v in labels.items():workflow[lang]['choice.'+s['id']+'.'+k]=v
    assert all(v.strip() for v in workflow[lang].values())
def ascii_unicode(value):
    return ''.join(c if ord(c)<128 else ''.join('\\u'+c.encode('utf-16-be').hex()[i:i+4] for i in range(0,len(c.encode('utf-16-be').hex()),4)) for c in value)
def escape(value):
    text=value.replace('\\','\\\\').replace('\n','\\n').replace('\r','\\r').replace('\t','\\t')
    if text.startswith(' '):text='\\'+text
    return ascii_unicode(text)
def emit(path,text):
    if '--check' in sys.argv:assert path.read_text()==text,'Localization drift: '+str(path.relative_to(root))
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(text)
for kind,base in [('ui',root/'modules/Text2Gephi/src/main/resources/org/gephi/plugins/aiassistant/firststeps'),('workflow',root/'shared/src/main/resources/org/gephi/firststeps')]:
    data=ui if kind=='ui' else workflow
    for lang in languages:
        text='# Generated from authored UTF-8 localization sources; native Gephi/NetBeans resource bundle.\n'+'\n'.join(k+'='+escape(v) for k,v in data[lang].items())+'\n'
        for suffix in (['','_en'] if lang=='en' else ['_zh','_zh_CN'] if lang=='zh' else ['_'+lang]):emit(base/('Bundle'+suffix+'.properties'),text)
metadata=json.loads((root/'scripts/i18n/module-descriptions.json').read_text())
module=root/'modules/Text2Gephi/src/main/resources/org/gephi/plugins/aiassistant'
for lang in languages:
    short,long,category=metadata[lang]
    values={'OpenIDE-Module-Name':'Gephi assistant for your first steps','OpenIDE-Module-Short-Description':short,'OpenIDE-Module-Long-Description':long,'OpenIDE-Module-Display-Category':category}
    for suffix in (['','_en'] if lang=='en' else ['_zh','_zh_CN'] if lang=='zh' else ['_'+lang]):
        path=module/('Bundle'+suffix+'.properties')
        lines=path.read_text().splitlines() if path.exists() else []
        lines=[line.split('=',1)[0]+'='+escape(values[line.split('=',1)[0]]) if '=' in line and line.split('=',1)[0] in values else ascii_unicode(line) for line in lines]
        present={line.split('=',1)[0] for line in lines if '=' in line}
        lines.extend(k+'='+escape(v) for k,v in values.items() if k not in present)
        emit(path,'\n'.join(lines)+'\n')
        emit(module/'ui'/('Bundle'+suffix+'.properties'),'CTL_AssistantAction=Gephi assistant for your first steps\nCTL_AssistantTopComponent=Gephi assistant for your first steps\nHINT_AssistantTopComponent='+escape(short)+'\n')
print(f'PASS: five complete native locales; {len(keys)} UI keys and {len(workflow["en"])} workflow keys per locale; regional Chinese and English fallback')
