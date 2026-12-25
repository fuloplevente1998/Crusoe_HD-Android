"""Original music for the game: composed and synthesised here, no samples used."""
import numpy as np
from dsp import SR, band, fade

rng = np.random.default_rng(1719)
STEPS = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


def hz(name):
    """'A4', 'F#3', 'Bb3' to hertz."""
    n = STEPS[name[0]] + name.count('#') - name[1:].count('b')
    return 440 * 2 ** ((n + 12 * int(name[-1]) - 57) / 12)


def pluck(f, seconds, bright=.5, body=(110, 220)):
    """Plucked nylon string (Karplus-Strong) with a small wooden body."""
    f *= 2 ** (rng.normal(0, 2.5) / 1200)
    period = SR / f - .5
    n = int(period)
    frac = period - n
    total = int(seconds * SR)
    burst = band(rng.uniform(-1, 1, n + 8), 0, 900 + 5200 * bright, 1)[:n]
    place = max(1, int(n * .18))
    burst = burst - np.roll(burst, place) * .8
    burst -= burst.mean()
    y = np.zeros(total + n + 1)
    y[1:n + 1] = burst
    keep = .5 ** (1 / (f * (1.9 - .0011 * min(f, 1100))))
    # One period at a time: every block only needs the block before it.
    start = n + 1
    while start < len(y):
        end = min(len(y), start + n - 1)
        a = y[start - n:end - n]
        b = y[start - n - 1:end - n - 1]
        y[start:end] = keep * ((1 - frac) * a + frac * b) * .5 + keep * .5 * (
            (1 - frac) * b + frac * np.concatenate([[y[max(0, start - n - 2)]], b[:-1]]))
        start = end
    y = y[1:total + 1]
    y = y + band(y, body[0], body[1], 1) * .5
    return fade(y / (np.abs(y).max() + 1e-9), .001, .12)


def marimba(f, seconds):
    t = np.arange(int(seconds * SR)) / SR
    y = np.sin(2 * np.pi * f * t) * np.exp(-t * (2.2 + f / 330))
    y += .28 * np.sin(2 * np.pi * f * 3.93 * t + .4) * np.exp(-t * (11 + f / 90))
    y += .1 * np.sin(2 * np.pi * f * 9.2 * t) * np.exp(-t * 42)
    knock = band(rng.normal(0, 1, len(t)), 500, 2400, 1) * np.exp(-t * 170)
    return fade(y + knock * .12, .0015, .05)


def kalimba(f, seconds):
    t = np.arange(int(seconds * SR)) / SR
    y = np.sin(2 * np.pi * f * t) * np.exp(-t * (1.5 + f / 500))
    y += .16 * np.sin(2 * np.pi * f * 5.4 * t) * np.exp(-t * 16)
    y += .09 * np.sin(2 * np.pi * f * 2.0 * t) * np.exp(-t * 5)
    tick = band(rng.normal(0, 1, len(t)), 1200, 5200, 1) * np.exp(-t * 260)
    return fade(y + tick * .09, .001, .05)


def flute(f, seconds):
    """Breathy bamboo flute with a late, gentle vibrato."""
    n = int((seconds + .16) * SR)
    t = np.arange(n) / SR
    wobble = .0045 * np.clip((t - .28) / .5, 0, 1) * np.sin(2 * np.pi * 4.9 * t + rng.uniform(0, 6))
    scoop = -.018 * np.exp(-t * 26)
    phase = 2 * np.pi * np.cumsum(f * (1 + wobble + scoop)) / SR
    env = np.minimum(1, t / .075) * (1 - .12 * np.clip(t / max(seconds, .1), 0, 1))
    env *= np.clip((seconds + .14 - t) / .14, 0, 1) ** 1.5
    y = np.sin(phase) + .2 * np.sin(2 * phase + .5) + .07 * np.sin(3 * phase)
    air = band(rng.normal(0, 1, n), f * .9, f * 3.2, 1)
    chiff = band(rng.normal(0, 1, n), 900, 5200, 1) * np.exp(-t * 30)
    return (y + air * .16 + chiff * .22) * env * .7


def pad(f, seconds):
    n = int((seconds + 1.6) * SR)
    t = np.arange(n) / SR
    y = sum(np.sin(2 * np.pi * f * (1 + c / 1200) * t + rng.uniform(0, 6)) * a
            for c, a in ((-4, 1), (3.5, 1), (1200 * .001, .6)))
    y += .22 * np.sin(4 * np.pi * f * t + 1)
    env = np.minimum(1, t / 1.4) * np.clip((seconds + 1.6 - t) / 1.8, 0, 1)
    return y * env * .3


def drum(f, seconds=.6, slap=.3):
    t = np.arange(int(seconds * SR)) / SR
    phase = 2 * np.pi * np.cumsum(f * (1 + .55 * np.exp(-t * 38))) / SR
    y = np.sin(phase) * np.exp(-t * 9) + slap * band(rng.normal(0, 1, len(t)), 350, 2600, 1) * np.exp(-t * 60)
    return fade(y, .001, .05)


def shaker(seconds=.12):
    t = np.arange(int(seconds * SR)) / SR
    return band(rng.normal(0, 1, len(t)), 4200, 11000, 2) * np.minimum(1, t / .02) * np.exp(-t * 34)


def surf(seconds):
    """A quiet wave that opens and closes the pieces."""
    t = np.arange(int(seconds * SR)) / SR
    env = np.sin(np.pi * np.clip(t / seconds, 0, 1)) ** 2
    return band(rng.normal(0, 1, len(t)), 250, 2600, 1) * env


class Piece:
    def __init__(self, bpm, seconds, swing=0):
        self.beat = 60 / bpm
        self.swing = swing
        self.dry = np.zeros((int((seconds + 4) * SR), 2))
        self.wet = np.zeros((int((seconds + 4) * SR), 2))

    def add(self, beat, clip, gain=.3, pan=0., room=.25, loose=.007):
        if self.swing and abs(beat * 2 % 2 - 1) < .01:
            beat += self.swing
        i = max(0, int((beat * self.beat + rng.normal(0, loose)) * SR))
        clip = clip[:max(0, len(self.dry) - i)]
        sides = np.array([np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)]) * gain
        self.dry[i:i + len(clip)] += clip[:, None] * sides
        self.wet[i:i + len(clip)] += clip[:, None] * sides * room

    def line(self, start, text, voice, gain, pan=0., room=.3, legato=.95):
        """'E5:1 G5:.5 -:.5' - a melody; '-' is a rest, '!' accents a note."""
        at = start
        for part in text.split():
            name, length = part.split(':')
            length = float(length)
            if name != '-':
                accent = 1.18 if name.endswith('!') else 1
                sounding = voice(hz(name.rstrip('!')), max(.12, length * self.beat * legato))
                self.add(at, sounding, gain * accent * rng.uniform(.9, 1.06), pan, room)
            at += length
        return at

    def render(self, seconds, tail=2.6, brightness=4200):
        n = int(tail * SR)
        t = np.arange(n) / SR
        out = self.dry.copy()
        size = len(out) + n
        for c in range(2):
            ir = band(rng.normal(0, 1, n), 180, brightness, 1) * np.exp(-t * 6.9 / tail) * np.minimum(1, t / .012)
            ir /= np.sqrt((ir ** 2).sum())
            out[:, c] += np.fft.irfft(np.fft.rfft(self.wet[:, c], size) * np.fft.rfft(ir, size), size)[:len(out)]
        out = band(out, 45, 0, 1)[:int(seconds * SR)]
        out = fade(out, .02, 2.2)
        out *= .5 / np.abs(out).max() ** .0 / (np.percentile(np.abs(out), 99.9) + 1e-9)
        return np.tanh(out * 1.05) * .92


CHORDS = {
    'C': 'C3 G3 C4 E4 G4', 'G': 'G2 D3 G3 B3 D4', 'Am': 'A2 E3 A3 C4 E4', 'F': 'F2 C3 F3 A3 C4',
    'Dm': 'D3 A3 D4 F4 A4', 'Em': 'E2 B2 G3 B3 E4', 'Fmaj': 'F2 C3 A3 C4 E4', 'Cadd': 'C3 G3 D4 E4 G4',
    'D': 'D3 A3 D4 F#4 A4', 'Bm': 'B2 F#3 B3 D4 F#4', 'Gadd': 'G2 D3 A3 B3 D4', 'Asus': 'A2 E3 A3 D4 E4',
    'Dm7': 'D3 A3 C4 F4 A4', 'Gdor': 'G2 D3 G3 B3 F4', 'Am7': 'A2 E3 G3 C4 E4', 'Bb': 'A#2 F3 A#3 D4 F4',
}
ROLL = [0, 2, 3, 4, 3, 2, 3, 4]


def guitar(p, bar, chord, gain=.2, pattern=ROLL, beats=4, bright=.42, pan=-.18):
    notes = CHORDS[chord].split()
    step = beats / len(pattern)
    for i, k in enumerate(pattern):
        if k is None:
            continue
        strength = 1.12 if i == 0 else rng.uniform(.74, .92)
        p.add(bar * beats + i * step, pluck(hz(notes[k]), 2.1 if k else 2.9, bright), gain * strength, pan + .07 * k, .22)


def island_theme():
    """Title and homecoming: the main tune in full."""
    seconds = 70
    p = Piece(80, seconds)
    bars = 'Cadd Am F G Cadd Am F G Am Em F C Dm F G G Cadd Am F C'.split()
    p.add(0, surf(7), .035, 0, 0)
    for i, c in enumerate(bars):
        guitar(p, i, c, .21 if i < 18 else .16)
    p.add(80, pluck(hz('C3'), 5, .3), .25)
    p.add(80.12, pluck(hz('G3'), 5, .3), .2)
    p.add(80.24, pluck(hz('E4'), 5, .3), .2)
    tune = ('G4:1 A4:.5 C5:1.5 E5:1 D5:.5 C5:.5 A4:2.5 -:.5 A4:1 C5:.5 D5:1.5 C5:1 D5:3 -:1 '
            'G4:1 A4:.5 C5:1.5 E5:1 G5:.5 E5:.5 D5:1 C5:1.5 -:.5 A4:1 C5:.5 E5:1.5 D5:.5 C5:.5 C5:0.5 D5:2.5 -:1')
    p.line(8, tune, flute, .17, .22, .5)
    p.line(40, 'C5:1.5 B4:.5 C5:1 E5:1 G5:1.5 E5:.5 B4:2 A4:1.5 C5:.5 F5:1 E5:1 E5:3 -:1 '
               'F5:1.5 E5:.5 D5:1 A4:1 C5:1.5 A4:.5 C5:1 A4:1 D5:3 -:1 G4:1 B4:1 D5:1 -:1', flute, .17, .22, .5)
    p.line(64, 'G5:1 E5:.5 C5:1.5 E5:1 D5:.5 C5:.5 A4:2 -:1 A4:1 C5:.5 D5:1.5 E5:1 C5:4', marimba, .22, .3, .4, 2.5)
    for i in range(6, 20):
        p.add(i * 4, pad(hz(CHORDS[bars[i]].split()[2]), 3.2), .055, -.4, .5)
        p.add(i * 4, pad(hz(CHORDS[bars[i]].split()[3]), 3.2), .05, .4, .5)
    for i in range(10, 18):
        for k in range(8):
            p.add(i * 4 + k * .5, shaker(), .02 if k % 2 else .034, .45, .1)
        p.add(i * 4, drum(82, .7, .12), .13, 0, .2)
        p.add(i * 4 + 2.5, drum(110, .5, .16), .075, -.1, .2)
    return p.render(seconds)


def morning():
    """Daylight on the beach: light, playful, plenty of air."""
    seconds = 64
    p = Piece(92, seconds, .04)
    bars = 'C F C G Am F C G F C Dm G C F C F C G C C C'.split()
    skip = [0, 3, 2, 4, 1, 3, 2, 4]
    for i, c in enumerate(bars):
        guitar(p, i, c, .17, skip, 4, .55, -.22)
    p.line(8, 'E5:.5 G5:.5 E5:.5 C5:.5 D5:1 G4:1 A4:.5 C5:.5 D5:.5 C5:.5 G4:2 '
              'E5:.5 G5:.5 A5:.5 G5:.5 E5:1 C5:1 D5:.5 E5:.5 D5:.5 B4:.5 C5:2', marimba, .25, .26, .35, 2.2)
    p.line(24, 'A4:.5 C5:.5 F5:1 E5:.5 C5:.5 A4:1 G4:.5 C5:.5 E5:1 D5:2', marimba, .24, .26, .35, 2.2)
    p.line(32, 'C5:2 A4:1 C5:1 G5:3 -:1 F5:1.5 E5:.5 D5:1 A4:1 D5:3 -:1', flute, .15, -.1, .5)
    p.line(48, 'E5:.5 G5:.5 E5:.5 C5:.5 D5:1 G4:1 A4:.5 C5:.5 D5:.5 C5:.5 G4:2 '
               'A4:.5 C5:.5 F5:.5 E5:.5 D5:1 C5:1 E5:.5 D5:.5 C5:.5 D5:.5 E5:2 '
               'G5:.5 E5:.5 D5:.5 C5:.5 D5:1 B4:1 C5:4', marimba, .25, .26, .35, 2.2)
    p.line(64, 'G4:2 C5:2 E5:4', flute, .11, -.2, .6)
    for i in range(8, 18):
        for k in range(8):
            p.add(i * 4 + k * .5, shaker(), .018 if k % 2 else .03, .5, .1)
        p.add(i * 4, drum(92, .6, .1), .11, 0, .2)
        p.add(i * 4 + 1.5, drum(138, .4, .2), .05, .1, .2)
        p.add(i * 4 + 3, drum(138, .4, .2), .06, .1, .2)
    return p.render(seconds, 1.9)


def jungle():
    """Exploring: a dorian kalimba figure over soft hand drums."""
    seconds = 72
    p = Piece(88, seconds)
    bars = 'Dm7 Gdor Dm7 Gdor Dm7 Gdor Fmaj C Dm7 Gdor Dm7 Gdor F C Gdor Dm7 Dm7 Gdor Dm7 Gdor Fmaj C Dm7 Dm7 Dm7'.split()
    figure = [('D4', 0), ('A4', .75), ('C5', 1.5), ('A4', 2), ('F4', 2.75), ('G4', 3.5)]
    other = [('G4', 0), ('B4', .75), ('D5', 1.5), ('B4', 2), ('F4', 2.75), ('A4', 3.5)]
    warm = [('F4', 0), ('A4', .75), ('C5', 1.5), ('E5', 2), ('C5', 2.75), ('A4', 3.5)]
    home = [('E4', 0), ('G4', .75), ('C5', 1.5), ('D5', 2), ('C5', 2.75), ('G4', 3.5)]
    for i, c in enumerate(bars):
        shape = {'D': figure, 'G': other, 'F': warm, 'C': home}[c[0]]
        for n, at in shape:
            p.add(i * 4 + at, kalimba(hz(n), 1.9), .19 * (1.1 if at == 0 else rng.uniform(.75, .95)), .25, .4)
        if i >= 2:
            low = CHORDS[c].split()[0]
            p.add(i * 4, pluck(hz(low), 2.6, .22), .2, -.1, .2)
            p.add(i * 4 + 2.5, pluck(hz(low), 1.4, .2), .11, -.1, .2)
        if 4 <= i < 22:
            for at, f, g in ((0, 84, .15), (1.5, 126, .07), (2, 84, .08), (2.75, 126, .06), (3.5, 168, .05)):
                p.add(i * 4 + at, drum(f, .5, .22), g, -.25 + f / 500, .25)
            for k in range(8):
                p.add(i * 4 + k * .5, shaker(.1), .012 if k % 2 else .024, .55, .15)
    p.line(24, 'A4:1.5 C5:.5 E5:2 D5:.5 C5:.5 G4:2 -:1', flute, .14, -.3, .6)
    p.line(32, 'D5:1.5 F5:.5 A5:1 G5:1 F5:.5 D5:.5 G5:2 -:1 D5:1 C5:.5 A4:1.5 F4:1 G4:3 -:1', flute, .14, -.3, .6)
    p.line(48, 'A4:1 C5:1 F5:1.5 E5:.5 G5:2 E5:1 C5:1 D5:1 B4:1 G4:1 F4:1 A4:3 -:1', flute, .14, -.3, .6)
    p.line(80, 'C5:1.5 A4:.5 E5:2 G4:1 C5:1 D5:2 A4:2 F4:2 D4:4', flute, .13, -.3, .6)
    return p.render(seconds, 2.8, 3400)


def campfire():
    """Night at the camp: one guitar, long notes and a lot of silence."""
    seconds = 78
    p = Piece(62, seconds)
    bars = 'Am7 Fmaj C G Am7 Fmaj Dm7 G Am7 Em Fmaj C Dm7 F G G Am7 Fmaj C C'.split()
    slow = [0, 2, 3, 4, None, 3, 2, None]
    for i, c in enumerate(bars):
        guitar(p, i, c, .23, slow, 4, .3, -.15)
    p.line(16, 'E5:2 C5:1 D5:1 C5:1 A4:2.5 -:.5 A4:1 C5:1 F5:1.5 E5:.5 D5:3 -:1', flute, .12, .2, .75)
    p.line(32, 'C5:1 E5:2 D5:1 B4:3 -:1 A4:1 C5:1 E5:1.5 D5:.5 E5:3 -:1 '
               'F5:2 D5:1 A4:1 C5:2 A4:1 C5:1 D5:4 B4:3 -:1', flute, .12, .2, .75)
    p.line(64, 'E5:1.5 G5:.5 E5:1 C5:1 A4:3 -:1 G4:1 A4:1 C5:4', kalimba, .16, .3, .6, 2.6)
    for i in range(4, 19):
        names = CHORDS[bars[i]].split()
        for n, pan in ((names[1], -.5), (names[3], .5)):
            p.add(i * 4, pad(hz(n), 3.6), .05, pan, .7)
    return p.render(seconds, 3.4, 3000)


def jingle(kind):
    """Short signals built from the same instruments."""
    p = Piece(120, 6)
    if kind == 'quest':
        for at, n in ((0, 'G4'), (.25, 'C5'), (.5, 'E5'), (.75, 'G5'), (1.25, 'C6')):
            p.add(at, marimba(hz(n), 1.6), .3, .1, .3, 0)
        for n in ('C4', 'G4', 'E5'):
            p.add(1.25, pluck(hz(n), 2, .5), .16, -.2, .3, .004)
        return p.render(2.6, 1.4)[:int(2.6 * SR)]
    if kind == 'craft':
        for at, n in ((0, 'E5'), (.2, 'G5'), (.4, 'C6')):
            p.add(at, kalimba(hz(n), 1.1), .3, .1, .25, 0)
        return p.render(1.5, .9)
    if kind == 'story':
        for at, n in ((0, 'A3'), (.02, 'E4'), (.5, 'C5'), (1, 'D5'), (1.5, 'G5')):
            p.add(at, pluck(hz(n), 3, .4), .24, .1, .5, 0)
        p.add(1.5, flute(hz('G5'), 1.4), .1, 0, .6, 0)
        return p.render(3.8, 2.4)
    if kind == 'warn':
        for at in (0, .55):
            p.add(at, drum(104, .6, .3), .4, 0, .3, 0)
            p.add(at, marimba(hz('D4'), .8), .24, 0, .3, 0)
        return p.render(1.5, .9)
    if kind == 'death':
        for at, n in ((0, 'E4'), (.8, 'C4'), (1.6, 'A3'), (2.6, 'E3')):
            p.add(at, pluck(hz(n), 3.4, .25), .3, 0, .6, 0)
        p.add(2.6, pad(hz('A2'), 1.6), .2, 0, .5, 0)
        return p.render(4.6, 2.6)
    raise ValueError(kind)


TRACKS = {'theme': island_theme, 'morning': morning, 'jungle': jungle, 'campfire': campfire}
