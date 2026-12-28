import * as T from 'three';
import { TILE } from './landscape.js';

// The marks of Robinson's soles on bare ground. The wind fills them in half a minute.
const most = 36, life = 26;
// Beach, trail, mountain, wet sand and the brown highlands (landscape.js).
const soft = new Set([0, 2, 3, 7, 8, 10, 15]);

export function footprints() {
    const marks = new T.InstancedBufferAttribute(new Float32Array(most).fill(-1e3), 1);
    const material = new T.ShaderMaterial({
        uniforms: { seconds: { value: 0 }, light: { value: new T.Color(1, 1, 1) } },
        vertexShader: `
            attribute float born; uniform float seconds; varying vec2 at; varying float age;
            void main(){ at=uv*2.-1.; age=(seconds-born)/${life.toFixed(1)};
                gl_Position=projectionMatrix*viewMatrix*instanceMatrix*vec4(position,1.); }`,
        fragmentShader: `
            uniform vec3 light; varying vec2 at; varying float age;
            void main(){
                if (age > 1.) discard;
                // Sole, heel and the big toe; the sand is pushed up around them.
                float sole=length((at-vec2(.02,.24))/vec2(.62,.50)), heel=length((at-vec2(-.04,-.52))/vec2(.46,.36));
                float d=min(min(sole,heel),length((at-vec2(-.26,.82))/vec2(.22,.16)));
                float inside=1.-smoothstep(.72,1.,d), rim=smoothstep(.86,1.02,d)*(1.-smoothstep(1.02,1.34,d));
                float left=1.-smoothstep(.35,1.,age);
                gl_FragColor=vec4(light*mix(vec3(.13,.075,.03),vec3(1.,.86,.62),rim),left*(.60*inside+.22*rim));
                #include <colorspace_fragment>
            }`,
        transparent: true, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -40,
    });
    const mesh = new T.InstancedMesh(new T.PlaneGeometry(.24, .48).rotateX(-Math.PI / 2).rotateY(Math.PI), material, most);
    mesh.geometry.setAttribute('born', marks);
    mesh.frustumCulled = false;
    // After the ground, the sea and the sky (draw-order.js).
    mesh.renderOrder = 6;
    const matrix = new T.Matrix4(), turn = new T.Quaternion(), tilt = new T.Quaternion(), up = new T.Vector3(0, 1, 0), normal = new T.Vector3();
    const place = new T.Vector3(), scale = new T.Vector3();
    matrix.makeScale(0, 0, 0);
    for (let i = 0; i < most; i++) mesh.setMatrixAt(i, matrix);
    let next = 0;
    return {
        mesh,
        // Neither a print nor the shade at his feet may be brighter than the ground at night or in the rain.
        shine(seconds, light, rain, shade) {
            material.uniforms.seconds.value = seconds;
            material.uniforms.light.value.copy(light).multiplyScalar(1 - .6 * rain);
            shade.material.color.copy(material.uniforms.light.value);
        },
        clear() { marks.array.fill(-1e3); marks.needsUpdate = true; },
        press(map, height, x, z, heading, side, seconds) {
            const cell = map.cell(x / TILE, z / TILE);
            if (!cell || !soft.has(cell[0]) || cell[4]) return;
            const y = height(x, z);
            if (y < .12) return;
            normal.set(height(x - .2, z) - height(x + .2, z), .4, height(x, z - .2) - height(x, z + .2)).normalize();
            turn.setFromAxisAngle(up, heading);
            tilt.setFromUnitVectors(up, normal).multiply(turn);
            matrix.compose(place.set(x, y + .012, z), tilt, scale.set(side, 1, 1));
            mesh.setMatrixAt(next, matrix);
            marks.setX(next, seconds);
            marks.needsUpdate = mesh.instanceMatrix.needsUpdate = true;
            next = (next + 1) % most;
        },
    };
}

// The soft shadow under the body lies along the slope below him.
const slopeX = new T.Vector3(), slopeZ = new T.Vector3(), upward = new T.Vector3(), axes = new T.Matrix4();
export function settleShadow(shadow, hero, height, level) {
    const { x, z, y } = hero.position, sin = Math.sin(hero.rotation.y), cos = Math.cos(hero.rotation.y), d = .4;
    const at = (a, b) => level ? y : height(x + a * cos + b * sin, z - a * sin + b * cos);
    slopeX.set(2 * d, at(d, 0) - at(-d, 0), 0).normalize();
    slopeZ.set(0, at(0, -d) - at(0, d), -2 * d).normalize();
    upward.crossVectors(slopeX, slopeZ).normalize();
    slopeZ.crossVectors(upward, slopeX);
    shadow.quaternion.setFromRotationMatrix(axes.makeBasis(slopeX, slopeZ, upward));
    shadow.position.set(0, .04, 0);
}
