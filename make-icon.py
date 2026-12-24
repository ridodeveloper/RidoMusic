#!/usr/bin/env python3
"""Logo Rido Music v9.0, orisinal.

Satu bentuk: huruf R putih tebal di atas hitam pekat, segitiga play
amber tunggal di rongga atas R. Tanpa gradasi, glow, atau detail
kecil, jadi tetap terbaca di ikon launcher 48px. Geometri yang sama
dipakai IconView.LOGO di aplikasi dan vector adaptive icon.
"""
import math
import os

from PIL import Image, ImageDraw

SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
BG = (15, 15, 15, 255)
WHITE = (255, 255, 255, 255)
AMBER = (232, 180, 74, 255)


def r_points(n):
    """Poligon R pada kanvas 108, diskalakan ke n, busur diaproksimasi."""
    u = n / 108.0
    pts = [(34, 78), (34, 30), (58, 30)]
    # Busur kanan atas: elips dari (58,30) ke (60,63) lewat (77,46).
    for i in range(1, 25):
        t = i / 24.0
        ang = -math.pi / 2 + t * math.pi
        x = 58 + 19 * math.cos(ang) + t * 2
        y = 46.5 + 16.5 * math.sin(ang)
        pts.append((x, y))
    pts += [(77, 78), (62, 78), (50, 63), (46, 63), (46, 78)]
    # Diperbesar 1,12x dari tengah supaya mengisi ikon, tetap di zona aman.
    return [((54 + (x - 54) * 1.12) * u, (54 + (y - 54) * 1.12) * u)
            for x, y in pts]


def draw_logo(d, n, with_bg=True):
    if with_bg:
        d.rectangle([0, 0, n, n], fill=BG)
    d.polygon(r_points(n), fill=WHITE)
    u = n / 108.0
    play = [(52, 39), (52, 54), (65, 46.5)]
    d.polygon([((54 + (x - 54) * 1.12) * u, (54 + (y - 54) * 1.12) * u)
               for x, y in play], fill=AMBER)


def make(size, rounded=True):
    ss = 8
    n = size * ss
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_logo(d, n)
    if rounded:
        mask = Image.new("L", (n, n), 0)
        ImageDraw.Draw(mask).rounded_rectangle(
            [0, 0, n - 1, n - 1], radius=int(n * 0.22), fill=255)
        img.putalpha(mask)
    return img.resize((size, size), Image.LANCZOS)


def make_foreground(size):
    """Lapisan foreground adaptive icon, transparan, zona aman 108."""
    ss = 8
    n = size * ss
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    draw_logo(ImageDraw.Draw(img), n, with_bg=False)
    return img.resize((size, size), Image.LANCZOS)


root = os.path.dirname(os.path.abspath(__file__))
for density, px in SIZES.items():
    out_dir = os.path.join(root, "res", f"mipmap-{density}")
    os.makedirs(out_dir, exist_ok=True)
    make(px).save(os.path.join(out_dir, "ic_launcher.png"))
    make(px).save(os.path.join(out_dir, "ic_launcher_round.png"))
make(512).save(os.path.join(root, "ic_launcher-512.png"))
make_foreground(432).save(os.path.join(root, "ic_launcher_foreground-432.png"))
print("logo Rido Music jadi: R putih, play amber, hitam pekat")
