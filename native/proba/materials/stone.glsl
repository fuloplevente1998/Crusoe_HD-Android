// The broken surface of a boulder (boulder.js). `q`: the place on the stone, in the size of the chips;
// `own`: the normal of the model, `turned`: how the stone is turned, `y`: height above its foot.
vec3 stoneOf(vec3 color, highp vec3 q, vec3 own, vec2 turned, float y, float kind, out vec3 slope, out float chip, out float moss) {
    vec3 side = abs(own);
    side *= side*side;
    side /= side.x+side.y+side.z;
    vec3 onX = texture(materialParams_relief,q.zy).rgb, onY = texture(materialParams_relief,q.xz).rgb, onZ = texture(materialParams_relief,q.xy).rgb;
    chip = dot(side,vec3(onX.b,onY.b,onZ.b));
    onX = onX*2.-1.; onY = onY*2.-1.; onZ = onZ*2.-1.;
    slope = side.x*vec3(0.,onX.g,onX.r)+side.y*vec3(onY.r,0.,onY.g)+side.z*vec3(onZ.r,onZ.g,0.);
    slope = vec3(turned.x*slope.x-turned.y*slope.z,slope.y,turned.y*slope.x+turned.x*slope.z);
    float broad = noise(q.xz*3.1+q.y*vec2(1.7,-1.1)+3.), patches = .5*broad+.5*noise(q.xz*7.3-q.y*vec2(3.1,4.7));
    color *= mix(vec3(.80,.87,.96),vec3(1.10,1.,.86),kind)*(.66+.42*broad)*(.55+1.02*chip);
    color *= mix(vec3(.50,.55,.58),vec3(1.34,1.25,1.15),smoothstep(.05,1.,y+.34*(broad-.5)));
    color = mix(color,dot(color,vec3(.3,.59,.11))*vec3(1.,1.05,1.12),materialParams.limestone);
    float ragged = patches+.9*(.5-chip), foot = 1.-smoothstep(.0,.42,y+.5*(.5-ragged));
    float top = smoothstep(.62,.93,own.y)*smoothstep(.55,.72,ragged+.22*kind);
    moss = (1.-materialParams.limestone*.73)*max(foot,.85*top);
    vec3 growth = mix(vec3(.031,.094,.049),vec3(.20,.29,.05),smoothstep(0.,.6,y+.3*(chip-.5)));
    color = mix(color,growth*(.55+.9*chip),.86*moss);
    float lichen = smoothstep(.62,.68,patches+.35*(chip-.5))*smoothstep(.3,.6,y)*(1.-moss);
    color = mix(color,vec3(.56,.52,.33)*(.6+.8*chip),lichen*(.42-.3*materialParams.limestone));
    return color;
}
