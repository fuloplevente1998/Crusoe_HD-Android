// Local commit when the shell has no git identity (sandboxed HOME).
// usage: node art/island/tools/commit.mjs <message file> <path>...
// Uses the identity of the earlier commits on this branch, for this process only.
import { execFileSync } from 'node:child_process';

const [message, ...paths] = process.argv.slice(2);
if (!message || !paths.length) throw Error('usage: commit.mjs <message file> <path>...');
const identity = { GIT_AUTHOR_NAME: 'Claude', GIT_AUTHOR_EMAIL: 'noreply@anthropic.com',
    GIT_COMMITTER_NAME: 'Claude', GIT_COMMITTER_EMAIL: 'noreply@anthropic.com' };
const env = { ...process.env, ...identity };
execFileSync('git', ['add', '--', ...paths], { stdio: 'inherit', env });
execFileSync('git', ['commit', '-q', '-F', message], { stdio: 'inherit', env });
execFileSync('git', ['log', '--oneline', '-1'], { stdio: 'inherit', env });
