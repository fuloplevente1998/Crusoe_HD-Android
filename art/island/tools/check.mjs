// Build both bundles and photograph them.
// usage: node art/island/tools/check.mjs <shot name> [browser stops, comma separated | -] [android hours | -] [--flags]
//   writes art/island/build/shots/<shot name>/ ; "-" skips that part. SCALE=2 for double resolution.
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const island = join(dirname(fileURLToPath(import.meta.url)), '..');
process.chdir(island);
// A sandboxed HOME may not see the user's Playwright browsers.
const browsers = process.env.PLAYWRIGHT_BROWSERS_PATH ?? '/home/hatch/.cache/ms-playwright';
if (existsSync(browsers)) process.env.PLAYWRIGHT_BROWSERS_PATH = browsers;
// The shooters load the globally installed Playwright.
process.env.NODE_PATH ??= execFileSync('npm', ['root', '-g'], { encoding: 'utf8' }).trim();
// --clip=x,y,w,h and --scale=2 are passed on to the shooters as CLIP and SCALE.
const flags = process.argv.slice(2).filter(a => a.startsWith('--'));
for (const flag of flags) {
    const [key, value] = flag.slice(2).split('=');
    process.env[key.toUpperCase()] = value;
}
const [name, stops = '', hours = '12,18.6,23'] = process.argv.slice(2).filter(a => !a.startsWith('--'));
if (!name) throw Error('shot name');
const run = (cmd, args) => execFileSync(cmd, args, { stdio: ['ignore', 'inherit', 'inherit'] });
// --build=0 reuses the last bundles; --stops=Hid,Tutaj and --rows=6 pick and zoom Android stops.
if (process.env.BUILD !== '0') {
    run('bash', ['tools/build_island.sh']);
    run('node', ['android.mjs', 'build/android']);
}
const out = join('build/shots', name);
mkdirSync(out, { recursive: true });
if (stops !== '-') run('node', ['tools/shoot.cjs', join(island, 'build/Crusoe.html'), out, ...(stops ? [stops] : [])]);
if (hours !== '-') run('node', ['tools/shoot_android.cjs', 'build/android/island', 'build/layout.csv', out, hours]);
// --wildlife=7 also shoots every animal in wildlife-preview.html, 7 visible rows (--hour= sets the light).
if (process.env.WILDLIFE) run('node', ['tools/shoot_wildlife.cjs', out, process.env.WILDLIFE, process.env.HOUR ?? '10.17']);
