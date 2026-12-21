import * as T from 'three';
import { workshops } from './workshop.js';
import { collector, merge } from './flora.js';

// Load-time detail for the harbour props (props.py nautical), merged into the
// exported geometry like flora.js, so instanced draw calls stay the same.
// Coordinates below are written in props.py's Blender axes (x, y, z up) and
// converted here: Blender (x, y, z) -> Three (x, z, -y).

const P = (x, y, z) => new T.Vector3(x, z, -y);
const radii = (r, t) => Array.isArray(r) ? r[0] + (r[r.length - 1] - r[0]) * t : r;

function kit() {
    const out = collector();
    const { vertex, index } = out;
    // An open tube along a Blender-axis path, tapering between the given radii.
    function tube(path, radius, hex, sides = 6, tone = 1) {
        const points = path.map(p => P(...p));
        const along = new T.Vector3(), side = new T.Vector3(), lift = new T.Vector3(), n = new T.Vector3();
        let previous;
        points.forEach((p, i) => {
            along.subVectors(points[Math.min(i + 1, points.length - 1)], points[Math.max(i - 1, 0)]).normalize();
            side.set(0, 1, 0).cross(along);
            if (side.lengthSq() < 1e-6) side.set(1, 0, 0).cross(along);
            side.normalize();
            lift.crossVectors(along, side).normalize();
            const r = radii(radius, i / (points.length - 1));
            const ring = [];
            for (let k = 0; k < sides; k++) {
                const a = k / sides * Math.PI * 2;
                n.copy(side).multiplyScalar(Math.cos(a)).addScaledVector(lift, Math.sin(a));
                ring.push(vertex(p.clone().addScaledVector(n, r), n, hex, tone));
            }
            if (previous) {
                for (let k = 0; k < sides; k++) {
                    const a = previous[k], b = previous[(k + 1) % sides], c = ring[(k + 1) % sides], d = ring[k];
                    index.push(a, b, c, a, c, d);
                }
            }
            previous = ring;
        });
    }
    // A low ellipsoid, radii in Blender axes.
    function ball(centre, radius, hex, u = 6, v = 4) {
        const [rx, ry, rz] = Array.isArray(radius) ? radius : [radius, radius, radius];
        const c = P(...centre), n = new T.Vector3();
        const rows = [];
        for (let j = 0; j <= v; j++) {
            const phi = j / v * Math.PI, row = [];
            for (let k = 0; k < u; k++) {
                const theta = k / u * Math.PI * 2;
                const s = [Math.sin(phi) * Math.cos(theta), Math.sin(phi) * Math.sin(theta), Math.cos(phi)];
                n.set(s[0] / rx, s[2] / rz, -s[1] / ry);
                row.push(vertex(c.clone().add(P(s[0] * rx, s[1] * ry, s[2] * rz)), n, hex, 1));
            }
            rows.push(row);
        }
        for (let j = 0; j < v; j++) {
            for (let k = 0; k < u; k++) {
                const a = rows[j][k], b = rows[j][(k + 1) % u], c2 = rows[j + 1][(k + 1) % u], d = rows[j + 1][k];
                index.push(a, d, c2, a, c2, b);
            }
        }
    }
    function box(centre, size, hex, tone = 1) {
        const c = P(...centre), h = P(size[0] / 2, size[1] / 2, size[2] / 2);
        h.z = Math.abs(h.z);
        for (const axis of ['x', 'y', 'z']) {
            for (const s of [-1, 1]) {
                const normal = new T.Vector3();
                normal[axis] = s;
                const [u, w] = ['x', 'y', 'z'].filter(a => a !== axis);
                const corner = (a, b) => {
                    const p = c.clone();
                    p[axis] += s * h[axis];
                    p[u] += a * h[u];
                    p[w] += b * h[w];
                    return vertex(p, normal, hex, tone);
                };
                const q = [corner(-1, -1), corner(1, -1), corner(1, 1), corner(-1, 1)];
                // Wind each face so its front looks along the normal.
                const e1 = new T.Vector3(), e2 = new T.Vector3();
                e1[u] = 1; e2[w] = 1;
                if (e1.cross(e2).dot(normal) > 0) index.push(q[0], q[1], q[2], q[0], q[2], q[3]);
                else index.push(q[0], q[2], q[1], q[0], q[3], q[2]);
            }
        }
    }
    function patch(corners, hex, tone = 1) {
        const p = corners.map(c => P(...c));
        const n = new T.Vector3().subVectors(p[1], p[0]).cross(new T.Vector3().subVectors(p[2], p[0]));
        if (n.y < 0) n.negate();
        const ids = p.map(q => vertex(q, n, hex, tone));
        for (let i = 1; i + 1 < ids.length; i++) index.push(ids[0], ids[i], ids[i + 1], ids[0], ids[i + 1], ids[i]);
    }
    // A painted overlay over a flat top: rows of [y, [hex per column]] at the
    // given column xs, lifted just above the surface at height z.
    function paint(xs, rows, z) {
        const up = new T.Vector3(0, 1, 0);
        const ids = rows.map(([y, hexes]) => xs.map((x, k) => vertex(P(x, y, z), up, hexes[k], 1)));
        for (let j = 0; j + 1 < ids.length; j++) {
            for (let k = 0; k + 1 < xs.length; k++) {
                const a = ids[j][k], b = ids[j][k + 1], c = ids[j + 1][k + 1], d = ids[j + 1][k];
                index.push(a, b, c, a, c, d);
            }
        }
    }
    return { ...out, tube, ball, box, patch, paint };
}

const WOOD = 0x93522f, DECK = 0xce864a, DARK = 0x4c302c, ROPE = 0xdcaa67, CREAM = 0xffeebb;
const tint = (hex, f) => new T.Color(hex).multiplyScalar(f).getHex();

// Bridge: dark gaps between the planks, a foot-worn paler middle, sun-greyed
// ends with nail heads, and two stringers under the deck.
function bridge(geometry) {
    const m = kit();
    const top = 0.048 + 0.085;
    for (let j = 0; j < 8; j++) {
        const x = j * 0.32 - 1.12;
        const plank = tint(DECK, 0.92 + j % 3 * 0.08);
        const worn = tint(0xf0c48a, 0.96 + (j * 5 % 3) * 0.03);
        const grey = tint(0xa88a6c, 0.9 + j % 2 * 0.08);
        const xs = [x - 0.14, x, x + 0.14];
        m.paint(xs, [
            [-0.98, [grey, grey, grey]],
            [-0.72, [plank, tint(plank, 0.97), plank]],
            [-0.25 + 0.06 * (j % 3), [plank, worn, plank]],
            [0.3 - 0.05 * (j % 2), [plank, worn, plank]],
            [0.72, [plank, tint(plank, 0.97), plank]],
            [0.98, [grey, grey, grey]],
        ], top + 0.002);
        for (const y of [-0.86, 0.86]) {
            for (const dx of [-0.085, 0.085]) {
                m.tube([[x + dx, y, top], [x + dx, y, top + 0.01]], [0.02, 0.008], 0x2a2420, 4);
            }
        }
        if (j < 7) {
            const gap = x + 0.16;
            m.paint([gap - 0.014, gap + 0.014], [[-0.99, [0x24160f, 0x24160f]], [0.99, [0x24160f, 0x24160f]]], top + 0.0025);
        }
    }
    for (const s of [-1, 1]) m.box([0, s * 0.68, -0.05], [2.56, 0.11, 0.13], tint(DARK, 1.15));
    return merge(geometry, m);
}

// The raft's second pass in props.py sits after its return and never ran;
// this restores it: grain, knots, extra lashings, cargo and storm damage.
function raft(broken) {
    return geometry => {
        const m = kit();
        for (let i = 0; i < 6; i++) {
            const x = (i - 2.5) * 0.381;
            let tip = 1.51 - 0.191 * (i % 3);
            if (broken && [1, 4, 5].includes(i)) tip -= 0.89;
            for (const y of [-0.95, -0.25, 0.45]) {
                if (y + 0.36 > tip) continue;
                m.tube([[x - 0.09, y, 0.372], [x + 0.06, y + 0.34, 0.378]], 0.01, tint(WOOD, 0.62), 4);
            }
            m.ball([x + 0.05, -0.62 + 0.28 * (i % 3), 0.385], [0.045, 0.07, 0.018], 0x5e3a22, 6, 3);
        }
        for (const y of [-0.81, 0.91]) {
            for (let i = 0; i < 6; i++) {
                if (broken && y > 0 && [1, 4, 5].includes(i)) continue;
                const x = (i - 2.5) * 0.381;
                m.tube([[x - 0.13, y - 0.05, 0.47], [x + 0.13, y + 0.05, 0.47]], 0.026, tint(ROPE, 0.82), 5);
            }
        }
        if (broken) {
            [[-0.76, 0.62, 0.42], [0.19, 0.66, 0.4], [0.95, 0.58, 0.38]].forEach(([x, y, z], i) =>
                m.tube([[x, y, z], [x + 0.16 - 0.07 * i, y + 0.42, z + 0.2]], [0.055, 0.004], 0xe8b978, 5));
            m.patch([[-0.7, -0.85, 0.44], [-0.15, -0.72, 0.52], [-0.32, -0.25, 0.43], [-0.82, -0.38, 0.4]], tint(CREAM, 0.82));
            for (let j = 0; j < 6; j++) {
                m.tube([[-0.68 + j * 0.09, -0.8 + j * 0.07, 0.53], [-0.63 + j * 0.09, -0.74 + j * 0.07, 0.53]], 0.009, DARK, 4);
            }
            m.tube([[0.62, -0.9, 0.42], [0.95, -0.45, 0.36], [1.08, -0.9, 0.3]], 0.03, ROPE, 5);
        } else {
            m.box([0.62, -0.72, 0.56], [0.52, 0.46, 0.34], DECK);
            for (const x of [0.42, 0.82]) m.box([x, -0.72, 0.57], [0.055, 0.48, 0.36], DARK);
            m.tube([[0.38, -0.72, 0.74], [0.86, -0.72, 0.74]], 0.028, ROPE, 5);
            m.ball([-0.45, -0.78, 0.52], [0.19, 0.19, 0.24], 0xb97a45, 9, 6);
            m.tube([[-0.45, -0.78, 0.74], [-0.45, -0.78, 0.86]], [0.07, 0.045], DARK, 8);
            m.tube([[0.95, 0.75, 0.48], [1.45, 1.25, 0.3]], [0.04, 0.03], WOOD, 6);
            m.ball([1.52, 1.32, 0.28], [0.09, 0.22, 0.035], DECK, 7, 4);
            m.tube([[-0.78, 0.05, 2.95], [0.9, -0.7, 0.55]], 0.016, ROPE, 4);
        }
        return merge(geometry, m);
    };
}

// A strip of washed-up wrack for beach tiles beside the water: dark kelp
// ribbons along a wavy tide line, a sun-bleached stick and a few shells.
// Blender axes: x runs along the shore, +y is inland, so world.js turns the
// piece to face its water neighbour.
export function wrack() {
    const m = kit();
    let seed = 23;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    const kelp = [0x6a7a2c, 0x55682a, 0x8a7434, 0x4a6024, 0x7a6230];
    // Kelp blades heaped along the tide line, each ridged along its midrib so
    // one half catches the sun and the other stays shaded; every third blade
    // ends in a float bladder.
    for (let i = 0; i < 15; i++) {
        const x = -1.05 + i * .15 + .05 * random();
        const y = .1 * Math.sin(i * 1.3) + .06 * random();
        const length = .17 + .12 * random(), width = .075 + .04 * random();
        const a = (random() - .5) * 1.2;
        const c = Math.cos(a), s = Math.sin(a);
        const at = (u, v, z) => [x + u * c - v * s, y + u * s + v * c, z];
        const hex = kelp[i % kelp.length], tone = .85 + .3 * random();
        m.patch([at(-length, 0, .02), at(0, -width, .03), at(0, 0, .055)], hex, tone * .75);
        m.patch([at(0, 0, .055), at(0, -width, .03), at(length, 0, .02)], hex, tone * .75);
        m.patch([at(-length, 0, .02), at(0, 0, .055), at(0, width, .03)], hex, tone);
        m.patch([at(0, 0, .055), at(length, 0, .02), at(0, width, .03)], hex, tone);
        if (i % 3 === 0) m.ball(at(length * .9, 0, .03), [.03, .03, .025], 0x6b6a2a, 5, 2);
    }
    // A sun-bleached branch with a broken fork, and a few shells.
    m.tube([[-.6, .22, .055], [-.1, .3, .07], [.45, .22, .055]], [.065, .04], 0xbcae96, 6);
    m.tube([[-.1, .3, .07], [0, .5, .05]], [.028, .01], 0xa89c86, 4);
    m.tube([[.25, .26, .06], [.42, .4, .045]], [.022, .008], 0xa89c86, 4);
    const shells = [0xf2e6d0, 0xe8c4a8, 0xd9d2c3, 0xf0d8b8, 0xf6ead6];
    for (let i = 0; i < 5; i++) {
        m.ball([-.85 + i * .4 + .1 * random(), -.12 + .25 * random(), .02], [.055, .045, .022], shells[i], 6, 2);
    }
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(m.position, 3));
    geometry.setAttribute('normal', new T.Float32BufferAttribute(m.normal, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(m.color, 3));
    geometry.setIndex(m.index);
    return geometry;
}

// Follow the bent linen panels in expedition.py, stitching the sail to both spars.
function sailRaft(geometry) {
    const m = kit();
    for (const i of [-.5, 0, .5]) {
        const seam = Array.from({length: 9}, (_, j) => {
            const t = j / 8;
            return [.957*i, .64 + .457*Math.sin(Math.PI*t)*(1-.28*i*i), 1.24 + 1.65*t + .073*i*i];
        });
        m.tube(seam, .012, 0xad7440, 5);
    }
    for (const x of [-.9, -.6, -.3, .3, .6, .9]) {
        for (const z of [1.238, 2.896]) {
            const end = z < 2 ? z+.16 : z-.09;
            m.tube([[x,.64,end], [x,.57,z], [x,.64,z+(z < 2 ? -.06 : .06)],
                [x,.71,z], [x,.64,end]], .017, 0x86502d, 5);
        }
    }
    // Spare line, coiled on the port side.
    const coil = Array.from({length: 49}, (_, j) => {
        const a = j*Math.PI/8, r = .08 + j*.003;
        return [-.63 + r*Math.cos(a), -.41 + r*Math.sin(a), .314];
    });
    m.tube(coil, .025, 0xe9b968, 5);
    return merge(geometry, m);
}

// The four flat battens in expedition.py support overlapping, folded palm thatch.
// Each course overhangs the next one. Vary the tips deterministically per leaf.
function thatch(geometry) {
    const m = kit();
    const straw = [0xe8b84e, 0xbc8033, 0xffce65, 0xdca448, 0xb9a043];
    for (const s of [-1, 1]) {
        for (let row = 0; row < 4; row++) {
            const x = row * .255, z = 2.19 - row * .221;
            for (let j = 0; j < 13; j++) {
                const y = (j-6)*.155;
                const wave = Math.sin(j*17 + row*4 + s);
                const tip = [s*(x+.48+.045*wave), y+.028*wave, z-.355+.048*wave];
                const root = [s*x, y, z];
                const paint = straw[(j*3+row+1+s)%straw.length];
                for (const side of [-1, 1]) {
                    m.patch([root, [s*x,y+side*.095,z-.042],
                        [s*(x+.43),y+side*.082,z-.36], tip], paint, side < 0 ? .77 : 1);
                }
            }
        }
        // Side rails, woven bindings and a triangular brace beneath each gable.
        m.tube([[s*.91,-.82,1.08],[s*.91,.82,1.08]], .058, WOOD);
        for (const y of [-.77,.77]) {
            m.tube([[s*.89,y,1.09],[0,y,1.91]], .055, DECK);
            for (const z of [.94,1,1.06])
                m.tube([[s*.89,y,z],[s*.89,y,z+.046]], .092, ROPE, 7);
        }
    }
    m.tube([[0,-1.06,2.18],[0,1.06,2.18]], .068, WOOD, 8);
    for (const y of [-.9,-.85,0,.85,.9])
        m.tube([[0,y,2.18],[0,y+.045,2.18]], .081, ROPE);
    return merge(geometry,m);
}

const TEAL = 0x248985, RUST = 0xb74328;
function campTent(geometry) {
    const m = kit();
    for (const s of [-1,1]) {
        // Rolled cloth gathered at the peg, with two narrow bands around each fold.
        m.tube([[s*.055,-1.08,1.6],[s*.31,-1.14,1.03],[s*.59,-1.15,.59]],
            [.068,.043], CREAM, 8);
        for (const dx of [0,.054]) {
            m.tube([[s*(.55+dx),-1.148,.65],[s*(.585+dx),-1.148,.59]],.059,TEAL);
        }
        m.tube([[s*.59,-1.145,.59],[s*.55,-1.13,.28],[s*.46,-1.115,.12]],
            [.052,.094],0xeab771,8);
        // Fitted storm skirt. Follow the scalloped lower canvas seam in camp.py.
        const hem = j => {
            const y = j/6-1;
            const sag = Math.min(.084,(1-y*y)*.071*(1.65+s*.44)+.039*Math.sin(j*1.6+s));
            return [s*1.116,y,.143-sag+.036*Math.sin(j*2)];
        };
        for (let j=0;j<12;j++) {
            const a = hem(j), b = hem(j+1);
            const up = ([x,y,z]) => [x-s*.113,y,z+.23];
            m.patch([a,b,up(b),up(a)],TEAL,.88+.1*(j%3));
            m.tube([up(a),up(b)],.015,ROPE,4);
        }
    }
    // A lantern hanging from the ridge, brass hoops around warm amber glass.
    m.tube([[0,-1.18,1.84],[0,-1.24,1.47]],.016,DARK);
    m.ball([0,-1.24,1.37],[.103,.103,.15],0xffb428,8,5);
    for (const z of [1.23,1.47]) m.tube([[0,-1.24,z],[0,-1.24,z+.048]],.104,DARK,8);
    for (const x of [-.07,.07]) m.tube([[x,-1.315,1.25],[x,-1.315,1.49]],.012,WOOD,4);
    return merge(geometry,m);
}

function bedspread(width) {
    return geometry => {
        const m = kit();
        // Continue the woven bands from the mattress around the side rails.
        const rows = [-.78,-.67,-.58,-.48,-.4,-.29,-.21,-.12,-.04,.07];
        const bands = [CREAM,RUST,CREAM,TEAL,CREAM,ROPE,CREAM,RUST,CREAM];
        for (const s of [-1,1]) {
            const edge = rows.map((y,i) => {
                const fold = .021*Math.cos(i*2.35);
                return [[s*(width/2-.025),y,.715],[s*(width/2+.055+fold),y,.665],
                    [s*(width/2+.075+fold*2),y,.365+fold]];
            });
            for (let i=0;i<bands.length;i++) {
                const a=edge[i], b=edge[i+1];
                for (let k=0;k<2;k++)
                    m.patch([a[k],b[k],b[k+1],a[k+1]],bands[i],k ? .85 : 1);
                m.tube([a[2],b[2]],.017,TEAL,4);
                m.tube([a[2],[a[2][0]+s*.02,a[2][1],a[2][2]-.083]],[.018,.008],ROPE,4);
            }
        }
        // Rolled quilt at the foot, cinched by leather ties.
        const half = width*.37;
        m.tube([[-half,-.695,.832],[half,-.695,.832]],.116,TEAL,12);
        for (const s of [-1,1]) {
            const x=s*half;
            m.ball([x,-.695,.832],[.025,.115,.115],CREAM,8,4);
            m.ball([x+s*.021,-.695,.832],[.016,.071,.071],TEAL,8,4);
            m.tube([[x*.65,-.695,.832],[x*.65+s*.055,-.695,.832]],.125,WOOD,10);
            m.box([x*.65+s*.026,-.802,.888],[.072,.03,.046],ROPE);
        }
        return merge(geometry,m);
    };
}

function decorate(draw) {
    return geometry => {
        const detail = kit();
        draw(detail);
        return merge(geometry, detail);
    };
}

export function buildStructures(kit) {
    for (const [name, grow] of [
        ...Object.entries(workshops).map(([name, draw]) => [name, decorate(draw)]),
        ['bridge', bridge], ['raft', raft(false)], ['brokenRaft', raft(true)], ['sailRaft', sailRaft],
        ['southTent', campTent], ['shelter', thatch], ['bed', bedspread(1.11)], ['doubleBed', bedspread(1.82)],
    ]) {
        const mesh = kit.getObjectByName(name);
        if (!mesh?.geometry) continue;
        const old = mesh.geometry;
        mesh.geometry = grow(old);
        mesh.geometry.computeBoundingSphere();
        old.dispose();
    }
}
