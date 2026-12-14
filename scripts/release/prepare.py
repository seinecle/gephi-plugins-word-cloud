"""Validate the assistant release contract and stage only public assets. No network or credentials."""
import hashlib
import io
import json
from pathlib import Path
import re
import shutil
import sys
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[2]
MODULE = 'org.gephi.plugins.text2gephi'
TAG = re.compile(r'assistant-major-v((?:0|[1-9][0-9]{0,5})(?:\.(?:0|[1-9][0-9]{0,5})){2})')
LANGUAGES = {'en', 'fr', 'de', 'it', 'es', 'zh', 'ar'}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def read_notes(path):
    notes = json.loads(path.read_text(encoding='utf-8'))
    require(isinstance(notes, dict) and {'en', 'fr'} <= notes.keys() <= LANGUAGES, 'Supply en and fr notes')
    for lang, text in notes.items():
        require(isinstance(text, str) and 1 <= len(text) <= 480 and text.strip() == text
                and text.isprintable() and '<' not in text and '>' not in text, f'Invalid paragraph for {lang}')
    return notes


def stage(root, tag, output):
    match = TAG.fullmatch(tag)
    require(match, 'Expected assistant-major-vX.Y.Z')
    version = match[1]
    module = root / 'modules/Text2Gephi'
    require(ET.parse(module / 'pom.xml').findtext('{*}version') == version, 'Tag differs from the module POM')
    notes = read_notes(root / f'releases/{version}.json')
    name = f'text2gephi-{version}.nbm'
    nbm = module / 'target/nbm' / name
    with zipfile.ZipFile(nbm) as archive:
        info = ET.fromstring(archive.read('Info/info.xml'))
        require(info.get('codenamebase') == MODULE and info.get('distribution') == name
                and info.find('manifest').get('OpenIDE-Module-Specification-Version') == version, 'Wrong NBM identity')
        jar = archive.read('netbeans/modules/org-gephi-plugins-text2gephi.jar')
        with zipfile.ZipFile(io.BytesIO(jar)) as plugin:
            manifest = plugin.read('META-INF/MANIFEST.MF').decode().splitlines()
            require(f'OpenIDE-Module: {MODULE}' in manifest and
                    f'OpenIDE-Module-Specification-Version: {version}' in manifest, 'Wrong packaged manifest')
            require('org/gephi/plugins/aiassistant/firststeps/FirstStepsPanel.class' in plugin.namelist(),
                    'Missing assistant panel')
        require(archive.testzip() is None, 'Corrupted module')
    digest = hashlib.sha256(nbm.read_bytes()).hexdigest()
    output.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(nbm, output / name)
    (output / 'SHA256SUMS').write_text(f'{digest}  {name}\n', encoding='utf-8')
    data = {'version': version, 'sha256': digest, 'notes': notes}
    (output / 'assistant.json').write_text(json.dumps(data, ensure_ascii=False) + '\n', encoding='utf-8')
    (output / 'notes.txt').write_text(notes['en'] + '\n\n' + notes['fr'] + '\n', encoding='utf-8')
    print(f'Checked {name} ({digest})')


if __name__ == '__main__':
    if len(sys.argv) != 2:
        sys.exit('Usage: python3 scripts/release/prepare.py assistant-major-vX.Y.Z')
    stage(ROOT, sys.argv[1], ROOT / 'target/assistant-release')
