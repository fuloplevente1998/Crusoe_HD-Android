// Written by tools/paint.mjs from the shaders of the game. Do not change it here.
struct Painted { vec3 color; vec2 shine; float rise; float edge; };
// Group 1: what is built, made or found; 2: Robinson; 3: Friday. `kind`: see sculpt.js.
Painted craftOf(vec3 color, highp vec3 part, float kind, int group, float high) {
    vec4 diffuseColor=vec4(color,1.);
    vec3 bare=color, grainPoint=vec3(0.,high,0.);
    
    float reach=length(fwidth(part));
    float closeUp=1.-smoothstep(.018,.075,reach), thread=1.-smoothstep(.005,.016,reach);
    float broad=noise(part.xy*4.7+part.z*3.1), fleck=noise(part.xy*37.+part.z*29.);
    vec2 shine=vec2(0.,20.);
    float rise=0., edge=0.;
    int made=int(kind+.5);
    if (made==1) {
        // Timber: long fibres that wander, dark pores, a sun-bleached skin.
        float across=part.y*31.+part.z*23.+2.6*broad;
        float fibre=noise(vec2(part.x*2.1,across)), fine=noise(vec2(part.x*4.7,across*3.3));
        float pore=smoothstep(.66,.86,noise(vec2(part.x*6.,across*2.1)))*closeUp;
        rise=.6*fibre+.4*fine-.8*pore;
        diffuseColor.rgb*=.80+.28*broad+closeUp*(.42*(fibre-.5)+.26*(fine-.5))-.26*pore;
        shine=vec2(.05,16.);
    } else if (made==2) {
        float rust=smoothstep(.56,.80,.62*broad+.38*fleck);
        diffuseColor.rgb*=.80+.34*broad+.08*(fleck-.5)*closeUp;
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.30,.125,.05)*(.6+.8*fleck),.55*rust);
        rise=.16*fleck*closeUp;
        shine=vec2(.75*(1.-.8*rust),34.);
        edge=.30*(1.-rust);
    } else if (made==3) {
        diffuseColor.rgb*=.74+.42*broad;
        rise=.18*fleck*closeUp;
        shine=vec2(1.,30.);
        edge=.34;
    } else if (made==4) {
        float weave=sin(part.x*230.)*sin(part.y*230.+part.z*230.);
        // As relief the threads need some eight pixels each, or they turn into a chequered cloth.
        rise=.35*weave*(1.-smoothstep(.003,.007,reach))+.5*broad;
        diffuseColor.rgb*=.88+.20*broad+.10*weave*thread+.07*(fleck-.5)*closeUp;
        edge=.10;
    } else if (made==5) {
        float twist=sin(part.x*74.+(part.y+part.z)*95.), hair=noise(vec2(part.x*9.,(part.y-part.z)*120.));
        rise=(.6*twist+.5*hair)*closeUp;
        diffuseColor.rgb*=.90+.16*broad+closeUp*(.15*twist+.30*(hair-.5));
    } else if (made==6) {
        float worn=smoothstep(.52,.78,broad);
        rise=.6*fleck*closeUp;
        diffuseColor.rgb*=.82+.22*broad+.20*(fleck-.5)*closeUp;
        diffuseColor.rgb=mix(diffuseColor.rgb,diffuseColor.rgb*1.45+.02,.4*worn);
        shine=vec2(.16,14.);
    } else if (made==7) {
        float ring=sin(part.x*62.+4.*broad);
        diffuseColor.rgb*=.94+.10*broad+.07*ring*closeUp;
        rise=.3*ring*closeUp;
        shine=vec2(.55,42.);
        edge=.26;
    } else if (made==8) {
        vec2 q=part.xy*vec2(21.,25.);
        q.x+=.5*mod(floor(q.y),2.);
        vec2 cell=fract(q)-vec2(.2,.5);
        float scale=smoothstep(.75,.30,length(cell));
        diffuseColor.rgb*=.90+.12*broad+closeUp*.26*(scale-.55);
        rise=scale*closeUp;
        shine=vec2(.62,30.);
        edge=.22;
    } else if (made==9) {
        diffuseColor.rgb*=.76+.36*broad+.36*(fleck-.5)*closeUp;
        rise=1.1*fleck*closeUp;
        shine=vec2(.05,12.);
    } else if (made==10) {
        float vein=sin(part.x*44.-abs(part.y)*70.);
        diffuseColor.rgb*=.92+.18*broad+.07*vein*closeUp;
        rise=.25*vein*closeUp;
        shine=vec2(.14,18.);
    } else if (made==11) {
        diffuseColor.rgb*=.90+.18*broad;
        shine=vec2(1.3,70.);
        edge=.55;
    } else if (made==12) {
        float hair=noise(vec2(part.x*11.,(part.y+part.z)*64.+5.*broad));
        rise=hair*closeUp;
        diffuseColor.rgb*=.82+.24*broad+.50*(hair-.5)*closeUp;
        edge=.16;
    } else {
        diffuseColor.rgb*=.92+.16*broad+.10*(fleck-.5)*closeUp;
        rise=.12*fleck*closeUp;
        shine=vec2(.34,26.);
        edge=.06;
    }

    if (group==1) diffuseColor.rgb*=mix(vec3(.62,.57,.54),vec3(1.05,1.03,1.),smoothstep(-.04,.26,grainPoint.y+.08*(broad-.5)));
    else {
        if (made==21) {
            diffuseColor.rgb = bare; rise = 0.; shine = vec2(.03,18.); edge = .05;
            
            float across=abs(part.x), front=smoothstep(.02,.12,part.z);
            float pores=noise(part.xy*210.+part.z*90.), mottle=noise(part.xy*31.+part.z*17.);
            diffuseColor.rgb*=.955+.09*mottle+closeUp*.10*(pores-.5);
            rise=.05*pores*closeUp;
            // The sun has been at the nose and the cheeks for years.
            float sunned=exp(-pow((part.y-1.905)/.042,2.)-pow(across/.19,4.))*front;
            float freckle=smoothstep(.70,.80,noise(part.xy*88.+7.))*sunned;
            diffuseColor.rgb*=1.-vec3(.20,.34,.42)*freckle*closeUp;
            diffuseColor.rgb=mix(diffuseColor.rgb,diffuseColor.rgb*vec3(1.10,.86,.76),.45*sunned);
            // Crow's feet run out from the corner of the eye.
            vec2 corner=vec2(across-.146,part.y-1.950);
            float ray=atan(corner.y,corner.x), out1=length(corner);
            float feet=pow(.5+.5*cos(ray*11.),10.)*smoothstep(.006,.016,out1)*(1.-smoothstep(.030,.052,out1))*step(0.,corner.x);
            // A soft bag below the eye and the fold from the wing of the nose.
            vec2 eye=vec2((across-.093)/1.12,part.y-1.950);
            float below=smoothstep(.012,-.022,eye.y);
            float bag=exp(-pow((length(eye)-.074)/.0045,2.))*below*front;
            float fold=exp(-pow((across-.052-.62*(1.888-part.y))/.0055,2.))*smoothstep(1.900,1.880,part.y)*smoothstep(1.825,1.850,part.y)*front;
            // Two lines of a frown between the brows, one on the bridge.
            float frown=exp(-pow((across-.017)/.0042,2.))*smoothstep(1.992,2.008,part.y)*(1.-smoothstep(2.030,2.050,part.y))*front;
            float crease=clamp(.75*feet+.62*bag+.70*fold+.60*frown,0.,1.)*smoothstep(.12,.0,reach);
            diffuseColor.rgb*=1.-vec3(.30,.42,.46)*crease;
            rise-=.22*crease;
            // Stubble climbs from the beard to the cheekbone.
            float beard=smoothstep(1.875,1.815,part.y+.10*(across-.13))*smoothstep(.075,.12,across);
            float stubble=beard*(.35+.65*smoothstep(.42,.72,noise(part.xy*vec2(260.,170.))));
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.115,.055,.030),.48*stubble);
        } else if (made==0) { diffuseColor.rgb = bare; rise = 0.; shine = vec2(0.,20.); }
        else if (made==12) rise *= .45;
        if (group==3) {
    if (made==13) {
        // Painted bark cloth: rows of triangles and diamonds above the hem, small flowers higher up.
        vec2 at=part.xy;
        float soft=max(fwidth(at.x),fwidth(at.y))*.8, y=at.y;
        vec3 ink=vec3(.050,.020,.010), rust=vec3(.34,.070,.022);
        diffuseColor.rgb*=.90+.16*noise(vec2(at.x*9.,y*70.))+.10*noise(at*31.);
        float lines=min(min(abs(y-.020),abs(y-.094)),min(abs(y-.196),abs(y-.430)));
        float inked=1.-smoothstep(.0036-soft,.0036+soft,lines);
        float tooth=abs(fract(at.x/.0514)-.5)*2.;
        inked=max(inked,(1.-smoothstep(-soft*22.,soft*22.,(y-.030)/.054-tooth))*step(.028,y)*step(y,.088));
        float band=smoothstep(.108-soft,.108+soft,y)*(1.-smoothstep(.182-soft,.182+soft,y));
        float gem=abs(fract(at.x/.0823)-.5)*2.+abs(y-.145)/.037;
        float red=band*smoothstep(.62-soft*20.,.62+soft*20.,gem);
        inked=max(inked,band*(1.-smoothstep(.24-soft*16.,.24+soft*16.,gem)));
        float row=(y-.215)/.070, line=floor(row);
        if (y>.215 && y<.425) {
            vec2 q=(vec2(fract(at.x/.0823+.5*mod(line,2.)),fract(row))-.5)*vec2(.0823,.070);
            float r=length(q), petal=.022*abs(cos(2.*atan(q.y,q.x)));
            red=max(red,1.-smoothstep(petal-soft,petal+soft,r));
            inked=max(inked,1.-smoothstep(.0045-soft,.0045+soft,r));
        }
        diffuseColor.rgb=mix(mix(diffuseColor.rgb,rust,red*.92),ink,inked*.94);
        rise=.35*broad+.2*fleck*closeUp; shine=vec2(0.,20.); edge=.06;
    } else if (made==14) {
        // Small curls: tufts that wind around their middle.
        vec2 q=part.xy*42., base=floor(q), away=vec2(9.);
        for (int j=-1;j<=1;j++) for (int i=-1;i<=1;i++) {
            vec2 c=base+vec2(i,j), p=c+.5+.36*sin(vec2(dot(c,vec2(12.9,78.2)),dot(c,vec2(39.3,11.1))))-q;
            if (dot(p,p)<dot(away,away)) away=p;
        }
        float r=length(away), wind=sin(atan(away.y,away.x)+r*15.), tuft=1.-smoothstep(.10,.80,r);
        diffuseColor.rgb*=1.+closeUp*(1.2*tuft+.45*wind*smoothstep(.05,.3,r)-.55);
        rise=closeUp*(.55*tuft+.16*wind); shine=vec2(0.,16.); edge=0.;
    }}
    }
    return Painted(diffuseColor.rgb,shine,rise,edge);
}
vec3 barkOf(vec3 color, highp vec3 woodPos) {
    vec4 diffuseColor=vec4(color,1.);
    
    // Object space keeps the split fibres attached to each rotated trunk.
    vec2 grain = vec2(woodPos.x,woodPos.y+.74*woodPos.z);
    float drift = noise(grain * vec2(4.,8.));
    vec2 uv = vec2(grain.x,grain.y+.079*drift);
    float ridge = noise(uv * vec2(7.,46.));
    float fibre = noise(uv * vec2(13.,115.));
    float detail = 1.-smoothstep(.013,.056,length(fwidth(grain)));
    float split = smoothstep(.57,.76,ridge+.19*(fibre-.5));
    float shell = 1.-smoothstep(.64,.68,abs(woodPos.x));
    diffuseColor.rgb *= mix(1.,.75+.46*drift+.49*(fibre-.5)-.55*split,detail*shell);
    diffuseColor.rgb *= mix(.72,1.08,smoothstep(.0,.44,woodPos.y));

    return diffuseColor.rgb;
}

vec2 cellPoint(vec2 cell) {
    return vec2(hash1(cell), hash1(cell + 17.3));
}
// Distance to the nearest scattered point and to the border with the next one.
vec2 cells(vec2 p) {
    vec2 base = floor(p), f = fract(p);
    float first = 8., second = 8.;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 o = vec2(i, j);
        float d = length(o + cellPoint(base + o) * .8 + .1 - f);
        if (d < first) { second = first; first = d; } else if (d < second) second = d;
    }
    return vec2(first, second - first);
}
// Fur strokes: fine across the lie of the hair, a few hand-widths long.
float strands(vec3 p, vec3 lie) {
    vec3 across = normalize(cross(lie, vec3(.31, .22, .92)));
    float a = dot(p, across), b = dot(p, cross(lie, across)), along = dot(p, lie);
    return .6 * noise(vec2(a * 74. + b * 41., along * 9. + b * 6.)) + .4 * noise(vec2(a * 150. - b * 90., along * 17.));
}
// Overlapping rounded plates, two rows deep: x = distance from the edge of the
// plate on top, y = its own shade. Used for feathers and for reptile scales.
vec2 shingles(vec2 q, float reach) {
    float row = floor(q.y);
    for (float k = 1.; k > -1.5; k--) {
        vec2 cell = vec2(q.x + .5 * mod(row + k, 2.), row + k);
        vec2 d = vec2(fract(cell.x) - .5, q.y - cell.y - .5);
        float r = length(d * vec2(1., d.y < 0. ? .72 : 1.4));
        if (r < reach) return vec2(reach - r, hash1(vec2(floor(cell.x), cell.y)));
    }
    return vec2(0., .5);
}
vec3 paintCoat(vec3 color, vec4 q, float kind, float closeUp, out float height) {
    vec3 p = q.xyz;
    height = 0.;
    // Eyes, claws, bills and horns keep the clean paint of the model.
    bool pelt = q.w > 11.5, shell = q.w > 6.5 && q.w < 7.5, scaly = q.w > 7.5 && q.w < 8.5;
    if (!pelt && !scaly && !(shell && (kind == 4. || kind == 6.))) return color;
    float broad = kind > 7.5 ? .5 : noise(p.zy * 6. + p.x * 3.);
    color *= .93 + .14 * broad;
    if (kind < 2.5) {
        vec3 lie = normalize(vec3(p.x * 1.2, -.35 - .5 * smoothstep(.5, .1, p.y), -.8));
        float strand = strands(p, lie);
        color *= 1. + closeUp * (.18 * strand - .09);
        height = .45 * strand;
        if (kind > .5 && kind < 1.5 && color.r > .3) {
            // Rosettes wrap round the trunk; legs, neck and belly carry solid dots.
            float flank = (1. - smoothstep(.24, .36, p.z)) * smoothstep(-.52, -.44, p.z) * smoothstep(.36, .46, p.y);
            float around = .2 * atan(p.x, p.y - .5);
            vec2 r = cells(vec2(p.z * 9.5, around * 11.));
            float size = .33 + .09 * noise(p.zy * 9.);
            float ring = smoothstep(size - .19, size - .14, r.x) * (1. - smoothstep(size, size + .05, r.x));
            ring *= smoothstep(.26, .34, noise(vec2(p.z * 30., around * 34.)) + .10);
            color = mix(color, color * vec3(.88, .62, .34), flank * (1. - smoothstep(size - .18, size - .06, r.x)) * .8);
            vec2 d = cells(vec2(p.z * 17. + p.x * 9., p.y * 17.));
            float dots = (1. - smoothstep(.17, .23, d.x)) * (1. - smoothstep(.40, .46, p.z)) * smoothstep(.06, .12, p.y);
            color = mix(color, vec3(.035, .022, .016), mix(dots, ring, flank) * .93);
        } else if (kind > 1.5) {
            color *= .86 + .28 * strand;
        }
    } else if (kind < 3.5) {
        // Small scales on the flanks, broad belly plates, larger keeled ones on top.
        vec2 s = shingles(vec2((p.y + abs(p.x) * .8) * 24., -p.z * 24.), .74);
        float edge = 1. - smoothstep(.0, .16, s.x);
        color *= (.86 + .28 * s.y) * (1. - closeUp * .42 * edge);
        height = closeUp * smoothstep(.0, .3, s.x);
    } else if (kind < 4.5) {
        if (shell) {
            // Plates: one in the middle, six round it, twelve half plates at the edge, with dark seams; rays on the rim.
            vec2 g = p.xz / vec2(.40, .47);
            float a = atan(g.x, g.y) / 6.2831853, first = length(g), second = 9.;
            for (int j = 0; j < 4; j++) {
                float n = j < 2 ? 6. : 12., f = j < 2 ? 0. : .5, k = (floor(a * n - f) + float(j - (j / 2) * 2) + f) / n * 6.2831853;
                float d = length(g - (j < 2 ? .62 : 1.12) * vec2(sin(k), cos(k)));
                if (d < first) { second = first; first = d; } else second = min(second, d);
            }
            float dome = smoothstep(.236, .250, p.y), seam = smoothstep(.02, .075, second - first);
            color *= mix(p.y > .20 ? .82 + .30 * smoothstep(-.2, .5, sin(a * 6.2831853 * 26.)) : 1., (1.18 - .42 * smoothstep(.04, .34, first)) * mix(.42, 1., seam), dome);
            height = seam * dome;
        } else {
            // Soft pads on the skin.
            vec2 c = cells(vec2(p.z * 13. + p.x * 3., p.y * 13. + abs(p.x) * 11.));
            float pad = smoothstep(.05, .20, c.y);
            color = mix(color * 1.10, color * .95, pad);
            height = .5 * pad;
        }
    } else if (kind < 5.5) {
        // Soft overlapping feathers; long flight feathers are modelled.
        vec2 s = shingles(vec2(p.x * 13. + p.z * 5., (p.z * .55 - p.y) * 17.), .74);
        float edge = 1. - smoothstep(.0, .20, s.x);
        float barb = noise(vec2(p.x * 90. + p.z * 60., p.y * 22.));
        float loose = closeUp * (1. - smoothstep(.13, .17, abs(p.x)));
        color *= 1. + loose * (.09 * s.y - .03 - .11 * edge) + closeUp * .10 * (barb - .5);
        height = barb * .3;
    } else if (kind < 6.5) {
        // Crab shell: fine speckles and pores.
        float bump = noise(p.xz * 34.);
        color = mix(color, color * vec3(.72, .5, .4), smoothstep(.74, .86, bump) * .3);
        color *= 1. + .2 * smoothstep(.25, .4, p.y);
        height = .3 * bump;
    } else if (kind < 7.5) {
        color *= .92 + .16 * noise(p.zx * 20.);
    } else {
        // Snakes: x runs along the body, y around it with the back at the edges and the belly at 0.
        // A row of dark diamonds lies along the back.
        float back = (.2 - abs(p.y)) * 9. + abs(fract(p.x * 4.4) - .5) * 2.2;
        float patchy = step(abs(p.y), .201) * (1. - smoothstep(1.24, 1.30, back));
        color *= mix(vec3(1.), vec3(.32, .30, .42) * (1. + .30 * (1. - smoothstep(.88, .94, back))), patchy);
        vec2 s = shingles(vec2(p.y * 46., -p.x * 14.), .74);
        float edge = 1. - smoothstep(.0, .16, s.x);
        color *= (.86 + .28 * s.y) * (1. - closeUp * .45 * edge);
        height = closeUp * smoothstep(.0, .3, s.x);
    }
    return color;
}
// Bump the shading normal by the screen-space slope of the painted height.
vec3 coatNormal(vec3 normal, vec3 surface, float height, float amount, float facing) {
    vec3 sx = dFdx(surface), sy = dFdy(surface);
    vec3 r1 = cross(sy, normal), r2 = cross(normal, sx);
    float det = dot(sx, r1) * facing;
    vec3 grad = sign(det) * (dFdx(height) * r1 + dFdy(height) * r2);
    // No tilt where the height jumps within a pixel: it would sparkle.
    amount *= 1. - smoothstep(.15, .45, fwidth(height));
    return normalize(abs(det) * normal - amount * grad);
}

const float coatBump[9] = float[9](.0030, .0026, .0034, .0045, .0040, .0016, .0040, .0, .0040);
const float coatRim[9] = float[9](.42, .42, .3, 0., 0., .3, 0., 0., 0.);
const float coatGlint[9] = float[9](0., 0., 0., .16, .12, 0., .35, .3, .22);
