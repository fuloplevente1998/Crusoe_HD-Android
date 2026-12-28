import { build } from 'esbuild';
import { mkdir, copyFile, writeFile } from 'node:fs/promises';
import { join } from 'node:path';

const out = join(process.argv[2], 'island');
await mkdir(out, { recursive: true });
await build({
    entryPoints: ['viewer.js'],
    define: { ANDROID_GAME: 'true' },
    outfile: join(out, 'renderer.js'),
    target: 'chrome105',
    bundle: true,
    minify: true,
    legalComments: 'inline',
});
await build({
    entryPoints: ['helper.js'], outfile: join(out, 'helper.js'), target: 'chrome105', bundle: true, minify: true, legalComments: 'inline',
});
for (const file of ['Crusoe.glb', 'cave-rock.jpg', 'cave-sand.jpg', 'ground-stones.jpg']) await copyFile(file, join(out, file));
await writeFile(
    join(out, 'index.html'),
    `<!doctype html>
<meta name="viewport" content="width=device-width, initial-scale=1, user-scalable=no">
<meta http-equiv="Content-Security-Policy" content="default-src 'self'; style-src 'unsafe-inline'">
<style>body{margin:0;overflow:hidden;background:#164e52} canvas{display:block;width:100vw;height:100vh}</style>
<canvas id="sea"></canvas>
<script src="renderer.js"></script>`,
);
