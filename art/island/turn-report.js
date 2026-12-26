// The camera's horizontal right axis keeps its heading even when looking straight down.
// Measure the turn INTO the submitted picture. Its cost is measured by the gap AFTER it.
// Dividing by that later gap would make a stutter look like a slower turn.
const DEG = 180 / Math.PI;
const labels = ['<5', '5–<45', '≥45', 'ismeretlen'];

export function turnReport() {
    const rows = labels.map(() => Array.from({ length: 5 }, () => ({ frames: 0, slow: 0 })));
    let lastYaw, lastStart;
    return {
        sample(matrix, ground, plants, start, maxGap) {
            const yaw = Math.atan2(-matrix[2], matrix[0]);
            const dt = start - lastStart;
            const delta = Math.abs(yaw - lastYaw);
            const speed = dt > 0 && dt <= maxGap ? Math.min(delta, 2 * Math.PI - delta) * DEG * 1000 / dt : null;
            lastYaw = yaw;
            lastStart = start;
            return { speed, ground, plants };
        },
        count(view, slow) {
            const { speed, ground, plants } = view;
            const row = rows[speed === null ? 3 : speed < 5 ? 0 : speed < 45 ? 1 : 2];
            const lists = (ground ? 1 : 0) + (plants ? 2 : 0);
            row[lists].frames++;
            row[4].frames++;
            if (slow) {
                row[lists].slow++;
                row[4].slow++;
            }
        },
        lines() {
            if (!rows.some(row => row[4].frames)) return [];
            const ratio = ({ frames, slow }) => frames ? `${slow}/${frames}` : '–';
            return [
                'Kamerafordulás (°/s), akadás/kép. Összesen | lista nem változott, csak talaj, csak növény, mindkettő',
                ...rows.flatMap((row, i) => {
                    const total = row[4];
                    if (!total.frames) return [];
                    return [`  ${labels[i]}: ${ratio(total)} (${(100 * total.slow / total.frames).toFixed(1)}%) | ${row.slice(0, 4).map(ratio).join(', ')}`];
                }),
            ];
        },
    };
}

export function turnDetail(view) {
    if (!view) return '';
    const speed = view.speed === null ? '?' : view.speed.toFixed(1);
    return ` · ${speed}°/s, talaj ${view.ground ? 'igen' : 'nem'}, növénycsoport ${view.plants}`;
}
