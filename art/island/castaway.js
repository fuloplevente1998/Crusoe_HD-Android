import * as T from 'three';
import { itemShape } from './items.js';
import { kinds } from './sculpt.js';
import { creases, cuts, rumples } from './outfit.js';
import { hairAndBeard } from './mane.js';
import { HEAD } from './robinson.js';

// Model coordinates from castaway.py, Y up. Fit the details to the head in its
// bind pose so the animation and the imported bone axes stay intact.
export function finishCastaway(hero, kit, cloth) {
    const head = hero.getObjectByName('Head');
    const details = new T.Group();
    hero.add(details);
    details.position.copy(hero.worldToLocal(head.getWorldPosition(new T.Vector3())));
    details.scale.setScalar(HEAD);
    head.attach(details);

    // Hair and beard share the head bone and a single draw.
    const hair = hat => hairAndBeard(hat).translate(0, -1.627, 0), loose = hair(false);
    let covered;
    const locks = new T.Mesh(loose, cloth ?? new T.MeshLambertMaterial({ vertexColors: true }));
    locks.name = 'HairAndBeard';
    locks.castShadow = locks.receiveShadow = true;
    details.add(locks);

    // Rolled brim, ribbon and crown share a draw call.
    const profile = [
        [.25,.58,0x85542b], [.38,.56,0xbe813c], [.45,.53,0x89502b],
        [.456,.55,0xe6b663], [.40,.58,0xf5c371], [.32,.61,0xcd8c44],
        [.325,.62,0x71342a], [.317,.675,0xaa4125], [.312,.68,0xe8a951],
        [.29,.762,0xf6c572], [.26,.79,0xe2a451], [.19,.80,0xf1c375], [0,.786,0xb97b39],
    ];
    const straw = new T.LatheGeometry(profile.map(([r, y]) => new T.Vector2(r, y)), 24);
    const weave = [], shade = new T.Color();
    for (let i = 0; i < straw.attributes.position.count; i++) {
        const [,,color] = profile[i % profile.length];
        shade.setHex(color).multiplyScalar(Math.floor(i / profile.length) % 2 ? .84 : 1);
        weave.push(shade.r, shade.g, shade.b);
    }
    straw.setAttribute('color', new T.Float32BufferAttribute(weave, 3));
    const hat = new T.Mesh(straw, new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide }));
    hat.castShadow = hat.receiveShadow = true;
    // Reuse the pickup meshes in head-bone space, including their painted trim.
    const hats = [0, 1, 2, 3].map(i => kit?.getObjectByName('hat' + i)?.geometry);
    if (cloth) hat.material = cloth;
    let equipped;
    hat.userData.equip = id => {
        if (equipped === id) return;
        equipped = id;
        const shape = hats[id - 111] && itemShape('hat' + (id - 111), hats[id - 111]);
        hat.visible = id >= 0;
        // A hat presses down what stands above its brim.
        locks.geometry = hat.visible ? covered ??= hair(true) : loose;
        hat.geometry = shape ?? straw;
        // Pulled down over the curls, the brim just above the brow.
        const [wide, tall, y] = shape ? [[1.38,1.26,.41], [1.45,1.20,.39], [1.46,1.46,.42], [1.26,1,.37]][id - 111] : [1, 1, 0];
        hat.scale.set(wide, tall, wide);
        hat.position.y = y;
    };
    details.add(hat);
    return hat;
}

// Both skinned meshes contain blue fabric. Beach also carries the bare toes.
export function lowerWardrobe(hero) {
    // Beach contains the bare chest, arms and pendant above the belt, and
    // shins and toes below it. Keep each half contiguous in one draw call.
    const beach = hero.getObjectByName('Beach');
    const shirt = hero.getObjectByName('Linen');
    const { index, attributes } = beach.geometry;
    const upperBody = [], lowerBody = [];
    for (let i = 0; i < index.count; i += 3) {
        const part = attributes.position.getY(index.getX(i)) > .7 ? upperBody : lowerBody;
        part.push(index.getX(i), index.getX(i+1), index.getX(i+2));
    }
    index.array.set(upperBody);
    index.array.set(lowerBody, upperBody.length);
    index.needsUpdate = true;
    // Paint the folds once in bind space, so highlights move with the cloth.
    const linen = shirt.geometry.attributes;
    const fabric = [], braces = [];
    for (let i = 0; i < linen.position.count; i++) {
        const { position, color } = linen;
        const x = position.getX(i), y = position.getY(i), r = color.getX(i), blue = color.getZ(i);
        // Braces and buckles become cord and bone; the collar and pendant stay.
        if (y < 1.62 && r > .15 && blue < r * .3 && (color.getY(i) > .43 || r < .4) && Math.abs(x) > .05)
            braces.push([i, r > .4, r > .4 ? 1 : r / .25]);
        if (color.getY(i) < .43 || blue < r * .3) continue; // leather, buckle and neckline
        fabric.push([i, color.getX(i) * rumples(x, y, position.getZ(i)), x, y, position.getZ(i)]);
    }

    const boots = hero.getObjectByName('Boots');
    const skin = new T.Color(0xc97643), dye = new T.Color();
    const thread = (geometry, i, kind) => geometry.attributes.grain?.setW(i, kinds[kind] ?? 0);
    const panels = ['Trousers', 'Beach'].map(name => {
        const { geometry } = hero.children.find(o => o.name.startsWith(name)), { color, position } = geometry.attributes;
        const vertices = [];
        for (let i = 0; i < color.count; i++) {
            const blue = color.getZ(i);
            if (blue > color.getX(i)*2 && blue > color.getY(i))
                vertices.push([i, position.getX(i), position.getY(i), Math.min(1.3, blue/.185),
                    creases(position.getX(i), position.getY(i), position.getZ(i))]);
        }
        // Cloth hangs a little off the legs, fuller at the thigh, in soft folds.
        const body = geometry.userData.sculpted && position.array.slice(), { normal } = geometry.attributes;
        // Long trousers hang straight over the knee, torn ones lie on the muscles.
        const { hang } = geometry.userData, faces = hang && normal.array.slice();
        const drape = body && ((i, { short, hem = .70, wide = 0 }) => {
            const over = hang && !short && 3*i < hang.rest.length;
            if (hang) normal.setXYZ(i, ...(over ? hang.faces : faces).subarray(3*i, 3*i+3));
            const [x, y, z] = (over ? hang.rest : body).subarray(3*i, 3*i+3);
            const loose = short && y < hem ? 0 : (.024 + wide * T.MathUtils.smoothstep(.86 - y, 0, .24)) * T.MathUtils.smoothstep(1.0 - y, .04, .22)
                * (1 + .30 * Math.sin(y * 74 + 3 * Math.atan2(x, z)) * T.MathUtils.smoothstep(.74 - y, 0, .1) + .22 * Math.sin(9 * Math.atan2(Math.abs(x) - .15, z)));
            position.setXYZ(i, x + normal.getX(i) * loose, y + normal.getY(i) * loose * .3, z + normal.getZ(i) * loose);
        });
        return { geometry, color, vertices, drape };
    });
    const leather = boots.geometry.attributes.color;
    const upper = [], soles = [];
    for (let i = 0; i < leather.count; i++) {
        if (leather.getX(i) > .12) upper.push([i, Math.min(1.2, leather.getX(i)/.227), boots.geometry.attributes.position.getY(i)]);
        else soles.push(i);
    }
    // Optional trims (attire.js): [bare chest | always | bare feet].
    const trims = hero.getObjectByName('Trims')?.geometry;
    let previousFeet, previousLegs, previousTop;
    return (feet, legs, top = -1) => {
        if (feet !== previousFeet || top !== previousTop) {
            const cut = cuts.tops[top - 99];
            if (top !== previousTop && cut) {
                for (const [i, k, x, y, z] of fabric) {
                    dye.set(cut.dye(x, y, z)).multiplyScalar(k);
                    linen.color.setXYZ(i, dye.r, dye.g, dye.b);
                    thread(shirt.geometry, i, cut.kind);
                }
                for (const [i, buckle, k] of braces) {
                    dye.set(buckle ? cut.buckle : cut.brace).multiplyScalar(k);
                    linen.color.setXYZ(i, dye.r, dye.g, dye.b);
                    thread(shirt.geometry, i, buckle ? 'shell' : 'straw');
                }
                linen.color.needsUpdate = true;
                if (linen.grain) linen.grain.needsUpdate = true;
            }
            previousTop = top;
            shirt.visible = top >= 0;
            const start = shirt.visible ? upperBody.length : 0;
            // Sandals leave the feet and shins in view.
            const shoe = cuts.shoes[feet-107], covered = shoe && !shoe.open;
            const end = covered ? upperBody.length : index.count;
            beach.geometry.setDrawRange(start, end - start);
            beach.visible = end > start;
            if (trims) {
                const { chest, feet: bare } = trims.userData.ranges;
                const from = shirt.visible ? chest : 0;
                trims.setDrawRange(from, trims.index.count - (covered ? bare : 0) - from);
            }
        }
        if (feet !== previousFeet) {
            previousFeet = feet;
            const shoe = cuts.shoes[feet-107];
            boots.visible = !!shoe && !shoe.open;
            if (boots.visible) {
                for (const [i, k, y] of upper) {
                    dye.set(shoe.dye(y)).multiplyScalar(k);
                    leather.setXYZ(i, dye.r, dye.g, dye.b);
                    thread(boots.geometry, i, shoe.kind);
                }
                dye.set(shoe.sole);
                for (const i of soles) { leather.setXYZ(i, dye.r, dye.g, dye.b); thread(boots.geometry, i, shoe.soleKind); }
                leather.needsUpdate = true;
                if (boots.geometry.attributes.grain) boots.geometry.attributes.grain.needsUpdate = true;
            }
        }
        if (legs === previousLegs) return;
        previousLegs = legs;
        const cut = cuts.legs[legs-103] ?? cuts.rags;
        for (const {geometry, color, vertices, drape} of panels) {
            if (drape) {
                for (const [i] of vertices) drape(i, cut);
                geometry.attributes.position.needsUpdate = geometry.attributes.normal.needsUpdate = true;
            }
            for (const [i,x,y,base,fold] of vertices) {
                // Shorts end above the knee and shade the leg below them; the ragged hem below it is a hide wrap.
                const hem = cut.hem ?? .70, wrap = cut.short && !cut.hem && y < .53, bare = cut.short && y < hem && !wrap;
                if (bare && geometry.userData.skin) dye.fromArray(geometry.userData.skin, 3 * i);
                else dye.copy(bare ? skin : dye.set(wrap ? 0x9a6a42 : cut.dye(x, y))).multiplyScalar(base * (bare ? .10 + .90 * T.MathUtils.smoothstep(hem - y, 0, .07) : fold));
                color.setXYZ(i, dye.r, dye.g, dye.b);
                thread(geometry, i, bare ? 'skin' : wrap ? 'leather' : cut.kind);
            }
            color.needsUpdate = true;
            if (geometry.attributes.grain) geometry.attributes.grain.needsUpdate = true;
        }
    };
}

// Sole clearance sampled from the 24-frame Walk clip, averaged between boots
// and bare feet. Both legs repeat this contact curve half a cycle apart.
export function groundedWalk(clip) {
    const hips = clip.tracks.find(track => track.name === 'Hips.position');
    const lift = [-.007, -.020, -.018, -.003, .018, .035, .041, .020, -.001, -.006, .008, -.002];
    if (!hips || hips.times.length !== 2 * lift.length + 1) return clip;
    const walk = clip.clone();
    // Blender starts the exported cycle on frame one. Remove the empty lead-in
    // so the two steps occupy equal halves of the distance-driven stride.
    for (const track of walk.tracks) track.shift(-hips.times[0]);
    walk.resetDuration();
    const keys = walk.tracks.find(track => track.name === hips.name);
    for (let i = 0; i < keys.times.length; i++) keys.values[3*i+1] -= lift[i % lift.length];
    return walk;
}
