import tempfile
import unittest
from pathlib import Path

from publish_release import release_args


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.directory = Path(tmp.name)

    def args_for(self, label, version):
        info = dict(version_name=version, version_code=123, apk_sha256='a'*64)
        return release_args(Path('Crusoe.apk'), info, '0.8', label, 'b'*40, self.directory)

    def test_exact_notes(self):
        (self.directory/'0.8-test3.md').write_text('Horgászat')
        args = self.args_for('test3', '0.8-test3')
        self.assertIn('native-v0.8-test3', args)
        self.assertIn('Horgászat', args[args.index('--notes')+1])
        self.assertIn('--prerelease', args)
        self.assertNotIn('--generate-notes', args)

    def test_auto_does_not_reuse_old_notes(self):
        (self.directory/'0.8-test3.md').write_text('Régi')
        args = self.args_for('test4', '0.8-test4')
        self.assertIn('--generate-notes', args)
        self.assertNotIn('Régi', str(args))

    def test_rc_and_play(self):
        for label, version in [('rc1', '0.8-rc1'), ('play', '0.8')]:
            with self.assertRaises(ValueError):
                self.args_for(label, version)
            (self.directory/f'{version}.md').write_text('Frissítés')
            self.assertEqual('--prerelease' in self.args_for(label, version), label == 'rc1')

    def test_mismatch_and_invalid_label(self):
        for label in ('test2', 'test0', '../test3', 'play'):
            with self.assertRaises(ValueError):
                self.args_for(label, '0.8-test3')

    def test_github_release_uses_full_version(self):
        with self.assertRaises(ValueError):
            self.args_for('github', '0.8')
        (self.directory/'0.8.md').write_text('Google-mintahirdetések')
        args = self.args_for('github', '0.8')
        self.assertIn('native-v0.8', args)
        self.assertIn('--latest', args)
        self.assertNotIn('--prerelease', args)


if __name__ == '__main__':
    unittest.main()
