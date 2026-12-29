import { board, both, IRON, OAK, plain, row, TEAL } from './carpentry.js';
import { crafted } from './craft.js';
import { hut } from './hut-plan.js';
import { frames } from './hut-shell.js';
import { Sculpt, tone } from './sculpt.js';

// The windows of the hut closed for the night, all five in one mesh. They come up out of the wall
// below them, where the logs hide them (`DROP`), so moving them costs one matrix.
// The index lies wall after wall and twice around, as that of the walls: `leaveOut` does for both.
export const DROP = 1.50;

function leaves(w, { half, low, high }, x) {
    const tall = high - low, y = (low + high) / 2, wide = (half + .01) / 3;
    // Nothing shines through between the boards.
    w.box([x, y, -.125], [2 * half + .04, tall + .04, .012], tone(TEAL, .22), 'wood');
    both(e => {
        row(3, i => board(w, [x + e * wide * (i + .5), y, -.10], [wide - .012, tall + .02, .030], TEAL, [0, 0, 0]));
        for (const h of [-.36, .36]) w.box([x + e * half / 2, y + h * tall, -.072], [half - .07, .075, .024], tone(TEAL, .72), 'wood');
    });
    // The bar across, in its two hooks.
    w.box([x, y + .03, -.042], [2 * half - .10, .070, .036], tone(OAK, .92), 'wood');
    both(e => w.box([x + e * .30, y + .015, -.030], [.032, .125, .070], IRON, 'iron'));
}
let made;
/** `sun` of the index from `from` on is what it sees of the windows, `shade` with the door. */
export function shuttersShape() {
    if (made) return made;
    const s = new Sculpt(67), marks = [0];
    for (const { wall, at, turn, way } of frames) {
        s.at(at, turn, 1, w => plain(w, () => { for (const o of hut.openings) if (o.wall === wall && !o.door) leaves(w, o, o.along * way); }));
        // The corner after a wall has nothing.
        marks.push(s.index.length, s.index.length);
    }
    const around = s.index.length;
    s.index = s.index.concat(s.index);
    // For the sun a plain box each, whichever wall is left out of the picture; the last one is the door.
    const sun = [], from = s.index.length;
    for (const o of [...hut.openings.filter(o => !o.door), ...hut.openings.filter(o => o.door)]) {
        const { at, turn, way } = frames[o.wall];
        s.at(at, turn, 1, w => w.box([o.along * way, (o.low + o.high) / 2, -.14], [2 * o.half + .12, o.high - o.low + .12, .05], 0, 'wood', { worn: 0 }));
        sun.push(s.index.length - from);
    }
    made = crafted(s.geometry(), 'hut shutters');
    Object.assign(made.userData, { marks, from, sun: sun.at(-2), shade: sun.at(-1) });
    made.setDrawRange(0, around);
    return made;
}
