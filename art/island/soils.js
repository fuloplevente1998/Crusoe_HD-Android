import * as T from 'three';

// The kinds of ground, in the order of the 4x4 atlas of the 2D map (assets/art/terrain.png).
// What the map shows as red earth, dark gravel or cracked rock is that in 3D too.
export const STRAW = 3;
const RED = 2, ROCK = 7, PEBBLES = 8, BROWN = 10, GRAVEL = 15;
const colours = { [RED]: 0xb06a48, [STRAW]: 0xab9c58, [ROCK]: 0x85837f, [PEBBLES]: 0xd6b583, [BROWN]: 0x70402a, [GRAVEL]: 0x5a463b };
const mud = 0x57492f;
/** Colours of all sixteen, with the sand, grass and forest floor of the region. */
export const soilsOf = region => Array.from({ length: 16 }, (_, t) => new T.Color(
    { 0: region.sand, 1: region.grass, 4: 0xbde3d5, 9: region.jungle, 11: 0x2d683a, 12: mud, 13: mud, 14: mud, ...colours }[t] ?? 0x508781));

// What the ground is made of, for the shader: 1 is solid rock, then gravel, then earth with stones in it, .5 is
// what has no pattern of its own here (sand, lawn, forest), 0 is dry grass. A border goes through all between.
const beds = { [ROCK]: 1, [GRAVEL]: .89, [BROWN]: .80, [RED]: .73, [PEBBLES]: .64, [STRAW]: 0 };
export const bedOf = t => beds[t] ?? .5;
/** Ground on which little grows: no lawn around what stands there, and no ferns below it. */
export const barren = t => t in beds;
// How much of the green of a plant the ground around it takes on.
const greens = { [ROCK]: .16, [GRAVEL]: .12, [BROWN]: .22, [RED]: .22, [PEBBLES]: .34, [STRAW]: .5 };
export const greenOf = t => greens[t] ?? 1;

// Gravel (r), earth with stones (g) and cracked slabs (b): their light and shade, repeating without a seam. The stones
// are broken pieces of every size, darker than the earth they lie in, the slabs are cut from the user's Muse picture.
// The colour comes from the map. Smooth in the distance by its mipmaps.
let picture;
export function stonePicture() {
    if (picture) return picture;
    const plain = new T.DataTexture(new Uint8Array([115, 115, 115, 255]), 1, 1);
    plain.needsUpdate = true;
    return plain;
}
/** Fetched with the models (viewer.js). Without it the ground is plain. */
export async function fetchStones(quality) {
    try {
        const map = await new T.TextureLoader().loadAsync('./ground-stones.jpg');
        map.wrapS = map.wrapT = T.RepeatWrapping;
        // The same way up as in the native engine.
        map.flipY = false;
        map.anisotropy = quality.ultra ? 4 : 2;
        picture = map;
    } catch { /* The preview has no such file. */ }
}

export const soilsHead = 'uniform sampler2D stonePicture; varying float bedding;\n';
// In the ground shader (landscape.js), after the grass and before the shade of the plants. Only ground
// with a pattern of its own pays for it.
export const soilsPaint = /* glsl */ `
float stony=max(0.,2.*bedding-1.), parched=smoothstep(.12,.66,1.-2.*bedding), firm=smoothstep(.03,.22,stony);
float greenery=margin*grassMask;
if (firm > 0.) {
    // Two layers of the picture, one of them turned, in patches: the repetition does not show.
    float swap=smoothstep(.43,.57,noise(ground.xz*.10+7.3)), slab=smoothstep(.84,.95,stony);
    vec3 loose=vec3(.45);
    float plate=.45;
    vec2 one=ground.xz*.215, two=askew*ground.xz*.18+.37;
    if (slab < 1.) loose=mix(texture2D(stonePicture,one).rgb,texture2D(stonePicture,two).rgb,swap);
    if (slab > 0.) plate=mix(texture2D(stonePicture,one*.57).b,texture2D(stonePicture,two*.63).b,swap);
    float gravel=smoothstep(.60,.76,stony), lit=mix(loose.g,loose.r,gravel);
    // Worn paths and damp hollows: broad and soft.
    float worn=.80+.40*detail+.55*patches;
    // Here they lie close together, there hardly one.
    lit=mix(.60,lit,smoothstep(-.42,-.16,patches+.10*(detail-.5)));
    // Below .45 the picture is stone, from its dark side to the lit edge, above it is earth.
    float stone=1.-smoothstep(.42,.50,lit);
    vec3 earth=vColor*worn*(.40+lit);
    earth=mix(earth,(vColor*.34+mix(vec3(.018,.022,.027),vec3(.050,.056,.066),gravel))*(.20+2.7*lit),stone);
    // Rust on the slabs here, lichen there, and dark soil in the cracks.
    vec3 rock=vColor*mix(vec3(.92,.98,1.05),vec3(1.10,1.0,.88),smoothstep(-.10,.12,patches))*(.84+.32*detail)*(.36+1.42*plate);
    rock=mix(vec3(.070,.047,.034),rock,smoothstep(.10,.34,plate));
    coast=mix(coast,mix(earth,rock,slab),firm*(1.-.8*greenery));
    sandMask*=1.-firm;
}
if (parched > 0.) {
    // Dry grass: pale blades over earth that shows between them.
    float thin=smoothstep(.36,.60,.62*wideCoat.g+.38*coat.r+.5*patches);
    vec3 straw=vColor*mix(vec3(.94,1.02,.80),vec3(1.10,1.,.98),smoothstep(-.08,.10,patches))*(.52+.98*tuft);
    straw=mix(straw,vec3(.40,.245,.105)*(.62+.75*coat.g),.62*thin*(1.-.5*tuft));
    coast=mix(coast,straw,parched*(1.-.7*greenery));
    sandMask*=1.-parched;
}
`;
