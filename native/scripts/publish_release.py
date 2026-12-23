"""Publish a verified Crusoe APK without replacing an earlier release."""
import argparse
import json
from pathlib import Path
import re
import subprocess

from verify_update_apk import ROOT, inspect


def release_args(apk, info, base, label, sha, directory):
    if not re.fullmatch(r'github|play|(?:rc|test)[1-9][0-9]*', label):
        raise ValueError('Expected testN, rcN, github or play')
    full_version = label in {'github', 'play'}
    version = base if full_version else f'{base}-{label}'
    if info['version_name'] != version or apk.name != 'Crusoe.apk':
        raise ValueError('Unexpected APK version or filename')
    if not re.fullmatch('[a-f0-9]{40}', sha):
        raise ValueError('Expected a full commit SHA')
    file = directory / f'{version}.md'
    notes = file.read_text(encoding='utf-8').strip() if file.exists() else ''
    if not notes and not label.startswith('test'):
        raise ValueError(f'Missing release notes in {file}')
    body = (f"**Android · {version}** · verziókód `{info['version_code']}`\n\n"
            "Telepítéshez töltsd le a **Crusoe.apk** fájlt a kiadás mellékletei közül.\n\n"
            f"Forrás · `{sha}`\n\nSHA-256 · `{info['apk_sha256']}`\n\n## Újdonságok\n\n{notes}")
    args = ['gh', 'release', 'create', f'native-v{version}', str(apk),
            '--target', sha, '--title', f'Crusoe {version} · Android', '--notes', body]
    if not full_version:
        args.extend(['--prerelease', '--latest=false'])
    elif label == 'github':
        args.append('--latest')
    if not notes:
        args.append('--generate-notes')
    return args


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk', type=Path)
    parser.add_argument('label')
    parser.add_argument('--publish', action='store_true')
    options = parser.parse_args()
    identity = json.loads((ROOT / 'config/android-identity.json').read_text())
    verified = inspect(options.apk, identity, require_release=True)
    commit = subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip()
    command = release_args(options.apk, verified, identity['release_version_name'],
                           options.label, commit, ROOT / 'docs/releases')
    print(command[3], command[command.index('--notes') + 1], flush=True)
    if options.publish:
        subprocess.run(command, check=True)
