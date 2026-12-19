"""Synthesizes the phase 3 sounds: anomaly hums, charge-ups and discharges, the detector beep and the artifact chime.

Every sound is built from noise, filters and tones (no samples). Run from the repo root:
    python3 tools/soundgen/anomalies.py
It needs numpy and ffmpeg (libvorbis) and writes src/main/resources/assets/the_zone/sounds/{anomaly,detector,artifact}/*.ogg.
"""
import subprocess
import wave
from pathlib import Path

import numpy as np

SR = 22050
BASE = Path(__file__).resolve().parents[2] / "src/main/resources/assets/the_zone/sounds"
rng = np.random.default_rng(3)


def t_axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def band(x, low, high):
    """Band-pass by masking the spectrum (fast, fine for synthesis)."""
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    spec[(f < low) | (f > high)] = 0
    return np.fft.irfft(spec, len(x))


def fade(x, fin=0.02, fout=0.1):
    n = len(x)
    e = np.ones(n)
    a, b = int(fin * SR), int(fout * SR)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if b:
        e[-b:] *= np.linspace(1, 0, b)
    return x * e


def write_ogg(samples, rel):
    path = BASE / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    peak = np.max(np.abs(samples)) or 1.0
    data = (samples / peak * 0.85 * 32767).astype(np.int16)
    wav = Path("/tmp") / (path.stem + "_zone.wav")
    with wave.open(str(wav), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "3", str(path)], check=True)
    wav.unlink()


def noise(seconds):
    return rng.standard_normal(int(SR * seconds))


# ---- hums (2.5 s, quiet loops of air) ----
def hum_gravity():
    t = t_axis(2.5)
    wob = 1 + 0.3 * np.sin(2 * np.pi * 0.8 * t)
    x = 0.6 * np.sin(2 * np.pi * 42 * t * wob) + 0.4 * band(noise(2.5), 30, 160) * (0.6 + 0.4 * np.sin(2 * np.pi * 1.3 * t))
    return fade(x, 0.3, 0.6)


def hum_fire():
    t = t_axis(2.5)
    roar = band(noise(2.5), 80, 900) * (0.7 + 0.3 * np.sin(2 * np.pi * 2.1 * t))
    crackle = np.zeros_like(t)
    for _ in range(14):
        i = rng.integers(0, len(t) - 400)
        crackle[i:i + 400] += band(noise(400 / SR), 1500, 6000) * np.exp(-np.arange(400) / 60)
    return fade(roar + 0.6 * crackle, 0.3, 0.6)


def hum_electric():
    t = t_axis(2.5)
    buzz = np.sign(np.sin(2 * np.pi * 100 * t)) * 0.25 + 0.3 * np.sin(2 * np.pi * 200 * t)
    buzz = band(buzz, 80, 3000) * (0.6 + 0.4 * np.sin(2 * np.pi * 3.0 * t))
    snaps = np.zeros_like(t)
    for _ in range(6):
        i = rng.integers(0, len(t) - 300)
        snaps[i:i + 300] += band(noise(300 / SR), 2000, 9000) * np.exp(-np.arange(300) / 40)
    return fade(buzz + snaps, 0.2, 0.5)


def hum_acid():
    t = t_axis(2.5)
    hiss = band(noise(2.5), 2000, 7000) * 0.25
    bubbles = np.zeros_like(t)
    for _ in range(18):
        i = rng.integers(0, len(t) - 1500)
        f0 = rng.uniform(300, 700)
        tt = np.arange(1500) / SR
        bubbles[i:i + 1500] += np.sin(2 * np.pi * f0 * tt * (1 + 3 * tt)) * np.exp(-tt * 40)
    return fade(hiss + bubbles, 0.3, 0.6)


# ---- charge-ups (0.7 s, rising) ----
def charge(kind):
    t = t_axis(0.7)
    rise = (t / t[-1]) ** 2
    if kind == "gravity":
        x = np.sin(2 * np.pi * (40 + 120 * rise) * t) + 0.5 * band(noise(0.7), 40, 400) * rise
    elif kind == "fire":
        x = band(noise(0.7), 100, 1500 + 3000 * rise.mean()) * (0.2 + rise)
    elif kind == "electric":
        x = np.sign(np.sin(2 * np.pi * (60 + 400 * rise) * t)) * (0.2 + rise) * 0.6
        x = band(x, 60, 6000)
    else:
        x = band(noise(0.7), 1500, 6000) * (0.2 + rise) + 0.4 * np.sin(2 * np.pi * (200 + 300 * rise) * t) * rise
    return fade(x, 0.01, 0.05)


# ---- discharges (1.2 s) ----
def discharge(kind):
    t = t_axis(1.2)
    if kind == "gravity":
        x = 1.2 * np.sin(2 * np.pi * 50 * t * np.exp(-t * 1.5)) * np.exp(-t * 3) + band(noise(1.2), 40, 600) * np.exp(-t * 4)
        crunch = band(noise(1.2), 800, 4000) * np.exp(-((t - 0.05) ** 2) / 0.002)
        x = x + 0.8 * crunch
    elif kind == "fire":
        x = band(noise(1.2), 60, 2500) * (1 - np.exp(-t * 30)) * np.exp(-t * 2.2)
    elif kind == "electric":
        x = band(noise(1.2), 300, 9000) * np.exp(-t * 6) + 0.5 * np.sign(np.sin(2 * np.pi * 120 * t)) * np.exp(-t * 4)
        x = x + 0.6 * np.sin(2 * np.pi * 60 * t) * np.exp(-t * 2)
    else:
        x = band(noise(1.2), 800, 8000) * np.exp(-t * 3) + 0.6 * band(noise(1.2), 100, 600) * np.exp(-t * 5)
    return fade(x, 0.002, 0.2)


def beep():
    t = t_axis(0.07)
    x = np.sin(2 * np.pi * 2100 * t) + 0.3 * np.sin(2 * np.pi * 4200 * t)
    return fade(x, 0.003, 0.02)


def chime():
    t = t_axis(1.0)
    x = sum(np.sin(2 * np.pi * f * t) * np.exp(-t * d) for f, d in ((523, 3), (784, 4), (1175, 6)))
    x = x * (1 + 0.2 * np.sin(2 * np.pi * 6 * t))
    return fade(x, 0.01, 0.3)


if __name__ == "__main__":
    for kind, fn in (("gravity", hum_gravity), ("fire", hum_fire), ("electric", hum_electric), ("acid", hum_acid)):
        write_ogg(fn(), f"anomaly/{kind}_hum.ogg")
        write_ogg(charge(kind), f"anomaly/{kind}_charge.ogg")
        write_ogg(discharge(kind), f"anomaly/{kind}_discharge.ogg")
    write_ogg(beep(), "detector/beep.ogg")
    write_ogg(chime(), "artifact/spawn.ogg")
    print("phase 3 sounds written")
