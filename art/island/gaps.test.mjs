// GapTable.java still belongs to the trees and boulders as they stand on the islands.
// The layout comes from the game (bash layout.sh); without it only the table is looked at.
import assert from 'node:assert/strict';
import test from 'node:test';
import { existsSync, readFileSync } from 'node:fs';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

globalThis.ANDROID_GAME = true;
globalThis.self ??= globalThis;
const here = file => new URL(file, import.meta.url);
const table = readFileSync(here('../../native/app/src/main/java/hu/crusoe/standalone/GapTable.java'), 'utf8');
const written = [...table.matchAll(/\/\/ (island|cove|reef|fog)\n\s*\{([\d,\s]*)\}/g)].map(([, area, codes]) => [area, codes.trim() ? codes.split(',').map(Number) : []]);

test('the table holds every island, in order and without doubles', () => {
    assert.deepEqual(written.map(([area]) => area), ['island', 'cove', 'reef', 'fog']);
    for (const [area, codes] of written) for (let i = 0; i < codes.length; i++) {
        assert.ok(codes[i] % 4 < 3 && codes[i] < 180 * 180 * 4, area);
        assert.ok(!i || codes[i] > codes[i - 1], area);
    }
});

test('every gap in the table is as wide as he is, and none is missing', { skip: !existsSync(here('build/layout.csv')) && 'bash layout.sh' }, async () => {
    const { measure, layouts, codeOf, body } = await import('./gaps.js');
    const bytes = readFileSync(here('Crusoe.glb'));
    const { scene } = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const areas = layouts(readFileSync(here('build/layout.csv'), 'utf8'));
    for (const [area, codes] of written) {
        const open = measure(area, areas[area], scene).filter(slit => slit.open);
        for (const slit of open) assert.ok(slit.room >= body && slit.steep < .8);
        assert.deepEqual(open.map(codeOf).sort((a, b) => a - b), codes, `${area}: node tools/gaps.mjs`);
    }
});
