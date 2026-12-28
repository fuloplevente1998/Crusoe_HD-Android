// Written by tools/paint.mjs from the paint of the rooms (hut-paint.js). Do not change it here.
struct Inside { vec3 color; vec2 shine; float rise, edge; int made; };
vec3 linear(vec3 c) { return mix(c/12.92,pow((c+.055)/1.055,vec3(2.4)),step(vec3(.04045),c)); }
// Strands over and under each other, two by two: how light it is, how high, which strand.
vec3 plaited(vec2 q, vec2 wide) {
    vec2 cell=floor(q), f=q-cell-.5;
    float m=mod(cell.x+cell.y,4.), down=step(m,1.5);
    float beside=mix(f.y,f.x,down), along=mix(m-2.+f.x,m+f.y,down)+.5, strand=mix(cell.y+.3,cell.x+57.7,down);
    float bow=sin(1.5708*along), high=(1.-3.4*beside*beside)*(.45+.55*bow);
    float seen=1.-smoothstep(.20,.62,max(wide.x,wide.y)), own=hash1(vec2(strand,3.1));
    float split=noise(vec2(along*.7+strand*7.3,beside*11.))-.5;
    return vec3(mix(.80,.42+.66*high+.20*(own-.5)+.24*split,seen),high*seen,down);
}
// Timber from the forest and the beach, worked with an axe. q.x runs along it: cracks from
// drying, knots, and the flat cuts of the blade.
vec4 hewn(vec2 q, float closeUp, float cuts) {
    float bend=noise(q*vec2(.9,3.))-.5, line=q.y*13.+1.6*bend;
    float gap=abs(noise(vec2(q.x*.55,line))-.5), there=smoothstep(.46,.66,noise(vec2(q.x*.8+3.7,line*.6+5.)));
    float crack=(1.-smoothstep(.012,.050,gap))*there*mix(.45,1.,closeUp);
    vec2 cell=vec2(q.x*.95,q.y*3.4), id=floor(cell), from=(cell-id-.25-.5*vec2(hash1(id),hash1(id+7.3)))/vec2(.95,3.4);
    float size=.030+.030*hash1(id+2.9), far=length(from*vec2(.72,1.))/size, knot=step(.66,hash1(id+11.))*(1.-smoothstep(.75,1.15,far));
    float ring=.5+.5*sin(far*17.);
    // Each cut leaves a shallow scallop with a sharp far edge.
    float at=q.x*cuts+1.3*noise(q*vec2(1.7,5.))+2.4*noise(vec2(q.y*5.,4.)), cut=fract(at), scallop=cut*(1.-smoothstep(.86,1.,cut));
    return vec4(crack,knot*(.62+.38*ring),scallop,hash1(vec2(floor(at),3.)));
}

Inside hutOf(vec3 color, highp vec3 part, float kind) {
    vec4 diffuseColor=vec4(color,1.);
    vec3 spread=fwidth(part), partX=dFdx(part), partY=dFdy(part);

    float reach=length(fwidth(part));
    float closeUp=1.-smoothstep(.018,.075,reach), thread=1.-smoothstep(.005,.016,reach);
    float broad=noise(part.xy*4.7+part.z*3.1), fleck=noise(part.xy*37.+part.z*29.);
    vec2 shine=vec2(0.,20.);
    float rise=0., edge=0.;
    int made=int(kind+.5);
    if (made==13) {
        // Sawn boards and peeled logs: long, nearly straight fibres.
        float across=part.y*42.+part.z*42.+1.7*noise(vec2(part.x*.8,part.y*3.+part.z*3.));
        float fibre=noise(vec2(part.x*1.25,across)), fine=noise(vec2(part.x*3.4,across*2.9));
        float pore=smoothstep(.70,.90,noise(vec2(part.x*2.1,across*1.6+9.)))*closeUp;
        rise=.5*fibre+.3*fine-.7*pore;
        diffuseColor.rgb*=.93+.14*broad+closeUp*(.26*(fibre-.5)+.17*(fine-.5))-.20*pore;
        shine=vec2(.05,16.);
        // The floor: split with wedges, worn by feet, with sand trodden into the hollows.
        vec4 worked=hewn(part.xy+vec2(0.,part.z),closeUp,1.7);
        float dirt=smoothstep(.45,.80,noise(vec2(part.x*1.9,part.y*2.6)+31.)), scuff=noise(vec2(part.x*13.,part.y*31.));
        diffuseColor.rgb*=(.90+.14*worked.z+.10*(worked.w-.5))*(1.-.72*worked.x)*(1.-.48*worked.y);
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.30,.215,.135)*(.7+.6*scuff),.42*dirt);
        rise+=1.3*worked.z-2.6*worked.x+.8*worked.y+.6*dirt*scuff;
        shine=vec2(0.,16.);
    } else if (made==19) {
        vec3 weave=plaited(part.xy*24.,spread.xy*24.);
        diffuseColor.rgb*=1.12*weave.x;
        rise=1.2*weave.y;
    } else if (made==20) {
        // Logs of the walls and the roof: peeled by hand, with bark left on here and there.
        vec2 q=vec2(part.x,part.y+.8*part.z);
        vec4 worked=hewn(q,closeUp,2.6);
        float fibre=noise(vec2(q.x*1.6,q.y*46.)), fine=noise(vec2(q.x*4.3,q.y*130.));
        float skin=noise(vec2(q.x*1.3+7.,q.y*5.))+.34*(noise(vec2(q.x*7.,q.y*24.))-.5);
        float bark=smoothstep(.60,.66,skin), rim=smoothstep(.53,.60,skin)*(1.-bark);
        float scale=noise(vec2(q.x*9.,q.y*34.)), grey=smoothstep(.35,.80,noise(vec2(q.x*.6,q.y*3.+20.)));
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(dot(diffuseColor.rgb,vec3(.36,.46,.18)))*vec3(1.06,1.,.90),.50*grey);
        diffuseColor.rgb*=.78+.26*broad+.16*worked.z+.12*(worked.w-.5)+closeUp*(.34*(fibre-.5)+.24*(fine-.5));
        diffuseColor.rgb*=1.-.30*rim;
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.165,.100,.060)*(.55+1.15*scale),.86*bark);
        diffuseColor.rgb*=(1.-.74*worked.x)*(1.-.52*worked.y);
        rise=mix(.7*fibre+.4*fine+1.5*worked.z,1.7+2.2*scale,bark)-2.6*worked.x+1.2*worked.y;
    } else if (made==1) {
        // What he has made of it: split boards, branches, wood from the wreck.
        vec2 q=vec2(part.x,part.y*1.02+part.z*.86);
        vec4 worked=hewn(q,closeUp,4.2);
        float fibre=noise(vec2(q.x*2.1,q.y*36.+2.*broad)), fine=noise(vec2(q.x*5.,q.y*118.));
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(dot(diffuseColor.rgb,vec3(.36,.46,.18)))*vec3(1.05,1.,.90),.36*smoothstep(.4,.8,broad));
        diffuseColor.rgb*=.80+.24*broad+.13*worked.z+closeUp*(.38*(fibre-.5)+.24*(fine-.5));
        diffuseColor.rgb*=(1.-.66*worked.x)*(1.-.44*worked.y);
        rise=.7*fibre+.4*fine+1.2*worked.z-2.2*worked.x+.9*worked.y;
    } else if (made==15) {
        // Knot by knot, with a pixel's width of blending between two colours.
        vec2 at=(part.xy/vec2(1.1000,1.1300)*.5+.5)*vec2(48.0000,60.0000), wide=max(spread.xy/vec2(1.1000,1.1300)*.5*vec2(48.0000,60.0000),1e-4), edges=floor(at+.5);
        diffuseColor.rgb=linear(textureGrad(materialParams_picture,(edges+clamp((at-edges)/wide,-.5,.5))/vec2(48.0000,60.0000),partX.xy/vec2(1.1000,1.1300)*.5,partY.xy/vec2(1.1000,1.1300)*.5).rgb);
        float rib=sin(part.y*166.8), seen=1.-smoothstep(.006,.016,spread.y), row=hash1(vec2(floor(at.y),5.));
        diffuseColor.rgb*=.94+.08*broad+.07*(row-.5)+seen*(.10*rib+.16*(noise(vec2(part.x*150.,floor(at.y*3.)))-.5));
        rise=.9*rib*seen;
        // Used every day: a little faded and full of sand.
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.42,.32,.21),.16+.20*smoothstep(.4,.8,noise(part.xy*2.3+9.)));
        edge=.10;
    } else if (made==18) {
        // Thatch: straws that lie side by side down the roof.
        float lock=noise(vec2(part.x*1.6,part.y*15.)), hair=noise(vec2(part.x*3.6+lock,part.y*88.)), thin=1.-smoothstep(.006,.022,reach);
        float wisp=noise(vec2(part.x*2.3+lock*2.,part.y*37.+7.));
        // part.z runs up each course: at its lower edge the straws end where they like.
        float straw=.45*noise(vec2(part.y*13.,2.))+.35*noise(vec2(part.y*47.,5.))+.45*noise(vec2(part.y*131.,8.))*thin;
        if (part.z<.42*straw-.05) discard;
        diffuseColor.rgb*=.80+.28*lock+closeUp*.44*(wisp-.5)+thin*.46*(hair-.5);
        rise=(1.7*hair+1.1*wisp+.8*lock)*closeUp;
    } else if (made==1) {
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

if (made==2 && diffuseColor.b>diffuseColor.r) { diffuseColor.rgb=mix(diffuseColor.rgb,vec3(1.7,1.6,1.48)*dot(diffuseColor.rgb,vec3(.3,.5,.2)),.86); edge*=.4; }
    return Inside(diffuseColor.rgb,shine,rise,edge,made);
}
Inside tentOf(vec3 color, highp vec3 part, float kind) {
    vec4 diffuseColor=vec4(color,1.);
    vec3 spread=fwidth(part), partX=dFdx(part), partY=dFdy(part);

    float reach=length(fwidth(part));
    float closeUp=1.-smoothstep(.018,.075,reach), thread=1.-smoothstep(.005,.016,reach);
    float broad=noise(part.xy*4.7+part.z*3.1), fleck=noise(part.xy*37.+part.z*29.);
    vec2 shine=vec2(0.,20.);
    float rise=0., edge=0.;
    int made=int(kind+.5);
    if (made==13) {
        // Sawn boards and peeled logs: long, nearly straight fibres.
        float across=part.y*42.+part.z*42.+1.7*noise(vec2(part.x*.8,part.y*3.+part.z*3.));
        float fibre=noise(vec2(part.x*1.25,across)), fine=noise(vec2(part.x*3.4,across*2.9));
        float pore=smoothstep(.70,.90,noise(vec2(part.x*2.1,across*1.6+9.)))*closeUp;
        rise=.5*fibre+.3*fine-.7*pore;
        diffuseColor.rgb*=.93+.14*broad+closeUp*(.26*(fibre-.5)+.17*(fine-.5))-.20*pore;
        shine=vec2(.05,16.);
    } else if (made==19) {
        vec3 weave=plaited(part.xy*24.,spread.xy*24.);
        diffuseColor.rgb*=1.12*weave.x;
        rise=1.2*weave.y;
    } else if (made==14) {
        // The mat of plaited grass, some of its strands dyed: bound in red, with bands of teal.
        vec2 cell=(floor(part.xy*24.)+.5)/24., wide=spread.xy*24.;
        vec3 weave=plaited(part.xy*24.,wide);
        cell=mix(cell,part.xy,smoothstep(.5,1.2,max(wide.x,wide.y)));
        vec2 rim=vec2(0.9800,1.3100)-abs(cell);
        float end=1.31-abs(cell.y), zig=abs(end-.36-.17*abs(fract(cell.x*3.06)-.5)*2.), soft=.4*spread.y;
        float dyed=1.-smoothstep(.042-soft,.042+soft,zig);
        dyed=max(dyed,1.-smoothstep(.022-soft,.022+soft,abs(end-.17)));
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(0.0168,0.2423,0.2122),.92*dyed);
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(0.5395,0.0561,0.0252),1.-smoothstep(.062-soft,.062+soft,min(rim.x,rim.y)));
        diffuseColor.rgb*=1.16*weave.x*(.94+.10*broad);
        rise=1.3*weave.y;
    } else if (made==16) {
        // Sailcloth: smooth from afar, single threads close by. part.z is the height over the
        // floor: along it the cloth is dyed.
        float slub=noise(vec2(part.x*5.,part.y*120.))+noise(vec2(part.x*120.,part.y*5.))-1., near=1.-smoothstep(.0025,.0075,reach);
        float soft=max(.6*spread.z,.002), fold=noise(part.xy*1.3);
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(0.0168,0.2423,0.2122),1.-smoothstep(.20-soft,.20+soft,part.z));
        diffuseColor.rgb*=1.-.45*smoothstep(.020+soft,.010,abs(part.z-.235));
        // Folds from the sailmaker's bale, wrinkles where it is pulled, stains of rain and smoke.
        vec2 lay=part.xy+.05*vec2(noise(part.yx*1.7),noise(part.xy*1.7+5.)), to=abs(fract(lay/vec2(.93,1.18))-.5)*vec2(.93,1.18);
        float worn=.35+.65*noise(part.xy*2.1+11.), press=(max(1.-to.x/.030,0.)+.8*max(1.-to.y/.030,0.))*worn;
        vec2 pull=vec2(part.x*.94+part.y*.34,part.y*.94-part.x*.34);
        float wrinkle=smoothstep(.45,.95,noise(vec2(pull.x*1.1,pull.y*11.)))*smoothstep(.40,.75,noise(part.xy*.9+21.));
        wrinkle+=smoothstep(.45,.95,noise(vec2(pull.y*1.0+9.,pull.x*13.)))*smoothstep(.45,.80,noise(part.xy*1.1+61.));
        float crease=.8*press+.9*wrinkle;
        float stain=smoothstep(.56,.80,noise(part.xy*.9+40.)), tide=stain*(1.-stain)*4., damp=1.-smoothstep(.2,1.0+.5*fold,part.z);
        diffuseColor.rgb*=.955+.075*fold+.05*(noise(part.xy*4.7)-.5)+.15*slub*near;
        diffuseColor.rgb*=1.-.14*press-.10*wrinkle;
        diffuseColor.rgb*=mix(vec3(1.),vec3(.86,.78,.64),min(1.,.45*stain+.25*tide+.45*damp));
        rise=.35*slub*near+.5*fold+1.7*crease;
        edge=.06;
    } else if (made==17) {
        // Trodden sand, with the grains and crumbs of the shore.
        const mat2 askew=mat2(.8,.6,-.6,.8);
        vec4 coat=textureGrad(materialParams_picture,part.xy*.21,partX.xy*.21,partY.xy*.21);
        float more=textureGrad(materialParams_picture,askew*part.xy*.083,askew*partX.xy*.083,askew*partY.xy*.083).r-.52, crumbs=coat.a-.5;
        diffuseColor.rgb*=1.+.80*(coat.r-.52)+.42*more+.20*(fleck-.5)*closeUp;
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.18,.091,.044),.55*smoothstep(.08,.35,-crumbs)*closeUp);
        diffuseColor.rgb+=vec3(.25,.19,.11)*smoothstep(.12,.4,crumbs)*closeUp;
        rise=1.1*coat.r*closeUp;
    } else if (made==1) {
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

if (made==2 && diffuseColor.b>diffuseColor.r) { diffuseColor.rgb=mix(diffuseColor.rgb,vec3(1.7,1.6,1.48)*dot(diffuseColor.rgb,vec3(.3,.5,.2)),.86); edge*=.4; }
    return Inside(diffuseColor.rgb,shine,rise,edge,made);
}
