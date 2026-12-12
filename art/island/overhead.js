import { isPalm } from './world.js';

// Sheet and cell assignments parallel ItemArt, using the native game's own illustrations.
const atlas = new Map();
[
    [null, 3, 8, 6, null, 18, null, null, 38, null, null, 17, 11, 7, 1],
    [40, 56, 57, 58, 2, 59, 4, 41, 42, 43, 44, 46, 47, 48, 51, 61],
    [64, 65, 66, 67, 68, 70, 71, 72, 73, 74, 75, 90, 0, 24, 25, 27],
    [76, 5, 77, 78, 79, 80, 22, 23, 86, 89, 96, 97, 13, 12, 92, 98],
    [26, 28, 30, 31, 32, 33, 20, 35, 39],
].forEach((list, sheet) => list.forEach((id, cell) => atlas.set(id, [sheet, cell])));
for (const [id, source] of [
    [49, 48],
    [52, 51],
    [53, 51],
    [62, 51],
    [63, 51],
    [21, 3],
    [93, 11],
    [84, 11],
])
    atlas.set(id, atlas.get(source));

const palette = [
    '#e6d798',
    '#6e9d41',
    '#b77d4a',
    '#777b3b',
    '#78d8c2',
    '#33bcd3',
    '#1789bf',
    '#73715a',
    '#b5a26c',
    '#3e732b',
    '#8a603b',
    '#2c502a',
    '#237b85',
    '#1a607a',
    '#10436c',
    '#4b4030',
];

export async function overhead(canvas) {
    const sprites = await Promise.all(
        ASSETS.sprites.map(async (data) => {
            const img = new Image();
            img.src = 'data:image/png;base64,' + data;
            await img.decode();
            return img;
        }),
    );
    const ctx = canvas.getContext('2d', { alpha: false });
    const base = document.createElement('canvas');
    const ink = base.getContext('2d');
    let cached;
    function art(sheet, cell, x, y, w, h = w) {
        const src = sprites[sheet];
        const tw = src.width / 4,
            th = src.height / 4;
        const margin = sheet === 6 ? 0 : 0.016;
        ctx.drawImage(
            src,
            ((cell % 4) + margin) * tw,
            (Math.floor(cell / 4) + margin) * th,
            tw * (1 - 2 * margin),
            th * (1 - 2 * margin),
            x - w / 2,
            y - h,
            w,
            h,
        );
    }
    function draw(map, player) {
        const { cells, size } = map;
        if (map !== cached) {
            base.width = base.height = size;
            cells.forEach(([t], i) => {
                ink.fillStyle = palette[t];
                ink.fillRect(i % size, Math.floor(i / size), 1, 1);
            });
            cached = map;
        }
        const { width: w, height: h } = canvas;
        const unit = Math.min(w / 12, h / 8);
        const left = w / 2 - (player.x + 0.5) * unit,
            top = h / 2 - (player.z + 0.5) * unit;
        ctx.fillStyle = palette[5];
        ctx.fillRect(0, 0, w, h);
        ctx.drawImage(base, left, top, size * unit, size * unit);
        const minX = Math.max(0, Math.floor(-left / unit) - 2),
            maxX = Math.min(size, Math.ceil((w - left) / unit) + 2);
        const minZ = Math.max(0, Math.floor(-top / unit) - 2),
            maxZ = Math.min(size, Math.ceil((h - top) / unit) + 4);
        for (let z = minZ; z < maxZ; z++)
            for (let x = minX; x < maxX; x++) {
                const [t, , , , bridge] = cells[z * size + x];
                const px = left + (x + 0.5) * unit,
                    py = top + (z + 1) * unit;
                ctx.globalAlpha = 0.24;
                art(6, t, px, py, unit);
                ctx.globalAlpha = 1;
                if (bridge) {
                    for (let j = 0; j < 5; j++) {
                        ctx.fillStyle = j % 2 ? '#855232' : '#c18546';
                        ctx.fillRect(
                            px - unit * 0.5 + (j * unit) / 5,
                            py - 0.92 * unit,
                            0.19 * unit,
                            0.84 * unit,
                        );
                    }
                }
            }
        for (let z = minZ; z < maxZ; z++) {
            for (let x = minX; x < maxX; x++) {
                const [, plant, rock, id] = cells[z * size + x];
                const px = left + (x + 0.5) * unit,
                    py = top + (z + 1) * unit;
                if (plant) {
                    const palm = isPalm(plant);
                    const code = palm
                        ? 0
                        : plant === 35
                          ? 8
                          : [68, 69].includes(plant)
                            ? 9
                            : [50, 51, 52].includes(plant)
                              ? 12
                              : [55, 58, 65].includes(plant)
                                ? 1
                                : [56, 57, 62, 63].includes(plant)
                                  ? 2
                                  : 4;
                    const scale = palm ? 3.08 : plant === 35 ? 2.3 : 1.6;
                    if (Math.abs(x - player.x) < 1.17 && z > player.z && z - player.z < 3)
                        ctx.globalAlpha = 0.36;
                    art(0, code, px, py, scale * unit, scale * unit * (palm ? 1.2 : 1));
                    ctx.globalAlpha = 1;
                } else if (rock) art(0, 1, px, py, unit * 1.35);
                if (atlas.has(id))
                    art(...atlas.get(id), px, py, unit * ([17, 18, 84].includes(id) ? 2.1 : 1.13));
                if (id === 55) {
                    ctx.fillStyle = '#324c61';
                    ctx.beginPath();
                    ctx.moveTo(px - unit * 0.3, py);
                    ctx.lineTo(px + unit * 0.21, py - unit * 0.6);
                    ctx.lineTo(px + unit * 0.31, py);
                    ctx.fill();
                }
            }
            if (z === Math.round(player.z)) {
                const src = sprites[5],
                    frame = player.moving ? Math.floor(player.step) % 8 : 8;
                const facing =
                    (Math.round((Math.atan2(Math.cos(player.face), Math.sin(player.face)) * 4) / Math.PI) +
                        8) %
                    8;
                const row = [2, 1, 0, 1, 2, 3, 4, 3][facing];
                const scale = unit * 2.2;
                ctx.save();
                ctx.translate(w / 2, h / 2);
                if (facing >= 3 && facing <= 5) ctx.scale(-1, 1);
                ctx.drawImage(
                    src,
                    (frame * src.width) / 9,
                    (row * src.height) / 6,
                    src.width / 9,
                    src.height / 6,
                    -scale / 2,
                    -scale,
                    scale,
                    scale,
                );
                ctx.restore();
            }
        }
    }
    return draw;
}
