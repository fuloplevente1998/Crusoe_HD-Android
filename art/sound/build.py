"""Builds the game's sound files: python3 build.py [name | loop_name | music_name ...]

Recordings listed in sources.json are downloaded once into clips/ (not kept in git).
Output: native/app/src/main/assets/sound. See README.md.
"""
import json
import os
import subprocess
import sys
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
os.chdir(HERE)
OUT = os.path.join(HERE, '../../native/app/src/main/assets/sound')
MIRROR = 'https://huggingface.co/datasets/Fhrozen/FSD50k/resolve/main/clips/{}/{}.wav'
JINGLES = {'quest': -24, 'craft': -27, 'story': -25, 'warn': -26, 'death': -25}
SCREEN = ('ui_tap', 'ui_open', 'ui_close', 'ui_no')


def fetch():
    os.makedirs('clips', exist_ok=True)
    for name, source in json.load(open('sources.json'))['clips'].items():
        path = f'clips/{name}.wav'
        if not os.path.exists(path):
            request = urllib.request.Request(MIRROR.format(source['split'], source['freesound']), headers={'User-Agent': 'claude-code'})
            with urllib.request.urlopen(request, timeout=60) as reply, open(path, 'wb') as file:
                file.write(reply.read())


def interface(name):
    """Dry little wooden taps instead of the old phone beep."""
    import numpy as np
    from dsp import fade
    from music import hz, kalimba, marimba
    if name == 'ui_tap':
        return fade(marimba(hz('E5'), .16) * .6 + marimba(hz('B5'), .16) * .3, .001, .08)
    notes = {'ui_open': ('C5', 'G5'), 'ui_close': ('G5', 'C5'), 'ui_no': ('E4', 'Eb4')}[name]
    out = np.zeros(int(.42 * 32000))
    for i, n in enumerate(notes):
        note = (marimba if name == 'ui_no' else kalimba)(hz(n), .3)
        at = int(i * .075 * 32000)
        out[at:at + len(note)] += note[:len(out) - at]
    return fade(out, .001, .1)


def pack():
    """All short sounds in one file: one decoder run on the phone instead of 150."""
    import glob
    import numpy as np
    from dsp import SR, load, save
    line, table, at = [], [], int(.4 * SR)
    for path in sorted(glob.glob('out/*.wav')):
        x = load(path)
        line.append(x)
        # SoundBoard finds the click and with it the exact place of every sound.
        table.append(f'{os.path.basename(path)[:-4].rsplit("_", 1)[0]} {at} {len(x)}\n')
        at += len(x) + int(.05 * SR)
    whole = np.zeros(at)
    whole[SR // 10] = .9
    for x, row in zip(line, table):
        start = int(row.split()[1])
        whole[start:start + len(x)] = x
    save(f'{OUT}/effects.ogg', whole, 3)
    with open(f'{OUT}/effects.txt', 'w') as file:
        file.writelines(table)


def main(wanted):
    import glob
    import music
    import recipes
    from dsp import level, save
    os.makedirs(OUT, exist_ok=True)
    os.makedirs('out', exist_ok=True)
    chosen = lambda name: not wanted or name in wanted

    def effect(name, takes):
        for old in glob.glob(f'out/{name}_[0-9].wav'):
            os.remove(old)
        for i, x in enumerate(takes):
            save(f'out/{name}_{i + 1}.wav', x)

    for name, (recipe, target) in recipes.SOUNDS.items():
        if chosen(name):
            made = recipe()
            effect(name, [level(x, target) for x in (made if isinstance(made, list) else [made])])
    for name in SCREEN:
        if chosen(name):
            effect(name, [level(interface(name), -32, .05)])
    for name, target in JINGLES.items():
        if chosen('jingle_' + name):
            effect('jingle_' + name, [level(music.jingle(name).mean(1), target)])
    for name, (recipe, target) in recipes.LOOPS.items():
        if chosen('loop_' + name):
            save(f'{OUT}/loop_{name}.ogg', level(recipe(), target, 3), 3)
    for name, piece in music.TRACKS.items():
        if chosen('music_' + name):
            save(f'{OUT}/music_{name}.ogg', level(piece(), -20, 6), 2)


if __name__ == '__main__':
    if sys.argv[1:] != ['pack']:
        fetch()
        main(set(sys.argv[1:]))
    pack()
