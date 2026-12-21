// Bind-space decorations, in the same z-up coordinates as camp.py and expedition.py.
// structures.js merges each set into its GLB mesh once, before instancing.
const brass = 0xffc258, iron = 0x384049, wood = 0x91512c, oak = 0xd89547;
const teal = 0x148b87, rust = 0xbc4027, flax = 0xffe6af, rope = 0xc98e46;
const sides = [-1, 1];
const radial = (r, a, z) => [r*Math.cos(a), r*Math.sin(a), z];

function band(m, r, z, height, paint, y = 0) {
    m.tube([[0,y,z],[0,y,z+height]], r, paint, 16);
}

// Eight-point compass inlay on a flat lid or on the inside of an open one.
function compass(m, point, size) {
    for (let i=0; i<8; i++) {
        const a = i*Math.PI/4;
        const tip = (angle, length) => point(size*length*Math.cos(angle), size*length*Math.sin(angle));
        for (const s of sides)
            m.patch([point(0,0),tip(a+s*Math.PI/8,.34),tip(a,i%2 ? .64 : 1)], s<0 ? brass : flax);
    }
}

function chest(kind) {
    return m => {
        const sea = kind === 'sea', open = kind === 'treasure';
        const [w,d,h] = sea ? [.672,.405,.696] : open ? [.625,.4,.72] : [.725,.45,.85];
        // Side plates, turned corner protectors and broad hand grips.
        for (const s of sides) {
            for (const t of sides) {
                m.box([s*(w-.065),t*(d+.012),.08],[.16,.045,.135],iron);
                m.box([s*w,t*(d-.075),.08],[.043,.18,.135],iron);
                m.ball([s*(w+.026),t*(d-.06),.08],[.018,.032,.032],brass,5,3);
            }
            const x = s*(w+(sea ? .04 : .145));
            m.tube([[x,-.095,sea ? .267 : h*.44],[x,.095,sea ? .267 : h*.44]],.046,rope);
        }
        const y = -d-.093;
        m.box([0,y,h*.77],[.196,.053,.155],brass);
        m.ball([0,y-.029,h*.794],[.033,.013,.033],iron,6,3);
        m.box([0,y-.03,h*.735],[.036,.022,.064],iron);
        if (open) {
            m.box([0,.414,1.065],[1.08,.025,.51],0x773239);
            compass(m,(x,z) => [x,.397,1.065+z],.245);
            for (const s of sides) {
                m.box([s*.52,.391,1.065],[.035,.035,.54],brass);
                m.box([0,.391,1.065+s*.25],[1.065,.035,.034],brass);
                for (let i=0; i<4; i++)
                    m.ball([s*.39,-.18,.816+.038*i],[.091,.091,.022],i%2 ? brass : oak,8,3);
            }
        } else {
            const z = sea ? h : h+.24;
            if (!sea) {
                // Extend the buried iron straps up over the raised wooden lid.
                for (const s of sides) {
                    m.box([s*.522,0,z+.012],[.107,.756,.035],iron);
                    for (const t of sides) m.box([s*.522,t*.482,.925],[.11,.043,.19],iron);
                }
            }
            for (const s of sides) {
                const x = s*(sea ? .58 : .522);
                for (const t of sides)
                    m.ball([x,t*.29,z+.034],[.035,.035,.022],brass,6,3);
            }
            m.box([0,0,z+.012],[.47,.47,.02],sea ? 0x215458 : 0x653a23);
            compass(m,(x,y) => [x,y,z+.026],.225);
        }
    };
}

function barrel(m) {
    for (const z of [.145,.244,.858,.955]) band(m,.499,z,.019,brass);
    for (let i=0; i<10; i++) {
        for (const z of [.2,.91]) m.ball(radial(.5,i*Math.PI/5,z),[.028,.028,.028],brass,5,3);
    }
    m.tube([[0,-.46,.425],[0,-.62,.425],[0,-.662,.383],[0,-.662,.31]],.05,brass,8);
    m.tube([[0,-.6,.425],[0,-.6,.566]],.024,iron);
    m.tube([[-.118,-.6,.566],[.118,-.6,.566]],.039,rust);
}

function collector(m) {
    for (const s of sides) {
        m.tube([[s*.68,-.477,1.55],[s*.68,.477,1.55]],.034,teal);
        for (const t of sides) {
            m.tube([[s*.68,t*.477,1.55],[s*.068,t*.06,1.133]],.022,teal);
            m.tube([[s*.69,t*.48,1.54],[s*.69,t*.48,1.37],[s*.75,t*.54,1.27]],.025,rope);
        }
    }
    band(m,.101,1.034,.095,iron,0);
    band(m,.109,1.032,.023,brass);
    for (let i=0; i<3; i++)
        m.tube([[.71,-.465,1.43+i*.043],[.71,-.52,1.43+i*.043]],.077,rope,7);
    for (const z of [.12,.677]) band(m,z<.2 ? .494 : .528,z,.025,brass);
}

// A coal bed under the roasting fork. Leave the live hearth's animated flames intact.
function fire(m, spit) {
    const n = 13;
    if (spit) {
        for (const s of sides) {
            m.tube([[s*.42,0,.979],[s*.54,0,.979]],.085,brass,8);
            for (const t of sides)
                m.tube([[s*.48,0,.979],[s*.45,.09*t,.93],[s*.29,.11*t,.93]],.021,iron,5);
        }
        m.tube([[1.08,-.035,.86],[1.08,.18,.86]],.052,rust,8);
        for (let i=-2; i<=2; i++)
            m.tube([[-.27,i*.07,.117],[.27,i*.07,.117]],.033,i%2 ? 0xc33919 : 0x622c20,5);
    } else {
        for (let i=0; i<n; i++) {
            const p = radial(.84,i*2*Math.PI/n,.065);
            m.ball(p,[.108,.095,.073],[0x625751,0xa0856d,0x80675d][i%3],6,3);
        }
        for (let i=0; i<6; i++) {
            const a = i*Math.PI/3;
            m.tube([radial(.34,a,.278),radial(.19,a,.46),radial(.05,a,.636)],
                [.078,.057],0x422925,7);
            m.tube([radial(.39,a,.32),radial(.245,a,.484)],.014,0xff8824,4);
        }
    }
    for (let i=0; i<9; i++) {
        const p = radial(.17+.08*Math.sin(7*i),i*2.4,spit ? .165 : .182);
        m.ball(p,[.048,.043,.026],i%2 ? 0xffb526 : 0xf25718,5,3);
    }
}

function weave(loom) {
    return m => {
        const w = loom ? 1.58 : 1.22, h = loom ? 1.62 : 1.31;
        const z = h*.39+(loom ? .275 : .095);
        // Double sided diamond weave. The shuttle sits proud of the cloth.
        for (const s of sides) {
            const y = -.018+s*.036;
            m.box([0,y,z],[w-.14,.014,loom ? .46 : .25],loom ? teal : rust);
            for (let i=-2; i<=2; i++) {
                const x = i*(w-.16)/5, r = loom ? .12 : .088;
                for (const k of [1,.51]) {
                    const point = (dx,dz) => [x+dx*r*k,y+s*(.018-.006*k),z+dz*r*k];
                    m.patch([point(-1,0),point(0,1.12),point(1,0),point(0,-1.12)],
                        k===1 ? flax : loom ? rust : teal);
                }
            }
            for (const t of sides)
                m.box([0,y+s*.012,z+t*(loom ? .186 : .113)],[w-.15,.012,.021],brass);
            // Bound joints and spindles.
            const x = s*w/2;
            for (const level of [.19,h-.08])
                m.tube([[x-.094,-.088,level-.09],[x+.094,-.088,level+.09]],.029,rope,5);
            m.tube([[x,-.05,h-.08],[x,-.239,h-.08]],.035,wood);
            m.tube([[x,-.11,h-.08],[x,-.22,h-.08]],.081,s<0 ? teal : rust,9);
        }
        m.tube([[-.135,-.12,h*.55],[.135,-.12,h*.55]],.058,flax,8);
    };
}

function pottery(m) {
    // Brass flywheel and a ledge carrying the shaping tools.
    band(m,.504,.706,.031,brass,-.19);
    band(m,.206,.86,.046,teal,-.19);
    band(m,.171,.98,.025,flax,-.19);
    m.box([0,.045,1.255],[1.43,.24,.064],oak);
    for (let i=0; i<3; i++) {
        const x = -.47+i*.12;
        m.tube([[x,.042,1.28],[x+.035,.042,1.5+i*.046]],.032,wood,5);
        m.ball([x+.035,.042,1.52+i*.046],[.048,.025,.065],iron,5,3);
    }
    m.box([-.33,.042,1.338],[.425,.164,.115],teal);
    for (const x of [.16,.426]) {
        m.ball([x,.04,1.36],[.12,.12,.099],rust,8,4);
        m.tube([[x,.04,1.39],[x,.04,1.45]],.099,flax,9);
        m.ball([x,.04,1.449],[.084,.084,.013],wood,7,3);
    }
}

function clayPot(m) {
    // Slip-painted chevrons around the belly; keep the ladle and open rim.
    for (let i=0; i<18; i++) {
        const p = (t,z) => radial(.481,(i+t)*Math.PI/9,z);
        m.patch([p(0,.44),p(.5,.31),p(1,.44)],i%2 ? teal : flax);
    }
    band(m,.469,.288,.027,flax);
    band(m,.468,.446,.031,teal);
    band(m,.455,.719,.026,flax);
    for (const s of sides)
        m.tube([[s*.544,-.045,.506],[s*.592,0,.492],[s*.544,.045,.506]],.058,teal);
}

function dryingRack(m) {
    // Fins, eyes, salt cuts and citrus slices below the fish.
    for (let i=0; i<4; i++) {
        const x = -.66+.44*i;
        m.patch([[x,1e-3,1.13],[x-.133,0,1.255],[x+.133,0,1.255]],rust);
        for (const s of sides) {
            m.ball([x+.035,s*.043,.765],[.029,.017,.029],iron,5,3);
            m.patch([[x+s*.11,0,1.04],[x+s*.224,0,1.09],[x+s*.135,0,.915]],oak);
            for (let j=0; j<3; j++) {
                const z = .867+j*.065;
                m.tube([[x-.082,s*.046,z],[x+.09,s*.046,z+.056]],.013,flax,4);
            }
        }
    }
    for (let i=0; i<5; i++) {
        const x = -.7+i*.35;
        m.ball([x,-.029,.78],[.094,.019,.094],brass,7,3);
        m.tube([[x,-.05,.698],[x,-.05,.862]],.011,flax,4);
    }
}

function hammock(m) {
    // Match the sag of expedition.py, binding both long edges to the poles.
    for (const s of sides) {
        const edge = Array.from({length:17}, (_,i) => {
            const t = (i-8)/8;
            return [1.08*t,s*.45*(1-t*t),.677+.573*t*t];
        });
        m.tube(edge,.038,teal);
        for (const [x,y,z] of edge.slice(3,14)) {
            m.tube([[x,y,z],[x,y*1.12,z-.16]],[.015,.031],flax,4);
            m.ball([x,y*1.12,z-.16],.038,rust,5,3);
        }
    }
    m.ball([-.49,0,.731],[.235,.29,.135],teal,10,5);
    for (const y of [-.11,.11])
        m.tube([[-.685,y,.798],[-.518,y,.862],[-.354,y,.832]],.016,flax,5);
}

function cabin(m) {
    // Overlap the log roof like split cedar shakes. Offset alternate courses.
    for (const s of sides) {
        for (let row=0; row<5; row++) {
            const x = .252*row, z = 2.243-.182*row;
            for (let j=0; j<10; j++) {
                const y = -1.11+j*.222;
                const end = x+.315+.021*Math.sin(j*4+row);
                m.patch([[s*x,y,z],[s*x,y+.223,z],[s*end,y+.223,z-.202],[s*end,y,z-.202]],
                    [0xa4522d,0xb96b32,0xc58244,0x984620][(j+row*3)%4]);
                m.patch([[s*end,y,z-.202],[s*end,y+.223,z-.202],
                    [s*end,y+.223,z-.255],[s*end,y,z-.255]],wood);
            }
        }
        m.box([s*.33,-1.025,.506],[.09,.085,1.01],oak);
        m.box([.613+s*.189,-1.034,.747],[.048,.08,.431],oak);
    }
    m.box([0,-1.035,1.027],[.81,.105,.105],oak);
    m.box([.613,-1.034,.747],[.345,.068,.36],0xffcc66);
    for (const z of [.543,.747,.951]) m.box([.613,-1.085,z],[.45,.058,.044],wood);
    m.box([.613,-1.086,.747],[.04,.045,.39],wood);
    m.tube([[0,-1.17,2.25],[0,1.17,2.25]],.068,wood,8);
    m.box([0,-1.046,1.445],[.622,.067,.313],teal);
    compass(m,(x,z) => [x,-1.084,1.445+z],.15);
}

function flag(m) {
    // A small supply cache at the camp marker.
    m.box([.29,-.32,.224],[.55,.42,.424],wood);
    m.box([.29,-.32,.466],[.59,.465,.081],oak);
    for (const x of [.104,.476]) {
        m.box([x,-.32,.511],[.053,.478,.032],iron);
        m.box([x,-.557,.265],[.053,.036,.49],iron);
    }
    m.box([.29,-.565,.38],[.114,.033,.112],brass);
    m.tube([[0,0,1.65],[0,0,1.79]],.096,teal,8);
    m.tube([[0,0,1.32],[0,0,1.59]],.094,rope,8);
}

export const workshops = {
    barrel, collector, bigChest: chest('large'), treasureChest: chest('treasure'), southChest: chest('sea'),
    hearth: m => fire(m,false), spit: m => fire(m,true), weavingFrame: weave(false), loom: weave(true),
    wheel: pottery, clayPot, dryingRack, hammock, cabin, flag,
};
