import { prepared } from './ahead.js';
import * as T from 'three';
import { quality } from './quality.js';

// One picture holds the outline of every leaf, frond and blade in the scene.
// A plant is a handful of curved cards that carry these paintings, so its
// silhouette is a drawn curve instead of the corners of a few triangles.
// Red: light on the blade. Green: rib highlight. Blue: hue. Alpha: outline.
const SHEET = 2048;
export const cells = {
    spray: [0, 0, 1024, 1024], palm: [1024, 0, 512, 1024], fern: [1536, 0, 512, 1024],
    grass: [0, 1024, 1024, 512], banana: [1024, 1024, 384, 640], monstera: [1408, 1024, 640, 640],
    almond: [1024, 1664, 192, 384], flower: [512, 1536, 512, 512], strap: [1408, 1664, 192, 384],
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

export function paintLeaves(size) {
    const scale = size / SHEET;
    let seed = 4242;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    const [tint, mask] = [0, 1].map(() => {
        // A helper thread has no document.
        const canvas = typeof document === 'undefined' ? new OffscreenCanvas(size, size) : document.createElement('canvas');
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

    // A flat cloud of small leaves on fine twigs, with sky between its lobes.
    cell('spray', (w, h) => {
        const at = (a, r) => [w / 2 + Math.cos(a) * r * w, h / 2 + Math.sin(a) * r * h];
        for (let i = 0; i < 17; i++) stalk([at(0, 0), at(i * 2.4, .146), at(i * 2.4 + .2, .39 * (.6 + .4 * random()))], 5, .3, .5);
        for (let i = 0; i < 330; i++) {
            const t = i / 329, a = random() * TAU, r = .45 * Math.sqrt(random()) * (1.02 - .35 * t) * (.8 + .2 * Math.sin(a * 5 + 1));
            leaf(...at(a, r), a + Math.PI / 2 + 2.2 * (random() - .5), 66 * (.8 + .4 * random()), 15 + 4 * random(),
                { light: lerp(.34, .74, t) + .18 * (random() - .5), hue: .36 + .34 * random(), bend: .1 * (random() - .5), shadow: 9, tip: .35 });
        }
    });
    // Leaflets with sky between them on a pale rib.
    cell('palm', (w, h) => {
        const n = 30;
        for (let i = 0; i < n; i++) for (const side of [-1, 1]) {
            const t = i / (n - 1), a = side * lerp(1.22, .34, t ** 1.15);
            const reach = w * .47 * Math.sin(Math.PI * (.15 + .8 * t)) ** .55 * (.95 + .07 * random());
            leaf(w / 2, h * (.985 - .9 * t), a, reach / Math.max(.62, Math.abs(Math.sin(a))) * (t > .85 ? .62 : 1), 14 + 2 * random(),
                { light: .52 + .14 * random() + .12 * t, hue: .42 + .2 * random(), bend: -side * .15, shadow: 7, tip: .3 });
        }
        stalk([[w / 2, h], [w / 2, h * .5], [w / 2, h * .05]], 12, .95, .85);
    });
    // Rounded leaflets in pairs, smaller toward the tip.
    cell('fern', (w, h) => {
        const n = 21;
        for (let i = 0; i < n; i++) for (const side of [-1, 1]) {
            const t = i / (n - 1), a = side * lerp(1.45, .75, t);
            leaf(w / 2, h * (.96 - .87 * t), a, w * .46 * Math.sin(Math.PI * (.22 + .76 * t)) ** .75 + 12, 27 * (1.02 - .55 * t),
                { light: .52 + .14 * random() + .1 * t, hue: .42 + .2 * random(), bend: -side * .10, shadow: 6, tip: .8, veins: 0 });
        }
        leaf(w / 2, h * .12, 0, h * .08, 16, { light: .66, hue: .5 });
        stalk([[w / 2, h], [w / 2, h * .5], [w / 2, h * .06]], 9, .85, .75);
    });
    // Broad blades in a fan: dark feet, light tips.
    cell('grass', (w, h) => {
        const n = 40;
        for (let i = 0; i < n; i++) {
            const t = i / (n - 1), x = w * (.26 + .48 * random()), out = x / w - .5;
            leaf(x, h, 1.2 * out + .34 * (random() - .5), h * lerp(.90, .46, t) * (.8 + .2 * random()), 17 + 8 * random(),
                { light: lerp(.38, .62, t) + .10 * (random() - .5), hue: .38 + .3 * random(),
                    bend: (out + .3 * (random() - .5)) * .7, tip: .12, shadow: 9 });
        }
    });
    // Five broad petals over each other, a deep throat and golden stamens.
    cell('flower', (w, h) => {
        for (let i = 0; i < 5; i++) leaf(w / 2, h / 2, i * TAU / 5, h * .47, 128, { light: .60, veins: 4, tip: 1.9, shadow: 16, bend: .10 });
        const throat = tint.createRadialGradient(w / 2, h / 2, 10, w / 2, h / 2, h * .24);
        throat.addColorStop(0, 'rgba(60,10,150,.85)');
        throat.addColorStop(1, 'rgba(60,10,150,0)');
        tint.fillStyle = throat;
        tint.fillRect(0, 0, w, h);
        for (const [c, style] of [[tint, 'rgb(255,255,60)'], [mask, '#fff']]) {
            c.fillStyle = style;
            for (let i = 0; i < 6; i++) {
                c.beginPath();
                c.arc(w / 2 + (i ? 30 * Math.cos(i * TAU / 5) : 0), h / 2 + (i ? 30 * Math.sin(i * TAU / 5) : 0), i ? 15 : 24, 0, TAU);
                c.fill();
            }
        }
    });
    const single = (name, width, options) => cell(name, (w, h) => leaf(w / 2, h * .985, 0, h * .955, w * width, options));
    cell('banana', (w, h) => {
        leaf(w / 2, h * .985, 0, h * .955, w * .52, { light: .58, veins: 17, tip: 1.1 });
        // The wind has torn it between the ribs.
        mask.globalCompositeOperation = 'destination-out';
        for (const [side, y, deep] of [[-1, .30, .24], [-1, .52, .15], [-1, .70, .20], [1, .24, .15], [1, .42, .25], [1, .63, .16]]) {
            const x = w * (.5 + side * .56), top = h * (y - .06);
            mask.beginPath();
            mask.moveTo(x, top - 15);
            mask.lineTo(w * (.5 + side * (.5 - deep)), h * (y + .035));
            mask.lineTo(x, top + 13);
            mask.fill();
        }
        mask.globalCompositeOperation = 'source-over';
    });
    single('almond', .55, { light: .58, veins: 7, tip: 1.5 });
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
export const leafPicture = () => sheet ??= prepared('leaves') ?? paintLeaves(quality.leafSheet);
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
