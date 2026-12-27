// March the reflected ray through the depth of this picture, take the colour from the one before
// (glint.js). Alpha fades at the rim of the picture and where the ray leaves what the camera saw.
highp float depthAt(highp vec2 uv) {
    highp float d = textureLod(sampler0_structure,uvToRenderTargetUV(uv),0.).r;
    highp mat4 p = getViewFromClipMatrix();
    return -(d*p[2].z+p[3].z)/max(d*p[2].w+p[3].w,1./16777216.);
}
vec4 mirrorTrace(highp vec3 p, highp vec3 r, float jitter) {
    if (materialParams.mirrorReady < .5) return vec4(0.);
    highp vec4 from = materialParams.mirrorNow*vec4(p,1.), along = materialParams.mirrorNow*vec4(r,0.);
    highp float t = .12+.2*jitter, before = 0.;
    for (int i = 0; i < 18; i++) {
        highp vec4 c = from+along*t;
        highp vec2 uv = c.xy/c.w*.5+.5;
        if (c.w <= 0. || abs(uv.x-.5) > .5 || abs(uv.y-.5) > .5) break;
        highp float gap = c.w-depthAt(uv), thick = .5+.7*(t-before);
        if (gap > .03+.0015*c.w && gap < thick) {
            float sure = 1.-smoothstep(.45*thick,thick,gap);
            highp float lo = before, hi = t;
            for (int k = 0; k < 4; k++) {
                highp float m = .5*(lo+hi);
                c = from+along*m;
                if (c.w > depthAt(c.xy/c.w*.5+.5)) hi = m; else lo = m;
            }
            c = materialParams.mirrorLast*vec4(p+r*hi,1.);
            uv = c.xy/c.w*.5+.5;
            vec2 rim = smoothstep(vec2(.5),vec2(.4),abs(uv-.5));
            // The picture is a finished one: back to light, without the colours the grade adds again.
            vec3 seen = pow(textureLod(materialParams_mirror,uvToRenderTargetUV(uv),0.).rgb,vec3(2.2))/1.26;
            return vec4(mix(vec3(dot(seen,vec3(.2126,.7152,.0722))),seen,.82),rim.x*rim.y*sure);
        }
        before = t;
        t = t*1.24+.16;
    }
    return vec4(0.);
}
