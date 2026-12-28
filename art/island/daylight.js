import { Color, MathUtils, Vector3 } from 'three';

const dawn = new Color(0xff9254), noon = new Color(0xffebc6), moon = new Color(0xb6d5ff);
const haze = new Color(0xff9871), mist = new Color(0x96d4eb), dusk = new Color(0x344c89);
const warm = new Color(1.13, .57, .41), clear = new Color(1, 1, 1), cool = new Color(.28, .49, .87);
const sky = new Color(0xaadaff);
// Fog and rain by night and by day. By night they are dark, like the sky above them.
const fogNight = new Color(0x3a5075), fogDay = new Color(0xcfe0dc), rainNight = new Color(0x2c4063), rainDay = new Color(0x536e87);
const wet = new Color();

// The clock comes from the game, including sleep, loading a save and the tide change.
// Reuse the one shadow map. The same direction and tint reach the sky and water.
export function daylight() {
    const direction = new Vector3(12, 15, 9).normalize();
    const tone = new Color();
    // x: daylight (0 night, 1 day), y: high sun, z: overcast. The sky picks its palette from these.
    const phase = new Vector3(1, 1, 0);
    // How much of the fog lies over the sea and the sky (mist.js).
    const veil = { value: 0 };
    // How bright flat ground is, 1 at a clear noon: for the marks that are painted on it without any light of their own.
    const ground = new Color(1, 1, 1);
    return {
        ground: { value: ground },
        direction: { value: direction },
        tone: { value: tone },
        phase: { value: phase },
        veil,
        // weather: 0 sunny, 1 cloudy, 2 rain, 3 storm, 4 fog, 5 heat
        // (WeatherSystem). Only light/fog tint changes here; gameplay
        // effects stay in the native engine.
        update(hour, sun, fill, fog, weather = 0) {
            const angle = (hour - 6.5) * Math.PI / 12;
            const altitude = Math.sin(angle);
            const day = MathUtils.smoothstep(altitude, -.21, .10);
            const high = MathUtils.smoothstep(altitude, 0, .68);
            phase.set(day, high, [0, .45, .75, 1, .6, 0][weather] ?? 0);
            // Keep grazing shadows inside the local shadow volume at dusk.
            direction.set(Math.cos(angle), .47 + .93 * Math.abs(altitude), .46 + .42 * high).normalize();
            sun.color.copy(moon).lerp(dawn, day).lerp(noon, high);
            // Android also applies the same translucent night tint as the overhead map.
            const dim = weather === 3 ? .55 : weather === 2 ? .72
                : weather === 1 || weather === 4 ? .85 : weather === 5 ? 1.08 : 1;
            // Daytime leans on the sun and a blue sky for shape; nights keep the old level.
            sun.intensity = (1.14 + day * 1.31 + high * .63) * dim;
            fill.intensity = (1.65 - day * .22 - high * .13) * (weather === 3 ? 1 - .2 * day : 1);
            fill.color.setHex(0xc5deff).lerp(sky, .83 * day);
            fog.color.copy(dusk).lerp(haze, day).lerp(mist, high);
            if (weather === 4) fog.color.lerp(wet.copy(fogNight).lerp(fogDay, day), .65 + .2 * (1 - day));
            if (weather === 2 || weather === 3) fog.color.lerp(wet.copy(rainNight).lerp(rainDay, day), .5 + .2 * (1 - day));
            veil.value = [0, 0, .8, .9, 1, 0][weather] ?? 0;
            tone.copy(cool).lerp(warm, day).lerp(clear, high);
            for (const [k, noon] of [['r', 3.151], ['g', 3.073], ['b', 2.765]])
                ground[k] = Math.min(1, (fill.color[k] * fill.intensity + sun.color[k] * sun.intensity * direction.y) / noon);
        },
    };
}
