import { restPose } from './rest-pose.js';
import * as T from 'three';
import { Sculpt } from './sculpt.js';
import { prepared, shapeOf } from './ahead.js';
import { food } from './items-food.js';
import { sea } from './items-sea.js';
import { tools } from './items-tools.js';
import { wild } from './items-wild.js';
import { cloth } from './items-cloth.js';
import { grown } from './items-grown.js';
import { nova } from './items-nova.js';
import { homes } from './camp-homes.js';
import { works } from './camp-work.js';
import { ships } from './camp-ships.js';
import { pans } from './salt-pan.js';

// Every pick-up of the island by its model name. A model is built when it
// first comes into range and then shared.
export const items = { ...food, ...sea, ...tools, ...wild, ...cloth, ...nova };
// Buildings and growing plants are modelled in place, at their true size.
export const camp = { ...homes, ...works, ...ships, ...grown, ...pans };
const ready = new Map();

// Same place, size and footing as the exported model it replaces.
function footing(geometry, old) {
    const from = new T.Box3().setFromBufferAttribute(geometry.attributes.position), to = new T.Box3().setFromBufferAttribute(old.attributes.position);
    const a = from.getSize(new T.Vector3()), b = to.getSize(new T.Vector3());
    const c = from.getCenter(new T.Vector3()), d = to.getCenter(new T.Vector3());
    return { from: [-c.x, -from.min.y, -c.z], scale: b.length() / a.length(), to: [d.x, to.min.y, d.z] };
}
function settle(geometry, { from, scale, to }) {
    geometry.translate(...from).scale(scale, scale, scale).translate(...to);
    // Keep the pattern at the size it was modelled for.
    const { grain } = geometry.attributes;
    for (let i = 0; i < grain.count; i++) grain.setXYZ(i, grain.getX(i) * scale, grain.getY(i) * scale, grain.getZ(i) * scale);
    geometry.computeBoundingBox();
    geometry.computeBoundingSphere();
    return geometry;
}

// Nothing balances on its edge: loose things lie as they would come to rest, where they stood.
const turn = new T.Quaternion();
export function lieDown(geometry, name) {
    if (!restPose[name]) return geometry;
    const { min: { y } } = geometry.boundingBox, { x, z } = geometry.boundingBox.getCenter(new T.Vector3());
    geometry.applyQuaternion(turn.fromArray(restPose[name]).normalize());
    geometry.computeBoundingBox();
    const middle = geometry.boundingBox.getCenter(new T.Vector3());
    geometry.translate(x - middle.x, y - geometry.boundingBox.min.y, z - middle.z);
    geometry.computeBoundingBox();
    geometry.computeBoundingSphere();
    return geometry;
}

export function drawItem(name, rough = 0) {
    const model = new Sculpt(name.length * 31 + name.charCodeAt(0), rough);
    (items[name] ?? camp[name])(model);
    return model.geometry();
}

// `rough` 1 and 2 are the same model from afar, with fewer triangles.
export function itemShape(name, old, rough = 0) {
    if (!items[name] && !camp[name]) return;
    const key = rough ? name + rough : name;
    if (!ready.has(key)) {
        const made = !rough && prepared('item-' + name), geometry = made ? shapeOf(made) : drawItem(name, rough);
        if (!camp[name]) {
            // The far model stands exactly where the near one does.
            const foot = rough ? itemShape(name, old).userData.foot : footing(geometry, old);
            settle(geometry, foot).userData.foot = foot;
            lieDown(geometry, name);
        }
        ready.set(key, geometry);
    }
    return ready.get(key);
}
