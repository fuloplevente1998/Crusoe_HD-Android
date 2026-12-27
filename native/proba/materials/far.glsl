// What changes so slowly that the corners of a leaf are enough: how much haze, shadow of a cloud and low mist
// lie over a place, and how close to the sun it is seen. Needs noise.glsl.
vec4 farOf(highp vec3 p, float haze) {
    highp vec3 ray = p-materialParams.eye, sun = materialParams.sunDir;
    highp float away = dot(ray,materialParams.ahead), density = materialParams.fog.w;
    highp float thick = density*max(0.,away-max(0.,density-.0165)*1450.);
    highp vec2 drift = (p.xz+sun.xz/max(sun.y,.3)*(30.-p.y))*.021+materialParams.seconds*vec2(.016,.007);
    float cloud = smoothstep(.50,.66,noise(drift)*.7+noise(drift*2.3+4.)*.3), high = materialParams.weather.w;
    float toSun = max(0.,.5+.5*dot(normalize(ray),sun));
    toSun *= toSun*toSun*toSun*toSun;
    float mist = (1.-exp(-max(0.,away-26.)*.011))*exp(-.10*max(p.y,0.));
    return vec4(haze*(1.-exp(-thick*thick)),cloud*high*(1.-materialParams.weather.y)*.85,mist*(.16+.12*(1.-high)+.05*materialParams.weather.x),toSun);
}
