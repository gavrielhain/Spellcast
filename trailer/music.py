"""The score: an epic trailer cue synthesized from nothing (120 BPM, D minor). python music.py OUT.npy"""
import sys
from functools import lru_cache
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve
from film import *

rng = np.random.default_rng(11)
N = int((LENGTH + 4) * SR)
dry = np.zeros((N, 2))   # drums and basses, close
hall = np.zeros((N, 2))  # what also goes to the hall


def hz(m): return 440 * 2 ** ((m - 69) / 12)
def tt(d): return np.arange(int(d * SR)) / SR
def filt(x, kind, f, order=2): return sosfilt(butter(order, f, kind, fs=SR, output="sos"), x, axis=0)
def noise(n): return rng.standard_normal(n)


def put(x, at, gain=1.0, pan=0.0, send=0.5):
    """Mixes a mono or stereo sound in at a time; send = how much of the hall it gets."""
    if x.ndim == 1:
        a = (pan + 1) * np.pi / 4
        x = np.stack([x * np.cos(a), x * np.sin(a)], 1) * 1.2
    i = int(round(at * SR))
    if i < 0: x = x[-i:]; i = 0
    m = min(len(x), N - i)
    if m <= 0: return
    dry[i:i + m] += gain * x[:m]
    hall[i:i + m] += gain * send * x[:m]


def fade(x, a=0.004, r=0.02):
    n, m = max(1, int(a * SR)), max(1, int(r * SR))
    x = x.copy()
    x[:n] *= np.linspace(0, 1, n).reshape(-1, *[1] * (x.ndim - 1)); x[-m:] *= np.linspace(1, 0, m).reshape(-1, *[1] * (x.ndim - 1))
    return x


def bright(f, t, cut, phase=0.0, det=1.0, vib=0.0):
    """A saw wave whose brightness follows [cut] (Hz over time): harmonics fade above it."""
    out = np.zeros(len(t))
    w = 2 * np.pi * f * det * (t + (vib * np.sin(2 * np.pi * 5.3 * t + phase) / f if vib else 0)) + phase
    for h in range(1, int(min(60, 14000 / f)) + 1):
        out += np.sin(h * w + h * phase) / h / (1 + (h * f / cut) ** 4)
    return out * 0.6


# ---------------------------------------------------------------- drums
@lru_cache(None)
def taiko(f=62.0, d=0.9, hard=1.0):
    t = tt(d)
    ph = 2 * np.pi * np.cumsum(f * (1 + 1.6 * np.exp(-t / 0.018) + 0.25 * np.exp(-t / 0.10))) / SR
    x = np.sin(ph) * np.exp(-t / (0.22 * d)) + 0.4 * np.sin(1.58 * ph) * np.exp(-t / 0.09)
    x += 0.9 * hard * filt(noise(len(t)), "low", 900) * np.exp(-t / 0.028) + 0.25 * hard * filt(noise(len(t)), "high", 2500) * np.exp(-t / 0.008)
    return fade(np.tanh(1.7 * x), 0.001)


@lru_cache(None)
def boom(d=3.0, f=48.0):
    """The deep trailer hit: a falling sub, a crack, and debris."""
    t = tt(d)
    ph = 2 * np.pi * np.cumsum(f * (0.62 + 2.2 * np.exp(-t / 0.03) + 0.38 * np.exp(-t / 0.5))) / SR
    sub = np.tanh(2.2 * np.sin(ph) * np.exp(-t / (0.30 * d)))
    crack = filt(noise(len(t)), "low", 2600) * np.exp(-t / 0.07) + 0.5 * filt(noise(len(t)), "band", (300, 1400)) * np.exp(-t / 0.35)
    s = np.stack([sub + 0.85 * crack, sub + 0.85 * np.roll(crack, 260)], 1)
    return fade(s, 0.001, 0.3)


@lru_cache(None)
def snare(d=0.35):
    t = tt(d)
    x = filt(noise(len(t)), "band", (900, 7500)) * np.exp(-t / 0.07) + 0.7 * np.sin(2 * np.pi * 190 * t) * np.exp(-t / 0.05)
    return fade(np.tanh(1.6 * x), 0.001)


@lru_cache(None)
def shaker():
    t = tt(0.09); return fade(filt(noise(len(t)), "high", 6500) * np.exp(-t / 0.022), 0.002)


@lru_cache(None)
def crash(d=2.6):
    t = tt(d); s = filt(rng.standard_normal((len(t), 2)), "high", 3200)
    for f in rng.uniform(3000, 9500, 14): s += 0.14 * np.sin(2 * np.pi * f * t + rng.uniform(0, 6))[:, None]
    return fade(s * np.exp(-t / (0.28 * d))[:, None] * 0.55, 0.001, 0.2)


def reverse(d): return fade(crash(d)[::-1] * (np.linspace(0, 1, int(d * SR)) ** 1.6)[:, None], 0.05, 0.004)


# ---------------------------------------------------------------- instruments
@lru_cache(None)
def braam(m=26, d=1.9, open_=1.0):
    """The big brass blast."""
    t = tt(d)
    cut = 90 + 1500 * open_ * np.exp(-((t - 0.10) / 0.22) ** 2) + 620 * open_ * np.exp(-t / (0.5 * d))
    s = np.zeros((len(t), 2))
    for (semi, g) in ((0, 1.0), (0.09, 0.8), (-0.1, 0.8), (12, 0.75), (12.12, 0.55), (7, 0.55), (19, 0.28), (24, 0.22)):
        v = g * bright(hz(m + semi), t, cut, rng.uniform(0, 6))
        p = rng.uniform(0.25, 0.75); s += np.stack([v * p, v * (1 - p)], 1) * 1.4
    s *= (1 + 0.10 * np.sin(2 * np.pi * 27 * t) * np.exp(-t / 0.5))[:, None]
    env = np.minimum(1, t / 0.03) * np.exp(-t / (0.55 * d))
    return fade(np.tanh(1.5 * s * env[:, None]), 0.004, 0.15)


@lru_cache(None)
def stacc(m, d=0.16, loud=1.0):
    """A short, biting string section."""
    t = tt(d + 0.14); s = np.zeros((len(t), 2)); cut = 700 + 3800 * loud * np.exp(-t / 0.05)
    for i in range(4):
        v = bright(hz(m), t, cut, rng.uniform(0, 6), 1 + (i - 1.5) * 0.0042); p = i / 3
        s += np.stack([v * (1 - 0.7 * p), v * (0.3 + 0.7 * p)], 1)
    return fade(0.4 * s * (np.minimum(1, t / 0.008) * np.exp(-t / (0.62 * d)))[:, None], 0.003, 0.03)


@lru_cache(None)
def section(m, d, cut=2200, att=0.06, vib=0.0022, voices=5):
    """Held brass and strings, for chords and the tune."""
    t = tt(d + 0.25); s = np.zeros((len(t), 2)); c = cut * (0.45 + 0.75 * np.minimum(1, t / (att * 2.5)) * np.exp(-t / (2.2 * d + 0.4)))
    for i in range(voices):
        v = bright(hz(m), t, c, rng.uniform(0, 6), 1 + (i - (voices - 1) / 2) * 0.0036, vib); p = i / (voices - 1)
        s += np.stack([v * (1 - 0.75 * p), v * (0.25 + 0.75 * p)], 1)
    env = np.minimum(1, t / att) * np.minimum(1, np.maximum(0, (d + 0.25 - t) / 0.25))
    return s * env[:, None] * 0.34


@lru_cache(None)
def choir(m, d, att=0.5):
    """An "ah": saws through the resonances of a voice."""
    t = tt(d + 0.7); s = np.zeros((len(t), 2))
    for i in range(6):
        v = bright(hz(m), t, 5000 + 0 * t, rng.uniform(0, 6), 1 + rng.uniform(-0.005, 0.005), 0.004); p = i / 5
        s += np.stack([v * (1 - p), v * p], 1)
    out = sum(g * filt(s, "band", (f * 0.88, f * 1.14)) for f, g in ((730, 1.0), (1090, 0.7), (2440, 0.28), (3300, 0.12)))
    env = np.minimum(1, t / att) * np.minimum(1, np.maximum(0, (d + 0.7 - t) / 0.7))
    return out * env[:, None] * 1.0


def riser(d, lo=180, hi=5200):
    """Tension: a noise band and a detuned tone climbing to the cut."""
    t = tt(d); k = t / d; n = len(t); out = np.zeros((n, 2)); src = rng.standard_normal((n, 2)); step = 1024; win = np.hanning(2 * step)[:, None]
    for i in range(0, n - 2 * step, step):
        f = lo * (hi / lo) ** (i / n)
        out[i:i + 2 * step] += win * sosfilt(butter(2, (f * 0.7, min(f * 1.5, 16000)), "band", fs=SR, output="sos"), src[i:i + 2 * step], axis=0)
    tone = sum(np.sin(2 * np.pi * np.cumsum(hz(50 + s) * 2 ** (2 * k ** 1.5)) / SR) for s in (0, 0.13, 7)) * 0.16
    return fade((out * 0.9 + tone[:, None]) * (k ** 1.7)[:, None], 0.05, 0.006)


def whoosh(d=0.5, side=1):
    t = tt(d); k = t / d; e = np.exp(-((k - 0.62) / 0.17) ** 2); x = filt(noise(len(t)), "band", (350, 3600)) * e
    p = 0.5 + side * (k - 0.5) * 0.9
    return np.stack([x * (1 - p), x * p], 1) * 1.6


def hit(at, g=1.0, big=False):
    put(boom(3.6 if big else 2.4, 44 if big else 52), at, 0.80 * g, send=0.25)
    put(taiko(55, 1.2), at, 0.7 * g, send=0.6); put(crash(3.4 if big else 2.2), at, 0.30 * g, send=0.5)


# ---------------------------------------------------------------- the piece
D, F, G, A, Bb, C = 38, 41, 43, 45, 46, 48  # low D is 38
CH = {"Dm": (D, (62, 65, 69)), "Bb": (34, (62, 65, 70)), "F": (F, (60, 65, 69)), "C": (36, (60, 64, 67)), "Gm": (31, (62, 67, 70)), "A": (33, (61, 64, 69)), "D": (D, (62, 66, 69))}


def groove(a, b, chords, level=1.0, tune=False, drive=1):
    """Drums and strings from a to b; one chord a bar (2 s) from the list."""
    n16 = int(round((b - a) / 0.125))
    for i in range(n16):
        t = a + i * 0.125
        root, tri = CH[chords[int((t - a) / 2) % len(chords)]]
        # The string engine: root, fifth and octave in sixteenths.
        pat = (0, 0, 12, 0, 7, 0, 12, 7, 0, 0, 12, 0, 15 if chords[int((t - a) / 2) % len(chords)] in ("Dm", "Gm") else 16, 12, 7, 12)[i % 16]
        put(stacc(root + 12 + pat, loud=1.0 if i % 4 == 0 else 0.6), t, level * (0.42 if i % 4 == 0 else 0.27), send=0.35)
        if i % 2 == 0: put(stacc(root + pat % 12, 0.2, 0.7), t, level * 0.34, send=0.2)
        if drive: put(shaker(), t, level * (0.16 if i % 4 == 2 else 0.08), pan=0.35 if i % 2 else -0.35, send=0.1)
        # Low drums: 3+3+2, with answers.
        s = i % 16
        if s in (0, 6, 10): put(taiko(56, 1.0), t, level * (0.85 if s == 0 else 0.55), pan=-0.1, send=0.45)
        if s in (3, 8, 13, 14) and drive: put(taiko(88, 0.6), t, level * 0.36, pan=0.3 if s % 2 else -0.3, send=0.45)
        if s in (4, 12) and drive > 1: put(snare(), t, level * 0.34, send=0.6)
        if drive > 1 and s in (15,): put(snare(), t, level * 0.16, send=0.5)
    for j in range(int(np.ceil((b - a) / 2 - 1e-6))):
        t = a + 2 * j; d = min(2.0, b - t); root, tri = CH[chords[j % len(chords)]]
        for m in tri: put(section(m, d, 1500), t, level * 0.17, send=0.6)
        put(section(root, d, 700, 0.03), t, level * 0.40, send=0.2); put(section(root - 12, d, 420, 0.03), t, level * 0.34, send=0.1)
        if tune:
            for m in tri[1:]: put(choir(m + 12, d, 0.12), t, level * 0.13, send=0.7)


def melody(notes, g=0.34):
    for t, m, d in notes:
        put(section(m, d, 3600, 0.035), t, g, send=0.6); put(section(m - 12, d, 2400, 0.035), t, g * 0.75, send=0.5)


def roll(a, b, inst=snare, g0=0.10, g1=0.5, rate=0.125):
    t = a
    while t < b - 1e-4:
        k = (t - a) / (b - a); put(inst(), t, g0 + (g1 - g0) * k ** 1.5, pan=0.25 * np.sin(t * 40), send=0.5)
        t += rate if k < 0.5 else rate / 2


def score():
    # 1. The dark: a drone, a heartbeat, the riser.
    t = tt(3.5)
    dr = sum(bright(hz(m), t, 160 + 500 * (t / 3.5) ** 2, i, 1 + 0.002 * i) for i, m in enumerate((26, 26, 33, 38)))
    put(fade(dr * np.minimum(1, t / 1.0) * 0.42, 0.2, 0.01), 0, 0.9, send=0.5)
    for i in range(3):
        put(taiko(46, 0.8, 0.25), 0.5 + i, 0.5, send=0.6); put(taiko(44, 0.7, 0.2), 0.75 + i, 0.3, send=0.6)
    for m, at in ((86, 0.6), (89, 1.6), (93, 2.6)): put(section(m, 0.9, 6000, 0.3, 0.004), at, 0.05, send=1.0)
    put(riser(2.3), BOOM - 2.3, 0.42, send=0.3); put(reverse(1.2), BOOM - 1.2, 0.5, send=0.2)
    hit(BOOM, 1.15, True); put(braam(26, 1.5), BOOM, 0.55, send=0.5)
    # 2. The sparks gather... and the title drops.
    for m in (74, 77, 81): put(choir(m, 1.0, 0.7), BOOM + 0.25, 0.16, send=0.9)
    put(riser(1.05, 300, 7000), TITLE - 1.05, 0.5, send=0.3); put(reverse(1.0), TITLE - 1.0, 0.55, send=0.2)
    hit(TITLE, 1.3, True); put(braam(26, 2.4), TITLE, 0.95, send=0.5); put(braam(22, 1.2), TITLE + 1.0, 0.7, send=0.5)
    for m in (50, 57, 62, 65, 69): put(choir(m + 12, 1.7, 0.08), TITLE, 0.15, send=0.8)
    for i, g in enumerate((0.35, 0.4, 0.5, 0.65)): put(taiko(70 + 8 * (i % 2), 0.6), TITLE + 1.5 + i * 0.125, g, send=0.5)
    # 3. Casting.
    hit(GROOVE, 0.9)
    groove(GROOVE, COMBOS - 1, ("Dm", "Bb", "F", "C"), 1.2, drive=2)
    for i in range(8, 13): put(whoosh(0.5, 1 if i % 2 else -1), i - 0.31, 0.34, send=0.2); put(crash(1.2), i, 0.12, send=0.4)
    groove(COMBOS - 1, COMBOS, ("A",), 0.95, drive=2); roll(COMBOS - 1, COMBOS); put(riser(1.5), COMBOS - 1.5, 0.32, send=0.2)
    # 4. Combos: heavier, a braam on each.
    hit(COMBOS, 1.0); put(braam(26, 1.3), COMBOS, 0.6, send=0.4)
    groove(COMBOS, TRIPLE, ("Dm", "Bb"), 1.25, drive=2)
    put(braam(26, 1.2), COMBO_HITS[0], 0.75, send=0.4); put(braam(29, 1.2), COMBO_HITS[1], 0.75, send=0.4)
    for at in COMBO_HITS: hit(at, 0.6)
    # 5. The triple: the band stops, everything is pulled in, and it falls.
    hit(TRIPLE, 0.7); roll(TRIPLE, TRIPLE_GO, lambda: taiko(80, 0.5), 0.15, 0.6)
    put(riser(1.0, 300, 8000), TRIPLE, 0.4, send=0.3)
    put(braam(24, 1.6), TRIPLE_GO, 0.9, send=0.5); hit(TRIPLE_GO, 0.8)
    for m in (62, 65, 69, 74): put(choir(m, TRIPLE_HIT - TRIPLE_GO - 0.1, 0.5), TRIPLE_GO, 0.15, send=0.8)
    put(riser(1.4), TRIPLE_HIT - 1.4, 0.5, send=0.3); put(reverse(1.0), TRIPLE_HIT - 1.0, 0.5, send=0.2)
    hit(TRIPLE_HIT, 1.25, True); put(braam(26, 1.6), TRIPLE_HIT, 0.9, send=0.5)
    roll(BOSSES - 0.5, BOSSES, lambda: taiko(74, 0.5), 0.3, 0.8)
    # 6. Bosses: a climbing blast for each, then nothing but a heartbeat, and the roar.
    hit(BOSSES, 1.0); put(braam(26, 1.4), BOSSES, 0.8, send=0.5)
    for i in range(8): put(stacc(50 + (0, 0, 1, 0, 3, 0, 1, 0)[i], loud=1.0), BOSSES + i * 0.125, 0.45, send=0.4)
    for at, m in zip(BOSS_CUTS, (26, 29, 31, 32)):
        put(braam(m, 0.95), at, 0.95, send=0.4); hit(at, 0.7)
        for i in range(6): put(stacc(m + 24 + (0, 1) [i % 2], loud=1.0), at + i * 0.125, 0.42, send=0.35)
        for i in (3, 5): put(taiko(84, 0.5), at + i * 0.125, 0.5, send=0.4)
    t = tt(ROAR - MEGA); put(fade(bright(hz(26), t, 130 + 0 * t) * 0.5, 0.05), MEGA, 0.5, send=0.4)
    put(taiko(44, 0.8, 0.2), MEGA + 0.1, 0.6, send=0.8); put(taiko(42, 0.8, 0.2), MEGA + 0.35, 0.45, send=0.8)
    put(reverse(0.6), ROAR - 0.6, 0.55, send=0.2)
    hit(ROAR, 1.3, True); put(braam(21, 2.3, 1.2), ROAR, 1.0, send=0.5)
    for i, g in ((0, 1), (3, .5), (4, .8), (7, .5), (8, 1), (11, .5), (12, .8), (14, .7), (15, .8), (16, .9), (17, 1)):
        put(taiko(52, 1.1), ROAR + i * 0.125, 0.75 * g, send=0.6)
    for m in (57, 62, 65, 68): put(choir(m + 5, 1.6, 0.2), ROAR + 0.3, 0.16, send=0.8)
    put(riser(1.4), HEROES - 1.4, 0.4, send=0.2)
    # 7. Heroes: the tune, in the light.
    hit(HEROES, 1.0)
    groove(HEROES, FINALE - 1.5, ("Bb", "F", "C", "Dm"), 1.0, tune=True, drive=2)
    h = HEROES
    melody([(h, 70, .75), (h + .75, 72, .25), (h + 1, 74, 1.0), (h + 2, 72, .75), (h + 2.75, 70, .25), (h + 3, 69, 1.0),
            (h + 4, 67, .75), (h + 4.75, 69, .25), (h + 5, 72, .5), (h + 5.5, 76, .5)])
    hit(PHONES, 0.7)
    # 8. The last stand: a climb that never lands until the logo.
    groove(FINALE - 1.5, FINALE, ("A",), 1.05, tune=True, drive=2)
    melody([(FINALE - 1.5, 76, .5), (FINALE - 1, 77, .5), (FINALE - .5, 79, .5)])
    hit(FINALE, 1.0); put(braam(26, 1.2), FINALE, 0.8, send=0.4)
    for j, (c, m) in enumerate((("Dm", 74), ("Bb", 77), ("C", 79), ("A", 81))):
        at = FINALE + 0.5 * j
        groove(at, at + 0.5, (c,), 1.0, tune=True, drive=2); melody([(at, m, 0.5)], 0.38)
    roll(FINALE, BLAST, snare, 0.12, 0.6); roll(FINALE + 1, BLAST, lambda: taiko(78, 0.5), 0.2, 0.7); put(riser(2.1), BLAST - 2.1, 0.55, send=0.3)
    hit(BLAST, 1.25, True)
    put(reverse(0.85), LOGO - 0.85, 0.6, send=0.2)
    hit(LOGO, 1.35, True); put(braam(26, 2.6), LOGO, 0.95, send=0.5)
    for m in (50, 57, 62, 66, 69, 74): put(section(m, 2.0, 2600, 0.03), LOGO, 0.24, send=0.7); put(choir(m + 12, 2.0, 0.1), LOGO, 0.11, send=0.9)
    # The button: one last answer, and it rings out.
    for i, g in enumerate((0.4, 0.5, 0.65, 0.8)): put(taiko(72, 0.6), CTA - 0.5 + i * 0.125, g, send=0.5)
    hit(CTA, 1.1, True); put(braam(26, 2.8), CTA, 0.8, send=0.5)
    for m in (38, 50, 57, 62, 66, 69, 74, 78): put(section(m, 2.6, 2400, 0.03), CTA, 0.22, send=0.7)
    for m in (69, 74, 78, 81): put(choir(m, 2.6, 0.1), CTA, 0.13, send=0.9)


def main(out):
    score()
    n = int(3.2 * SR); t = np.arange(n) / SR
    ir = rng.standard_normal((n, 2)) * (np.exp(-t / 0.62) * np.minimum(1, t / 0.012))[:, None]
    ir = filt(filt(ir, "low", 6200), "high", 130); ir /= np.sqrt((ir ** 2).sum(0))
    wet = np.stack([fftconvolve(hall[:, c], ir[:, c])[:N] for c in (0, 1)], 1)
    x = filt(dry + 0.42 * wet, "high", 28)
    np.save(out, x[: int(LENGTH * SR)].astype("f4"))
    print("music peak %.2f rms %.3f" % (np.abs(x).max(), np.sqrt((x ** 2).mean())))


if __name__ == "__main__":
    main(sys.argv[1])
