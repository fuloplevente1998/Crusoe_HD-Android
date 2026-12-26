import * as T from 'three';

// Models and painted pictures that come out the same on every start. While the page
// loads, helper threads (helper.js) make them with the very same code, and the first
// use picks them up here. Whatever has not arrived is made on the spot, as before.
const arrived = new Map();
let helpers = [], open = 0;

export function prepared(key) {
    const found = arrived.get(key);
    arrived.delete(key);
    return found;
}
export const waiting = () => open > 0;

export function packShape({ attributes, index }) {
    const parts = Object.entries(attributes).map(([name, { array, itemSize }]) => [name, array, itemSize]);
    return { parts, index: index.array };
}
export function shapeOf({ parts, index }) {
    const geometry = new T.BufferGeometry();
    for (const [name, array, size] of parts) geometry.setAttribute(name, new T.BufferAttribute(array, size));
    return geometry.setIndex(new T.BufferAttribute(index, 1));
}

// Shares the jobs out so that all helpers finish at about the same time.
export function share(jobs, count) {
    const loads = Array.from({ length: count }, () => ({ sum: 0, keys: [] }));
    for (const [key, cost] of [...jobs].sort((a, b) => b[1] - a[1])) {
        const least = loads.reduce((a, b) => b.sum < a.sum ? b : a);
        least.sum += cost;
        least.keys.push(key);
    }
    return loads.map(load => load.keys);
}

export function callHelpers(address, patience = 12000) {
    if (typeof Worker === 'undefined') return;
    // Leave a core to the page itself and one to the game.
    const count = Math.max(1, Math.min(4, (navigator.hardwareConcurrency || 4) - 2));
    const dismiss = () => {
        helpers.forEach(helper => helper.terminate());
        helpers = [];
        open = 0;
    };
    const left = () => { if (open > 0 && !--open) dismiss(); };
    try {
        open = count;
        for (let i = 0; i < count; i++) {
            const helper = new Worker(address);
            helpers.push(helper);
            helper.onmessage = ({ data }) => data ? arrived.set(data.key, data.made) : left();
            helper.onerror = event => { event.preventDefault?.(); left(); };
            helper.postMessage([i, count]);
        }
        setTimeout(dismiss, patience);
    } catch { dismiss(); }
}
