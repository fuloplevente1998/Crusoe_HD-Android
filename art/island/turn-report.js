// The horizontal right axis keeps its heading even when looking straight down.
// Measure the turn INTO the submitted picture. Its cost is measured by the gap AFTER it.
// Dividing by that later gap would make a stutter look like a slower turn.
const DEG = 180 / Math.PI;
const labels = ['<5', '5–<45', '≥45', 'ismeretlen'];
const lists = ['nincs', 'talaj', 'növény', 'mindkettő'];
const counter = () => ({ frames: 0, slow: 0 });
const ratio = ({ frames, slow }) => frames ? `${slow}/${frames}` : '–';
function count(cell, slow) {
    cell.frames++;
    if (slow) cell.slow++;
}

export function turnReport() {
    const rows = labels.map(() => ({
        total: counter(), current: lists.map(counter), recent: lists.map(counter), incomplete: counter(),
    }));
    let lastYaw, lastStart, oneBack = null, twoBack = null;
    return {
        sample(matrix, ground, plants, start, maxGap) {
            const yaw = Math.atan2(-matrix[2], matrix[0]);
            const dt = start - lastStart;
            const delta = Math.abs(yaw - lastYaw);
            const continuous = dt > 0 && dt <= maxGap;
            const speed = continuous ? Math.min(delta, 2 * Math.PI - delta) * DEG * 1000 / dt : null;
            if (!continuous) oneBack = twoBack = null;
            // Each bit records one list type. GPU work may still be queued two frames later.
            const current = (ground ? 1 : 0) | (plants ? 2 : 0);
            const recent = twoBack === null ? null : current | oneBack | twoBack;
            twoBack = oneBack;
            oneBack = current;
            lastYaw = yaw;
            lastStart = start;
            return { speed, ground, plants, current, recent };
        },
        count({ speed, current, recent }, slow) {
            const row = rows[speed === null ? 3 : speed < 5 ? 0 : speed < 45 ? 1 : 2];
            count(row.total, slow);
            count(row.current[current], slow);
            count(recent === null ? row.incomplete : row.recent[recent], slow);
        },
        lines() {
            if (!rows.some(row => row.total.frames)) return [];
            return [
                'Kamerafordulás (°/s), akadás/kép. Listafrissítés: nincs, csak talaj, csak növény, mindkettő',
                ...rows.flatMap(({ total, current, recent, incomplete }, i) => {
                    if (!total.frames) return [];
                    const partial = incomplete.frames ? `; hiányos: ${ratio(incomplete)}` : '';
                    return [
                        `  ${labels[i]}: ${ratio(total)} (${(100 * total.slow / total.frames).toFixed(1)}%) | most: ${current.map(ratio).join(', ')}`,
                        `    utolsó 3 kép: ${recent.map(ratio).join(', ')}${partial}`,
                    ];
                }),
            ];
        },
    };
}

export function turnDetail(view) {
    if (!view) return '';
    const speed = view.speed === null ? '?' : view.speed.toFixed(1);
    const recent = view.recent === null ? 'hiányos' : lists[view.recent];
    return ` · ${speed}°/s, talaj ${view.ground ? 'igen' : 'nem'}, növénycsoport ${view.plants}, utolsó 3 kép: ${recent}`;
}
