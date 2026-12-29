"""What every game sound is made of. Clip names are the keys of sources.json."""
import numpy as np
from dsp import (SR, band, cut, denoise, fade, level, load, mix, onsets, pitch, steady, widen)

rng = np.random.default_rng(7)
SOUNDS = {}
LOOPS = {}
_cache = {}
CLIPS = 'clips'


def clip(name):
    if name not in _cache:
        _cache[name] = load(f'{CLIPS}/{name}.wav')
    return _cache[name]


def sound(name, target):
    """Registers a recipe that returns one take or a list of takes."""
    def add(recipe):
        SOUNDS[name] = (recipe, target)
        return recipe
    return add


def loop(name, target):
    def add(recipe):
        LOOPS[name] = (recipe, target)
        return recipe
    return add


def takes(name, times, length, low=90, high=11000, attack=.004, release=.06, clean=0.):
    x = clip(name)
    if clean:
        x = denoise(x, clean)
    return [fade(band(cut(x, t, t + length), low, high), attack, release) for t in times]


# ---- footsteps -------------------------------------------------------------
@sound('step_sand', -33)
def _():
    x = clip('steps_cornflour')
    return takes('steps_cornflour', onsets(x, 9, .4)[1:7], .3, 120, 6500, .02, .12)


@sound('step_grass', -34)
def _():
    x = band(clip('steps_grass'), 180)
    return takes('steps_grass', onsets(x, 9, .28)[1:7], .24, 220, 8500, .015, .1, .8)


@sound('step_leaves', -33)
def _():
    x = band(clip('steps_dry_leaves'), 250)
    return takes('steps_dry_leaves', onsets(x, 8, .4)[1:7], .34, 250, 9500, .02, .14, .7)


@sound('step_wood', -31)
def _():
    return takes('steps_plank', [.09, 1.4, 2.04, 4.06, 5.36], .24, 80, 6000, .004, .1, .8)


@sound('step_stone', -33)
def _():
    x = clip('steps_gravel')
    return takes('steps_gravel', onsets(x, 12, .35)[2:8], .2, 160, 8000, .008, .09)


@sound('step_water', -30)
def _():
    dip = [band(clip(f'paddle_{c}'), 250, 7000) for c in 'cdefg']
    drops = band(clip('steps_puddle'), 700, 9000)
    return [fade(mix((0, 1, fade(cut(dip[i], a, a + .34), .03, .2)), (.02, 1.2, fade(cut(drops, t, t + .3), .01, .15))), .02, .16)
            for i, a, t in ((0, .1, 3.09), (1, .28, 3.85), (2, .5, 4.57), (3, .05, 5.9), (4, .3, 3.85), (0, .35, 7.18))]


@sound('step_wade', -30)
def _():
    # His own step in the sea: the leg pushes the water aside, it splashes up and runs down again.
    spray = band(clip('splash'), 500, 8500)
    drops = band(clip('steps_puddle'), 900, 9000)
    made = []
    for c, a, b, t in (('c', .22, .05, 3.09), ('d', .30, .42, 3.85), ('e', .20, .74, 4.57), ('b', .36, 1.04, 5.9), ('a', .42, 1.34, 7.18), ('f', .18, .42, 3.09)):
        swirl = band(clip(f'paddle_{c}'), 130, 3200)
        made.append(fade(mix((0, 1, fade(cut(swirl, a, a + .46), .05, .22)),
                             (.015, .75, fade(cut(spray, b, b + .28), .006, .18)),
                             (.2, .8, fade(cut(drops, t, t + .26), .01, .15))), .008, .16))
    return made


# ---- hands and tools -------------------------------------------------------
@sound('pick_leaves', -27)
def _():
    x = band(clip('leaves_walk'), 250)
    return [fade(band(pitch(cut(denoise(x, .7), t, t + .42), r), 300, 10000), .03, .2)
            for t, r in ((2.88, 1.15), (3.55, 1.25), (4.36, 1.1))]


@sound('pick_wood', -26)
def _():
    k = band(clip('wood_knock'), 120, 5200)
    leaf = pitch(cut(band(clip('leaves_walk'), 400), 2.9, 3.2), 1.3)
    return [fade(mix((0, 1, pitch(cut(k, 0, .22), r)), (.07, .45, pitch(cut(k, 0, .2), r * 1.32)), (0, .8, fade(leaf, .03, .15))),
                 .002, .1) for r in (.8, .92, .7)]


@sound('pick_stone', -27)
def _():
    x = band(clip('steps_gravel'), 500, 9000)
    at = onsets(clip('steps_gravel'), 12, .35)
    return [fade(pitch(cut(x, at[i], at[i] + .24), r), .003, .1) for i, r in ((3, 1.35), (5, 1.5), (7, 1.25))]


@sound('pick_soft', -29)
def _():
    x = band(clip('cloth_rip'), 200, 4200)
    leaf = band(clip('leaves_walk'), 300, 6000)
    return [fade(mix((0, .25, fade(cut(x, 3.8 + o, 4.02 + o), .05, .1)), (.03, 1, fade(cut(leaf, 3.6 + o, 3.85 + o), .06, .15))),
                 .02, .1) for o in (0, .3, .6)]


@sound('chop', -23)
def _():
    return takes('axe', [.86, 2.76, 4.46, 6.06, 7.74, 9.4], .5, 90, 7500, .003, .25, 1)


@sound('wood_crack', -23)
def _():
    return [fade(band(cut(clip('wood_crack'), a, b), 80, 9000), .003, .2) for a, b in ((.03, .7), (.99, 1.55))]


@sound('saw', -25)
def _():
    return takes('handsaw', [1.46, 2.78, 3.9], .92, 160, 8500, .05, .15, .6)


@sound('hammer', -24)
def _():
    x = clip('hammer_nail')
    return [fade(band(cut(x, a, a + .85), 110, 7500), .003, .2) for a in (1.31, 8.23, 12.26)]


@sound('sew', -27)
def _():
    x = band(clip('cloth_rip'), 250, 6500)
    return [fade(mix((0, 1, fade(cut(x, .43, .8), .06, .12)), (.42, .8, fade(pitch(cut(x, 2.27, 2.6), 1.12), .05, .12)),
                     (.8, .9, fade(cut(x, 3.8, 4.15), .06, .15))), .02, .15)]


@sound('clay', -27)
def _():
    x = band(clip('chisel'), 180, 4200)
    return [fade(mix((0, 1, cut(x, 1.68, 2.3)), (.55, 1, cut(x, 3.9, 4.45)), (1.0, 1, cut(x, 6.88, 7.4))), .04, .2)]


@sound('build', -23)
def _():
    ax, nail = band(clip('axe'), 80, 6000), band(clip('hammer_nail'), 110, 6500)
    k = band(clip('wood_knock'), 80, 3800)
    return [fade(mix((0, 1, pitch(cut(k, 0, .4), .55)), (.3, .55, cut(nail, 1.31, 1.62)), (.56, .6, cut(nail, 1.65, 1.95)),
                     (.86, .7, cut(nail, 2.02, 2.4)), (1.25, 1.6, cut(ax, 4.46, 4.9))), .003, .2)]


@sound('put_down', -26)
def _():
    k = band(clip('wood_knock'), 70, 2600)
    sand = band(clip('steps_cornflour'), 120, 6000)
    at = onsets(clip('steps_cornflour'), 9, .4)
    return [fade(mix((0, 1, pitch(cut(k, 0, .35), r)), (.0, 1.4, fade(cut(sand, at[i], at[i] + .3), .01, .15))), .003, .15)
            for i, r in ((2, .5), (4, .58))]


@sound('fire_light', -26)
def _():
    x = band(clip('fire_wood'), 250, 11000)
    t = np.arange(int(1.5 * SR)) / SR
    whoof = band(rng.normal(0, 1, len(t)), 90, 700, 1) * np.minimum(1, t / .12) * np.exp(-t * 3.4)
    return [fade(mix((0, .16, whoof), (.05, 1.3, cut(x, 2.2, 3.7))), .02, .5)]


@sound('eat', -26)
def _():
    a, c = denoise(clip('eat_apple'), .8), denoise(clip('eat_carrot'), .7)
    return [fade(band(mix((0, 1, cut(a, .5, .86)), (.5, 1.6, cut(a, 3.15, 3.5)), (.95, 2, cut(a, 5.48, 5.8))), 120, 8500), .02, .12),
            fade(band(mix((0, 1, cut(c, .38, .7)), (.42, 1, cut(c, 1.06, 1.36)), (.85, .8, cut(c, 2.44, 2.8))), 120, 8500), .02, .12)]


@sound('drink', -27)
def _():
    x = denoise(clip('drink_gulp'), 1)
    return [fade(band(mix((0, 1, cut(x, 2.18, 2.66)), (.5, 1, cut(x, 5.95, 6.28))), 90, 6000), .02, .12),
            fade(band(mix((0, 1, cut(x, 5.95, 6.28)), (.42, 1.1, cut(x, 11.44, 11.75))), 90, 6000), .02, .12)]


@sound('rest', -30)
def _():
    return [fade(band(cut(denoise(clip('yawn'), .8), 7.15, 8.4), 110, 6000), .05, .3)]


@sound('hurt', -23)
def _():
    x = denoise(clip('grunts'), .8)
    return [fade(band(cut(x, a - .03, b + .12), 100, 8000), .006, .1)
            for a, b in ((2.83, 3.22), (3.76, 4.15), (4.71, 5.0), (6.13, 6.47), (11.62, 11.97))]


# ---- hunting, fishing, coconuts --------------------------------------------
@sound('bow', -24)
def _():
    a, b = clip('longbow'), clip('longbow_fly')
    return [fade(band(mix((0, 1, cut(a, .06, .4)), (.02, 1.4, cut(b, .02, .6))), 110, 9000), .002, .15)]


@sound('hit_target', -24)
def _():
    k, s = band(clip('wood_knock'), 70, 3000), band(clip('axe'), 200, 6000)
    return [fade(mix((0, 1, pitch(cut(k, 0, .3), .62)), (0, 1.8, cut(s, 2.76, 3.0))), .002, .1)]


@sound('hit_ground', -28)
def _():
    x = band(clip('steps_cornflour'), 90, 3800)
    at = onsets(clip('steps_cornflour'), 9, .4)
    return [fade(pitch(cut(x, at[i], at[i] + .25), .8), .003, .12) for i in (3, 6)]


@sound('throw', -28)
def _():
    return takes('twig_swish', [3.76, 4.77, 6.64], .3, 200, 8000, .03, .12)


@sound('coconut_hit', -24)
def _():
    k = band(clip('wood_knock'), 140, 4800)
    return [fade(pitch(cut(k, 0, .3), r), .002, .12) for r in (.95, 1.08)]


@sound('coconut_fall', -24)
def _():
    k = band(clip('wood_knock'), 70, 2600)
    leaf = band(clip('leaves_walk'), 300, 9000)
    return [fade(mix((0, 1.2, fade(cut(leaf, 4.36, 4.7), .03, .2)), (.42, 1, pitch(cut(k, 0, .5), .5)), (.62, .35, pitch(cut(k, 0, .4), .62))),
                 .01, .2)]


@sound('cast', -27)
def _():
    return [fade(mix((0, .35, fade(cut(clip('twig_swish'), 3.76, 4.06), .03, .12)), (.42, 1, cut(band(clip('drop_small'), 200), .05, .6))), .01, .2)]


@sound('fish_bite', -26)
def _():
    x = band(clip('drop_two'), 200)
    return [fade(mix((0, 1, cut(x, .05, .4)), (.22, .9, pitch(cut(x, .05, .4), 1.2))), .003, .15)]


@sound('fish_catch', -24)
def _():
    return [fade(band(cut(clip('drop_big'), .86, 1.7), 120), .005, .3)]


@sound('net', -25)
def _():
    return [fade(band(clip('paddle_a'), 120), .02, .3)]


# ---- water travel ----------------------------------------------------------
@sound('paddle', -27)
def _():
    return [fade(band(clip(f'paddle_{c}'), 130, 9500), .03, .3) for c in 'abcdefg']


@sound('splash', -23)
def _():
    return [fade(band(cut(clip('splash'), .06, 1.25), 110), .004, .45)]


# ---- animals ---------------------------------------------------------------
@sound('gull', -27)
def _():
    x, y = clip('gull_long'), denoise(clip('gulls'), 1.3)
    return [fade(band(cut(x, 0, 1.45), 700, 11000), .02, .15), fade(band(cut(x, 1.6, 3.2), 700, 11000), .05, .2),
            fade(band(cut(y, 5.1, 6.6), 900, 11000), .08, .25), fade(band(cut(x, .75, 1.45), 700, 11000), .04, .12)]


@sound('parrot', -27)
def _():
    x = denoise(clip('lovebird'), .4)
    return [fade(band(pitch(cut(x, a, b), r), 700, 12000), .01, .1) for a, b, r in ((.04, .9, .96), (.6, 1.8, .92))]


@sound('pelican', -28)
def _():
    x = pitch(denoise(clip('goose'), .8), .62)
    return [fade(band(cut(x, .18, 1.0), 140, 5000), .02, .15)]


@sound('jaguar', -23)
def _():
    x = denoise(clip('lion_play'), .7)
    return [fade(band(cut(x, a, b), 70, 7500), .06, .3) for a, b in ((4.8, 5.85), (12.55, 13.3), (14.4, 15.4))] + [
        fade(band(cut(clip('lion_growl'), 3.4, 4.6), 60, 7000), .06, .35)]


@sound('alligator', -24)
def _():
    x = pitch(denoise(clip('deep_growl'), 1), .78)
    hiss = band(clip('snake_hiss'), 500, 5000)
    return [fade(band(mix((0, 1, cut(x, a, b)), (.1, .12, cut(hiss, 7.9, 8.8))), 60, 4500), .08, .4) for a, b in ((5.1, 7.0), (9.65, 11.5))]


@sound('peccary', -25)
def _():
    return [fade(band(clip('pig_snort_a'), 110, 8000), .01, .08), fade(band(clip('pig_snort_b'), 110, 8000), .02, .08),
            fade(band(mix((0, 1, clip('pig_snort_c')), (.42, .8, pitch(clip('pig_snort_c'), 1.12))), 110, 8000), .01, .1)]


@sound('porcupine', -28)
def _():
    r = band(clip('shaker_rattle'), 1200, 11000)
    s = pitch(band(clip('pig_snort_b'), 250, 7000), 1.7)
    return [fade(mix((0, .5, s), (.2, 1, fade(cut(r, .1, .75), .05, .2))), .02, .1),
            fade(mix((0, 1, fade(cut(r, 2.3, 3.1), .08, .3)), (.3, .4, s)), .02, .1)]


@sound('snake', -26)
def _():
    x, y = band(clip('snake_hiss'), 900, 12000), band(clip('long_hiss'), 900, 13000)
    return [fade(cut(x, 4.75, 5.95), .07, .25), fade(cut(y, .7, 1.7), .12, .35), fade(cut(y, 3.3, 4.4), .1, .4)]


@sound('boa', -26)
def _():
    x = band(pitch(clip('long_hiss'), .7), 350, 7500)
    return [fade(cut(x, 1.0, 2.9), .25, .7), fade(cut(x, 4.7, 6.4), .2, .7)]


@sound('crab', -30)
def _():
    x = band(clip('shell_crunch'), 900, 11000)
    return [fade(mix(*[(t, g, pitch(cut(x, .19, .27), r)) for t, g, r in s]), .002, .05)
            for s in (((0, .8, 1.3), (.09, 1, 1.5), (.2, .7, 1.35), (.27, .9, 1.6)), ((0, 1, 1.5), (.07, .7, 1.3), (.14, .9, 1.6)))]


@sound('goat', -26)
def _():
    x = denoise(clip('goat'), 1)
    return [fade(band(cut(x, a, b), 200, 9000), .03, .15) for a, b in ((.44, 1.6), (3.24, 4.3), (5.75, 6.7))]


@sound('turtle', -32)
def _():
    x = band(pitch(clip('snake_hiss'), .85), 500, 4500)
    return [fade(cut(x, 9.2 / .85, 9.2 / .85 + .8), .2, .35)]


@sound('flutter', -29)
def _():
    return [fade(band(cut(clip('birds_take_off'), .2, 2.0), 200, 9000), .05, .7)]


# ---- voices of the island, placed by the game ------------------------------
@sound('call_bird', -31)
def _():
    x, s, b = denoise(clip('exotic_birds'), .8), denoise(clip('sparrow'), 1), denoise(clip('song_bird'), 1.2)
    return [fade(band(cut(x, 2.75, 3.4), 900), .03, .12), fade(band(pitch(cut(x, .25, 1.0), .86), 900), .04, .12),
            fade(band(cut(s, .1, 2.2), 1500), .04, .2), fade(band(pitch(cut(s, .1, 1.3), .7), 1200), .04, .2),
            fade(band(cut(b, .1, 2.6), 1000), .05, .3), fade(band(cut(b, 5, 6.7), 1000), .05, .3)]


@sound('call_howler', -32)
def _():
    return [fade(band(cut(denoise(clip('howler_monkeys'), 1), .1, 3.6), 120, 5000), .5, 1)]


@sound('call_frog', -30)
def _():
    x = band(clip('frog'), 250, 8000)
    return [fade(pitch(cut(x, .64, .95), r), .01, .06) for r in (.85, 1, 1.12)]


# ---- weather ---------------------------------------------------------------
@sound('thunder_near', -18)
def _():
    return [fade(band(cut(clip('thunder_close'), 3.3, 13), 45, 9000), .03, 4),
            fade(band(cut(clip('thunder_strike'), 1.2, 10), 45, 9000), .02, 4)]


@sound('thunder_far', -25)
def _():
    return [fade(band(cut(clip('thunder_distant'), .6, 7.5), 45, 2200), .3, 3),
            fade(band(cut(clip('thunder_mountain'), .2, 9), 45, 1500), .4, 4)]


# ---- background loops ------------------------------------------------------
def seamless(x, seam=1.5):
    n = int(seam * SR)
    w = np.sin(np.linspace(0, np.pi / 2, n))
    y = x[:-n].copy()
    y[:n] = x[:n] * w + x[-n:] * w[::-1]
    return y


def around(x, share=.55):
    """Stereo from a mono field recording: each side adds another moment of it."""
    n = len(x)
    return np.stack([x + share * np.roll(x, n // 3), x + share * np.roll(x, -n // 3)], 1) / np.sqrt(1 + share ** 2)


@loop('sea', -31)
def _():
    return around(seamless(band(clip('waves_calm'), 110, 9000)))


@loop('surf', -28)
def _():
    return around(seamless(band(cut(clip('waves_far'), 1, 26), 70, 7000)))


@loop('jungle', -35)
def _():
    # Only the insects of the recording: someone may be talking far behind them.
    x = steady(band(denoise(clip('rainforest'), .55, 10, .25), 2600, 10000, 5), 1.5, .5)
    base = mix((0, 1, fade(cut(x, 12.2, 23.8), 1, 1)), (10.6, 1, fade(cut(x, .1, 7.7), 1, 1)))
    leaves = steady(band(clip('leaves_wind'), 300, 6000), 1, .7)
    leaves = np.tile(seamless(leaves, 1.5), 2)[:len(base)]
    base = base / np.std(base) + leaves / np.std(leaves) * .55
    birds = band(clip('aviary'), 1400, 9000)
    birds = birds / np.std(birds) * 9
    birds = np.tile(seamless(birds, .8), 5)[:len(base)] * np.interp(np.arange(len(base)) / SR, [0, 4, 7, 11, 14, 18], [.02, .14, .03, .16, .05, .02])
    return around(seamless(base + birds * .5))


@loop('meadow', -34)
def _():
    n = 22 * SR
    leaves = steady(band(clip('leaves_wind'), 500, 8000), .8, .8)
    leaves = np.tile(seamless(leaves, 1.5), 2)[:n]
    a, b = band(denoise(clip('park_birds'), .8), 1500, 11000), band(denoise(clip('song_bird'), 1), 1200, 11000)
    birds = mix((0, 1, fade(cut(a, .8, 7.6), .5, .5)), (6.8, 1, fade(cut(b, .1, 3), .2, .4)), (10.5, .9, fade(cut(b, 4.8, 7), .2, .4)),
                (13.5, .8, fade(cut(a, 1.5, 7.4), .4, .4)))
    birds = np.pad(birds, (0, max(0, n - len(birds))))[:n]
    return around(seamless(leaves / np.std(leaves) * .16 + birds / np.std(birds)), .4)


@loop('night', -36)
def _():
    a = steady(band(clip('cicadas_frogs'), 500, 9500), 1, .5)
    b = steady(band(denoise(clip('night_chorus'), .8, 10, .2), 700, 9500), 1, .5)
    n = min(18 * SR, len(b))
    a = np.tile(seamless(cut(a, .3, 12.3), 1), 3)[:n]
    a, b = a / np.std(a), b[:n] / np.std(b[:n])
    return around(seamless(a * .5 + b * .9), .7)


@loop('wind', -32)
def _():
    x, y = band(clip('leaves_wind'), 170, 9000), band(clip('canyon_wind'), 170, 8000)
    n = min(len(x), len(y) * 2 - SR * 4)
    y = np.tile(seamless(y, 1.5), 2)[:n]
    return around(seamless(x[:n] / np.std(x) + .7 * y / np.std(y)))


@loop('rain', -30)
def _():
    return around(seamless(steady(band(cut(clip('rain_woods'), .5, 20), 220, 12000), 1, .6)))


@loop('downpour', -26)
def _():
    a = steady(band(cut(clip('rain_steady'), .2, 11.3), 180, 12000), 1, .7)
    b = steady(band(cut(clip('rain_brazil'), .2, 11.3), 180, 12000), 1, .7)
    return around(seamless(a / np.std(a) + .6 * b / np.std(b)))


@loop('stream', -31)
def _():
    return around(seamless(band(cut(clip('stream'), .3, 14), 260, 10000)))


@loop('fire', -31)
def _():
    x, y = band(clip('camp_fire'), 160, 13000), band(clip('fire_wood'), 900, 13000)
    n = min(len(x), 11 * SR)
    pops = np.clip(y[SR:SR + n] / np.percentile(np.abs(y), 99.9), -1, 1)
    return around(seamless(x[:n] / np.std(x) * .1 + pops * .65), .5)
