import * as T from 'three';

// Flat signs that face the camera and shine through plants: the dots of an aim,
// rings, the closing sight of the bow, the "!" of an attack and the bar of an
// animal's strength. All of them are one draw call.
export const DOT = 0, RING = 1, SIGHT = 2, ALERT = 3, BAR = 4;
const MOST = 72, EDGE = 1.5;

const material = () => new T.ShaderMaterial({
    name: 'sign',
    vertexShader: `
        attribute vec4 spot, tint;
        attribute vec2 kind;
        varying vec2 at, sort;
        varying vec4 paint;
        void main(){
            at=position.xy*${EDGE.toFixed(1)}; sort=kind; paint=tint;
            vec4 p=viewMatrix*vec4(spot.xyz,1.);
            p.xy+=at*spot.w;
            gl_Position=projectionMatrix*p;
        }`,
    fragmentShader: `
        varying vec2 at, sort;
        varying vec4 paint;
        // The share of a turn from the top, clockwise.
        float turn(vec2 p){ return fract(atan(p.x,p.y)/6.2831853+1.); }
        void main(){
            float w=fwidth(at.x)+1e-5, d=1e3, d2=1e3, r=length(at);
            vec3 colour=paint.rgb;
            if(sort.x<.5) d=r-.72;
            else if(sort.x<1.5) d=turn(at)<sort.y ? abs(r-.9)-1.3*w-.012 : 1e3;
            else if(sort.x<2.5){
                d=abs(r-.8)-1.1*w-.012;
                vec2 q=abs(at);
                float tick=max(min(q.x,q.y)-1.1*w-.012,abs(r-.8)-.17);
                d=min(d,tick);
                d2=turn(at)<sort.y ? abs(r-1.12)-1.5*w-.02 : 1e3;
            }else if(sort.x<3.5){
                float lean=mix(.09,.21,clamp((at.y+.25)/1.15,0.,1.));
                d=max(abs(at.x)-lean,abs(at.y-.32)-.58);
                d=min(d,length(at-vec2(0.,-.62))-.18);
            }else{
                d=max(abs(at.x)-1.,abs(at.y)-.11);
                if(at.x>2.*sort.y-1.) colour=vec3(.03,.09,.09);
            }
            float outline=2.2*w+.02;
            float inside=1.-smoothstep(-.5*w,.5*w,d), line=1.-smoothstep(outline-.5*w,outline+.5*w,d);
            float gold=1.-smoothstep(-.5*w,.5*w,d2);
            colour=mix(vec3(.02,.05,.05),colour,inside);
            float alpha=max(line*mix(.62,1.,inside),0.);
            colour=mix(colour,vec3(1.,.62,.16),gold);
            alpha=max(alpha,gold)*paint.a;
            if(alpha<.01)discard;
            gl_FragColor=vec4(colour,alpha);
            #include <colorspace_fragment>
        }`,
    transparent: true, depthWrite: false, depthTest: false,
});

export function marks() {
    const plane = new T.PlaneGeometry(2, 2), geometry = new T.InstancedBufferGeometry();
    geometry.index = plane.index;
    geometry.setAttribute('position', plane.attributes.position);
    const spot = new T.InstancedBufferAttribute(new Float32Array(MOST * 4), 4),
        tint = new T.InstancedBufferAttribute(new Float32Array(MOST * 4), 4),
        kind = new T.InstancedBufferAttribute(new Float32Array(MOST * 2), 2);
    geometry.setAttribute('spot', spot);
    geometry.setAttribute('tint', tint);
    geometry.setAttribute('kind', kind);
    geometry.instanceCount = 0;
    const mesh = new T.Mesh(geometry, material()), colour = new T.Color();
    mesh.frustumCulled = false;
    mesh.renderOrder = 9;
    let used = 0;
    return {
        mesh,
        add(sort, { x, y, z }, radius, hex = 0xfff3cf, value = 1, alpha = 1) {
            if (used === MOST) return;
            spot.setXYZW(used, x, y, z, radius);
            colour.set(hex);
            tint.setXYZW(used, colour.r, colour.g, colour.b, alpha);
            kind.setXY(used++, sort, value);
        },
        // Dots from a to b, `rise` above the straight way in the middle.
        dots(a, b, rise, count = 14) {
            for (let i = 1; i <= count; i++) {
                const t = i / count;
                this.add(DOT, { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t + 4 * rise * t * (1 - t), z: a.z + (b.z - a.z) * t }, .072 - .02 * t);
            }
        },
        // Shows what was added since the last call.
        flush() {
            mesh.visible = used > 0;
            geometry.instanceCount = used;
            if (used) spot.needsUpdate = tint.needsUpdate = kind.needsUpdate = true;
            used = 0;
        },
    };
}
