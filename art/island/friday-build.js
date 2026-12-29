import { shading, legs as strong, trunkOf } from './anatomy.js';
import { ball, limb } from './organic.js';

// Friday's build: the muscles of Robinson (anatomy.js) on a younger, leaner body. His shoulders are narrower, his chest
// is flatter and his arms are slimmer, and the furrows between the muscles are softer. The joints stay where his are.
const on = (bone, ...parts) => parts.map(part => ({ ...part, bone }));
// Stretches a part by k around c; `soft` weakens the furrows.
function fitted(part, k, c, soft) {
    const at = p => p.map((v, i) => c[i] + (v - c[i]) * k[i]), thick = (k[0] + k[2]) / 2;
    if (part.path) return { ...part, path: part.path.map(at), deep: part.deep * soft, ink: part.ink * soft };
    if (part.centre) return { ...part, centre: at(part.centre), radii: part.radii.map((v, i) => v * k[i]) };
    return { ...part, from: at(part.from), to: at(part.to), start: part.start * thick, end: part.end * thick, belly: part.belly?.map((v, i) => v * (k[i] ?? thick)) };
}
const moved = (part, x) => { const by = ([a, ...rest]) => [a + x, ...rest]; return part.path ? { ...part, path: part.path.map(by) } : part.centre ? { ...part, centre: by(part.centre) } : { ...part, from: by(part.from), to: by(part.to) }; };
const ARMS = [[.945, 1.08], [1.060, 1.10], [1.137, 1.12], [1.320, 1.11], [1.440, 1.04], [1.520, 1]];
export const trunk = trunkOf(ARMS).map(part => /Arm|Forearm/.test(part.bone) ? moved(fitted(part, [1, 1, 1], [0, 0, 0], .72), -.016)
    : fitted(part, part.bone === 'Hips' ? [.94, 1, .96] : [.93, 1, .91], [0, 0, 0], .74));
// Below the wrap his calves and knees show. The feet are his own.
export const legs = [...strong.filter(part => /Thigh|Shin/.test(part.bone)).map(part => fitted(part, [.93, 1, .93], [.180, 0, -.004], .72)),
    ...on('Foot',
        ball([.189, .130, -.006], [.049, .052, .055], .03),
        ball([.189, .057, -.062], [.047, .046, .048], .04),
        limb([.189, .084, -.02], [.193, .052, .110], .054, .040, .05),
        ball([.195, .047, .135], [.069, .035, .062], .03),
        ...[[.151, .040, .212, .027], [.183, .036, .219, .021], [.209, .034, .211, .0195], [.232, .033, .197, .018], [.252, .031, .178, .017]]
            .map(([x, y, z, r]) => limb([.193 + (x - .193) * .85, .044, .155], [.193 + (x - .193) * 1.12, y + .003, z + .006], r * 1.05, r * 1.10, .014)))];
export const depths = { trunk: shading(trunk), legs: shading(legs) };
