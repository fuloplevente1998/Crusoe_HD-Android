// Writes the gaps between trees and boulders that Robinson fits through (gaps.js) into GapTable.java,
// and how much of its tile each trunk and boulder takes (bulk.js) into BulkTable.java.
// Run it again when the shape or the place of a tree, a palm or a boulder changes.
// usage (from art/island): bash layout.sh && node tools/gaps.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

globalThis.ANDROID_GAME = true;
globalThis.self ??= globalThis;
const { measure, layouts, codeOf } = await import('../gaps.js'), { bulks, lettersOf } = await import('../bulk.js');
const file = readFileSync('Crusoe.glb');
const kit = await new Promise((done, fail) => new GLTFLoader().parse(file.buffer.slice(file.byteOffset, file.byteOffset + file.length), '', ({ scene }) => done(scene), fail));
const areas = layouts(readFileSync('build/layout.csv', 'utf8')), parts = [], rounds = [];
for (const area of ['island', 'cove', 'reef', 'fog']) {
    const slits = measure(area, areas[area], kit), codes = slits.filter(s => s.open).map(codeOf).sort((a, b) => a - b), rows = [];
    for (let i = 0; i < codes.length; i += 20) rows.push('            ' + codes.slice(i, i + 20).join(','));
    parts.push(`        // ${area}\n        {${rows.length ? '\n' + rows.join(',\n') : ''}}`);
    const circles = bulks(area, areas[area], kit), text = [];
    // Java reads \\uXXXX before anything else, so a quote, a backslash or a line end needs its own escape.
    const named = { 34: '\\"', 92: '\\\\', 10: '\\n', 13: '\\r' }, letter = n => named[n] ?? '\\u' + n.toString(16).padStart(4, '0');
    for (let i = 0; i < circles.length; i += 12) text.push('            "' + circles.slice(i, i + 12).flatMap(lettersOf).map(letter).join('') + '"');
    rounds.push(`        // ${area}\n${text.join('+\n') || '            ""'}`);
    console.log(`${area}: ${circles.length} closed tiles with room beside the thing`);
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
writeFileSync('../../native/app/src/main/java/hu/crusoe/standalone/BulkTable.java', `package hu.crusoe.standalone;

/**
 * Written by art/island/tools/gaps.mjs, do not change it by hand: how much of its closed tile a trunk or a
 * boulder takes, by GameEngine.Area. Two letters each: the tile, then its circle (Bulk.java).
 */
final class BulkTable {
    private BulkTable(){}

    static final String[] CIRCLES={
${rounds.join(',\n')}
    };
}
`);
