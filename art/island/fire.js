import * as T from 'three';

// The cached campfire and its clones share one clock and one flame material.
export const fireClock = { value: 0 };

export function flames() {
    const positions = [], shades = [], indices = [];
    const color = new T.Color();
    const profile = [[0,.5,0xffde65],[.24,1,0xffc130],[.6,.57,0xff7114],[.88,.18,0xed3a09],[1,0,0xff9229]];
    for (let i=0; i<7; i++) {
        const angle=i*Math.PI/3, radius=i ? .21 : 0;
        const height=i ? .46+.14*Math.cos(i*2.7) : .93;
        const offset=positions.length/3;
        for (let j=0; j<profile.length; j++) {
            const [t, width, tint]=profile[j];
            const r=width*(i ? .113 : .181);
            color.setHex(tint);
            for (let k=0; k<8; k++) {
                const b=k*Math.PI/4;
                const reach=radius*(1-.63*t*t);
                positions.push(reach*Math.cos(angle)+r*Math.cos(b), .19+t*height,
                    reach*Math.sin(angle)+r*Math.sin(b));
                shades.push(color.r,color.g,color.b);
                if (!j) continue;
                const u=offset+8*(j-1)+k, v=offset+8*(j-1)+(k+1)%8;
                indices.push(u,u+8,v,v,u+8,v+8);
            }
        }
    }
    const geometry=new T.BufferGeometry();
    geometry.setAttribute('position',new T.Float32BufferAttribute(positions,3));
    geometry.setAttribute('color',new T.Float32BufferAttribute(shades,3));
    geometry.setIndex(indices);
    const material=new T.MeshBasicMaterial({ vertexColors:true });
    material.onBeforeCompile=shader=>{
        shader.uniforms.seconds=fireClock;
        shader.vertexShader='uniform float seconds;\n'+shader.vertexShader.replace(
            '#include <begin_vertex>', `#include <begin_vertex>
            float lift=max(0.,position.y-.24);
            float phase=seconds*6.7+modelMatrix[3].x+position.z*7.;
            transformed.y+=lift*(.13*sin(phase)+.09*sin(phase*1.73));
            transformed.x+=lift*lift*(.18*sin(phase+lift*4.)+.08);
            transformed.z+=lift*.095*cos(phase*.74+lift*5.);`);
    };
    const mesh=new T.Mesh(geometry,material);
    mesh.name='Flames';
    return mesh;
}
