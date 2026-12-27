// Writes the gaps between trees and boulders that Robinson fits through (gaps.js) into GapTable.java.
// Run it again when the shape or the place of a tree, a palm or a boulder changes.
// usage (from art/island): bash layout.sh && node tools/gaps.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

globalThis.ANDROID_GAME = true;
globalThis.self ??= globalThis;
const { measure, layouts, codeOf } = await import('../gaps.js');
const file = readFileSync('Crusoe.glb');
const kit = await new Promise((done, fail) => new GLTFLoader().parse(file.buffer.slice(file.byteOffset, file.byteOffset + file.length), '', ({ scene }) => done(scene), fail));
const areas = layouts(readFileSync('build/layout.csv', 'utf8')), parts = [];
for (const area of ['island', 'cove', 'reef', 'fog']) {
    const slits = measure(area, areas[area], kit), codes = slits.filter(s => s.open).map(codeOf).sort((a, b) => a - b), rows = [];
    for (let i = 0; i < codes.length; i += 20) rows.push('            ' + codes.slice(i, i + 20).join(','));
    parts.push(`        // ${area}\n        {${rows.length ? '\n' + rows.join(',\n') : ''}}`);
    const count = pick => slits.filter(pick).length;
    console.log(`${area}: ${slits.length} between two things, ${count(s => s.room >= .5)} with room for him, ${count(s => s.fits)} of them level, ${codes.length} open`);
}
writeFileSync('../../native/app/src/main/java/hu/crusoe/standalone/GapTable.java', `package hu.crusoe.standalone;

/**
 * Written by art/island/tools/gaps.mjs, do not change it by hand: where he fits between two things that
 * fill their tiles, by GameEngine.Area. (y * 180 + x) * 4 + kind; kind 0 is the south-eastern corner of the
 * tile, 1 the line between it and its eastern, 2 between it and its southern neighbour.
 */
final class GapTable {
    private GapTable(){}

    static final int[][] SLITS={
${parts.join(',\n')}
    };
}
`);
