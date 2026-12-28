const fs = require('fs'), path = require('path');
// The islands as they are at the start of a game (art/island/layout.sh), the way IslandFrame.java hands them over.
exports.landOf = wanted => {
    const rows = fs.readFileSync(path.resolve(__dirname, '../../../art/island/build/layout.csv'), 'utf8').trim().split(/\r?\n/).slice(1)
        .map(line => line.split(',')).filter(([area]) => area === wanted);
    const size = Math.sqrt(rows.length), cells = new Uint8Array(size * size * 3), objects = new Uint8Array(size * size);
    for (const [, x, y, g, p, r, o, b] of rows) {
        const i = +y * size + +x;
        cells.set([+g, +p, +b ? 2 : +r ? 1 : 0], 3 * i);
        objects[i] = +o + 1;
    }
    return { size, objects, terrain: Buffer.from(cells).toString('base64') };
};
// The sign by which the page knows the island that lies ready (`digest` of native-land.js).
exports.signOf = text => {
    let sum = 0x811c9dc5;
    for (const letter of text) sum = Math.imul(sum ^ letter.charCodeAt(0), 0x01000193);
    return sum >>> 0;
};
