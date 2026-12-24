import { Sculpt, tone } from './sculpt.js';

// A strip of washed-up wrack for beach tiles beside the water: kelp ribbons
// along a wavy tide line, a sun-bleached branch and a few shells. x runs
// along the shore, -z is inland, so world.js turns it to face the water.
export function wrack() {
    const s = new Sculpt(23), { random } = s, { sin, cos } = Math;
    const kelp = [0x6a7a2c, 0x55682a, 0x8a7434, 0x4a6024, 0x7a6230];
    for (let i = 0; i < 13; i++) {
        const x = -1.08 + i * .165, z = -.1 * sin(i * 1.3) + .06 * random(), a = (random() - .5) * 1.4 + (i % 2) * Math.PI;
        s.leaf([x, .035 + .02 * random(), z], [cos(a), .10, sin(a)], .27 + .12 * random(), .055 + .025 * random(), tone(kelp[i % 5], .85 + .3 * random()),
            { droop: .16, fold: -.5, steps: 3, shape: t => Math.min(1, .5 + 2 * t) * (1 - t ** 3) ** .6 * (1 + .22 * sin(t * 17 + i)) });
        if (i % 5 === 0) s.ball([x + .08, .035, z + .03], [.032, .030, .030], 0x7c7a30, 'skin', { nu: 5, nv: 3 });
    }
    s.tube([[-.6, .055, -.22], [-.1, .075, -.30], [.45, .050, -.22]], t => .062 - .030 * t, 0xc4b69e, 'wood', { sides: 6, steps: 3 });
    s.tube([[-.1, .07, -.3], [.02, .06, -.5]], [.028, .010], 0xb0a48e, 'wood', { sides: 4, steps: 1 });
    [0xf2e6d0, 0xe8c4a8, 0xf0d8b8].forEach((c, i) => s.at([-.75 + i * .7, 0, .02 + .16 * random()], [0, i, 0], 1, q => q.lathe([[.060, 0], [.045, .028], [0, .042]], c, 'shell', { sides: 7, bump: a => 1 + .12 * cos(a * 3) })));
    return s.geometry();
}
