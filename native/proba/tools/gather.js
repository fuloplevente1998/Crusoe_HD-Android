// Runs in the page (export.cjs). Everything is little endian, in the order Island.cpp reads it.
(() => {
    let bytes = new Uint8Array(64e6), at = 0;
    const room = n => { if (at + n > bytes.length) { const more = new Uint8Array(2 * bytes.length + n); more.set(bytes); bytes = more; } };
    const put = array => {
        const raw = new Uint8Array(array.buffer, array.byteOffset, array.byteLength);
        room(raw.length + 4);
        bytes.set(raw, at);
        at += raw.length;
        while (at % 4) bytes[at++] = 0;
    };
    const int = (...n) => put(Int32Array.from(n)), real = (...n) => put(Float32Array.from(n));
    const word = text => { const raw = new TextEncoder().encode(text); int(raw.length); put(raw); };
    const clamp8 = v => Math.max(0, Math.min(255, Math.round(255 * v)));
    window.piece = (from, to) => {
        let text = '';
        const part = bytes.subarray(from, Math.min(at, to));
        for (let i = 0; i < part.length; i += 30000) text += String.fromCharCode(...part.subarray(i, i + 30000));
        return btoa(text);
    };
    // Position, normal (4 bytes), colour (4), card (3 floats), foliage (4 bytes).
    function shape(geometry, tint = [1, 1, 1], matrix, rough = 0) {
        const { T } = window.probe(), { position, normal, color, card, foliage } = geometry.attributes, n = position.count;
        const p = new Float32Array(3 * n), q = new Int8Array(4 * n), c = new Uint8Array(4 * n), k = new Float32Array(3 * n), f = new Uint8Array(4 * n);
        const v = new T.Vector3(), w = new T.Vector3(), turn = matrix && new T.Matrix3().getNormalMatrix(matrix);
        for (let i = 0; i < n; i++) {
            v.fromBufferAttribute(position, i);
            w.fromBufferAttribute(normal, i);
            if (matrix) { v.applyMatrix4(matrix); w.applyMatrix3(turn).normalize(); }
            p.set([v.x, v.y, v.z], 3 * i);
            q.set([w.x, w.y, w.z].map(e => Math.round(127 * e)), 4 * i);
            // Square root: eight bits are enough for the dark paints.
            c.set([0, 1, 2].map(e => clamp8(Math.sqrt((color ? color.getComponent(i, e) : 1) * tint[e] / 1.5))), 4 * i);
            c[4 * i + 3] = clamp8(rough);
            if (card) k.set([card.getX(i), card.getY(i), card.getZ(i)], 3 * i);
            if (foliage) f.set([0, 1, 2, 3].map(e => clamp8(foliage.getComponent(i, e))), 4 * i);
        }
        const from = geometry.drawRange.start, count = Math.min(geometry.drawRange.count, (geometry.index ?? position).count - from);
        const index = new Uint32Array(count);
        for (let i = 0; i < count; i++) index[i] = geometry.index ? geometry.index.getX(from + i) : from + i;
        return { p, q, c, k, f, index, n };
    }
    function putShape({ p, q, c, k, f, index, n }) {
        int(n, index.length);
        for (const part of [p, q, c, k, f, index]) put(part);
    }
    // What is seen besides ground, plants and Robinson, with every change: finds and animals come and go,
    // take their rougher shapes and breathe; the rings below them, his footprints, the soft shade at his feet.
    let record;
    function recorder() {
        const { T, scene, world, hero } = window.probe(), skip = new Set([hero, world.ground, ...world.plants]), known = new Map(), last = new Map();
        record = { shapes: [], actors: new Map(), events: [], rings: [], prints: [], contact: [] };
        const m = new T.Matrix4(), rows = e => [e[0], e[4], e[8], e[12], e[1], e[5], e[9], e[13], e[2], e[6], e[10], e[14]];
        let marks, flat, contact;
        scene.traverse(o => { if (o.geometry?.attributes.born) marks = o; });
        hero.traverse(o => { if (o.isMesh && o.material.isMeshBasicMaterial && o.material.map) contact = o; });
        const shapeOf = o => {
            const { r, g, b } = o.material.color, key = [o.geometry.uuid, r, g, b, +o.castShadow, o.material.roughness ?? 0].join();
            if (!known.has(key)) {
                const made = shape(o.geometry, [r, g, b], undefined, o.material.roughness ?? 0), morphs = o.geometry.morphAttributes.position;
                let deltas;
                if (morphs?.length) {
                    deltas = new Float32Array(4 * made.n * morphs.length);
                    morphs.forEach((a, t) => { for (let i = 0; i < made.n; i++) deltas.set([a.getX(i), a.getY(i), a.getZ(i)], 4 * (t * made.n + i)); });
                }
                known.set(key, record.shapes.push({ made, deltas, above: o.material.polygonOffset ? -o.material.polygonOffsetUnits : 0, casts: +o.castShadow }) - 1);
            }
            return known.get(key);
        };
        return (frame, half) => {
            const seen = new Set(), list = [];
            const visit = o => {
                if (!o.visible || skip.has(o)) return;
                o.children.forEach(visit);
                if (!o.isMesh) return;
                if (o.isInstancedMesh && o.geometry.attributes.spot && !half) {
                    const { spot } = o.geometry.attributes, warning = o.material.depthTest ? 0 : 1;
                    for (let k = 0; k < o.count; k++) {
                        o.getMatrixAt(k, m);
                        list.push(...rows(m.premultiply(o.matrixWorld).elements), spot.getX(k), spot.getY(k), spot.getZ(k), warning);
                    }
                }
                if (!o.geometry.attributes.normal || !o.material.isMeshLambertMaterial && !o.material.isMeshStandardMaterial) return;
                const ring = o.geometry.index ?? o.geometry.attributes.position;
                if (Math.min(o.geometry.drawRange.count, ring.count) > 120000) return;
                for (let k = 0; k < (o.isInstancedMesh ? o.count : 1); k++) {
                    const id = o.uuid + k;
                    if (!record.actors.has(id)) record.actors.set(id, record.actors.size);
                    if (o.isInstancedMesh) o.getMatrixAt(k, m); else m.identity();
                    const now = [shapeOf(o), ...rows(m.premultiply(o.matrixWorld).elements), ...[...Array(10)].map((_, i) => o.morphTargetInfluences?.[i] ?? 0)];
                    seen.add(id);
                    const was = last.get(id);
                    if (was && now.every((v, i) => Math.abs(v - was[i]) < 1e-4)) continue;
                    last.set(id, now);
                    record.events.push(frame, record.actors.get(id), ...now);
                }
            };
            visit(scene);
            for (const id of [...last.keys()]) if (!seen.has(id)) { last.delete(id); record.events.push(frame, record.actors.get(id), -1, ...Array(22).fill(0)); }
            if (!half) { record.rings.push(list); hero.updateMatrixWorld(true); record.contact.push(...rows(contact.matrixWorld.elements)); }
            const born = marks.geometry.attributes.born.array;
            flat ??= Float32Array.from(born);
            born.forEach((v, k) => {
                if (v === flat[k]) return;
                flat[k] = v;
                marks.getMatrixAt(k, m);
                record.prints.push(frame, k, ...rows(m.elements));
            });
        };
    }
    const parts = {
        ground() {
            const { world } = window.probe(), { position, color, shade, roots, shelter, normal } = world.ground.geometry.attributes;
            const n = position.count, side = Math.round(Math.sqrt(n));
            int(side);
            const p = new Float32Array(n), c = new Uint8Array(4 * n), q = new Int8Array(4 * n), s = new Uint8Array(4 * n);
            for (let i = 0; i < n; i++) {
                p[i] = position.getY(i);
                for (let e = 0; e < 3; e++) { c[4 * i + e] = clamp8(Math.sqrt(color.getComponent(i, e) / 1.5)); q[4 * i + e] = Math.round(127 * normal.getComponent(i, e)); }
                s.set([shade, roots, shelter].map(a => clamp8(a.getX(i))), 4 * i);
            }
            real(position.getX(0), position.getZ(0), position.getX(1) - position.getX(0));
            for (const part of [p, c, q, s]) put(part);
            return `${side}×${side}`;
        },
        pictures() {
            const { world, renderer, scene } = window.probe(), seen = {};
            // The pictures sit in the uniforms of the programs that have been compiled.
            const uniforms = m => renderer.properties.get(m).uniforms ?? {};
            scene.traverse(o => {
                for (const m of [].concat(o.material ?? [])) {
                    const u = uniforms(m);
                    if (u.leafSheet) seen.sheet ??= u.leafSheet.value;
                    if (u.leafSheet && u.leaves) seen[m.defines?.BROADLEAF ? 'sprays' : 'leaves'] ??= u.leaves.value;
                    if (u.soilPicture) seen.soil ??= u.soilPicture.value;
                    if (u.relief) seen.relief ??= u.relief.value;
                    if (u.surf && u.field) { seen.surf ??= u.surf.value; seen.field ??= u.field.value; }
                }
            });
            const names = ['sheet', 'sprays', 'leaves', 'soil', 'relief', 'surf', 'field'];
            int(names.length);
            for (const name of names) {
                const { data, width, height } = seen[name].image;
                word(name);
                const step = data.length / width / height;
                int(width, height, step);
                put(data);
            }
            return names.map(name => name + ' ' + seen[name].image.width).join(', ');
        },
        kinds() {
            const { world } = window.probe();
            int(world.meshes.size);
            let count = 0;
            for (const [name, { mesh, far, speck }] of world.meshes) {
                const list = world.instances.get(name), moves = !!mesh.geometry.attributes.foliage;
                word(name);
                const levels = [mesh, far, speck].filter(Boolean), species = moves ? mesh.geometry.attributes.species.getX(0) : 0;
                const material = name === 'rock' ? 2 : !moves ? 3 : mesh.material.defines?.BROADLEAF ? 1 : 0;
                int(material, species, moves ? mesh.geometry.attributes.range.getX(0) : 0, +mesh.castShadow, levels.length, list.length);
                const [first = 0, second = 0] = world.limitsOf(name);
                real(first, second);
                for (const level of levels) putShape(shape(level.geometry));
                const spots = new Float32Array(12 * list.length);
                list.forEach(({ matrix: { elements: m } }, i) => spots.set([m[0], m[1], m[2], m[4], m[5], m[6], m[8], m[9], m[10], m[12], m[13], m[14]], 12 * i));
                put(spots);
                count += list.length;
            }
            return `${world.meshes.size} fajta, ${count} példány`;
        },
        // Everything else on the way, as `recorder` has seen it during the walk.
        scene() {
            const { shapes, actors, events, rings, prints, contact } = record;
            int(shapes.length);
            for (const { made, deltas, above, casts } of shapes) {
                putShape(made);
                int(deltas ? deltas.length / 4 / made.n : 0, above, casts);
                if (deltas) put(deltas);
            }
            int(actors.size, events.length / 25);
            put(Float32Array.from(events));
            int(rings.length);
            for (const list of rings) { int(list.length / 16); put(Float32Array.from(list)); }
            int(prints.length / 14);
            put(Float32Array.from(prints));
            put(Float32Array.from(contact));
            return `${shapes.length} alak, ${actors.size} tárgy és állat, ${events.length / 25} változás, ${prints.length / 14} lábnyom`;
        },
        // The sky of fair weather and of rain, seen from the start, and the light of both.
        skies(state) {
            const { T, scene, renderer, sun, fill, light, world, camera } = window.probe();
            const dome = scene.children.find(o => o.isMesh && o.geometry.type === 'SphereGeometry');
            const only = new T.Scene(), wide = 2048, high = 512;
            for (const weather of [0, 2]) {
                window.blind = true;
                for (let i = 0; i < 30; i++) { window.tick(100); window.drawIsland({ ...state, weather }); }
                const target = new T.WebGLRenderTarget(wide, high, { type: T.FloatType, depthBuffer: false });
                // The dome once more as a flat map: across the bearing, upwards the height.
                const flat = dome.material.clone();
                flat.uniforms = dome.material.uniforms;
                flat.side = T.DoubleSide;
                flat.depthTest = false;
                flat.vertexShader = 'varying vec3 ray; varying vec2 chart; void main() { chart = uv; ray = vec3(0.); gl_Position = vec4(position.xy,0.,1.); }';
                // The ridges and the birds would be coarse in it: the ridges come as lines below.
                flat.fragmentShader = 'varying vec2 chart;\n' + flat.fragmentShader.replace('smoothstep(y,y+.003,ridge)', '0.').replace('smoothstep(y,y+.002,nearRidge)', '0.').replace('bird*day', '0.').replace('fogColor,veil*', 'fogColor,0.*').replace('vec3 r = normalize(ray);',
                    'float turn = (chart.x-.5)*6.2831853, up = chart.y*chart.y*1.5707963; vec3 r = vec3(cos(turn)*cos(up),sin(up),sin(turn)*cos(up));');
                const sheet = new T.Mesh(new T.PlaneGeometry(2, 2), flat);
                sheet.frustumCulled = false;
                only.clear();
                only.fog = scene.fog;
                only.add(sheet);
                renderer.setRenderTarget(target);
                renderer.render(only, camera);
                const got = new Float32Array(4 * wide * high), c = new Uint8Array(4 * wide * high);
                renderer.readRenderTargetPixels(target, 0, 0, wide, high, got);
                renderer.setRenderTarget(null);
                for (let i = 0; i < c.length; i++) c[i] = i % 4 === 3 ? 255 : clamp8(Math.sqrt(got[i] / 2));
                int(wide, high);
                put(c);
                real(...light.direction.value.toArray(), ...sun.color.toArray(), sun.intensity, ...fill.color.toArray(), ...fill.groundColor.toArray(), fill.intensity,
                    ...scene.fog.color.toArray(), scene.fog.density, ...light.phase.value.toArray(), light.veil.value);
            }
            {
                const long = 4096, target = new T.WebGLRenderTarget(long, 1, { type: T.FloatType, depthBuffer: false }), sheet = only.children[0], flat = sheet.material.clone();
                flat.uniforms = dome.material.uniforms;
                flat.fragmentShader = flat.fragmentShader.replace('gl_FragColor=vec4(col*tone,1.);', 'gl_FragColor=vec4(ridge,nearRidge,0.,1.); return;');
                sheet.material = flat;
                renderer.setRenderTarget(target);
                renderer.render(only, camera);
                const got = new Float32Array(4 * long);
                renderer.readRenderTargetPixels(target, 0, 0, long, 1, got);
                renderer.setRenderTarget(null);
                int(long);
                put(Float32Array.from({ length: 2 * long }, (_, i) => got[4 * (i >> 1) + i % 2]));
            }
            const sea = world.root.children.concat(scene.children).flatMap(o => [o, ...o.children]).find(o => o.material?.uniforms?.surf && o.material.uniforms.field);
            const { sandbar, turquoise, deep, width } = sea.material.uniforms, at = new T.Vector3().setFromMatrixPosition(sea.matrixWorld);
            real(...sandbar.value.toArray(), ...turquoise.value.toArray(), ...deep.value.toArray(), width.value, at.y);
            return `víz ${at.y.toFixed(2)}, ${width.value.toFixed(0)}`;
        },
        // One round of the walk, there and back, as the page would show it: his body and both cameras.
        walk(state, way) {
            window.blind = true;
            const { T, hero, camera } = window.probe(), meshes = [];
            const shown = o => { for (; o; o = o.parent) if (!o.visible) return false; return true; };
            hero.traverse(o => { if (o.isMesh && shown(o) && !o.isInstancedMesh && o.geometry.attributes.normal && !o.material.transparent) meshes.push(o); });
            // Every bone and every rigid piece gets a number.
            const bones = [], number = (mesh, i) => {
                const { skeleton } = mesh, key = skeleton ? skeleton.bones[i].uuid + skeleton.boneInverses[i].elements.join() : mesh.uuid;
                let k = bones.findIndex(b => b.key === key);
                if (k < 0) k = bones.push({ key, mesh, i }) - 1;
                return k;
            };
            int(meshes.length);
            for (const mesh of meshes) {
                const { r, g, b } = mesh.material.color, made = shape(mesh.geometry, [r, g, b], mesh.isSkinnedMesh ? mesh.bindMatrix : undefined, mesh.material.roughness ?? 1);
                // His hair (kind 12 of sculpt.js) takes less of the rim light: marked by a full roughness.
                const { grain } = mesh.geometry.attributes;
                for (let i = 0; i < made.n; i++) made.c[4 * i + 3] = grain?.getW(i) === 12 ? 255 : Math.min(made.c[4 * i + 3], 250);
                putShape(made);
                const which = new Uint16Array(4 * made.n), much = new Uint8Array(4 * made.n), { skinIndex, skinWeight } = mesh.geometry.attributes;
                for (let i = 0; i < made.n; i++) {
                    if (!mesh.isSkinnedMesh) { which[4 * i] = number(mesh, 0); much[4 * i] = 255; continue; }
                    let left = 255;
                    for (let e = 3; e >= 0; e--) {
                        const w = e ? clamp8(skinWeight.getComponent(i, e)) : left;
                        if (e) left -= w;
                        which[4 * i + e] = w ? number(mesh, skinIndex.getComponent(i, e)) : 0;
                        much[4 * i + e] = w;
                    }
                }
                put(which);
                put(much);
            }
            const step = 1000 / 60, SPEED = 2.8;
            let long = 0;
            for (let i = 1; i < way.length; i++) long += Math.hypot(way[i][0] - way[i - 1][0], way[i][1] - way[i - 1][1]);
            const frames = Math.round(2 * long / SPEED * 60), m = new T.Matrix4(), poses = [], views = [[], []];
            // Upright, then lying down. The page measures the window itself.
            for (const [k, aspect] of [[0, 1080 / 2340], [1, 2340 / 1080]]) {
                camera.aspect = aspect;
                camera.updateProjectionMatrix();
                window.endWalk();
                window.startWalk(way);
                // It settles for ten seconds before the first round.
                for (let i = 0; i < 600; i++) { window.tick(step); window.drawIsland(state); }
                const note = k ? null : recorder();
                for (let i = 0; i < frames; i++) {
                    window.tick(step);
                    window.drawIsland(state);
                    const { x, y, z } = camera.position, q = camera.quaternion, e = camera.projectionMatrix.elements;
                    views[k].push(x, y, z, q.x, q.y, q.z, q.w, e[5], e[9]);
                    note?.(i, i % 2);
                    if (k || i % 2) continue;
                    hero.updateMatrixWorld(true);
                    for (const { mesh, i } of bones) {
                        if (mesh.isSkinnedMesh) m.multiplyMatrices(mesh.skeleton.bones[i].matrixWorld, mesh.skeleton.boneInverses[i]);
                        else m.copy(mesh.matrixWorld);
                        const e = m.elements;
                        poses.push(e[0], e[1], e[2], e[4], e[5], e[6], e[8], e[9], e[10], e[12], e[13], e[14]);
                    }
                    const { x: a, y: b, z: c } = hero.position;
                    poses.push(a, b, c);
                }
            }
            window.endWalk();
            int(bones.length, frames, Math.ceil(frames / 2));
            put(Float32Array.from(poses));
            views.forEach(view => put(Float32Array.from(view)));
            return `${meshes.length} rész, ${bones.length} csont, ${frames} kép`;
        },
    };
    window.gather = (part, state, way) => { at = 0; return [parts[part](state, way), at]; };
})();
