import * as T from 'three';

// Where the shadow map is drawn at every other picture only, Robinson has already left the
// place he had in it: his own shadow slid over him and back, thirty times a second. In such
// a picture he looks his shadow up from the pose in which it was drawn, bone by bone.
export function shadowTrail() {
    const aside = { value: 0 }, bones = { value: null }, head = { value: new T.Matrix4() }, was = new T.Matrix4();
    return {
        uniforms: { shadowAside: aside, shadowBones: bones, shadowHead: head },
        vertex(source) {
            return 'uniform float shadowAside; uniform highp sampler2D shadowBones; uniform mat4 shadowHead;\n' + source.replace('#include <shadowmap_vertex>', `
            #if defined(USE_SHADOWMAP) && NUM_DIR_LIGHT_SHADOWS > 0
                vec4 standsAt=worldPosition;
                if (shadowAside>.5) {
                #ifdef USE_SKINNING
                    int wide=textureSize(shadowBones,0).x;
                    worldPosition=vec4(0.);
                    for (int k=0; k<4; k++) {
                        int j=int(skinIndex[k])*4;
                        ivec2 at=ivec2(j%wide,j/wide);
                        worldPosition+=skinWeight[k]*(mat4(texelFetch(shadowBones,at,0),texelFetch(shadowBones,at+ivec2(1,0),0),
                            texelFetch(shadowBones,at+ivec2(2,0),0),texelFetch(shadowBones,at+ivec2(3,0),0))*skinVertex);
                    }
                #else
                    worldPosition=shadowHead*worldPosition;
                #endif
                }
            #endif
            #include <shadowmap_vertex>
            #if defined(USE_SHADOWMAP) && NUM_DIR_LIGHT_SHADOWS > 0
                worldPosition=standsAt;
            #endif`);
        },
        /** Before a picture. `fresh`: its shadows are drawn anew. `worn` hangs on the head bone. */
        before(fresh, worn) {
            aside.value = !fresh && bones.value ? 1 : 0;
            if (!aside.value) return;
            worn.updateWorldMatrix(true, false);
            head.value.copy(worn.matrixWorld).invert().premultiply(was);
        },
        /** After a picture with fresh shadows. */
        after({ boneTexture }, worn) {
            if (!boneTexture) return;
            const { data, width, height } = boneTexture.image;
            if (bones.value?.image.width !== width) {
                bones.value?.dispose();
                bones.value = new T.DataTexture(new Float32Array(data.length), width, height, T.RGBAFormat, T.FloatType);
            }
            bones.value.image.data.set(data);
            bones.value.needsUpdate = true;
            was.copy(worn.matrixWorld);
        },
    };
}
