import { Color, MathUtils, Vector3 } from 'three';

const dawn = new Color(0xffaf79), noon = new Color(0xfff0d7), moon = new Color(0xb6d5ff);
const haze = new Color(0xffbd92), mist = new Color(0x8ddada), dusk = new Color(0x52779b);
const warm = new Color(1.05, .68, .47), clear = new Color(1, 1, 1), cool = new Color(.39, .63, .78);

// The clock comes from the game, including sleep, loading a save and the tide change.
// Reuse the one shadow map. The same direction and tint reach the sky and water.
export function daylight() {
    const direction = new Vector3(12, 15, 9).normalize();
    const tone = new Color();
    return {
        direction: { value: direction },
        tone: { value: tone },
        update(hour, sun, fill, fog) {
            const angle = (hour - 6.5) * Math.PI / 12;
            const altitude = Math.sin(angle);
            const day = MathUtils.smoothstep(altitude, -.21, .10);
            const high = MathUtils.smoothstep(altitude, 0, .68);
            // Keep grazing shadows inside the local shadow volume at dusk.
            direction.set(Math.cos(angle), .47 + .93 * Math.abs(altitude), .46).normalize();
            sun.color.copy(moon).lerp(dawn, day).lerp(noon, high);
            // Android also applies the same translucent night tint as the overhead map.
            sun.intensity = 1.14 + day * .92 + high * .48;
            fill.intensity = 1.65 + day * .06 + high * .07;
            fill.color.setHex(0xc5deff).lerp(clear, .64 * day);
            fog.color.copy(dusk).lerp(haze, day).lerp(mist, high);
            tone.copy(cool).lerp(warm, day).lerp(clear, high);
        },
    };
}
