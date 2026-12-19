"""Generates the phase 3 textures: anomaly marker icons, the detector, the bolt, eight artifacts and the haze overlay.

Original art drawn from code (shapes, noise and shading), in the same gritty, desaturated style as phase 1b.
Run from the repo root:  python3 tools/texgen/phase3_anomalies.py
"""
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/the_zone/textures"
K = (28, 30, 26, 255)


def save(img, rel):
    p = ROOT / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3] if len(c) > 3 else 255,)


def blob(seed, base, hi, lo, radius=5.5, lumps=0.9, cx=7.5, cy=8.0, spikes=0, glow=None):
    """A lumpy round object with light from the top left, an outline and grit."""
    rnd = random.Random(seed)
    phases = [rnd.uniform(0, math.tau) for _ in range(4)]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    def r_at(a):
        r = radius + lumps * 0.5 * (math.sin(3 * a + phases[0]) + math.sin(5 * a + phases[1]) * 0.6)
        if spikes:
            r += 1.6 * max(0.0, math.cos(spikes * a + phases[2])) ** 6
        return r
    inside = [[False] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            if d <= r_at(a):
                inside[y][x] = True
                light = (-dx - dy) / (radius * 2) + 0.5
                c = base
                if light > 0.75:
                    c = hi
                elif light < 0.3:
                    c = lo
                c = shade(c, 1 + rnd.uniform(-0.08, 0.04))
                if glow and d < radius * 0.45:
                    c = glow
                img.putpixel((x, y), c)
    for y in range(16):
        for x in range(16):
            if not inside[y][x] and any(0 <= x + ox < 16 and 0 <= y + oy < 16 and inside[y + oy][x + ox]
                                        for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), K)
    return img


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img.putpixel((x, y), c)


def detector():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rect(img, 4, 2, 11, 14, K)
    rect(img, 5, 3, 10, 13, (86, 90, 80, 255))
    rect(img, 5, 3, 10, 3, (110, 114, 104, 255))
    rect(img, 6, 5, 9, 8, (30, 44, 34, 255))           # screen
    for x, h in ((6, 1), (7, 2), (8, 3), (9, 2)):       # signal bars
        rect(img, x, 8 - h, x, 8, (120, 200, 110, 255))
    rect(img, 6, 10, 7, 11, (60, 62, 56, 255))          # buttons
    rect(img, 9, 10, 9, 10, (180, 60, 40, 255))          # red led
    rect(img, 10, 0, 10, 2, K)                           # antenna
    img.putpixel((10, 0), (150, 150, 140, 255))
    return img


def bolt():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    steel, dark, hi = (128, 130, 124, 255), (84, 86, 82, 255), (170, 172, 164, 255)
    for i in range(9):                                   # shank, diagonal
        x, y = 4 + i, 11 - i
        img.putpixel((x, y), steel)
        img.putpixel((x, y + 1), dark if i % 2 else steel)
    for x, y in ((3, 11), (4, 13), (2, 12), (3, 12), (3, 13), (4, 12), (5, 12), (4, 11)):   # hex head
        img.putpixel((x, y), dark)
    img.putpixel((3, 12), hi)
    rect(img, 2, 10, 2, 10, K)
    rect(img, 5, 14, 5, 14, K)
    rect(img, 13, 2, 13, 2, K)
    return img


def marker(kind):
    """Creative-only item for placing an anomaly: a dashed ring with the kind's colour."""
    col = {"gravity": (150, 140, 120, 255), "fire": (210, 120, 60, 255),
           "electric": (140, 180, 230, 255), "acid": (150, 190, 70, 255)}[kind]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(32):
        a = i / 32 * math.tau
        if i % 4 == 3:
            continue
        x, y = int(7.5 + 6 * math.cos(a) + 0.5), int(7.5 + 6 * math.sin(a) + 0.5)
        img.putpixel((min(15, x), min(15, y)), col)
    rect(img, 7, 7, 8, 8, shade(col, 1.2))
    rect(img, 6, 7, 6, 8, shade(col, 0.7))
    rect(img, 9, 7, 9, 8, shade(col, 0.7))
    return img


def haze():
    """Soft, mostly transparent blotches that wobble over the screen near an anomaly."""
    size = 256
    rnd = random.Random(31)
    img = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    px = img.load()
    waves = [(rnd.uniform(0.02, 0.06), rnd.uniform(0.02, 0.06), rnd.uniform(0, math.tau)) for _ in range(6)]
    for y in range(size):
        for x in range(size):
            v = 0.0
            for fx, fy, ph in waves:
                # Whole periods across the tile so it tiles without seams.
                kx = round(fx * size / math.tau) * math.tau / size
                ky = round(fy * size / math.tau) * math.tau / size
                v += math.sin(x * kx + y * ky + ph)
            v = (v / len(waves) + 1) / 2
            a = max(0.0, v - 0.45) / 0.55
            px[x, y] = (255, 255, 255, int(a * a * 150))
    return img


ARTIFACTS = {
    # gravity
    "lodestone_knot": dict(seed=1, base=(92, 88, 84, 255), hi=(140, 134, 126, 255), lo=(56, 54, 52, 255), lumps=1.6),
    "feather_husk": dict(seed=2, base=(186, 178, 156, 255), hi=(222, 216, 196, 255), lo=(140, 132, 112, 255), radius=4.8, lumps=0.6, spikes=5),
    # fire
    "ember_heart": dict(seed=3, base=(150, 64, 40, 255), hi=(206, 120, 64, 255), lo=(92, 36, 28, 255), glow=(240, 190, 100, 255)),
    "cinder_glass": dict(seed=4, base=(70, 64, 66, 255), hi=(170, 110, 90, 255), lo=(40, 36, 38, 255), radius=5.0, spikes=3),
    # electric
    "spark_coil": dict(seed=5, base=(96, 116, 140, 255), hi=(170, 200, 232, 255), lo=(60, 70, 88, 255), radius=5.0, spikes=7),
    "quiet_cell": dict(seed=6, base=(110, 120, 128, 255), hi=(160, 172, 180, 255), lo=(70, 78, 84, 255), radius=4.6, lumps=0.3, glow=(190, 220, 240, 255)),
    # acid
    "mire_pearl": dict(seed=7, base=(150, 166, 110, 255), hi=(206, 216, 170, 255), lo=(98, 112, 70, 255), radius=4.6, lumps=0.2),
    "bile_stone": dict(seed=8, base=(118, 128, 54, 255), hi=(170, 182, 90, 255), lo=(78, 84, 36, 255), lumps=1.4, glow=(196, 214, 96, 255)),
}

if __name__ == "__main__":
    save(detector(), "item/anomaly_detector.png")
    save(bolt(), "item/bolt.png")
    for kind in ("gravity", "fire", "electric", "acid"):
        save(marker(kind), f"item/{kind}_anomaly.png")
    for name, kw in ARTIFACTS.items():
        save(blob(**kw), f"item/{name}.png")
    save(haze(), "misc/haze.png")
    print("phase 3 textures written")
