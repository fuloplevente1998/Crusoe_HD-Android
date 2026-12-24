import * as T from 'three';
import { quality } from './quality.js';

// One picture holds the outline of every leaf, frond and blade in the scene.
// A plant is a handful of curved cards that carry these paintings, so its
// silhouette is a drawn curve instead of the corners of a few triangles.
// Red: light on the blade. Green: rib highlight. Blue: hue. Alpha: outline.
const SHEET = 2048;
export const cells = {
    sprig: [0, 0, 1024, 1024], palm: [1024, 0, 512, 1024], fern: [1536, 0, 512, 1024],
    grass: [0, 1024, 1024, 512], banana: [1024, 1024, 384, 1024], monstera: [1408, 1024, 640, 640],
    bamboo: [0, 1536, 512, 512], flower: [512, 1536, 512, 512], strap: [1408, 1664, 192, 384],
    leaflet: [1600, 1664, 192, 384], round: [1792, 1664, 256, 256],
};
const GUTTER = 8;
// Card coordinates (0..1, root at v = 0) to the sheet.
export function sheetUV(cell, u, v) {
    const [x, y, w, h] = cells[cell];
    return [(x + GUTTER + u * (w - 2 * GUTTER)) / SHEET, (y + GUTTER + (1 - v) * (h - 2 * GUTTER)) / SHEET];
}

const { clamp, lerp } = T.MathUtils, TAU = Math.PI * 2;
const byte = v => Math.round(255 * clamp(v, 0, 1));

function paint(size) {
    const scale = size / SHEET;
    let seed = 4242;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    const [tint, mask] = [0, 1].map(() => {
        const canvas = document.createElement('canvas');
        canvas.width = canvas.height = size;
        const context = canvas.getContext('2d', { willReadFrequently: true });
        context.scale(scale, scale);
        context.lineCap = context.lineJoin = 'round';
        return context;
    });
    const both = [tint, mask];
    tint.fillStyle = 'rgb(84,20,110)';
    tint.fillRect(0, 0, SHEET, SHEET);
    mask.fillStyle = mask.strokeStyle = '#fff';

    // A leaf growing from x, y toward `angle`. A soft shadow falls on the
    // leaves under it, and the half beyond the midrib turns from the light.
    function leaf(x, y, angle, length, width, { light = .6, hue = .5, tip = .5, bend = 0, veins = 0, shadow = 0, notch = 0 } = {}) {
        for (const c of both) {
            c.save();
            c.translate(x, y);
            c.rotate(angle);
            // One curve a side. A higher `tip` fills the end from pointed to round.
            const end = bend * length, foot = notch * length * .5;
            const belly = width * 1.6, rise = -length * (.16 - .25 * notch), neck = width * (.12 + .42 * tip);
            const crest = -length * (.78 + .22 * Math.min(1, tip));
            c.beginPath();
            c.moveTo(0, foot);
            c.bezierCurveTo(-belly, rise, end - neck, crest, end, -length);
            c.bezierCurveTo(end + neck, crest, belly, rise, 0, foot);
        }
        mask.fill();
        mask.lineWidth = 1.5;
        mask.stroke();
        const value = l => `rgb(${byte(l)},16,${byte(hue)})`;
        const along = tint.createLinearGradient(0, 0, 0, -length);
        along.addColorStop(0, value(light - .26));
        along.addColorStop(.45, value(light));
        along.addColorStop(1, value(light + .2));
        tint.fillStyle = along;
        // Canvas shadows ignore the transform.
        tint.shadowColor = 'rgba(10,0,60,.75)';
        tint.shadowBlur = shadow * scale;
        tint.shadowOffsetX = shadow * .2 * scale;
        tint.shadowOffsetY = shadow * .45 * scale;
        tint.fill();
        tint.shadowColor = 'transparent';
        tint.clip();
        const across = tint.createLinearGradient(-width, 0, width, 0);
        across.addColorStop(0, 'rgba(255,40,140,.20)');
        across.addColorStop(.42, 'rgba(255,40,140,.04)');
        across.addColorStop(.54, 'rgba(0,0,60,.24)');
        across.addColorStop(1, 'rgba(0,0,60,.05)');
        tint.fillStyle = across;
        tint.fillRect(-width * 1.5, -length * 1.1, width * 3, length * 1.6);
        tint.strokeStyle = 'rgba(235,220,150,.42)';
        tint.lineWidth = Math.max(1.2, width * .035);
        for (let i = 1; i <= veins; i++) for (const side of [-1, 1]) {
            const t = i / (veins + 1), root = bend * length * t * t;
            tint.beginPath();
            tint.moveTo(root, -length * t * .9);
            tint.quadraticCurveTo(root + side * width * .5, -length * (t * .9 + .1), root + side * width, -length * (t * .9 + .2));
            tint.stroke();
        }
        tint.strokeStyle = 'rgba(245,240,140,.8)';
        tint.lineWidth = Math.max(1.6, width * .07);
        tint.beginPath();
        tint.moveTo(0, notch * length * .5);
        tint.quadraticCurveTo(0, -length * .5, bend * length, -length * .96);
        tint.stroke();
        for (const c of both) c.restore();
    }
    function stalk([a, b, c], width, light, hue = .55) {
        tint.strokeStyle = `rgb(${byte(light)},120,${byte(hue)})`;
        for (const context of both) {
            context.lineWidth = width;
            context.beginPath();
            context.moveTo(...a);
            context.quadraticCurveTo(...b, ...c);
            context.stroke();
        }
    }
    function cell(name, draw) {
        const [x, y, w, h] = cells[name];
        for (const c of both) {
            c.save();
            c.beginPath();
            c.rect(x + 6, y + 6, w - 12, h - 12);
            c.clip();
            c.translate(x, y);
        }
        draw(w, h);
        for (const c of both) c.restore();
    }

    cell('sprig', (w, h) => {
        // Dark leaves round the rim first, the lit ones on top in the middle.
        for (let i = 0; i < 58; i++) {
            const t = i / 57, a = i * 2.39996, r = lerp(.33, .03, t ** .8) * w * (.92 + .16 * random()) - 34;
            const length = lerp(176, 156, t) * (.86 + .3 * random());
            leaf(w / 2 + Math.cos(a) * r, h / 2 + Math.sin(a) * r * .94, a + Math.PI / 2 + 1.1 * (random() - .5),
                length, length * (.4 + .07 * random()), { light: lerp(.38, .72, t) + .2 * (random() - .5),
                    hue: .36 + .34 * random(), bend: .16 * (random() - .5), shadow: 20, veins: 4, tip: .8 });
        }
    });
    cell('palm', (w, h) => {
        for (let i = 0; i < 44; i++) for (const side of [-1, 1]) {
            const t = i / 43, a = side * lerp(1.3, .38, t ** 1.2);
            const reach = w * .47 * Math.sin(Math.PI * (.16 + .8 * t)) ** .55 * (.93 + .1 * random());
            leaf(w / 2, h * (.985 - .9 * t), a, reach / Math.max(.62, Math.abs(Math.sin(a))) * (t > .85 ? .62 : 1), 11.5 + 3 * random(),
                { light: .5 + .22 * random() + .1 * t, hue: .4 + .25 * random(), bend: -side * .13, shadow: 7, tip: .25 });
        }
        stalk([[w / 2, h], [w / 2, h * .5], [w / 2, h * .05]], 9, .85, .8);
    });
    cell('fern', (w, h) => {
        for (let i = 0; i < 21; i++) for (const side of [-1, 1]) {
            const t = i / 20, y = h * (.96 - .88 * t), a = side * lerp(1.38, .8, t);
            const reach = w * .44 * Math.sin(Math.PI * (.2 + .78 * t)) ** .8 + 10;
            const dx = Math.sin(a) * reach, dy = -Math.cos(a) * reach, steps = Math.max(3, Math.round(reach / 16));
            for (let k = steps; k >= 1; k--) for (const q of [-1, 1]) {
                const u = k / steps;
                leaf(w / 2 + dx * u, y + dy * u - 16 * u * u, a + q * .95, 30 * (1.08 - .72 * u), 9,
                    { light: .46 + .2 * random() + .16 * u, hue: .45 + .2 * random(), shadow: 4 });
            }
            stalk([[w / 2, y], [w / 2 + dx * .5, y + dy * .5 - 3], [w / 2 + dx, y + dy - 16]], 3, .7);
        }
        stalk([[w / 2, h], [w / 2, h * .5], [w / 2, h * .06]], 7, .8, .7);
    });
    cell('grass', (w, h) => {
        for (let i = 0; i < 74; i++) {
            const t = i / 73, x = w * (.24 + .52 * random()), out = x / w - .5;
            leaf(x, h, 1.1 * out + .4 * (random() - .5), h * lerp(.86, .48, t) * (.75 + .25 * random()), 9 + 6 * random(),
                { light: lerp(.34, .66, t) + .12 * (random() - .5), hue: .35 + .4 * random(),
                    bend: (out + .4 * (random() - .5)) * .6, tip: .12, shadow: 7 });
        }
    });
    cell('bamboo', (w, h) => {
        for (let i = 0; i < 22; i++) {
            const t = i / 21, a = (random() - .5) * 2.7;
            leaf(w * (.5 + .22 * (random() - .5)), h * lerp(.8, .55, t), a + .15, h * (.4 + .1 * random()), 20 + 6 * random(),
                { light: lerp(.38, .7, t), hue: .5 + .25 * random(), bend: a * .12, tip: .1, shadow: 10 });
        }
        stalk([[w / 2, h], [w / 2, h * .8], [w * .52, h * .5]], 8, .7, .8);
    });
    cell('flower', (w, h) => {
        for (let i = 0; i < 10; i++) {
            const inner = i > 4;
            leaf(w / 2, h / 2, (i + (inner ? .5 : 0)) * TAU / 5, h * (inner ? .31 : .45), inner ? 66 : 96,
                { light: inner ? .62 : .48, veins: 2, tip: 1.6, shadow: 12 });
        }
        for (const [c, style] of [[tint, 'rgb(255,235,120)'], [mask, '#fff']]) {
            c.fillStyle = style;
            c.beginPath();
            c.arc(w / 2, h / 2, 34, 0, TAU);
            c.fill();
        }
    });
    const single = (name, width, options) => cell(name, (w, h) => leaf(w / 2, h * .985, 0, h * .955, w * width, options));
    single('banana', .565, { light: .56, veins: 24, tip: .7 });
    single('strap', .52, { light: .58, tip: .3 });
    single('leaflet', .56, { light: .6, veins: 5, tip: .5 });
    cell('round', (w, h) => leaf(w / 2, h * .84, 0, h * .78, w * .56, { light: .6, veins: 3, tip: 1.5, notch: .2 }));
    cell('monstera', (w, h) => {
        leaf(w / 2, h * .86, 0, h * .8, w * .6, { light: .54, hue: .42, veins: 6, tip: .45, notch: .22 });
        // Rounded bites between the ribs, open toward the rim.
        mask.globalCompositeOperation = 'destination-out';
        for (let i = 0; i < 5; i++) for (const side of [-1, 1]) {
            const y = .86 - .8 * (.16 + i * .155), at = (u, v) => [w * (.5 + side * u), h * (y - v)];
            mask.beginPath();
            mask.moveTo(...at(.165, .055));
            mask.bezierCurveTo(...at(.2, .115), ...at(.4, .16), ...at(.6, .2));
            mask.lineTo(...at(.6, .135));
            mask.bezierCurveTo(...at(.4, .115), ...at(.2, .02), ...at(.165, .055));
            mask.fill();
        }
        mask.globalCompositeOperation = 'source-over';
    });

    const [data, shape] = both.map(c => c.getImageData(0, 0, size, size).data);
    for (let i = 3; i < data.length; i += 4) data[i] = shape[i];
    return new Uint8Array(data.buffer);
}

// Painted once per page. Every island uses its own texture object.
let sheet;
export const leafPicture = () => sheet ??= paint(quality.leafSheet);
export function leafSheet() {
    const size = quality.leafSheet;
    const texture = new T.DataTexture(leafPicture(), size, size, T.RGBAFormat);
    texture.magFilter = T.LinearFilter;
    texture.minFilter = T.LinearMipmapLinearFilter;
    texture.generateMipmaps = true;
    texture.anisotropy = quality.ultra ? 8 : 4;
    texture.needsUpdate = true;
    return texture;
}
