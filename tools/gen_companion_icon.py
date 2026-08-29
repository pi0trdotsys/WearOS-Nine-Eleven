#!/usr/bin/env python3
"""Generates the energy-bridge-companion app icon: a launcher-icon-sized
riff on the watch face's own dial - a thick ring-arc with a gradient stroke
(ember -> magenta, two of the watch face's own theme accents) and a bright
dot at one end, like the seconds indicator, over a near-black rounded
square with a soft matching glow. Same near-black/single-accent visual
language as tools/gen_art.py, just introduced to a second accent color for
one deliberate two-tone gradient rather than the watch face's flat,
single-accent-per-theme rule.

    python3 tools/gen_companion_icon.py
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "energy-bridge-companion", "src", "main", "res")

BG = (8, 9, 15)
EMBER = (251, 109, 39)
MAGENTA = (255, 61, 139)

SIZE = 768          # supersampled master
DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def rounded_square(size, radius_frac, color):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = size * radius_frac
    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=r, fill=color + (255,))
    return img


def radial_glow(size, center, radius, color, peak_alpha):
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse([center[0] - radius, center[1] - radius,
               center[0] + radius, center[1] + radius],
              fill=color + (peak_alpha,))
    return layer.filter(ImageFilter.GaussianBlur(radius * 0.5))


def gradient_arc(size, cx, cy, r, a0, a1, width, c0, c1, n=420):
    """Approximates a gradient-stroked arc as a dense trail of overlapping,
    colour-interpolated dots - PIL has no native gradient stroke, and
    straight line segments leave a faceted/serrated edge where consecutive
    segments meet at an angle."""
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rad = width / 2
    for i in range(n + 1):
        t = i / n
        ang = math.radians(a0 + (a1 - a0) * t)
        px, py = cx + r * math.cos(ang), cy + r * math.sin(ang)
        col = lerp(c0, c1, t)
        d.ellipse([px - rad, py - rad, px + rad, py + rad], fill=col + (255,))
    return layer


def build_icon():
    img = rounded_square(SIZE, 0.222, BG)

    cx, cy = SIZE * 0.5, SIZE * 0.46
    ring_r = SIZE * 0.235
    stroke = SIZE * 0.075

    # soft two-tone glow behind the ring, warmer at the dot end
    img.alpha_composite(radial_glow(SIZE, (int(cx + ring_r * 0.3), int(cy - ring_r * 0.75)),
                                     int(SIZE * 0.30), MAGENTA, 130))
    img.alpha_composite(radial_glow(SIZE, (int(cx), int(cy + SIZE * 0.02)),
                                     int(SIZE * 0.34), EMBER, 90))

    # 270 degree ring, open at the bottom - same "dial fragment" as the
    # watch face's own minute ring, gradient ember -> magenta
    arc = gradient_arc(SIZE, cx, cy, ring_r, 45, 315, round(stroke), EMBER, MAGENTA)
    img.alpha_composite(arc)

    # bright dot at the gradient's magenta end, echoing the seconds capsule
    dot_a = math.radians(315)
    dx, dy = cx + ring_r * math.cos(dot_a), cy + ring_r * math.sin(dot_a)
    dot_r = stroke * 0.62
    img.alpha_composite(radial_glow(SIZE, (int(dx), int(dy)), int(dot_r * 3.2), MAGENTA, 160))
    d = ImageDraw.Draw(img)
    d.ellipse([dx - dot_r, dy - dot_r, dx + dot_r, dy + dot_r], fill=MAGENTA + (255,))

    # three small chips under the ring - the energy bar's own motif, in miniature
    chip_w, chip_h, gap = SIZE * 0.052, SIZE * 0.052, SIZE * 0.028
    total = chip_w * 3 + gap * 2
    x0 = cx - total / 2
    y0 = cy + ring_r + stroke * 0.95
    for i in range(3):
        x = x0 + i * (chip_w + gap)
        col = lerp(EMBER, MAGENTA, i / 2)
        d.rounded_rectangle([x, y0, x + chip_w, y0 + chip_h], radius=chip_w * 0.22,
                             fill=col + (255,))

    return img


def main():
    master = build_icon()
    for density, px in DENSITIES.items():
        out_dir = os.path.join(OUT, f"mipmap-{density}")
        os.makedirs(out_dir, exist_ok=True)
        master.resize((px, px), Image.LANCZOS).save(os.path.join(out_dir, "ic_launcher.png"))
        print(f"mipmap-{density}/ic_launcher.png  {px}x{px}")


if __name__ == "__main__":
    main()
