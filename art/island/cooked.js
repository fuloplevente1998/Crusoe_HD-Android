import * as T from 'three';

// Food from the fire (Kitchen.java): the raw thing in another colour. It is never put on the
// ground, one only sees it in his hand.
export const RAW = [30, 31, 32, 33, 41, 47, 48, 49, 64, 65, 67, 68, 70, 72, 73, 74], COOKED = 144;
export const rawOf = id => RAW[id - COOKED] ?? id;
export const boiled = id => { const raw = rawOf(id); return raw === 41 || raw >= 64 && raw !== 73; };

// The things of the second wave (ExpansionCatalog.java, from 161 on) that have no model of their own yet:
// in his hands he holds the nearest one there is. An id leaves this list when `finds` gets its model.
export const STAND_IN = {
    161: 40, 162: 98, 164: 124, 165: 127, 166: 125, 167: 121, 168: 125, 169: 128, 170: 20,
    171: 8, 172: 8, 173: 37, 174: 23, 175: 87, 176: 87, 177: 87, 178: 40,
};

/** The same shape, browned over the flames or bright from the hot water. */
export function cooked(geometry, id) {
    const made = geometry.clone(), many = made.attributes.position.count, from = made.attributes.color, size = from?.itemSize ?? 3;
    const colors = new T.Float32BufferAttribute(new Float32Array(many * size).fill(1), size), at = made.attributes.position, tone = boiled(id) ? [1.16, .72, .46] : [.80, .50, .28];
    made.computeBoundingBox();
    const { min, max } = made.boundingBox, wide = Math.max(1e-6, max.x - min.x, max.z - min.z);
    for (let i = 0; i < many; i++) {
        // The spit leaves dark stripes.
        const stripe = boiled(id) ? 1 : .72 + .28 * Math.min(1, Math.abs(Math.sin((at.getX(i) + .4 * at.getY(i) - min.x) / wide * 11)) * 1.8);
        for (let c = 0; c < 3; c++) colors.setComponent(i, c, Math.min(1, (from ? from.getComponent(i, c) : 1) * tone[c] * stripe));
        if (size === 4) colors.setW(i, from.getW(i));
    }
    return made.setAttribute('color', colors);
}
