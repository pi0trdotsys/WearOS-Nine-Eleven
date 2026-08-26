#!/usr/bin/env python3
"""Generates the launcher icon for energy-bridge-companion (the phone app).

Same visual language as the watch face: near-black rounded tile, one ember
accent. A lightning bolt is the closest universally-understood glyph for
"energy score" that stays within that language.

    python3 tools/gen_companion_icon.py
"""

import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "energy-bridge-companion", "src", "main", "res")

BG = (15, 18, 24, 255)
ACCENT = (251, 109, 39, 255)

SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def render(size):
    S = 4
    W = size * S
    img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    d.rounded_rectangle([0, 0, W - 1, W - 1], radius=W * 0.22, fill=BG)

    bolt = [(0.60, 0.06), (0.28, 0.54), (0.44, 0.54), (0.22, 0.94),
            (0.66, 0.42), (0.50, 0.42), (0.64, 0.06)]
    d.polygon([(x * W, y * W) for x, y in bolt], fill=ACCENT)

    return img.resize((size, size), Image.LANCZOS)


def main():
    for density, size in SIZES.items():
        out_dir = os.path.join(RES, f"mipmap-{density}")
        os.makedirs(out_dir, exist_ok=True)
        render(size).save(os.path.join(out_dir, "ic_launcher.png"))
        print(f"mipmap-{density}/ic_launcher.png  {size}x{size}")


if __name__ == "__main__":
    main()
