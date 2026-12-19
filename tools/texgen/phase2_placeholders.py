"""Generates the phase 2 placeholder textures (the overloaded HUD icon).

Original pixel art drawn from code, in the same style as phase1b_placeholders.py.
Run from the repo root:  python3 tools/texgen/phase2_placeholders.py
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/the_zone/textures"
W = (230, 230, 222, 255)

# A kettlebell: handle on top, heavy round body. Light grey so the HUD tints it by severity.
OVERLOADED = [
    "..WWWWW..",
    ".W.....W.",
    ".W.....W.",
    "..WWWWW..",
    ".WWWWWWW.",
    "WWWWWWWWW",
    "WWWWWWWWW",
    "WWWWWWWWW",
    ".WWWWWWW.",
]


def main():
    img = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(OVERLOADED):
        for x, ch in enumerate(row):
            if ch == "W":
                img.putpixel((x, y), W)
    p = ROOT / "gui/sprites/hud/overloaded.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


if __name__ == "__main__":
    main()
