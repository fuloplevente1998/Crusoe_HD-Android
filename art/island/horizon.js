import { BufferGeometry, Float32BufferAttribute, Vector3 } from 'three';
import { collector, eachFork } from './flora.js';

// Silhouettes for distant vegetation. Build one indexed mesh per species,
// retaining the same local origin, vertex paint, wind and instance transform.
const axis = angle => new Vector3(Math.cos(angle), 0, Math.sin(angle));
const up = new Vector3(0,1,0);

function pole(out, points, widths, sides, color) {
    let last;
    for (let i=0; i<points.length; i++) {
        const first = out.position.length / 3;
        for (let j=0; j<sides; j++) {
            const n = axis(j * 2 * Math.PI / sides);
            out.vertex(points[i].clone().addScaledVector(n,widths[i]),n,color,.86+.13*(j%3));
            if (i) {
                const k = (j+1)%sides;
                out.index.push(last+j,first+j,first+k,last+j,first+k,last+k);
            }
        }
        last = first;
    }
}

function broadleaf(out) {
    pole(out,[new Vector3(0,-.16,0), new Vector3(.1,1.4,0), new Vector3(0,3.8,0)],
        [.43,.25,.12],6,0x875338);
    eachFork((centre,a,layer,size) => {
        pole(out,[new Vector3(.08,1.3+layer*.59,0),centre],[.158,.06],3,0x764b34);
        // Keep the nine lobes instead of collapsing their edges together.
        const tip = out.vertex(centre.clone().addScaledVector(up,.84*size),up,
            [0x73ae43,0x87b744,0x99c545][layer],1);
        const base = out.vertex(centre.clone().addScaledVector(up,-.74*size),up,0x185d46,.86);
        const ring = out.position.length/3;
        for (let j=0; j<7; j++) {
            const n = axis(a + j*2*Math.PI/7);
            const reach = size*(1.16+.1*Math.sin(5*j+a));
            const rim = centre.clone().addScaledVector(n,reach);
            rim.y -= .13 + .14*Math.cos(j*2.4);
            const cap = centre.clone().addScaledVector(n,.74*reach);
            cap.y += .49*size;
            out.vertex(rim,n.clone().setY(-.3),0x23754b,.95+.16*(j%2));
            out.vertex(cap,n.clone().setY(.8),[0x4c9741,0x58a140,0x77ae42][layer],1);
            const k = ring+2*j, next = ring+2*((j+1)%7);
            out.index.push(base,k,next, k,k+1,next, k+1,next+1,next, k+1,tip,next+1);
        }
    });
}

function palm(out) {
    const top = new Vector3(1.48,5.25,.166);
    pole(out,[new Vector3(0,-.12,0), new Vector3(.01,2.4,-.22),new Vector3(.65,4,0),top],
        [.26,.19,.15,.13],5,0xa46e43);
    for (let i=0; i<19; i++) {
        const age = i/18, reach = 1.53 + 1.57*Math.sin(age*2.57);
        const direction = axis(i*2.4);
        const color = [0x92b237,0x67a43b,0x368040,0x1d6540][Math.floor(age*3.99)];
        // Folded arches follow the upper and lower rings of the close palm.
        const rise = 1.75-3.61*age, lift = rise+3.45;
        direction.multiplyScalar(reach).setY(lift);
        const length = direction.length();
        out.blade(top,direction,length,.44+.1*age,3.45/length,color,
            {segments:4,twist:.32*Math.sin(i),fold:.65,ragged:.24});
    }
}

function understory(out,name) {
    const bamboo = name === 'bamboo';
    const fan = name === 'fronds';
    const flower = name === 'flower';
    const root = new Vector3();
    const count = bamboo ? 5 : 10;
    for (let i=0; i<count; i++) {
        const a = i*2.4, age = i/count;
        const d = axis(a);
        if (bamboo) {
            const base = d.clone().multiplyScalar(.23);
            const end = d.clone().multiplyScalar(.48).setY(2.15+.22*Math.sin(i));
            pole(out,[base,end],[.073,.04],3,0x9eb943);
            for (let j=0; j<5; j++) {
                const p = end.clone().multiplyScalar(1-.09*j);
                out.blade(p,axis(a+j*1.72).setY(.23),.83,.15,.61,0x5ca23c);
            }
        } else {
            d.y = fan ? 2.94-2.19*age : 1.28-.9*age;
            out.blade(root,d,fan ? 2.18-.8*age : .86+.17*age,
                fan ? .25 : .19,fan ? .13+.24*age : .28,
                [0x7ec843,0x43a349,0x1a804f][i%3],{twist:.34*Math.sin(i)});
        }
    }
    if (fan || flower) {
        const top = new Vector3(.22,1.51,.13);
        pole(out,[root,top],[.035,.02],3,0x7ca238);
        for (let j=0; j<5; j++)
            out.blade(top.clone().multiplyScalar(.65+.08*j),axis(j*2.4).setY(.6),
                .39,.111,.1,j===4 ? 0xffc42c : 0xf84016);
    }
}

export function distantPlant(name) {
    const out = collector(() => .5);
    if (name === 'canopy') broadleaf(out);
    else if (name === 'southPalm') palm(out);
    else understory(out,name);
    const geometry = new BufferGeometry();
    for (const key of ['position','normal','color'])
        geometry.setAttribute(key,new Float32BufferAttribute(out[key],3));
    return geometry.setIndex(out.index);
}
