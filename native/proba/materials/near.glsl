// The room he is in lies in front of all the island (hut-hide.js): drawn as a small one close to the
// eye it covers the same pixels. The depth picture for the corner shade keeps the true places.
#define NEARER 512.
void bringNear(inout highp vec4 there) {
#if !defined(VARIANT_DEPTH)
    highp vec3 eye = getWorldFromViewMatrix()[3].xyz;
    there.xyz = eye+(there.xyz-eye)/NEARER;
#endif
}
