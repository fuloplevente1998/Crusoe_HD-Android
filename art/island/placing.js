import * as T from 'three';
import { TILE } from './landscape.js';
import { HUT, hutTurn } from './world.js';

// The free tiles around Robinson while the player looks for a place for a
// tent, a building or camp gear. The native engine offers the tiles, taps and
// saving stay there too. This only shows them, with the model above the pick.
const cells = 8, side = TILE * .92;
const paint = new T.ShaderMaterial({
    name: 'tile',
    uniforms: { seconds: { value: 0 }, chosen: { value: 0 } },
    vertexShader: `
        varying vec2 at;
        void main(){ at=uv; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }`,
    fragmentShader: `
        varying vec2 at;
        uniform float seconds, chosen;
        void main(){
            // Distance to a rounded square: a soft fill, a bright rim, a dark hairline around it.
            vec2 q=abs(at-.5)-.34;
            float d=length(max(q,0.))+min(max(q.x,q.y),0.)-.11, w=fwidth(d);
            float inside=1.-smoothstep(-w,w,d), line=1.-smoothstep(.034-w,.034+w,d);
            float wide=mix(.062,.085,chosen), rim=smoothstep(-wide-w,-wide+w,d)*inside;
            float pulse=.5+.5*sin(seconds*4.);
            // Yellow reads on grass, sand and forest floor alike; the chosen tile glows white.
            vec3 colour=mix(vec3(1.,.60,.03),mix(vec3(1.,.80,.30),vec3(1.),rim),chosen);
            float fill=mix(.26+.14*pulse,.58+.14*pulse,chosen);
            gl_FragColor=vec4(mix(vec3(.05,.03,.01),colour,inside),max(.72*line*(1.-inside),mix(fill,1.,rim)*inside));
            #include <tonemapping_fragment>
            #include <colorspace_fragment>
        }`,
    transparent: true, depthWrite: false, side: T.DoubleSide,
    polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -8,
});

export function placing(world, map, build) {
    const root = new T.Group(), tiles = [], { clearing = { value: 0 } } = world;
    root.visible = false;
    world.root.add(root);
    let model, item = -1, shown = '', last = 0;

    function tile(i) {
        if (!tiles[i]) {
            const material = paint.clone();
            const mesh = new T.Mesh(new T.PlaneGeometry(side, side, cells, cells).rotateX(-Math.PI / 2), material);
            mesh.frustumCulled = false;
            // After the ground, the sea and the sky (draw-order.js).
            mesh.renderOrder = 6;
            root.add(mesh);
            tiles[i] = mesh;
        }
        return tiles[i];
    }
    const heightAt = (x, z) => Math.max(0, world.height(x / TILE, z / TILE));
    // Lay the square on the slope below it, a little above the sand.
    function drape(mesh, site) {
        const x = site % 180 * TILE, z = Math.floor(site / 180) * TILE, { position } = mesh.geometry.attributes;
        mesh.position.set(x, 0, z);
        for (let i = 0; i < position.count; i++) position.setY(i, heightAt(x + position.getX(i), z + position.getZ(i)) + .06);
        position.needsUpdate = true;
    }

    // `place`: the item, the chosen tile and every free tile (Placement.java).
    function update(place) {
        const seconds = performance.now() / 1000, ease = Math.min(1, (seconds - last) * 7);
        last = seconds;
        // Plants that would hide the tiles step aside, and come back afterwards.
        clearing.value += ((place ? 1 : 0) - clearing.value) * ease;
        root.visible = !!place;
        if (!place) return;
        const [id, chosen, ...sites] = place;
        if (id !== item) {
            if (model) root.remove(model);
            item = id;
            model = build(id);
            model.traverse(o => { o.castShadow = o.receiveShadow = o.name !== 'Flames'; });
            root.add(model);
        }
        if (shown !== sites.join()) {
            shown = sites.join();
            sites.forEach((site, i) => drape(tile(i), site));
        }
        tiles.forEach((mesh, i) => {
            mesh.visible = i < sites.length;
            mesh.material.uniforms.seconds.value = seconds;
            mesh.material.uniforms.chosen.value = sites[i] === chosen ? 1 : 0;
        });
        model.visible = chosen >= 0;
        if (!model.visible) return;
        const tx = chosen % 180, tz = Math.floor(chosen / 180);
        model.position.set(tx * TILE, Math.max(.025, world.height(tx, tz)) + .28 + .09 * Math.sin(seconds * 4), tz * TILE);
        // Turned the way it will stand once it is set down (live.js).
        model.rotation.y = item === HUT ? hutTurn(tx, tz) : Math.sin(tz * map.size + tx) * .64;
    }
    return { update, get open() { return root.visible; } };
}
