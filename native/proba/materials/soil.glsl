// Written by tools/paint.mjs from the ground shader of the game. Do not change it here.
struct Soil { vec3 color, glow, normal, filmNormal; float mirrorMask, wash, film, near; };
Soil soilOf(highp vec3 ground, vec3 vColor, vec3 facing, float cover, float rootDark, float shadeWeight, float bedding, float warmth) {
    vec4 diffuseColor=vec4(vColor,1.);
    vec3 totalEmissiveRadiance=vec3(0.), normal=facing, crag=materialParams.crag, seaSand=materialParams.seaSand, lean=vec3(0.);
    vec3 phase=vec3(materialParams.weather.zw,materialParams.weather.y), focus=materialParams.focus;
    float steep=0., mossy=0., rain=materialParams.weather.x, firePower=1.;
    highp float seconds=materialParams.seconds;
    
// Every noise() below runs only where its weight is above zero. The
// picture is the same, the far half of the ground costs far less.
// Broad, quiet tones. The painted surface and the low sun draw the ground.
float detail=mix(.5,fbm(ground.xz*1.31),.42);
// Fade detail below pixel size so the sand stays still during camera movement.
float footprint=length(fwidth(ground.xz));
float closeUp=1.-smoothstep(.032,.118,footprint);
float grit=.5, grains=0.;
if (footprint < .033) grit=mix(.5,noise(ground.xz*62.),.35-.35*smoothstep(.01,.033,footprint));
if (closeUp > 0.) grains=smoothstep(.72,.825,noise(ground.xz*19.6))*closeUp*.35;
diffuseColor.rgb *= .65+.5*detail+.195*grit-.27*grains;
float sandMask=smoothstep(.04,.31,diffuseColor.r-diffuseColor.g);

const mat2 askew=mat2(.8,.6,-.6,.8);
vec2 nearAt=ground.xz*.21, wideAt=askew*ground.xz*.083;
vec4 nearCoat=texture(materialParams_soil,nearAt);
vec3 wideCoat=texture(materialParams_soil,wideAt).rgb;
vec3 coat=mix(nearCoat.rgb,wideCoat,vec3(.45,.4,.25));
// Lighter and darker patches as wide as a clearing.
float patches=texture(materialParams_soil,ground.zx*.016).r-.52;
vec3 slope=vec3(0.);

// Red and brown earth is far less green than the sand of the beach.
float earthy=1.-smoothstep(.5,.68,diffuseColor.g/max(.01,diffuseColor.r));

// Where lawn and sand meet the map colours run into one another. Break
// that haze up: tongues of grass, loose tufts, and clean sand between.
{
    float lush=1.-diffuseColor.r/max(.01,diffuseColor.g);
    float dry=smoothstep(.40,.22,diffuseColor.b/max(.01,diffuseColor.g)-.35);
    float ragged=1.1*(wideCoat.r-.52)+.55*(coat.g-.40)+1.3*closeUp*(coat.b-.30);
    float lawn=smoothstep(-.05,.07,lush-.05+.30*ragged);
    vec3 bareSoil=dot(diffuseColor.rgb,vec3(.2126,.7152,.0722))*vec3(1.24,.97,.46);
    // Bare ground in the open is pale, not mustard.
    diffuseColor.b=mix(diffuseColor.b,max(diffuseColor.b,.38*diffuseColor.r),smoothstep(-.60,-.30,lush)*(1.-smoothstep(-.06,.06,lush)));
    float between=smoothstep(-.24,-.11,lush)*(1.-smoothstep(.16,.30,lush))*dry
        // The dark ground under a tree is no lawn and no sand.
        *smoothstep(.12,.26,dot(diffuseColor.rgb,vec3(.2126,.7152,.0722)));
    vec3 turf=vec3(.86,1.,.90)*diffuseColor.rgb;
    diffuseColor.rgb=mix(diffuseColor.rgb,mix(bareSoil,turf,lawn),between);
}
// Irregular tide lines and fine blades break up the terrain between the tufts.
float strand=ground.y+.044*(detail-.5);
float wet=1.-smoothstep(.09,.31,strand);
// The mix of sand and shallow water is greenish too, but no grass grows there.
float grassMask=smoothstep(.035,.22,diffuseColor.g-diffuseColor.r)
    *(1.-smoothstep(.56,.68,diffuseColor.b/max(.01,diffuseColor.g)));
float tuft=clamp(1.3*coat.b,0.,1.);
diffuseColor.rgb*=1.+grassMask*closeUp*(.57*tuft-.29);
// Soft dents in the sand, clods and pebbles in the bare earth.
float bare=1.-grassMask, crumble=mix(.42*(coat.r-.52),1.05*(coat.g-.42),earthy);
float rise=mix(slope.r,1.25*slope.g,earthy)*(1.-.6*wet);
diffuseColor.rgb*=1.+bare*(crumble+2.1*rise+.34*patches)-.12*sandMask*smoothstep(.65,.89,detail);
diffuseColor.rgb*=mix(vec3(.85,.96,.93),vec3(1.07,1.,.91),smoothstep(.17,.8,detail));
diffuseColor.rgb *= mix(vec3(1.),vec3(.58,.65,.68),wet);
// Sand drifts and tiny pieces of shell. Stable over camera movement.
float dune=detail;
float damp=1.-smoothstep(.09,.27,strand+.135*(dune-.5));
vec3 coast=diffuseColor.rgb*vec3(.99,.89,.82)*(.74+.46*dune);
coast*=1.+.26*closeUp*(grit-.5)-.28*damp;
float crumbs=nearCoat.a-.5;
float chips=smoothstep(.08,.35,-crumbs)*closeUp*bare;
coast=mix(coast,vec3(.18,.091,.044),chips*.62);
coast+=vec3(.29,.215,.125)*(smoothstep(.72,.87,grit)+1.2*bare*smoothstep(.12,.4,crumbs))*closeUp;
// Reuse world-space blade noise to break up straight grass edges.
// Fine strands fade with distance, leaving the broad colour transition.
float verge=diffuseColor.g-diffuseColor.r+.32*(dune-.56);
float margin=smoothstep(.02,.23,verge+closeUp*.24*(tuft-.5));
float canopy=1.-smoothstep(.15,.43,diffuseColor.g);
// Small leaf clusters break up the grass in the shade. Keep the
// open sand and walkable tidal flats free of forest litter.
vec4 fallen=texture(materialParams_leaves,ground.xz*.19)*.6;
vec3 leafLitter=mix(vec3(.122,.236,.036),vec3(.013,.083,.045),canopy);
// Sun-dried grass here, lush grass there.
leafLitter=mix(leafLitter,leafLitter*vec3(1.5,1.02,1.1),(1.-canopy)*smoothstep(-.02,.12,patches));
float flecks=fallen.r-.49*fallen.g;
leafLitter*=.32+detail*1.1+tuft*.38+flecks*.98;
float litter=smoothstep(.57,.91,fallen.r)*(.23+.77*canopy);
leafLitter+=vec3(.31,.14,.012)*litter;
// Fallen copper leaves and patches of moss interrupt the uniform
// grass tint without extending the forest across a sandy path.
float floorMask = margin*grassMask*closeUp;
float soilTone = smoothstep(.34,.69,detail+.17*tuft);
float copper = smoothstep(.35,.8,fallen.r)*fallen.g*(1.-soilTone);
leafLitter *= mix(vec3(.62,.85,1.06),vec3(1.11,1.13,.8),soilTone);
coast=mix(coast,leafLitter,margin*grassMask*.91);
coast=mix(coast,vec3(.54,.204,.039),floorMask*copper*.76);
// Blades catch the sun on one side.
coast *= 1.+margin*grassMask*(.75*slope.b+.5*patches);

float stony=max(0.,2.*bedding-1.), parched=smoothstep(.12,.66,1.-2.*bedding), firm=smoothstep(.03,.22,stony);
float greenery=margin*grassMask;
if (firm > 0.) {
    // Two layers of the picture, one of them turned, in patches: the repetition does not show.
    float swap=smoothstep(.43,.57,noise(ground.xz*.10+7.3)), slab=smoothstep(.84,.95,stony);
    vec3 loose=vec3(.45);
    float plate=.45;
    vec2 one=ground.xz*.215, two=askew*ground.xz*.18+.37;
    if (slab < 1.) loose=mix(texture(materialParams_stones,one).rgb,texture(materialParams_stones,two).rgb,swap);
    if (slab > 0.) plate=mix(texture(materialParams_stones,one*.57).b,texture(materialParams_stones,two*.63).b,swap);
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

// Root shade belongs to low plants that world.js only draws near the
// castaway. Fade it out with them, leaving no dark stamps in the distance.
float rooted=1.-smoothstep(23.04,29.44,distance(ground.xz,focus.xz));
coast*=1.-vec3(.56,.45,.28)*cover*rooted*(.8+.4*detail);
coast*=1.-rootDark*rooted;
// Thin ripples over firm wet sand at the wreck, distinct from deep water.
float tidalFilm=wet*smoothstep(-.2,.14,diffuseColor.b-diffuseColor.r);
// Wet sand is cyan in the map palette. Exclude it from the
// grass sunflecks to keep the exposed ford readable at noon.
grassMask*=1.-smoothstep(.015,.13,diffuseColor.b-diffuseColor.r);
// How far the open water is, in tiles: the flats deepen toward it.
vec2 coastUv=clamp((ground.xz+1.28)/materialParams.width,0.,1.);
vec2 chart = texture(materialParams_surf,coastUv).rb;
float inland=max(0.,127.5-255.*chart.x)/63.75, bog=chart.y;
tidalFilm*=1.-bog;
float seaward=1.-smoothstep(0.,1.9,inland+1.1*(detail-.5));
float rippleLight=0.;
if (tidalFilm > 0.) {
// Two drifting ridges make a net of light with no repeating tiles in it.
vec2 webAt=ground.xz+.35*vec2(sin(ground.z*1.6+seconds*.7),cos(ground.x*1.4-seconds*.6));
float web=(1.-abs(2.*noise(webAt*1.2+seconds*.17)-1.))*(1.-abs(2.*noise(webAt*1.95-seconds*.19+9.)-1.));
rippleLight=web*web*web*1.3*(.26+.74*closeUp);
vec3 tidalSand=vec3(.27,.66,.56)*(.64+.55*detail+.3*(coat.r-.52));
// A translucent film over warm sand on the walkable flats.
float bar=smoothstep(.22,.85,noise(ground.xz*.19+.16*detail));
vec3 bottom=mix(seaSand*vec3(.72,.80,.74)*(.60+.46*detail+.5*(coat.r-.52)),tidalSand*mix(vec3(1.),vec3(.62,.93,1.02),seaward),min(1.,.12+.5*bar+.62*seaward));
coast=mix(coast,bottom+vec3(.19,.23,.16)*rippleLight,tidalFilm*.9);
}

float sunk = max(0.,-ground.y);
if (sunk > 0.) {
    vec3 floorSand = mix(seaSand,vec3(.13,.10,.055),bog)*(.60+.46*detail+.5*(coat.r-.52))*(1.+1.6*slope.r);
    // Water takes the red out of the light first.
    floorSand *= exp(-sunk*vec3(1.35,.30,.30));
    // The lagoon colour of the open sea gathers with the depth.
    floorSand += (1.-bog)*(seaSand*vec3(.02,.42,.72)*(1.-exp(-sunk*.8))+vec3(.19,.23,.16)*rippleLight);
    coast = mix(coast,floorSand,smoothstep(0.,.45,sunk));
}

coast+=sandMask*(1.-wet)*vec3(.17,.124,.061)*(.52+.48*dune);
// Swash: a thin sheet of water runs up the shore and drains back, so
// the waterline wanders instead of tracing the terrain triangles.
float nearSea=(1.-smoothstep(.3,.65,inland))*(1.-bog);
// The broad dune pattern breaks up the repeating shell groups.
// Keep them out of the forest and let the incoming wash cover them.
float drift=sandMask*closeUp*smoothstep(.31,.59,dune)*(1.-smoothstep(.8,2.,inland));
vec3 fragments=vec3(.078,.038,.019)*fallen.a+vec3(1.18,.92,.72)*fallen.b;
coast+=drift*(fragments-coast*fallen.a);
float surge=.5+.5*sin(seconds*1.15+detail*5.+.21*ground.x+.13*ground.z);
float run=.068+.21*surge*surge+.11*(dune-.5);
float lift=ground.y+.06*(tuft-.5)+.04*(detail-.5);
// Under a film of water the wash has nothing more to wet.
nearSea*=1.-.9*tidalFilm;
float sheet=(1.-smoothstep(run-.06,run+.006,lift))*nearSea;
float lip=(1.-smoothstep(.0,.028,abs(lift-run)))*nearSea;
if (lip > 0.) lip*=.4+.6*noise(ground.xz*6.+seconds*.3);
// Clear shallow water over the sand: darker, cooler and a little glossy.
float tideline=nearSea*(1.-smoothstep(.10,.51,lift+.10*(dune-.5)))*sandMask;
coast*=1.-vec3(.49,.39,.2)*tideline;
coast=mix(coast,coast*vec3(.49,.81,.94)+vec3(.03,.15,.15),sheet*.86);
coast=mix(coast,vec3(.92,.97,.96),lip*.22);

steep=smoothstep(.11,.24,1.-facing.y+.09*(detail-.5));
// The bank of a sandy flat is no rock, although it drops into the lagoon.
steep*=1.-smoothstep(-.17,.03,vColor.b-vColor.r)*(1.-smoothstep(.4,.8,ground.y));
// Below the surface the foot of a wall is buried in sand (shore.js).
steep*=smoothstep(-.55,-.05,ground.y);
if (steep > 0.) {
    // Three projections, so no side of the wall smears its texture.
    vec3 side=abs(facing);
    side*=side*side;
    side/=side.x+side.y+side.z;
    vec3 q=ground*vec3(.21,.27,.21);
    vec3 onX=texture(materialParams_relief,q.zy).rgb, onY=texture(materialParams_relief,q.xz).rgb, onZ=texture(materialParams_relief,q.xy).rgb;
    float chip=dot(side,vec3(onX.b,onY.b,onZ.b));
    onX=onX*2.-1.; onY=onY*2.-1.; onZ=onZ*2.-1.;
    lean=side.x*vec3(0.,onX.g,onX.r)+side.y*vec3(onY.r,0.,onY.g)+side.z*vec3(onZ.r,onZ.g,0.);
    // Blotches of darker and lighter stone, a little wider than they are high.
    float layer=noise(vec2(ground.y*.95+.9*detail+dot(ground.xz,vec2(.21,-.17)),dot(ground.xz,vec2(.53,.47))));
    float broad=noise(ground.xz*.7+ground.y*vec2(.6,-.4));
    vec3 wall=crag*(.42+.98*chip)*mix(vec3(.72,.76,.82),vec3(1.18,1.08,.95),.55*layer+.45*broad);
    // Moss sits on the ledges and runs down where the wall leans back.
    mossy=smoothstep(.52,.78,broad+.75*(facing.y-.72)+.5*(.5-chip));
    wall=mix(wall,mix(vec3(.031,.094,.040),vec3(.17,.25,.05),layer)*(.55+.9*chip),.7*mossy);
    coast=mix(coast,wall,steep);
    grassMask*=1.-steep;
    sandMask*=1.-steep;
}

// Break the canopy shadow with the same leaf pattern as the ground.
// Retain cool greens under the trees and warm light in clearings.
float gaps=0.;
if (grassMask > 0. || shadeWeight > 0.) gaps=noise(ground.xz*.46+.42*detail+.046*sin(seconds*.68));
float sun=smoothstep(.42,.69,gaps+.26*flecks)*phase.x*(1.-phase.z);
coast=mix(coast,coast*vec3(.54,.87,1.16),grassMask*(1.-sun)*.66);
coast+=grassMask*sun*vec3(.092,.105,.008)*smoothstep(.3,.69,tuft);
float shelterMask=shadeWeight*(.88-.56*sun);
coast*=1.-vec3(.69,.49,.21)*shelterMask;
coast+=grassMask*vec3(.009,.025,.014)*shelterMask;
diffuseColor.rgb=coast*mix(vec3(1.),vec3(1.24,1.38,1.03),sun*grassMask);
// Broken shafts across the forest floor, cooler on Fog Island.
float patchLight=sun*grassMask*smoothstep(.22,.77,detail+.45*flecks);
totalEmissiveRadiance+=patchLight*mix(vec3(.12,.115,.018),vec3(.042,.083,.061),materialParams.limestone);
// Firelight is independent of the sun and its shadow map.
totalEmissiveRadiance += vec3(1.36,.38,.049)*warmth*firePower
    *(.24+diffuseColor.rgb)*(.75+.48*detail);

    
        // Thin water over the flats, and puddles where rain can gather.
        // The vertex paint has no grit in it, so the sheet has no pinholes.
        float film = wet*smoothstep(-.2,.14,vColor.b-vColor.r);
        film = smoothstep(.02,.7,film)*(1.-bog);
        float level = smoothstep(.82,.98,1.-length(vec2(dFdx(ground.y),dFdy(ground.y)))/max(.001,footprint));
        float puddle = rain > 0. ? rain*smoothstep(.50,.66,noise(ground.xz*.42+11.))*(1.-film)*level : 0.;
        float mirrorMask = max(film,puddle);
        float near = 1.-smoothstep(.05,.3,footprint);
        // Dry ground needs none of the ripples.
        vec3 filmNormal = vec3(0.,1.,0.);
        if (max(mirrorMask,max(tideline,sheet)) > 0.) {
        vec3 slowRipple = swell3(ground.xz*vec2(1.7,2.6)+seconds*vec2(.23,-.31));
        vec3 fastRipple = swell3(ground.xz*vec2(5.1,6.7)-slowRipple.x+seconds*vec2(-.5,.42));
        vec2 slope = slowRipple.yz*.050+fastRipple.yz*.030*near;
        if (rain*near > .01) slope += dropRings(ground.xz,seconds)*.26*rain*near;
        filmNormal = normalize(vec3(-slope.x,1.,-slope.y));
        // A puddle has no bed to look down on: only the flats need it.
        if (film > 0.) {
        float net = 0.;
        if (near*phase.x > 0.) net = caustic(ground.xz*1.1+.4*slope,seconds)*(1.-.85*phase.z)*phase.x;
        float bars = smoothstep(.3,.75,noise(ground.xz*.23+.2*detail));
        vec3 clear = mix(vec3(.88,.69,.42),vec3(.20,.64,.57)*mix(vec3(1.),vec3(.7,.95,1.08),seaward),min(1.,.26+.5*bars+.5*seaward))*(.72+.46*detail);
        clear *= 1.+.3*(coat.r-.52)*closeUp;
        clear += vec3(.42,.46,.34)*net*near;
        diffuseColor.rgb = mix(diffuseColor.rgb,clear,.93*film);
        }
        }
        diffuseColor.rgb *= 1.-rain*(1.-film)*vec3(.36,.33,.28);
        diffuseColor.rgb *= 1.-.35*puddle;
        // Dents, clods, blades and leaf litter catch the low sun. The chip bends the light
        // for four pixels at a time: a grain as small as that would turn into dark squares,
        // so the relief comes from the picture without its finest grain.
        float dry = 1.-mirrorMask;
        // Keep both scales for colour. For relief, replace the wide layer with its
        // neutral height and retain the original weight of each near channel.
        // Sample only where relief contributes. Derivatives below stay unconditional.
        vec3 formed = vec3(.5);
        if (closeUp > 0.) {
            float fine = max(2.,log2(footprint*.21*512.0)+1.5);
            formed = mix(textureLod(materialParams_soil,nearAt,fine).rgb,vec3(.5),vec3(.45,.4,.25));
        }
        normal = embossed(normal,ground,dry*closeUp*(bare*mix(.13*formed.r,.16*formed.g,earthy)
            +.055*detail+.045*grassMask*min(1.,1.3*formed.b)+.022*grassMask*fallen.r));
        normal = normalize(mix(normal,vec3(filmNormal),.85*mirrorMask));
    
normal = normalize(mix(normal,vec3(0.,1.,0.),.85*(1.-smoothstep(-.3,.13,ground.y))));

    
normal=normalize(normal-vec3(lean)*steep*(.95-.35*mossy));

    return Soil(diffuseColor.rgb,totalEmissiveRadiance,normal,filmNormal,mirrorMask,max(tideline,sheet)*(1.-film),film,near);
}
