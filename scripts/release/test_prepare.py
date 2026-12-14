"""Mutation checks against the actual Maven NBM, without touching Git refs or GitHub."""
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import xml.etree.ElementTree as ET
import zipfile

from prepare import ROOT, stage


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        module = ROOT / 'modules/Text2Gephi'
        self.version = ET.parse(module / 'pom.xml').findtext('{*}version')
        self.tag = 'assistant-major-v' + self.version
        self.module = self.root / 'modules/Text2Gephi'
        self.module.mkdir(parents=True)
        (self.module / 'pom.xml').write_bytes((module / 'pom.xml').read_bytes())
        artifact = f'target/nbm/text2gephi-{self.version}.nbm'
        self.nbm = self.module / artifact
        self.nbm.parent.mkdir(parents=True)
        self.nbm.write_bytes((module / artifact).read_bytes())
        self.notes = self.root / f'releases/{self.version}.json'
        self.notes.parent.mkdir()
        self.notes.write_text(json.dumps({'en': 'One paragraph.', 'fr': 'Un paragraphe.'}))
        self.output = self.root / 'out'

    def test_exact_public_files(self):
        stage(self.root, self.tag, self.output)
        self.assertEqual({self.nbm.name, 'SHA256SUMS', 'assistant.json', 'notes.txt'},
                         {p.name for p in self.output.iterdir()})
        data = json.loads((self.output / 'assistant.json').read_text())
        self.assertEqual(self.version, data['version'])
        self.assertEqual(data['sha256'], hashlib.sha256(self.nbm.read_bytes()).hexdigest())

    def test_tag_namespace_and_version(self):
        for tag in ('v' + self.version, 'assistant-major-v09.1.2', self.tag + '-rc1', 'assistant-major-v999999.0.0'):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                stage(self.root, tag, self.output)
        self.assertFalse(self.output.exists())

    def test_notes_are_short_plain_paragraphs(self):
        for value in ('', ' ', 'a\nb', '<img>', 'x' * 481, None):
            self.notes.write_text(json.dumps({'en': value, 'fr': 'Un paragraphe.'}))
            with self.subTest(value=value), self.assertRaises(ValueError):
                stage(self.root, self.tag, self.output)
        self.assertFalse(self.output.exists())

    def test_wrong_module_is_refused(self):
        with zipfile.ZipFile(self.nbm, 'w') as archive:
            archive.writestr('Info/info.xml', '<module codenamebase="other"/>')
        with self.assertRaisesRegex(ValueError, 'NBM identity'):
            stage(self.root, self.tag, self.output)
        self.assertFalse(self.output.exists())
