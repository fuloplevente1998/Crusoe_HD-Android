import { turnReport, turnDetail } from './turn-report.js';

// Frame recorder of the test app: how often the island is drawn, what the time goes to,
// and where the stutters were. The native side starts it and shows the report
// (PerfReport.java). Off, a lap costs one comparison.
const SLOW = 40, GAP = 500, WORST = 6;

const rank = (sorted, share) => sorted[Math.min(sorted.length - 1, Math.floor(sorted.length * share))] ?? 0;
const mean = list => list.length ? list.reduce((sum, value) => sum + value, 0) / list.length : 0;

// Second best: how long after our last command the chip has finished the picture.
function fence(gl) {
    const times = [];
    let busy = false;
    return {
        times, late: true, begin() {},
        end() {
            if (busy) return;
            busy = true;
            const sync = gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0), from = performance.now();
            gl.flush();
            const look = () => {
                const waited = performance.now() - from;
                if (gl.getSyncParameter(sync, gl.SYNC_STATUS) !== gl.SIGNALED && waited < 400) { setTimeout(look, 1); return; }
                times.push(waited);
                gl.deleteSync(sync);
                busy = false;
            };
            setTimeout(look, 1);
        },
    };
}

// Time on the graphics chip, where the browser lets a page ask for it.
function chipClock(gl) {
    const timer = gl?.getExtension?.('EXT_disjoint_timer_query_webgl2'), pending = [], times = [];
    let open;
    if (!timer && gl?.fenceSync) return fence(gl);
    return {
        times,
        begin() {
            if (!timer || open || pending.length > 8) return;
            open = gl.createQuery();
            gl.beginQuery(timer.TIME_ELAPSED_EXT, open);
        },
        end() {
            if (!open) return;
            gl.endQuery(timer.TIME_ELAPSED_EXT);
            pending.push(open);
            open = null;
            const broken = gl.getParameter(timer.GPU_DISJOINT_EXT);
            while (pending.length && gl.getQueryParameter(pending[0], gl.QUERY_RESULT_AVAILABLE)) {
                const query = pending.shift();
                if (!broken) times.push(gl.getQueryParameter(query, gl.QUERY_RESULT) / 1e6);
                gl.deleteQuery(query);
            }
        },
    };
}

export function recorder(clock = () => performance.now()) {
    let on = false, start, mark, previous, laps, parts, gaps, works, slow, calls, triangles, scales, chip;
    let turns, view;
    const at = { x: 0, z: 0 };

    // The gap up to this frame was filled by the work of the one before.
    function settle(now) {
        if (!previous) return;
        const gap = now - previous.start;
        if (gap <= 0 || gap > GAP) return;
        gaps.push(gap);
        if (previous.view) turns.count(previous.view, gap >= SLOW);
        if (gap < SLOW) return;
        const [name, time] = Object.entries(previous.laps).sort((a, b) => b[1] - a[1])[0] ?? ['', 0];
        // Little of it in our own code: the graphics chip, or the phone was busy elsewhere.
        slow.push({ gap, cause: previous.work > gap * .5 ? name : 'grafikus chip / rendszer', time, x: previous.x, z: previous.z, view: previous.view });
    }

    return {
        get on() { return on; },
        start(gl) {
            on = true;
            previous = laps = view = null;
            turns = turnReport();
            parts = {}; gaps = []; works = []; slow = []; calls = []; triangles = []; scales = [];
            chip = chipClock(gl);
        },
        begin(x, z) {
            if (!on) return;
            start = mark = clock();
            at.x = x; at.z = z;
            settle(start);
            previous = view = null;
            laps = {};
        },
        view(matrix, ground, plants) {
            if (on && laps) view = turns.sample(matrix, ground, plants, start, GAP);
        },
        lap(name) {
            if (!on || !laps) return;
            const now = clock();
            laps[name] = (laps[name] ?? 0) + now - mark;
            mark = now;
        },
        drawing() { if (on) chip.begin(); },
        drawn() { if (on) chip.end(); },
        end(info, scale) {
            if (!on || !laps) return;
            const work = clock() - start;
            works.push(work);
            for (const name in laps) (parts[name] ??= []).push(laps[name]);
            calls.push(info.calls); triangles.push(info.triangles); scales.push(scale);
            previous = { start, work, laps, view, x: at.x, z: at.z };
            laps = null;
        },
        stop(size = '') {
            if (!on) return '';
            on = false;
            if (!gaps.length) return '3D: nem készült képkocka.';
            const sorted = [...gaps].sort((a, b) => a - b), work = [...works].sort((a, b) => a - b);
            const line = (name, list) => {
                const order = [...list].sort((a, b) => a - b);
                return `  ${name}: ${mean(list).toFixed(1)} / ${rank(order, .99).toFixed(1)} / ${order.at(-1).toFixed(0)}`;
            };
            const causes = {};
            for (const { cause, gap } of slow) {
                causes[cause] ??= [0, 0];
                causes[cause][0]++;
                causes[cause][1] += gap;
            }
            return [
                `3D: ${(1000 / mean(gaps)).toFixed(1)} FPS, ${gaps.length} képkocka`,
                `Képkocka ms: közép ${rank(sorted, .5).toFixed(1)}, p95 ${rank(sorted, .95).toFixed(1)}, p99 ${rank(sorted, .99).toFixed(1)}, leghosszabb ${sorted.at(-1).toFixed(0)}`,
                `Saját munka ms: közép ${rank(work, .5).toFixed(1)}, p95 ${rank(work, .95).toFixed(1)}`,
                chip.times.length ? `${chip.late ? 'Kész kép a kirajzolás után' : 'Grafikus chip'} ms: átlag ${mean(chip.times).toFixed(1)}, p95 ${rank([...chip.times].sort((a, b) => a - b), .95).toFixed(1)}` : 'Grafikus chip ideje: ezen a telefonon nem kérdezhető le',
                `Felbontás: ${size}, lépték átlag ${mean(scales).toFixed(2)}, legkisebb ${Math.min(...scales).toFixed(2)}`,
                `Rajzolási hívás: átlag ${mean(calls).toFixed(0)}, legtöbb ${Math.max(...calls)}; háromszög: átlag ${(mean(triangles) / 1000).toFixed(0)}e, legtöbb ${(Math.max(...triangles) / 1000).toFixed(0)}e`,
                'Részek ms (átlag / p99 / leghosszabb):',
                ...Object.entries(parts).sort((a, b) => mean(b[1]) - mean(a[1])).map(([name, list]) => line(name, list)),
                `Akadás (${SLOW} ms felett): ${slow.length}`,
                ...Object.entries(causes).sort((a, b) => b[1][1] - a[1][1]).map(([cause, [count, ms]]) => `  ${cause}: ${count} db, ${ms.toFixed(0)} ms`),
                ...turns.lines(),
                ...slow.sort((a, b) => b.gap - a.gap).slice(0, WORST).map(({ gap, cause, x, z, view }) => `  ${gap.toFixed(0)} ms itt: ${x.toFixed(0)},${z.toFixed(0)} (${cause})${turnDetail(view)}`),
            ].join('\n');
        },
    };
}
export const perf = recorder();
