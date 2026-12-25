// Bare rock where the ground turns into a wall (relief.js). It wears the chips
// of the boulders (stone-paint.js) and the grain of layered stone.
export const cliffHead = /* glsl */ `
uniform vec3 crag; uniform sampler2D cragChips; varying vec3 facing;
float steep=0., mossy=0.; vec3 lean=vec3(0.);
`;

export const cliffPaint = /* glsl */ `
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
    vec3 onX=texture2D(cragChips,q.zy).rgb, onY=texture2D(cragChips,q.xz).rgb, onZ=texture2D(cragChips,q.xy).rgb;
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
`;

export const cliffNormal = /* glsl */ `
normal=normalize(normal-(viewMatrix*vec4(lean,0.)).xyz*steep*(.95-.35*mossy));
`;
