import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { torchHead, torchStick } from './lamp.js';

// The things in his fist, for the fights (fight.js) and for his work (deeds.js).
export function part(geometry, hex) {
    const g = geometry.index ? geometry.toNonIndexed() : geometry, c = new T.Color(hex), colours = new Float32Array(g.attributes.position.count * 3);
    for (let i = 0; i < colours.length; i += 3) c.toArray(colours, i);
    g.setAttribute('color', new T.BufferAttribute(colours, 3));
    g.deleteAttribute('uv');
    return g;
}
// Along +y from the hand.
const shapes = {
    machete: () => [part(new T.CylinderGeometry(.026, .030, .20, 8).translate(0, .04, 0), 0x5a3820),
        part(new T.BoxGeometry(.012, .62, .10).translate(0, .44, .012), 0xc3cbc8), part(new T.ConeGeometry(.052, .12, 4).scale(.16, 1, 1).translate(0, .80, .012), 0xc3cbc8)],
    knife: () => [part(new T.CylinderGeometry(.024, .027, .17, 8).translate(0, .03, 0), 0x5a3820),
        part(new T.BoxGeometry(.012, .25, .065).translate(0, .235, .008), 0xc3cbc8), part(new T.ConeGeometry(.034, .10, 4).scale(.2, 1, 1).translate(0, .41, .008), 0xc3cbc8)],
    axe: () => [part(new T.CylinderGeometry(.022, .028, .78, 8).translate(0, .28, 0), 0x8a5a32),
        part(new T.BoxGeometry(.05, .15, .24).translate(0, .60, .07), 0x8f9894), part(new T.BoxGeometry(.018, .20, .06).translate(0, .60, .21), 0xd6dcd8)],
    hammer: () => [part(new T.CylinderGeometry(.022, .026, .58, 8).translate(0, .20, 0), 0x8a5a32),
        part(new T.BoxGeometry(.10, .11, .26).translate(0, .50, 0), 0x8f9894)],
    // The teeth on +z.
    saw: () => [part(new T.BoxGeometry(.05, .17, .13).translate(0, .01, .01), 0x7a4d2a), part(new T.BoxGeometry(.055, .07, .06).translate(0, .01, .01), 0x3a2413),
        part(new T.BoxGeometry(.012, .62, .13).translate(0, .40, .012), 0xc3cbc8),
        ...Array.from({ length: 13 }, (_, i) => part(new T.ConeGeometry(.024, .036, 3).rotateX(Math.PI / 2).scale(.3, 1, 1).translate(0, .12 + i * .046, .092), 0xa9b2af))],
    // The torch he ties, in two parts: the grass comes onto the branch turn by turn.
    stick: () => [torchStick()], grass: () => [torchHead()],
    // What he eats of an animal: roast meat on its bone.
    meat: () => [part(new T.SphereGeometry(.12, 14, 10).scale(1, 1.25, .9).translate(0, .20, 0), 0x8a4a22), part(new T.SphereGeometry(.075, 10, 8).translate(.02, .33, .02), 0xa9622f),
        part(new T.CylinderGeometry(.021, .024, .20, 7).translate(0, .02, 0), 0xe9dfc6), part(new T.SphereGeometry(.036, 8, 6).translate(-.018, -.085, 0), 0xe9dfc6), part(new T.SphereGeometry(.036, 8, 6).translate(.020, -.085, 0), 0xe9dfc6)],
};

let joint;
/** A joint of roast meat with its middle at the origin, to be laid over the fire. */
export function roastMeat() {
    if (!joint) {
        joint = new T.Mesh(mergeGeometries(shapes.meat()).translate(0, -.17, 0), new T.MeshLambertMaterial({ vertexColors: true }));
        joint.material.userData.free = true;
    }
    return joint.clone();
}

const turn = new T.Quaternion(), basis = new T.Matrix4(), x = new T.Vector3(), y = new T.Vector3(), z = new T.Vector3(), X = new T.Vector3(1, 0, 0);
export function heldTools(scene) {
    const made = {};
    const get = name => {
        if (!made[name]) {
            const tool = made[name] = new T.Mesh(mergeGeometries(shapes[name]()), new T.MeshLambertMaterial({ vertexColors: true }));
            tool.frustumCulled = false;
            tool.castShadow = tool.material.userData.free = true;
            scene.add(tool);
        }
        made[name].visible = true;
        return made[name];
    };
    return {
        hide() { for (const tool of Object.values(made)) tool.visible = false; },
        /** On the way of the right forearm, turned forward in the fist by `tilt`. */
        show(name, arms, tilt = 0) {
            const tool = get(name);
            tool.position.copy(arms.right);
            arms.forearm.getWorldQuaternion(tool.quaternion);
            tool.quaternion.multiply(turn.setFromAxisAngle(X, tilt));
            return tool;
        },
        /** From one point toward another, its edge to where `edge` points. */
        along(name, from, to, edge) {
            const tool = get(name);
            tool.position.copy(from);
            y.subVectors(to, from).normalize();
            z.copy(edge).addScaledVector(y, -edge.dot(y)).normalize();
            x.crossVectors(y, z);
            tool.quaternion.setFromRotationMatrix(basis.makeBasis(x, y, z));
            return tool;
        },
    };
}
