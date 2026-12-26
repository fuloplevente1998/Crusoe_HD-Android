// Test app only: walks the way the game has found from where he stands (TestWalk.java) and
// back several times and measures each round (perf.js). On ultra: as the game is, without the
// corner shade and sun shafts, and without the undergrowth that only ultra has. On the other
// tiers: in the sun and in the rain. The order gives a warming phone the same say in each.
// Only the picture walks. The game itself stands still.
// Name, hour, weather, the part that is left out (viewer.js).
export const LEGS = {
    ultra: [['Teljes kép 1', 12, 0], ['Sarokárnyék nélkül 1', 12, 0, 'shades'], ['Plusz aljnövényzet nélkül 1', 12, 0, 'lush'],
        ['Plusz aljnövényzet nélkül 2', 12, 0, 'lush'], ['Sarokárnyék nélkül 2', 12, 0, 'shades'], ['Teljes kép 2', 12, 0]],
    other: [['Nap 1', 12, 0], ['Eső 1', 12, 2], ['Eső 2', 12, 2], ['Nap 2', 12, 0]],
};
const SPEED = 2.8, SETTLE = 5, LEAST = 40;

export function walkTrial(path, { start, stop }, legs, clock = () => performance.now()) {
    const far = [0];
    for (let i = 1; i < path.length; i++) far.push(far[i - 1] + Math.hypot(path[i][0] - path[i - 1][0], path[i][1] - path[i - 1][1]));
    const long = far.at(-1), there = 2 * long / SPEED, lasts = there * Math.max(1, Math.round(LEAST / there));
    // The place on the way, `s` from its start; the average of three rounds off the corners.
    const on = s => {
        s = Math.min(long, Math.max(0, s));
        let i = 1;
        while (i < far.length - 1 && far[i] < s) i++;
        const t = (s - far[i - 1]) / (far[i] - far[i - 1]);
        return [0, 1].map(k => path[i - 1][k] + (path[i][k] - path[i - 1][k]) * t);
    };
    const place = s => { const a = on(s - .8), b = on(s), c = on(s + .8); return [0, 1].map(k => (a[k] + b[k] + c[k]) / 3); };
    // The first round starts longer after: the camera has just jumped to the start.
    let leg = 0, time = -2 * SETTLE, previous = clock(), face, look;
    const reports = [];
    return {
        get done() { return leg >= legs.length; },
        // For PerfReport.java: the round, once it is being measured.
        get leg() { return time >= 0 && legs[leg]?.[0] || ''; },
        // Once a frame: the state of the game with his place, the hour and the weather changed.
        // Counted in frames, so that an open panel holds the walk up instead of skipping some of it.
        lead(state) {
            const now = clock(), dt = Math.min(.1, (now - previous) / 1000), before = time;
            previous = now;
            time += dt;
            if (before < 0 && time >= 0) { time = 0; start(); }
            if (time >= lasts) {
                reports.push(stop());
                time = -SETTLE;
                if (++leg >= legs.length) return state;
            }
            const gone = Math.max(0, time) * SPEED % (2 * long), back = gone > long;
            const [x, z] = place(back ? 2 * long - gone : gone);
            const [ax, az] = place(back ? 2 * long - gone - .5 : gone), [bx, bz] = place(back ? 2 * long - gone : gone + .5);
            face = back ? Math.atan2(ax - bx, az - bz) : Math.atan2(bx - ax, bz - az);
            // The camera comes round behind him like in the game, not at once.
            look ??= face;
            look += Math.atan2(Math.sin(face - look), Math.cos(face - look)) * (1 - Math.exp(-dt * 2));
            const [, hour, weather, without] = legs[leg];
            return { ...state, x, z, face, yaw: look - Math.PI, moving: time > 0, hour, weather, without, tilt: 1, lift: .3, zoom: 1, head: true, selected: -1, afloat: false };
        },
        report() {
            if (leg < legs.length) return '';
            const pick = (text, form) => text.match(form)?.[1] ?? '?';
            return [`Bejárás: ${long.toFixed(0)} mező oda és vissza, innen: ${path[0]}`,
                ...reports.map((text, i) => `  ${legs[i][0]}: ${pick(text, /3D: ([\d.]+) FPS/)} FPS, p95 ${pick(text, /p95 ([\d.]+)/)} ms, akadás ${pick(text, /felett\): (\d+)/)}, lépték ${pick(text, /([\d.]+), legkisebb/)}`),
                ...reports.map((text, i) => `\n${legs[i][0]}\n${text}`)].join('\n');
        },
    };
}
