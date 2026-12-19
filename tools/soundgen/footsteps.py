"""Synthesizes the Zone footstep sounds: four original variants for each surface.

Every sound is built from noise, filters and decaying tones (no samples). Run from the repo root:
    python3 tools/soundgen/footsteps.py
It needs numpy and ffmpeg (libvorbis) and writes src/main/resources/assets/the_zone/sounds/footstep/<surface><n>.ogg.
"""
import subprocess
import wave
from pathlib import Path

import numpy as np

SR = 22050
OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/the_zone/sounds/footstep"
VARIANTS = 4


def t_axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def lowpass(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / SR)
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc = (1 - a) * v + a * acc
        y[i] = acc
    return y


def bandpass(x, low, high):
    return lowpass(x, high) - lowpass(x, low)


def env(t, attack, decay):
    e = np.exp(-t / decay)
    if attack > 0:
        e *= np.clip(t / attack, 0, 1)
    return e


def thump(t, rng, freq=70.0, decay=0.035, amp=0.9):
    f = freq * rng.uniform(0.9, 1.1)
    return amp * np.sin(2 * np.pi * f * t) * env(t, 0.002, decay)


def heel_toe(make, rng, gap=None):
    """Two contacts, heel then toe, like a boot."""
    gap = gap if gap is not None else rng.uniform(0.045, 0.07)
    first = make(rng, 1.0)
    second = make(rng, rng.uniform(0.45, 0.65))
    n = int(gap * SR)
    out = np.zeros(max(len(first), n + len(second)))
    out[: len(first)] += first
    out[n: n + len(second)] += second
    return out


def dirt(rng, k):
    t = t_axis(0.16)
    noise = lowpass(rng.standard_normal(len(t)), 700) * env(t, 0.003, 0.04)
    return k * (thump(t, rng) + 1.4 * noise)


def grass(rng, k):
    t = t_axis(0.22)
    rustle = bandpass(rng.standard_normal(len(t)), 1800, 5200)
    grain = (rng.random(len(t)) < 0.25).astype(float)
    rustle *= lowpass(grain, 300) * 3 * env(t, 0.01, 0.07)
    return k * (0.6 * thump(t, rng) + 0.8 * lowpass(rng.standard_normal(len(t)), 600) * env(t, 0.003, 0.03) + rustle)


def gravel(rng, k):
    t = t_axis(0.2)
    clicks = np.zeros(len(t))
    for _ in range(rng.integers(40, 70)):
        pos = int(abs(rng.normal(0.02, 0.035)) * SR)
        if pos < len(t):
            clicks[pos] += rng.uniform(-1, 1)
    crunch = bandpass(clicks, 900, 4500) * 6
    return k * (0.7 * thump(t, rng) + crunch * env(t, 0.0, 0.08))


def stone(rng, k):
    t = t_axis(0.14)
    click = bandpass(rng.standard_normal(len(t)), 1500, 7000) * env(t, 0.0, 0.004) * 2.5
    ring = sum(a * np.sin(2 * np.pi * f * rng.uniform(0.95, 1.05) * t) for f, a in ((1150, 0.25), (2350, 0.15), (3700, 0.08)))
    return k * (0.8 * thump(t, rng, 90, 0.02) + click + ring * env(t, 0.0, 0.03))


def wood(rng, k):
    t = t_axis(0.2)
    body = sum(a * np.sin(2 * np.pi * f * rng.uniform(0.93, 1.07) * t) for f, a in ((175, 0.8), (410, 0.45), (870, 0.15)))
    click = bandpass(rng.standard_normal(len(t)), 1200, 5000) * env(t, 0.0, 0.003) * 1.5
    return k * (body * env(t, 0.001, 0.05) + click)


def metal(rng, k):
    t = t_axis(0.45)
    partials = ((520, 0.35, 0.18), (1370, 0.25, 0.12), (2210, 0.18, 0.09), (3530, 0.1, 0.06))
    ring = sum(a * np.sin(2 * np.pi * f * rng.uniform(0.97, 1.03) * t) * env(t, 0.0, d) for f, a, d in partials)
    click = bandpass(rng.standard_normal(len(t)), 2000, 8000) * env(t, 0.0, 0.004) * 2
    return k * (0.6 * thump(t, rng, 80, 0.03) + ring + click)


def sand(rng, k):
    t = t_axis(0.2)
    hiss = bandpass(rng.standard_normal(len(t)), 700, 3200) * env(t, 0.015, 0.06) * 1.6
    return k * (0.35 * thump(t, rng, 60, 0.03) + hiss)


def snow(rng, k):
    t = t_axis(0.24)
    grains = (rng.random(len(t)) < 0.08).astype(float) * rng.uniform(-1, 1, len(t))
    crunch = bandpass(grains, 1500, 4500) * 9 * env(t, 0.02, 0.08)
    squeak = 0.12 * np.sin(2 * np.pi * (900 + 400 * t / t[-1]) * t) * env(t, 0.02, 0.05)
    return k * (0.5 * thump(t, rng, 65, 0.03) + crunch + squeak)


def mud(rng, k):
    t = t_axis(0.3)
    f = 320 * np.exp(-t * 6) + 110
    phase = 2 * np.pi * np.cumsum(f) / SR
    tone = 0.45 * np.sin(phase + 2 * np.sin(2 * np.pi * 23 * t)) * env(t, 0.02, 0.08)
    slop = lowpass(rng.standard_normal(len(t)), 900) * env(t, 0.01, 0.06) * 1.6
    return k * (0.6 * thump(t, rng, 55, 0.05) + tone + slop)


SURFACES = {"dirt": dirt, "grass": grass, "gravel": gravel, "stone": stone, "wood": wood,
            "metal": metal, "sand": sand, "snow": snow, "mud": mud}


def write_ogg(samples, path):
    peak = np.max(np.abs(samples)) or 1.0
    data = (samples / peak * 0.85 * 32767).astype(np.int16)
    wav = Path("/tmp") / (path.stem + ".wav")
    with wave.open(str(wav), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "3", str(path)], check=True)
    wav.unlink()


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for s_index, (name, make) in enumerate(SURFACES.items()):
        for v in range(1, VARIANTS + 1):
            rng = np.random.default_rng(1000 * s_index + v)
            samples = heel_toe(make, rng)
            fade = min(len(samples), int(0.01 * SR))
            samples[-fade:] *= np.linspace(1, 0, fade)
            write_ogg(samples, OUT / f"{name}{v}.ogg")


if __name__ == "__main__":
    main()
