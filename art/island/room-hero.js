// Robinson in a room (hut-room.js, cave-room.js): drawn with it in front of the island, in the light there is, and
// fainter where the camera has no other place to be. Outside he looks as before.
export function roomHero(hero, depths) {
    let opaque = [], spot = null;
    return {
        get spot() { return spot?.[0].color; },
        /** Again from time to time: he may have put something on. */
        take() {
            depths.take(hero);
            hero.traverse(({ isMesh, material }) => {
                // The spot under his feet is made for sand.
                if (isMesh && material.isMeshBasicMaterial && material.polygonOffset && !spot) { spot = [material, material.color.clone()]; material.color.setRGB(.22, .24, .32); }
                if (!isMesh || material.transparent || opaque.some(([m]) => m === material)) return;
                opaque.push([material, material.color?.clone(), material.opacity, material.alphaHash]);
                material.alphaHash = true;
                material.needsUpdate = true;
                material.userData.bare = opaque.at(-1)[1];
            });
        },
        tint(colour) { for (const [material, color] of opaque) if (color) material.color.copy(color).multiply(colour); },
        fade(seen) { hero.visible = seen > .04; for (const [material] of opaque) material.opacity = seen; },
        leave() {
            for (const [material, color, opacity, hashed] of opaque) {
                if (color) material.color.copy(color);
                delete material.userData.bare;
                material.opacity = opacity;
                material.alphaHash = hashed;
                material.needsUpdate = true;
            }
            opaque = [];
            if (spot) spot[0].color.copy(spot[1]);
            spot = null;
            hero.visible = true;
        },
    };
}
