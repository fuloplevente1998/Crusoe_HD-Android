// What the cave looks like, for the page (cave-material.js) and, by way of tools/paint.mjs, for the native engine (cave.mat).
// `ROCK(uv)` and `SAND(uv)` read the two patterns, `noise` is there already. Places in the paint are those in the cave
// (`grain`), places in the light only have to be in one frame: that of the cave here, that of the island there.
import { BEAM } from './cave-light.js';
import { MOUTH } from './cave-plan.js';
export const cavePaint = `
struct Cave { vec3 color; vec2 shine; float rise; };
// Stone from three sides, and sand where it is flat and low.
Cave rockOf(vec3 tint, highp vec3 at, vec3 n) {
    vec3 side=pow(abs(n),vec3(4.));
    side/=side.x+side.y+side.z;
    vec3 a=ROCK(at.zy*.19), b=ROCK(at.xz*.19+.37), c=ROCK(at.xy*.19+.71);
    vec3 rock=a*side.x+b*side.y+c*side.z;
    float high=dot(rock,vec3(.3,.5,.2)), edge=at.y+.30*(noise(at.xz*2.1)-.5)-.25*(high-.36);
    float sandy=smoothstep(.60,.86,n.y)*(1.-smoothstep(.02,.26,edge));
    // Where the sand has blown against the foot of the stones.
    sandy=max(sandy,.75*(1.-smoothstep(-.02,.12,edge)));
    vec3 sand=SAND(at.xz*.23), wide=SAND(at.zx*.061+.4);
    float grain=dot(sand,vec3(.3,.5,.2));
    // The patterns keep square roots of light.
    rock=mix(vec3(high),rock,.68);
    vec3 stone=rock*rock*2.2*(.80+.40*noise(at.xz*.31+at.y*.23))*tint;
    vec3 ground=sand*sand*(.55+.85*dot(wide,vec3(.6)))*vec3(.94,.96,1.02)*mix(vec3(dot(tint,vec3(.33))),tint,.25);
    return Cave(mix(stone,ground,sandy),mix(vec2(.10,18.),vec2(.0,8.),sandy),mix(5.2*high,1.5*grain,sandy));
}
// The pool: clear and turquoise, with the light of its bottom drawn into threads that move.
vec3 poolOf(vec3 color, highp vec3 at, highp float seconds, vec3 view, out vec3 wave) {
    highp vec2 p=at.xz*2.3;
    float a=noise(p+vec2(seconds*.31,-seconds*.17)), b=noise(p*1.31-vec2(seconds*.23,seconds*.29)+7.);
    float thread=pow(1.-abs(a-b)*1.6,9.);
    wave=normalize(vec3((a-.5)*.16,1.,(b-.5)*.16));
    float grazing=pow(1.-clamp(dot(wave,view),0.,1.),4.);
    return color*(.62+.30*a)+vec3(.16,.62,.55)*.42*thread*(1.-grazing)+vec3(.05,.13,.16)*grazing;
}
// All the light there is in it. \`light\`: day, mushrooms, flames (cave-light.js). \`foot\`: where the beam meets the sand, and how strong it is.
vec3 caveLit(Cave c, highp vec3 place, vec3 n, highp vec3 eye, vec3 light, vec3 sky, highp vec4 foot, highp vec4 hand, vec3 sunWay, vec3 sunShine) {
    vec3 view=eye-place;
    float far=length(view);
    view/=far;
    vec3 all=light.x*sky*vec3(1.,.95,.82)+light.y*vec3(.10,.80,.78)+light.z*vec3(1.,.52,.20);
    // Never so dark that he could not find his way.
    all+=vec3(.036,.062,.112)*(.75+.35*n.y);
    // What he holds up.
    highp vec3 to=hand.xyz-place;
    float d=dot(to,to);
    vec3 way=to*inversesqrt(d);
    vec3 flame=vec3(1.,.62,.32)*hand.w/(1.+.32*d+.035*d*d);
    all+=flame*(.22+.78*clamp(dot(n,way),0.,1.));
    vec3 seen=c.color*all+flame*c.shine.x*pow(clamp(dot(n,normalize(way+view)),0.,1.),c.shine.y);
    // The sun through the mouth, broken by the leaves outside.
    if (sunWay.z>.05) {
        highp vec3 mouth=place-(foot.xyz+vec3(${[-BEAM.at[0], -BEAM.at[1], MOUTH - BEAM.at[2]].map(v => v.toFixed(2)).join()}));
        highp float t=-mouth.z/sunWay.z;
        highp vec2 gate=mouth.xy+sunWay.xy*t;
        float in1=1.-smoothstep(.78,1.02,length((gate-vec2(0.,.3))/vec2(1.65,2.5)));
        float leaves=smoothstep(.36,.62,noise(gate*2.6+3.)*.65+noise(gate*6.1)*.35);
        seen+=c.color*sunShine*in1*step(0.,t)*(.25+.75*leaves)*clamp(dot(n,sunWay),0.,1.);
    }
    // The beam from the roof: on what it falls on, and in the dust of the air between here and there.
    const vec3 up=vec3(0.,.955,-.297);
    highp vec3 from=place-foot.xyz;
    highp float along=dot(from,up);
    float off=length(from-along*up), patch1=(1.-smoothstep(.55,1.12,off));
    vec3 shaft=sky*vec3(.92,1.02,1.08)*foot.w;
    seen+=c.color*shaft*2.6*patch1*(.25+.75*clamp(dot(n,up),0.,1.));
    highp vec3 back=eye-foot.xyz;
    float b=-dot(view,up), dv=dot(view,back), du=dot(up,back), den=max(1.-b*b,.02);
    float t=clamp((b*du+dv)/den,0.,far), s=clamp(du+b*t,0.,5.6);
    vec3 gap=back-view*t-up*s;
    float near=dot(gap,gap)/(.36+.05*s);
    seen+=shaft*.62*exp(-near*2.6)*min(1.6,.9/sqrt(den))*(.80+.20*noise(vec2(gap.x*5.+3.,s*.3+gap.z*3.)))*smoothstep(0.,.9,far-t+.6);
    return seen;
}
`;
