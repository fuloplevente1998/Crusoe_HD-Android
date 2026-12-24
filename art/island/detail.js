// How finely an item or an animal is modelled at a given size on the screen.
// The rougher models of sculpt.js stay within about a pixel of the full one:
// 1 below 32 screen pixels to a world unit, 2 below 14. A model near the
// limit keeps what it has, so nothing flickers between two shapes.
const limits = [32, 14], slack = 1.12;

export function roughAt(pixels, now = 0) {
    let level = 0;
    for (const limit of limits) if (pixels < (now > level ? limit * slack : limit)) level++;
    return level;
}

// Screen pixels to a world unit at distance 1, for a picture this many pixels high.
export const unitPixels = (camera, height) => camera.projectionMatrix.elements[5] * height / 2;
