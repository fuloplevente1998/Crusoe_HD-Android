// A value of the noise is one texel of a table: four hashes a call were a third of the ground's cost.
float noise(highp vec2 p) {
    highp vec2 i = floor(p), f = fract(p);
    f = f*f*(3.-2.*f);
    return textureLod(materialParams_table, (i+f+.5)/256., 0.).r;
}
