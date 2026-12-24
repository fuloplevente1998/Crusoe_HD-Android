import * as T from 'three';
import { Sculpt } from './sculpt.js';
import { food } from './items-food.js';
import { sea } from './items-sea.js';
import { tools } from './items-tools.js';
import { wild } from './items-wild.js';
import { cloth } from './items-cloth.js';
import { homes } from './camp-homes.js';
import { works } from './camp-work.js';
import { ships } from './camp-ships.js';

// Every pick-up of the island by its model name. A model is built when it
// first comes into range and then shared.
export const items = { ...food, ...sea, ...tools, ...wild, ...cloth };
// Buildings are modelled in place, at their true size.
export const camp = { ...homes, ...works, ...ships };
const ready = new Map();

// Same place, size and footing as the exported model it replaces.
function settle(geometry, old) {
    const from = new T.Box3().setFromBufferAttribute(geometry.attributes.position), to = new T.Box3().setFromBufferAttribute(old.attributes.position);
    const a = from.getSize(new T.Vector3()), b = to.getSize(new T.Vector3()), scale = b.length() / a.length();
    const c = from.getCenter(new T.Vector3()), d = to.getCenter(new T.Vector3());
    geometry.translate(-c.x, -from.min.y, -c.z).scale(scale, scale, scale).translate(d.x, to.min.y, d.z);
    // Keep the pattern at the size it was modelled for.
    const { grain } = geometry.attributes;
    for (let i = 0; i < grain.count; i++) grain.setXYZ(i, grain.getX(i) * scale, grain.getY(i) * scale, grain.getZ(i) * scale);
    geometry.computeBoundingBox();
    geometry.computeBoundingSphere();
    return geometry;
}

export function itemShape(name, old) {
    const draw = items[name] ?? camp[name];
    if (!draw) return;
    if (!ready.has(name)) {
        const model = new Sculpt(name.length * 31 + name.charCodeAt(0));
        draw(model);
        ready.set(name, camp[name] ? model.geometry() : settle(model.geometry(), old));
    }
    return ready.get(name);
}
