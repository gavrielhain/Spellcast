"""The final mix: music + the game's own sounds + narrator, with ducking and a limiter.

python mix.py GAME_SOUNDS_FOLDER MUSIC.npy VOICE.npy OUT.wav
"""
import glob, os, sys
import numpy as np
from scipy.io import wavfile
from scipy.ndimage import maximum_filter1d, uniform_filter1d
from scipy.signal import butter, sosfilt, resample_poly
from film import SR, LENGTH

TARGET_LUFS, CEILING = -13.0, 10 ** (-1.2 / 20)
N = int(LENGTH * SR)
# How loud the game is in every shot, next to the music.
GAME = dict(opening=0.8, triple=0.75, phones=0.42, finale=0.62, heroes=0.9, mega=1.15, boss1=1.1, boss2=1.0, boss3=1.0, boss4=1.1)


def filt(x, kind, f): return sosfilt(butter(2, f, kind, fs=SR, output="sos"), x, axis=0)


def follow(x, att, rel):
    """The level of a sound over time, at 1/64 of the sample rate."""
    p = np.abs(x).max(1) if x.ndim > 1 else np.abs(x)
    p = p[: len(p) // 64 * 64].reshape(-1, 64).max(1); out = np.zeros(len(p)); e = 0.0
    a, r = np.exp(-64 / (att * SR)), np.exp(-64 / (rel * SR))
    for i, v in enumerate(p):
        e = v + (a if v > e else r) * (e - v); out[i] = e
    return np.interp(np.arange(len(x)), np.arange(len(out)) * 64 + 32, out)


def duck(level, start, db):
    """1 while [level] is quiet, falling to [db] when it is well above [start]."""
    k = np.clip(level / start, 0, 1)
    return 10 ** (-(k * db) / 20)


def lufs(x):
    """Integrated loudness (ITU-R BS.1770, filters fitted for 44.1 kHz), and the loudest 0.4 s."""
    from scipy.signal import lfilter
    y = lfilter([1.5308412300498355, -2.6509799951536985, 1.1690790799210682], [1.0, -1.6636551132560204, 0.7125954280732254], x, axis=0)
    y = lfilter([1.0, -2.0, 1.0], [1.0, -1.9891696736297957, 0.9891990357870394], y, axis=0)
    h = int(0.1 * SR); p = (y ** 2).sum(1); p = p[: len(p) // h * h].reshape(-1, h).mean(1)
    b = np.convolve(p, np.ones(4) / 4, "valid"); l = -0.691 + 10 * np.log10(b + 1e-12)
    g = b[l > -70]; g = g[-0.691 + 10 * np.log10(g) > -0.691 + 10 * np.log10(g.mean()) - 10]
    return -0.691 + 10 * np.log10(g.mean()), l.max()


def limit(x, ceiling):
    """Look-ahead limiter: the gain is already down when the peak arrives. Peaks are measured 4x oversampled."""
    up = np.abs(resample_poly(x, 4, 1, axis=0)).max(1)[: len(x) * 4].reshape(-1, 4).max(1)
    need = np.minimum(1, ceiling / np.maximum(up, 1e-9))
    w = int(0.005 * SR) | 1
    g = -maximum_filter1d(-need, 2 * w + 1)  # the lowest gain needed nearby
    # Slow release, then smoothing no longer than the look-ahead.
    r = np.exp(-1 / (0.09 * SR)); out = np.empty(len(g)); e = 1.0
    for i, v in enumerate(g):
        e = v if v < e else 1 - (1 - e) * r if 1 - (1 - e) * r < v else v
        out[i] = e
    return x * uniform_filter1d(out, w)[:, None]


def main(folder, music, voice, out):
    m = np.load(music).astype("f8")[:N]; v = np.load(voice).astype("f8")[:N]
    game = np.zeros((N, 2))
    for f in glob.glob(folder + "/*.f32"):
        name = os.path.basename(f)[:-4]; at = float(open(f[:-4] + ".at").read())
        x = np.fromfile(f, "<f4").reshape(-1, 2).astype("f8"); i = int(round(at * SR)); n = min(len(x), N - i)
        game[i:i + n] += GAME.get(name, 1.0) * x[:n]
    game = filt(game, "high", 45)
    # Small speakers play nothing below 150 Hz: less rumble, and more of what they do play.
    m = m - 0.5 * filt(m, "low", 62) + 0.9 * filt(m, "high", 900) + 0.35 * np.tanh(3 * filt(filt(m, "low", 110) / 2, "high", 40)) * 0.5
    m *= 0.16 / np.sqrt((m ** 2).mean())
    # The quiet parts of the score come up, so that phones play them too.
    m *= (np.maximum(follow(m, 0.03, 0.4), 0.05) / 0.3)[:, None] ** -0.38
    speak = follow(v, 0.05, 0.35)
    m *= duck(speak, 0.25, 6.0)[:, None] * duck(follow(game, 0.01, 0.18), 0.9, 2.5)[:, None]
    # Room for the words: the music's and the game's middle steps back too.
    k = np.clip(speak / 0.25, 0, 1)[:, None]
    for bus, g in ((m, 0.45), (game, 0.45)): bus -= k * g * filt(filt(bus, "high", 500), "low", 3800)
    game *= duck(speak, 0.25, 6.0)[:, None]
    x = 1.0 * m + 0.50 * game + 0.47 * v
    t = np.arange(N) / SR
    x *= np.clip((LENGTH - 0.03 - t) / 0.9, 0, 1)[:, None] ** 0.7
    # Glue, then loudness: raise until the target is reached through the limiter.
    c = follow(x, 0.02, 0.25); x *= np.minimum(1, (np.maximum(c, 1e-6) / 0.45) ** -0.22)[:, None]
    g = 10 ** ((TARGET_LUFS - lufs(x)[0]) / 20)
    for _ in range(4):
        y = limit(np.tanh(0.8 * g * x) / 0.8, CEILING); g *= 10 ** ((TARGET_LUFS - lufs(y)[0]) / 20)
    y = limit(np.tanh(0.8 * g * x) / 0.8, CEILING)
    wavfile.write(out, SR, (np.clip(y, -1, 1) * 32767).astype("i2"))
    l = lufs(y); print("mix: %.1f LUFS, loudest moment %.1f, peak %.2f dB" % (l[0], l[1], 20 * np.log10(np.abs(y).max())))
    np.savez(out + ".stems.npz", music=m.astype("f4"), game=(0.5 * game).astype("f4"), voice=(0.47 * v).astype("f4"))


if __name__ == "__main__":
    main(*sys.argv[1:])
