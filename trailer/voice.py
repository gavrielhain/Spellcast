"""The narrator: Kokoro (open-source text to speech), a deep blend of two of its voices, treated for the cinema.

python voice.py MODEL_FOLDER OUT.npy   (the folder holds kokoro-v1.0.onnx and voices-v1.0.bin)
"""
import sys
import numpy as np
from scipy.signal import butter, sosfilt, resample_poly, fftconvolve
from kokoro_onnx import Kokoro
from film import SR, LENGTH, LINES

PITCH = 0.92  # a little deeper than the model speaks


def band(x, kind, f, order=2):
    return sosfilt(butter(order, f, kind, fs=SR, output="sos"), x, axis=0)


def shelf(x, f, db):
    return x + band(x, "low" if f < 1000 else "high", f, 1) * (10 ** (db / 20) - 1)


def compress(x, thr=0.18, ratio=3.0, att=0.004, rel=0.12):
    env = np.zeros(len(x)); e = 0.0
    a, r = np.exp(-1 / (att * SR)), np.exp(-1 / (rel * SR))
    for i, v in enumerate(np.abs(x)):
        e = (a if v > e else r) * (e - v) + v
        env[i] = e
    return x * np.where(env > thr, (np.maximum(env, 1e-6) / thr) ** (1 / ratio - 1), 1.0)


def main(models, out):
    k = Kokoro(f"{models}/kokoro-v1.0.onnx", f"{models}/voices-v1.0.bin")
    style = 0.6 * k.get_voice_style("bm_lewis") + 0.4 * k.get_voice_style("am_michael")
    rng = np.random.default_rng(5)
    n = int(1.1 * SR); t = np.arange(n) / SR
    room = rng.standard_normal((n, 2)) * np.exp(-t / 0.22)[:, None]
    room[: int(0.018 * SR)] = 0
    room = band(band(room, "low", 5200), "high", 260)
    room /= np.sqrt((room ** 2).sum(0))
    dry = np.zeros(int(LENGTH * SR))
    for at, text, gain in LINES:
        x, sr = k.create(text, voice=style, speed=0.88 / PITCH, lang="en-us")
        x = np.trim_zeros(np.where(np.abs(x) < 0.004, 0, x))
        # Slower playback = deeper; the model spoke faster to make up for it.
        x = resample_poly(x, int(SR / PITCH / 100), sr // 100)
        x = shelf(shelf(band(x, "high", 60), 170, 4.0), 3800, 3.0)
        x = compress(x / np.abs(x).max() * 0.8)
        x = np.tanh(1.5 * x / np.abs(x).max()) / np.tanh(1.5)  # a little warmth
        i = int(at * SR); m = min(len(x), len(dry) - i)
        dry[i:i + m] += gain * x[:m]
        print(f"{at:6.2f} - {at + len(x) / SR:5.2f}  {text}")
    wet = np.stack([fftconvolve(dry, room[:, c])[: len(dry)] for c in (0, 1)], 1)
    np.save(out, (0.86 * dry[:, None] + 0.17 * wet).astype("f4"))


if __name__ == "__main__":
    main(*sys.argv[1:])
