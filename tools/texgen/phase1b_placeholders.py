"""Generates the phase 1b placeholder textures (items, HUD icons, overlays).

Original pixel art drawn from code. Phase 15's texture pass (tools/texgen) may replace any file.
Run from the repo root:  python3 tools/texgen/phase1b_placeholders.py
"""
import math
import random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/the_zone/textures"


def pixels(rows, palette, size=16):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


def save(img, rel):
    p = ROOT / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def grit(img, seed, amount=18):
    """Desaturated, dirty look: small random darkening on opaque pixels."""
    rnd = random.Random(seed)
    out = img.copy()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if a:
                d = rnd.randint(-amount, amount // 3)
                out.putpixel((x, y), (max(0, min(255, r + d)), max(0, min(255, g + d)), max(0, min(255, b + d)), a))
    return out


K = (28, 30, 26, 255)  # outline

ITEMS = {
    "bottled_water": (["......KK........", ".....KccK.......", ".....KccK.......", "......KK........",
                       ".....KggK.......", "....KgwwgK......", "....KgwwgK......", "....KbbbbK......",
                       "....KbBbbK......", "....KbbbbK......", "....KbBbbK......", "....KbbbbK......",
                       "....KbbbbK......", "....KbbbbK......", ".....KKKK.......", "................"],
                      {"K": K, "c": (70, 90, 110, 255), "g": (180, 196, 200, 200), "w": (220, 230, 232, 220),
                       "b": (96, 140, 168, 230), "B": (140, 180, 200, 230)}),
    "canned_lemonade": (["................", "................", "....KKKKKK......", "...KsssssSK.....",
                         "...KyyyyyyK.....", "...KyYyyyyK.....", "...KyYwwyyK.....", "...KyYwwyyK.....",
                         "...KyYyyyyK.....", "...KyyyyyyK.....", "...KyyyyyyK.....", "...KsssssSK.....",
                         "....KKKKKK......", "................", "................", "................"],
                        {"K": K, "s": (150, 150, 140, 255), "S": (110, 110, 104, 255), "y": (190, 170, 70, 255),
                         "Y": (214, 196, 100, 255), "w": (220, 214, 190, 255)}),
    "energy_drink": (["................", "....KKKKK.......", "...KsssssK......", "...KdddddK......",
                      "...KdgdddK......", "...KdgggdK......", "...KddggdK......", "...KdddgdK......",
                      "...KddgddK......", "...KdgdddK......", "...KdddddK......", "...KdddddK......",
                      "...KsssssK......", "....KKKKK.......", "................", "................"],
                     {"K": K, "s": (150, 150, 140, 255), "d": (40, 46, 44, 255), "g": (120, 170, 70, 255)}),
    "birch_spirit": (["......KK........", "......KrK.......", "......KgK.......", "......KgK.......",
                      ".....KggK.......", "....KgwwgK......", "....KwwwwK......", "....KlLllK......",
                      "....KllllK......", "....KlLlLK......", "....KllllK......", "....KwwwwK......",
                      "....KwwwwK......", "....KwwwwK......", ".....KKKK.......", "................"],
                     {"K": K, "r": (130, 60, 50, 255), "g": (170, 186, 180, 210), "w": (205, 214, 210, 200),
                      "l": (220, 214, 196, 255), "L": (50, 50, 46, 255)}),
    "canned_stew": (["................", "................", "................", "..KKKKKKKKK.....",
                     "..KsssssssK.....", "..KbbbbbbbK.....", "..KbBBBbbbK.....", "..KbBwBbbbK.....",
                     "..KbBBBbbbK.....", "..KbbbbbbbK.....", "..KsssssssK.....", "..KKKKKKKKK.....",
                     "................", "................", "................", "................"],
                    {"K": K, "s": (140, 140, 132, 255), "b": (120, 84, 56, 255), "B": (150, 110, 70, 255),
                     "w": (210, 200, 170, 255)}),
    "army_crackers": (["................", "................", "...KKKKKKKKK....", "..KoooooooooK...",
                       "..KoOOOOOOooK...", "..KocccccccoK...", "..KocCcCcCcoK...", "..KocccccccoK...",
                       "..KocCcCcCcoK...", "..KocccccccoK...", "..KoooooooooK...", "...KKKKKKKKK....",
                       "................", "................", "................", "................"],
                      {"K": K, "o": (92, 100, 62, 255), "O": (120, 128, 80, 255), "c": (200, 176, 120, 255),
                       "C": (160, 136, 90, 255)}),
    "bandage": (["................", "................", "................", "................",
                 ".....KKKKK......", "....KwwwwwK.....", "...KwgwwwgwK....", "...KwwKKKwwK....",
                 "...KwwKKKwwKKKK.", "...KwgwwwgwwwwwK", "....KwwwwwgwwwK.", ".....KKKKKKKKK..",
                 "................", "................", "................", "................"],
                {"K": K, "w": (214, 210, 196, 255), "g": (170, 166, 150, 255)}),
    "field_medkit": (["................", "................", ".....KKKK.......", "....K....K......",
                      "..KKKKKKKKKK....", ".KooooooooooK...", ".KoooowwooooK...", ".KoooowwooooK...",
                      ".KoowwwwwwooK...", ".KoowwwwwwooK...", ".KoooowwooooK...", ".KoooowwooooK...",
                      ".KooooooooooK...", "..KKKKKKKKKK....", "................", "................"],
                     {"K": K, "o": (84, 96, 64, 255), "w": (210, 206, 190, 255)}),
    "rad_purge": (["................", "................", "................", "...KKKKKKKKK....",
                   "..KyyyyyyyyyK...", "..KyKKyyyKKyK...", "..KyKKyyyKKyK...", "..KyyyyKyyyyK...",
                   "..KyyyKKKyyyK...", "..KyyyyyyyyyK...", "..KbbbbbbbbbK...", "..KbwbwbwbwbK...",
                   "..KbbbbbbbbbK...", "...KKKKKKKKK....", "................", "................"],
                  {"K": K, "y": (196, 170, 60, 255), "b": (60, 80, 100, 255), "w": (190, 200, 210, 255)}),
}

# HUD icons: 9x9, light grey so the HUD tints them by severity.
W = (230, 230, 222, 255)
ICONS = {
    "health": [".........", ".WW...WW.", "WWWW.WWWW", "WWWWWWWWW", "WWWWWWWWW", ".WWWWWWW.", "..WWWWW..", "...WWW...", "....W...."],
    "stamina": ["....WW...", "...WW....", "..WW.....", ".WWWWWW..", "....WW...", "...WW....", "..WW.....", ".WW......", "........."],
    "radiation": ["...WWW...", "..WWWWW..", "...WWW...", "....W....", "WW.WWW.WW", "WWW.W.WWW", "WWW...WWW", ".W.....W.", "........."],
    "bleeding": ["....W....", "....W....", "...WWW...", "..WWWWW..", "..WWWWW..", ".WWWWWWW.", ".WWWWWWW.", "..WWWWW..", "...WWW..."],
    "hunger": [".W.W.....", ".W.W..WW.", ".WWW.WWWW", "..W..WWWW", "..W..WWWW", "..W...WW.", "..W...W..", "..W...W..", "........."],
    "thirst": ["W.......W", "W.......W", "W.......W", ".W.....W.", ".WWWWWWW.", ".WWWWWWW.", "..WWWWW..", "..WWWWW..", "..WWWWW.."],
    "fatigue": ["..WWW....", ".WW......", "WW.......", "WW....WWW", "WW......W", "WW.....W.", ".WW...WWW", "..WWW....", "........."],
    "armor": ["WWWWWWWWW", "WWWWWWWWW", "WWWWWWWWW", "WWWWWWWWW", ".WWWWWWW.", ".WWWWWWW.", "..WWWWW..", "...WWW...", "....W...."],
}


def vignette(size=256):
    img = Image.new("RGBA", (size, size))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot((x - c) / c, (y - c) / c) / math.sqrt(2)
            a = max(0.0, min(1.0, (d - 0.35) / 0.65)) ** 1.6
            img.putpixel((x, y), (255, 255, 255, int(a * 255)))
    return img


def static_noise(size=256, seed=7):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            r = rnd.random()
            if r < 0.06:
                v = rnd.randint(150, 255)
                img.putpixel((x, y), (v, v, v, rnd.randint(120, 255)))
            elif r < 0.10:
                img.putpixel((x, y), (10, 10, 10, rnd.randint(80, 200)))
    return img


def main():
    for i, (name, (rows, pal)) in enumerate(ITEMS.items()):
        save(grit(pixels(rows, pal), i), f"item/{name}.png")
    for name, rows in ICONS.items():
        save(pixels(rows, {"W": W}, 9), f"gui/sprites/hud/{name}.png")
    save(vignette(), "misc/vignette.png")
    save(static_noise(), "misc/static.png")


if __name__ == "__main__":
    main()
