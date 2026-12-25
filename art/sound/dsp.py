"""Small audio toolbox for the Crusoe sound build (numpy + ffmpeg only)."""
import subprocess
import numpy as np

SR = 32000


def load(path, channels=1):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-ac', str(channels), '-ar', str(SR),
                          '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.float32).astype(np.float64)
    return x if channels == 1 else x.reshape(-1, channels)


def save(path, x, quality=4):
    x = np.clip(x, -1, 1)
    channels = 1 if x.ndim == 1 else x.shape[1]
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ac', str(channels), '-ar', str(SR), '-i', '-',
                    '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                    *(['-c:a', 'pcm_s16le'] if path.endswith('.wav') else ['-c:a', 'libvorbis', '-q:a', str(quality)]), path],
                   input=x.astype(np.float32).tobytes(), check=True)


def band(x, low=0, high=0, order=3):
    """Zero-phase high-pass at `low` and low-pass at `high` hertz."""
    if x.ndim == 2:
        return np.stack([band(c, low, high, order) for c in x.T], 1)
    pad = SR // 4
    y = np.fft.rfft(np.pad(x, pad))
    f = np.fft.rfftfreq(len(x) + 2 * pad, 1 / SR) + 1e-9
    if low:
        y = y / np.sqrt(1 + (low / f) ** (2 * order))
    if high:
        y = y / np.sqrt(1 + (f / high) ** (2 * order))
    return np.fft.irfft(y, len(x) + 2 * pad)[pad:pad + len(x)]


def cut(x, start, end):
    return x[int(start * SR):int(end * SR)].copy()


def fade(x, attack=.004, release=.05):
    x = x.copy()
    a, r = min(len(x), int(attack * SR)), min(len(x), int(release * SR))
    shape = (lambda v: v if x.ndim == 1 else v[:, None])
    if a:
        x[:a] *= shape(np.sin(np.linspace(0, np.pi / 2, a)) ** 2)
    if r:
        x[-r:] *= shape(np.cos(np.linspace(0, np.pi / 2, r)) ** 2)
    return x


def denoise(x, amount=1.0, percentile=12, floor=.06):
    """Spectral gate; the noise profile is the quiet part of the clip itself."""
    n, hop = 1024, 256
    w = np.hanning(n + 1)[:-1]
    p = np.pad(x, (n, n + (-len(x)) % hop))
    frames = np.lib.stride_tricks.sliding_window_view(p, n)[::hop] * w
    s = np.fft.rfft(frames, axis=1)
    m = np.abs(s)
    noise = np.percentile(m, percentile, axis=0) * 2.2 * amount
    gain = np.clip(1 - (noise / (m + 1e-9)) ** 2, 0, 1)
    k = np.array([1, 2, 1.]) / 4
    gain = np.apply_along_axis(lambda g: np.convolve(g, k, 'same'), 0, gain)
    gain = np.apply_along_axis(lambda g: np.convolve(g, k, 'same'), 1, gain)
    out = np.zeros(len(p))
    y = np.fft.irfft(s * np.maximum(gain, floor), n, axis=1) * w
    for i, f in enumerate(y):
        out[i * hop:i * hop + n] += f
    return (out / 1.5)[n:n + len(x)]


def loudness(x, window=.12):
    """Level of the loudest `window` seconds, weighted towards what a phone speaker plays."""
    mono = x if x.ndim == 1 else x.mean(1)
    y = band(mono, 350, 9000, 1) ** 2
    n = min(len(y), int(window * SR))
    c = np.concatenate([[0], np.cumsum(y)])
    return 10 * np.log10(((c[n:] - c[:-n]) / n).max() + 1e-12)


def level(x, target, window=.12, ceiling=.89):
    """Brings a clip to a loudness in dB; peaks above the ceiling are rounded, not clipped."""
    x = x * 10 ** ((target - loudness(x, window)) / 20)
    knee = ceiling * .7
    over = np.abs(x) > knee
    y = x.copy()
    y[over] = np.sign(x[over]) * (knee + (ceiling - knee) * np.tanh((np.abs(x[over]) - knee) / (ceiling - knee)))
    return y


def onsets(x, count, gap=.25, lead=.02):
    """Start times of the `count` strongest hits, at least `gap` seconds apart."""
    n = int(.01 * SR)
    e = np.sqrt(np.convolve(x ** 2, np.ones(n) / n, 'same'))[::n]
    rise = np.maximum(0, np.diff(np.log(e + 1e-4), prepend=np.log(e[0] + 1e-4))) * e
    score = np.convolve(rise, np.ones(3), 'same')
    found = []
    for i in np.argsort(-score):
        t = i * n / SR
        if all(abs(t - o) >= gap for o in found):
            found.append(t)
        if len(found) == count:
            break
    return sorted(max(0, t - lead) for t in found)


def pitch(x, ratio):
    """Resamples: ratio 2 is an octave up and half as long."""
    t = np.arange(0, len(x) - 1, ratio)
    if x.ndim == 2:
        return np.stack([np.interp(t, np.arange(len(x)), c) for c in x.T], 1)
    return np.interp(t, np.arange(len(x)), x)


def mix(*parts):
    """mix((offset seconds, gain, clip), ...)"""
    end = max(int(o * SR) + len(c) for o, _, c in parts)
    stereo = any(c.ndim == 2 for _, _, c in parts)
    out = np.zeros((end, 2) if stereo else end)
    for o, g, c in parts:
        i = int(o * SR)
        out[i:i + len(c)] += g * (np.stack([c, c], 1) if stereo and c.ndim == 1 else c)
    return out


def widen(x, seconds=.011):
    """Mono to a soft, mono-compatible stereo picture."""
    d = int(seconds * SR)
    side = band(np.pad(x, (d, 0))[:len(x)], 300, 0, 1) * .45
    return np.stack([x + side, x - side], 1) * .85


def steady(x, seconds=1.2, amount=.6):
    """Evens out slow level swings of a background recording."""
    mono = x if x.ndim == 1 else x.mean(1)
    n = int(seconds * SR)
    k = np.hanning(n)
    e = np.sqrt(np.convolve(mono ** 2, k / k.sum(), 'same') + 1e-10)
    g = (np.median(e) / e) ** amount
    return x * (g if x.ndim == 1 else g[:, None])
