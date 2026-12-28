// Written by tools/paint.mjs from the sea of the game. Do not change it here.
float columnAt(vec2 p, float level) {
    vec2 uv = (p+1.28)/materialParams.width;
    float bed = texture(materialParams_surf,clamp(uv,vec2(0.),vec2(1.))).g;
    float edge = max(abs(uv.x-.5),abs(uv.y-.5))-.5;
    return mix((level+(204.-255.*bed)/154.)*.8,1.06,smoothstep(0.,7.,edge*materialParams.width));
}

// The colour, and how much of the bed it covers.
vec4 waterOf(highp vec3 point, vec3 tone) {
    highp float time = materialParams.seconds;
    float rain = materialParams.weather.x;
    vec3 daylight = vec3(materialParams.weather.zw,materialParams.weather.y), sunDir = materialParams.sunDir;
    vec3 sandbar = materialParams.sandbar, turquoise = materialParams.turquoise, deep = materialParams.deep;
    vec2 p = point.xz;
    vec3 toEye = materialParams.eye-point;
    float dist = length(toEye);
    vec3 v = toEye/dist;
    float day = daylight.x, high = daylight.y, dusk = day*(1.-high), cloudy = daylight.z;
    float night = 1.-smoothstep(.05,.6,day);
    float pixel = length(fwidth(p));
    float fine = 1.-smoothstep(.03,.16,pixel), mid = 1.-smoothstep(.12,.7,pixel);

    // How far the shore is, and how much of this is the still water of a swamp.
    vec2 uv = (p+1.28)/materialParams.width;
    vec3 chart = texture(materialParams_surf,clamp(uv,vec2(0.),vec2(1.))).rba;
    float bog = chart.y, more = chart.z;
    
vec3 silt=mix(sandbar,vec3(.11,.095,.045),bog), blue=mix(turquoise,vec3(.006,.046,.120),bog), dark=mix(deep,vec3(.003,.019,.074),bog);


    // Four crossing trains of ripples. Each fades before it can shimmer.
    vec2 wind = mat2(.94,-.34,.34,.94)*p;
    float gale = 1.+.9*rain;
    vec3 a = swell3(wind*vec2(.34,.62)+time*vec2(.12,-.33));
    vec3 b = swell3(wind*vec2(.95,1.9)+a.x*1.2+time*vec2(-.31,-.58));
    vec3 c = swell3(wind*vec2(2.7,4.6)+b.x*1.6+time*vec2(.52,-.95));
    vec3 d = swell3(wind*vec2(7.4,10.2)-c.x+time*vec2(-1.1,-1.6));
    vec2 slope = a.yz*vec2(.34,.62)*.16+b.yz*vec2(.95,1.9)*.075*mid
        +c.yz*vec2(2.7,4.6)*.030*mid+d.yz*vec2(7.4,10.2)*.0085*fine;
    slope = slope*mat2(.94,-.34,.34,.94)*gale;
    if (rain*mid > .01) slope += dropRings(p,time)*.30*rain*mid;
    slope *= 1.-.72*bog;
    float depth = columnAt(p,point.y);
    // Calm the surface where it thins out over the sand.
    slope *= .35+.65*smoothstep(.0,.22,depth);
    vec3 n = normalize(vec3(-slope.x,1.,-slope.y));

    // Look down through the surface: the bed shifts with depth and ripples.
    float metres = max(depth,0.)*2.7;
    vec2 bedPoint = p-v.xz/max(v.y,.25)*metres*.42-n.xz*min(metres,1.6)*.9;
    float under = max(columnAt(bedPoint,point.y),depth*.45)*2.7;
    float dunes = fbm(bedPoint*.9), grit = noise(bedPoint*11.);
    float comb = sin(dot(bedPoint,vec2(2.2,8.7))+dunes*7.);
    vec3 bed = silt*vec3(1.42,1.14,1.02)*(.62+.52*dunes+.07*comb*fine+.10*(grit-.5)*fine);
    // Sea grass and stones darken the floor in drifting patches.
    float weed = smoothstep(.53,.69,noise(bedPoint*.27+3.7)+.22*(dunes-.5))*smoothstep(.35,1.1,under);
    bed = mix(bed,vec3(.035,.12,.075)*(.6+.9*grit),.74*weed);
    float sunlit = day*(1.-.85*cloudy), net = 0.;
    if (sunlit*fine*(1.-bog) > 0.) net = (1.-bog)* caustic(bedPoint*.92,time);
    bed *= 1.+net*2.1*sunlit*fine*smoothstep(.02,.4,under)*exp(-under*.5);
    vec3 through = exp(-under*mix(vec3(1.75,.36,.30),vec3(2.6,2.2,2.0),bog));
    vec3 body = mix(blue*vec3(1.6,.86,.96),dark*vec3(1.2,1.45,1.25),smoothstep(.5,2.45,under));
    // The evening tint would turn the lagoon green: lean it to violet first.
    body *= mix(vec3(1.),vec3(.62,.72,1.75),dusk);
    body += (1.-bog)*vec3(.0,.055,.045)*(a.x-.45)*mid;
    vec3 color = bed*through+body*(1.-exp(-under*mix(vec3(1.15,.95,1.05),vec3(3.2),bog)));
    
if (more > .02 && more < .6) {
    vec2 q=bedPoint;
    float deepness=under, heads=smoothstep(.49,.59,.6*noise(q*.62+9.)+.4*noise(q*1.9))*2.*more*smoothstep(.10,.45,deepness);
    if (heads > .01) {
        float knobs=noise(q*5.2), kind=noise(q*.47+31.);
        vec3 head=mix(vec3(.92,.20,.26),vec3(.95,.42,.10),smoothstep(.40,.50,kind));
        head=mix(head,vec3(.10,.50,.52),smoothstep(.56,.64,kind));
        head*=(.35+.95*smoothstep(.25,.75,knobs))*mix(vec3(.05,.10,.20),vec3(1.),daylight.x);
        color=mix(color,head,.90*heads*exp(-.30*deepness));
    }
}

    // Light glows through the thin backs of the ripples.
    color += blue*vec3(.5,.42,.36)*max(0.,b.x-.55)*sunlit*mid*smoothstep(.1,.8,under);
    color *= mix(1.,.72,cloudy);
    color = mix(vec3(.012,.05,.10)+color*vec3(.10,.19,.26),color,smoothstep(.05,.6,day));

    // Schlick with a slightly wider rim, so the raised camera still sees it.
    vec3 mirrorNormal = normalize(mix(vec3(0.,1.,0.),n,.46));
    vec3 r = reflect(-v,mirrorNormal);
    r.y = abs(r.y);
    float rim = 1.-max(dot(mirrorNormal,v),0.);
    float fresnel = .03+.82*rim*rim*rim*rim;
    vec4 seen = fresnel > .05 ? mirrorTrace(point,r,.5)*vec4(1.,1.,1.,smoothstep(.05,.09,fresnel)) : vec4(0.);
    vec3 reflected = mix(skyMirror(r)*mix(1.,.9,night),seen.rgb/max(tone,vec3(.05)),seen.a);
    fresnel = clamp(fresnel*(1.+1.5*seen.a),0.,.9)*smoothstep(-.02,.16,depth);
    color = mix(color,reflected,fresnel);

    // Sun or moon glitter from the full ripple slope.
    vec3 h = normalize(v+sunDir);
    vec3 facet = normalize(vec3(n.x*1.35,n.y,n.z*1.35));
    float spark = pow(max(dot(facet,h),0.),mix(190.,420.,high))*(1.-.92*cloudy);
    vec3 beam = mix(vec3(.5,.66,.95),mix(vec3(1.,.55,.26),vec3(1.,.95,.84),high),day);
    color += beam*spark*mix(1.3,2.9,day)*mid*(.35+.65*smoothstep(.35,.75,d.x))*(1.-.85*bog);

    // Foam: a lapping rim, two broken fronts running in, and lace behind them.
    float shore = max(0.,255.*chart.x-127.5)/63.75;
    // A shore cut by the map edge must not drag its foam out to the horizon.
    shore += max(0.,max(abs(uv.x-.5),abs(uv.y-.5))-.5)*materialParams.width/2.56;
    // No front reaches this far out: open water skips the foam.
    float foam = 0.;
    vec3 white = mix(vec3(.20,.31,.48),mix(vec3(1.,.80,.68),vec3(.94,.99,1.),high),day);
    if (shore < 1.6 || rain*mid > 0.) {
    float lace = 1.-smoothstep(.0,.34,abs(noise(p*2.6+b.yz*.35+time*vec2(.1,-.14))-.5)*2.);
    lace *= .45+.55*(1.-smoothstep(.0,.5,abs(noise(p*6.1-c.yz*.2-time*.12)-.5)*2.));
    float grain = mix(.55,smoothstep(.22,.75,noise(p*13.+c.x*3.)),fine);
    // Out at sea the rain leaves nothing but its lace.
    if (shore < 1.6) {
    float bank = noise(p*.31)-.5, curl = noise(p*3.7+c.x*.8-time*.3);
    float reach = .11+.06*sin(time*1.1+bank*7.+.23*p.x);
    float lap = 1.-smoothstep(reach-.04,reach+.16,shore+.2*(curl-.5));
    lap *= smoothstep(.3,.7,curl+.35*lace);
    float front = shore+.34*bank+.10*(a.x-.5)+.05*(curl-.5);
    float roll = sin(front*8.6+time*1.3);
    float crest = smoothstep(.80,.99,roll)*smoothstep(.12,.3,front)*(1.-smoothstep(.45,1.25,front));
    float trail = smoothstep(-.35,.95,roll)*(1.-smoothstep(.95,1.,roll))*(1.-smoothstep(.3,1.15,front));
    foam = lap*(.28+.5*curl)*(.55+.45*grain);
    foam += crest*(.22+.68*smoothstep(.32,.66,curl))*(.5+.5*grain);
    foam += trail*lace*.55*mid*(.35+.65*grain);
    }
    foam += rain*mid*.10*lace;
    white *= .80+.25*grain;
    foam *= 1.-bog;
    }
    
float cover = smoothstep(.0,.46,depth+.09*(noise(p*.9)-.5));
// There is no floor to see beyond the edge of the map, nor in the far distance.
vec2 middle = abs((p+1.28)/materialParams.width-.5);
cover = max(cover,max(smoothstep(-7.,-1.,(max(middle.x,middle.y)-.5)*materialParams.width),smoothstep(70.,120.,dist)));
float laid = clamp(foam,0.,.9)*smoothstep(-.015,.05,depth);
float shown = cover+laid-cover*laid;
color = mix(color,white,laid/max(shown,.001));


    
float hazy = max(bog,step(.9,more));
if (hazy > 0.) {
    vec2 drifting=p*vec2(.085,.14)+time*vec2(.021,-.012);
    float wisps=smoothstep(.40,.80,.62*noise(drifting)+.38*noise(drifting*2.7-time*.03));
    color=mix(color,mix(vec3(.05,.08,.13),mix(vec3(.62,.50,.48),vec3(.50,.66,.68),daylight.y),daylight.x),hazy*(.12+.55*smoothstep(8.,55.,dist))*wisps);
}

    vec3 far = mix(vec3(.03,.08,.14),mix(vec3(.4,.32,.4),vec3(.15,.47,.60),high),day);
    color = mix(color,far,.85*smoothstep(60.,230.,dist));

    return vec4(color*tone,shown);
}
