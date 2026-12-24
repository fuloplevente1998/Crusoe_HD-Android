// The plants of the horizon. Of every `share` leaves one stays, grown until it
// covers what its neighbours did, and the twigs that carried the others go.
// Colour, outline and height remain, with a quarter of the triangles or less.
export function thinned(shape, share = 1) {
    if (share === 1) return shape;
    const { position, card, index } = shape, count = position.length / 3;
    const parent = Int32Array.from({ length: count }, (_, i) => i);
    const root = i => { while (parent[i] !== i) i = parent[i] = parent[parent[i]]; return i; };
    for (let i = 0; i < index.length; i += 3) for (const k of [1, 2]) parent[root(index[i + k])] = root(index[i]);
    const parts = new Map();
    for (let i = 0; i < index.length; i += 3) {
        const key = root(index[i]);
        if (!parts.has(key)) parts.set(key, []);
        parts.get(key).push(index[i], index[i + 1], index[i + 2]);
    }
    const kept = [], growth = Math.sqrt(share) * .94;
    let leaves = 0;
    for (const part of parts.values()) {
        const own = [...new Set(part)].sort((a, b) => a - b);
        if (card[3 * own[0] + 2]) {
            if (leaves++ % share !== share >> 1) continue;
            const points = own.map(i => position.slice(3 * i, 3 * i + 3)), axes = [0, 1, 2];
            const centre = axes.map(k => points.reduce((sum, p) => sum + p[k], 0) / own.length);
            // A long leaf grows in width rather than out of the crown.
            const rib = axes.map(k => points.at(-1)[k] + points.at(-2)[k] - points[0][k] - points[1][k]), length = Math.hypot(...rib) / 2;
            const long = length > 2.5 * Math.hypot(...axes.map(k => points[1][k] - points[0][k]));
            const along = long ? growth ** .3 : growth, across = long ? growth ** 1.7 : growth;
            // A broad card moves inward by what it grows, so the crown keeps its width.
            const away = Math.hypot(centre[0], centre[2]), pull = long || !away ? 0 : Math.min(1, (growth - 1) * length * .42 / away);
            own.forEach((i, n) => {
                const from = axes.map(k => points[n][k] - centre[k]), t = axes.reduce((sum, k) => sum + from[k] * rib[k], 0) / (4 * length * length);
                for (const k of axes) position[3 * i + k] = centre[k] * (k === 1 ? 1 : 1 - pull) + from[k] * across + rib[k] * t * (along - across);
            });
        } else {
            // A twig is thinner than a pixel there.
            const size = [0, 1, 2].map(k => { const v = own.map(i => position[3 * i + k]); return Math.max(...v) - Math.min(...v); });
            if (Math.hypot(...size) < 1.1) continue;
        }
        kept.push(...part);
    }
    // Drop the vertices nothing uses any more.
    const at = new Map();
    shape.index = kept.map(i => { if (!at.has(i)) at.set(i, at.size); return at.get(i); });
    for (const key of ['position', 'normal', 'color', 'card']) {
        const from = shape[key];
        shape[key] = [...at.keys()].flatMap(i => [from[3 * i], from[3 * i + 1], from[3 * i + 2]]);
    }
    return shape;
}
