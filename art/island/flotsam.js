import { board, both, branch, cord, cushion, PALE, ROPE, row } from './carpentry.js';
import { mix } from './sculpt.js';

// What a storm throws up (Washed.java), one heap for each of its kinds: planks and rope,
// sailcloth and nails, logs and bamboo, shells in the weed, a soaked sack of dried fish.
const { sin, cos, PI } = Math, WEED = 0x3f6b4a, BLEACHED = 0x9b8265, WET = 0x6a5038;

// Seaweed about all of them: it is what says they came out of the water.
function weed(s) {
    row(5, i => {
        const a = i * 1.37 + .4, x = sin(a) * .42, z = cos(a) * .34;
        s.tube([[x, .015, z], [x + .16 * cos(a), .022, z + .10 * sin(a * 2)], [x + .27 * cos(a + .5), .012, z - .12 * sin(a)]], [.022, .004], mix(WEED, 0x6d7a3a, i % 2), 'straw', { sides: 4, steps: 7 });
    });
}
const heaps = [
    s => {
        row(3, i => board(s, [(i - 1) * .10, .045 + i * .042, (i - 1) * .13], [1.02 - .10 * i, .05, .17], [BLEACHED, WET, PALE][i], [0, .45 * (i - 1), .02 * (i - 1)]));
        s.at([.34, .05, .28], null, 1, c => c.coil(.15, .028, 4, ROPE));
    },
    s => {
        cushion(s, [-.08, .075, 0], [.74, .15, .50], (x, y, w) => mix(0xe8dcc0, 0xb9a884, .5 + .5 * sin(x * 19 + w * 23)), 'cloth', { power: 2.6, nu: 18, nv: 8, turn: [0, .5, 0], bump: (u, v) => .10 * sin(u * 5) * sin(v * 3) });
        row(5, i => { const x = .30 + .07 * (i % 3), z = -.20 + i * .11; s.tube([[x, .02, z], [x + .15 * cos(i * 2), .02, z + .15 * sin(i * 2)]], .012, 0x6b5a52, 'iron', { sides: 5, steps: 1 }); });
        cord(s, [[-.44, .05, .18], [-.16, .16, .04], [.22, .06, -.10]], .016);
    },
    s => {
        branch(s, [-.55, .10, -.12], [.55, .10, -.02], .095, WET, { sides: 10, ends: true });
        branch(s, [-.40, .09, .24], [.48, .09, .14], .085, BLEACHED, { sides: 10, ends: true });
        row(3, i => branch(s, [-.30 + i * .08, .21 + i * .012, -.34], [.14 + i * .11, .21 + i * .012, .42], .030, [0x9fb257, 0xc2b25a, 0x86a04a][i], { sides: 8, steps: 5, bend: .006, ends: true, kind: 'wood' }));
    },
    s => {
        row(2, i => s.at([-.20 + i * .34, .03, .05 - i * .12], [0, i * 2.1, 0], 1, c => {
            c.ball([0, .012, 0], [.11, .045, .09], (x, y, w) => mix(0xf0ded0, 0xc98a6a, .5 + .5 * sin(x * 95)), 'shell', { nu: 14, nv: 8 });
        }));
        s.at([.08, .03, .24], [0, .4, 0], 1, c => {
            row(5, k => { const a = k * 2 * PI / 5; c.tube([[0, .012, 0], [.15 * sin(a), .006, .15 * cos(a)]], [.038, .006], 0xd8642c, 'skin', { sides: 6, steps: 3 }); });
        });
    },
    s => {
        cushion(s, [-.06, .14, -.04], [.52, .30, .42], (x, y, w) => mix(0xc9a86e, 0x8d7048, .5 + .5 * sin(x * 70) * sin(w * 70)), 'cloth', { power: 2.6, nu: 18, nv: 10, turn: [.12, .3, -.14] });
        both(e => row(2, i => s.at([.24 + i * .12, .035, e * .15 + i * .05], [0, e * .7 + i, 0], 1, f => {
            f.ball([0, 0, 0], [.11, .024, .048], 0xb98a5a, 'skin', { nu: 10, nv: 6 });
            f.plate([[.09, 0], [.17, .05], [.15, 0], [.17, -.05]], .008, 0x9a6c42, 'skin');
        })));
    },
];
export const HEAPS = heaps.length;
export const heap = (s, kind) => { heaps[kind](s); weed(s); };
