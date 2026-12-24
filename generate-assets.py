#!/usr/bin/env python3
"""Siapkan aset bawaan Rido Music v10.0: font display + artwork original.

Artwork dibuat prosedural dengan PIL, deterministik (seed tetap per file):
hitam/charcoal bersih, bentuk geometris musik (piringan hitam, gelombang
garis, bar equalizer, segitiga play, lengkung), satu aksen amber #E8B44A
per gambar, grain halus monokrom. Tanpa teks, tanpa aurora, tanpa
gradasi pelangi, tanpa partikel, tanpa glow.

Ukuran APK yang besar datang dari aset nyata yang terlihat ini
(resolusi tinggi + detail garis/groove + grain), bukan padding.
"""
import math
import os
import random
import shutil

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.abspath(__file__))
FONTS_DIR = os.path.join(ROOT, "assets", "fonts")
ART_DIR = os.path.join(ROOT, "assets", "art")
FONT_SRC = "/usr/share/fonts/truetype/noto"

FONTS = [
    ("NotoSansDisplay-Regular.ttf", "display_regular.ttf"),
    ("NotoSansDisplay-Medium.ttf", "display_medium.ttf"),
    ("NotoSansDisplay-SemiBold.ttf", "display_semibold.ttf"),
    ("NotoSansDisplay-Bold.ttf", "display_bold.ttf"),
    ("NotoSansDisplay-ExtraBold.ttf", "display_extrabold.ttf"),
]

# Palet: hitam bersih + charcoal + abu netral + satu aksen amber.
BG = (10, 10, 11)
PANEL = (20, 20, 22)
PANEL2 = (28, 28, 31)
PANEL3 = (38, 38, 42)
LINE = (58, 58, 62)
MID = (110, 110, 114)
SOFT = (168, 168, 164)
PAPER = (237, 237, 230)
AMBER = (232, 180, 74)  # #E8B44A
AMBER_DARK = (122, 92, 34)

SS = 2  # supersampling, hasil akhir di-downscale biar tepi halus


def s(v):
    if isinstance(v, (tuple, list)):
        return tuple(x * SS for x in v)
    return v * SS


class Canvas:
    """Kanvas gambar; semua koordinat dalam piksel ukuran akhir."""

    def __init__(self, w, h, bg=BG):
        self.w, self.h = w, h
        self.img = Image.new("RGB", (w * SS, h * SS), bg)
        self.d = ImageDraw.Draw(self.img)

    def rect(self, box, fill=None, outline=None, width=1):
        self.d.rectangle(s(box), fill=fill, outline=outline, width=s(width))

    def rrect(self, box, radius, fill=None, outline=None, width=1):
        self.d.rounded_rectangle(s(box), radius=s(radius), fill=fill,
                                 outline=outline, width=s(width))

    def ellipse(self, box, fill=None, outline=None, width=1):
        self.d.ellipse(s(box), fill=fill, outline=outline, width=s(width))

    def circle(self, cx, cy, r, fill=None, outline=None, width=1):
        self.ellipse((cx - r, cy - r, cx + r, cy + r),
                     fill=fill, outline=outline, width=width)

    def ring(self, cx, cy, r, fill, width=2):
        self.circle(cx, cy, r, outline=fill, width=width)

    def arc(self, cx, cy, r, start, end, fill, width=2):
        self.d.arc(s((cx - r, cy - r, cx + r, cy + r)), start, end,
                   fill=fill, width=s(width))

    def pieslice(self, cx, cy, r, start, end, fill):
        self.d.pieslice(s((cx - r, cy - r, cx + r, cy + r)), start, end,
                        fill=fill)

    def line(self, points, fill, width=2):
        pts = [(x * SS, y * SS) for x, y in points]
        self.d.line(pts, fill=fill, width=s(width), joint="curve")

    def poly(self, points, fill=None, outline=None, width=1):
        pts = [(x * SS, y * SS) for x, y in points]
        self.d.polygon(pts, fill=fill, outline=outline, width=s(width))

    def hatch(self, box, spacing=26, fill=PANEL3, width=2):
        """Arsiran diagonal 45 derajat di dalam kotak (tekstur cetak)."""
        x0, y0, x1, y1 = box
        layer = Image.new("RGB", self.img.size, (0, 0, 0))
        ld = ImageDraw.Draw(layer)
        span = (x1 - x0) + (y1 - y0)
        for off in range(-span, span, spacing):
            ld.line(s((x0 + off, y1, x0 + off + (y1 - y0), y0)),
                    fill=fill, width=s(width))
        mask = Image.new("L", self.img.size, 0)
        ImageDraw.Draw(mask).rectangle(s(box), fill=255)
        self.img.paste(layer, (0, 0), mask)
        self.d = ImageDraw.Draw(self.img)

    def finish(self, seed, grain=6.0):
        img = self.img.resize((self.w, self.h), Image.LANCZOS)
        # Grain halus monokrom: delta yang sama ke semua kanal.
        rng = np.random.default_rng(seed)
        noise = rng.normal(0.0, grain, (self.h, self.w, 1))
        arr = np.clip(np.asarray(img, dtype=np.float32) + noise, 0, 255)
        return Image.fromarray(arr.astype(np.uint8), "RGB")


# ---------------------------------------------------------------- primitif

def vinyl(c, cx, cy, r, amber_label=True, label_ratio=0.34, arc_start=200):
    """Piringan hitam: groove konsentris rapat, label, lubang tengah."""
    c.circle(cx, cy, r, fill=(16, 16, 18))
    c.ring(cx, cy, r, LINE, width=3)
    label_r = r * label_ratio
    groove = r - 14
    i = 0
    while groove > label_r + 16:
        shade = (34, 34, 38) if i % 2 == 0 else (24, 24, 27)
        c.ring(cx, cy, groove, shade, width=2)
        groove -= 9 if i % 5 else 16  # jeda antar lagu sesekali lebih lebar
        i += 1
    # Satu lengkung terang tipis di permukaan, seperti pantulan tepi groove.
    c.arc(cx, cy, r * 0.78, arc_start, arc_start + 70, (86, 86, 90), width=5)
    c.arc(cx, cy, r * 0.62, arc_start + 180, arc_start + 225, (64, 64, 68), width=4)
    if amber_label:
        c.circle(cx, cy, label_r, fill=AMBER)
        for rr in (0.78, 0.58):
            c.ring(cx, cy, label_r * rr, AMBER_DARK, width=2)
    else:
        c.circle(cx, cy, label_r, fill=PANEL2)
        c.ring(cx, cy, label_r, AMBER, width=6)
        c.ring(cx, cy, label_r * 0.7, LINE, width=2)
    c.circle(cx, cy, max(10, r * 0.045), fill=BG)
    c.ring(cx, cy, max(10, r * 0.045), SOFT, width=2)


def play(c, cx, cy, size, fill=AMBER):
    """Segitiga play; size = tinggi segitiga."""
    w = size * 0.86
    c.poly([(cx - w / 2, cy - size / 2), (cx - w / 2, cy + size / 2),
            (cx + w / 2, cy)], fill=fill)


def equalizer(c, x, y_bottom, width, height, bars, seed, amber_index=None,
              fill=SOFT, base=True):
    """Bar equalizer tegak, tinggi deterministik dari seed."""
    rng = random.Random(seed)
    gap = width / bars * 0.38
    bw = width / bars - gap
    heights = []
    level = 0.55
    for _ in range(bars):
        level = min(1.0, max(0.12, level + rng.uniform(-0.34, 0.34)))
        heights.append(level)
    peak = max(heights)
    for i, lv in enumerate(heights):
        bh = height * (0.15 + 0.85 * lv / peak)
        bx = x + i * (bw + gap)
        color = AMBER if i == amber_index else fill
        c.rrect((bx, y_bottom - bh, bx + bw, y_bottom), bw * 0.32, fill=color)
    if base:
        c.rect((x - 6, y_bottom + 14, x + width + 6, y_bottom + 18), fill=LINE)


def waveform(c, x, y, width, amp, cycles, seed, lines=5, amber_line=2,
             phase=0.0, decay=0.0):
    """Gelombang garis sinus bertumpuk; satu garis amber."""
    rng = random.Random(seed)
    for li in range(lines):
        scale = 1.0 - li * 0.16
        drift = rng.uniform(-0.25, 0.25)
        pts = []
        steps = 220
        for i in range(steps + 1):
            t = i / steps
            env = (1.0 - decay * t) * (0.35 + 0.65 * math.sin(math.pi * t) ** 0.7)
            yy = y + math.sin(t * cycles * 2 * math.pi + phase + drift) \
                * amp * scale * env + (li - (lines - 1) / 2) * 13
            pts.append((x + t * width, yy))
        if li == amber_line:
            c.line(pts, AMBER, width=6)
        else:
            shade = 52 + li * 22
            c.line(pts, (shade, shade, shade + 3), width=3)


def jagged(c, x, y, width, amp, seed, amber_span=None):
    """Gelombang patah tajam ala rock; satu ruas amber."""
    rng = random.Random(seed)
    n = 46
    pts = []
    for i in range(n + 1):
        t = i / n
        env = 0.3 + 0.7 * math.sin(math.pi * t)
        yy = y + rng.uniform(-1, 1) * amp * env
        pts.append((x + t * width, yy))
    c.line(pts, SOFT, width=5)
    # Bayangan garis kedua yang lebih redup, digeser ke bawah.
    c.line([(px, py + 34) for px, py in pts], PANEL3, width=4)
    if amber_span is not None:
        a, b = amber_span
        c.line(pts[a:b], AMBER, width=7)


def concentric_arcs(c, cx, cy, r0, r1, count, start, end, width=3,
                    amber_index=None):
    for i in range(count):
        r = r0 + (r1 - r0) * (i / max(1, count - 1))
        if i == amber_index:
            c.arc(cx, cy, r, start, end, AMBER, width=width + 3)
        else:
            shade = 40 + int(46 * i / max(1, count - 1))
            c.arc(cx, cy, r, start, end, (shade, shade, shade + 3), width=width)


def staff(c, x, y, width, rows=5, gap=34, fill=LINE):
    for i in range(rows):
        c.rect((x, y + i * gap, x + width, y + i * gap + 3), fill=fill)


def note(c, cx, cy, size, fill=SOFT):
    """Not musik geometris: kepala elips miring, tangkai, bendera."""
    c.ellipse((cx - size * 0.42, cy - size * 0.3, cx + size * 0.42,
               cy + size * 0.3), fill=fill)
    sx = cx + size * 0.38
    c.rect((sx - 5, cy - size * 1.9, sx + 5, cy), fill=fill)
    c.poly([(sx + 5, cy - size * 1.9), (sx + size * 0.85, cy - size * 1.55),
            (sx + size * 0.85, cy - size * 1.05), (sx + 5, cy - size * 1.35)],
           fill=fill)


# ---------------------------------------------------------------- komposisi

def mood_semua():
    c = Canvas(1600, 1000)
    c.rect((0, 0, 620, 1000), fill=PANEL)
    c.hatch((0, 760, 620, 1000), spacing=30, fill=(26, 26, 29))
    vinyl(c, 1180, 470, 560, amber_label=True, arc_start=150)
    equalizer(c, 110, 640, 420, 380, 9, seed=11, amber_index=5)
    c.ring(1180, 470, 596, PANEL3, width=2)
    return c.finish(seed=101)


def mood_santai():
    c = Canvas(1600, 1000)
    c.rect((0, 640, 1600, 1000), fill=PANEL)
    c.circle(430, 380, 250, fill=(214, 212, 202))          # cakram pucat
    c.circle(430, 380, 250, outline=LINE, width=3)
    c.circle(515, 320, 215, fill=BG)                        # sabit dari irisan
    concentric_arcs(c, 430, 380, 300, 430, 5, 300, 60, amber_index=2)
    waveform(c, 120, 760, 1360, 95, 2.2, seed=22, lines=5, amber_line=2)
    return c.finish(seed=102)


def mood_semangat():
    c = Canvas(1600, 1000)
    c.poly([(0, 1000), (1600, 260), (1600, 1000)], fill=PANEL)
    c.hatch((980, 0, 1600, 300), spacing=34, fill=(24, 24, 27))
    # Bar menanjak diagonal mengikuti bidang miring.
    rng = random.Random(33)
    for i in range(14):
        bx = 110 + i * 76
        bh = 150 + i * 42 + rng.uniform(-40, 60)
        color = AMBER if i == 10 else (SOFT if i % 3 else MID)
        c.rrect((bx, 900 - bh, bx + 44, 900), 14, fill=color)
    c.rect((90, 914, 1230, 920), fill=LINE)
    c.circle(1330, 330, 185, fill=PANEL2)
    c.ring(1330, 330, 185, LINE, width=3)
    play(c, 1345, 330, 170, fill=PAPER)
    return c.finish(seed=103)


def mood_galau():
    c = Canvas(1600, 1000)
    c.rect((0, 0, 1600, 300), fill=PANEL)
    vinyl(c, 800, 1180, 620, amber_label=False, arc_start=250)  # tenggelam
    concentric_arcs(c, 800, 1180, 660, 860, 6, 190, 350, amber_index=None)
    waveform(c, 180, 430, 1240, 120, 1.6, seed=44, lines=5, amber_line=4,
             decay=0.75)
    c.circle(1420, 430, 16, fill=AMBER)  # satu titik amber di ujung gelombang
    return c.finish(seed=104)


def mood_fokus():
    c = Canvas(1600, 1000)
    for gx in range(100, 1600, 100):     # kisi garis halus
        c.rect((gx, 0, gx + 2, 1000), fill=(22, 22, 25))
    for gy in range(100, 1000, 100):
        c.rect((0, gy, 1600, gy + 2), fill=(22, 22, 25))
    cx, cy = 1020, 500
    for i, r in enumerate(range(90, 470, 62)):
        shade = 44 + i * 16
        c.ring(cx, cy, r, (shade, shade, shade + 3), width=3)
    c.arc(cx, cy, 214, -40, 55, AMBER, width=10)  # satu busur amber
    c.rect((cx - 520, cy - 2, cx + 520, cy + 2), fill=LINE)
    c.rect((cx - 2, cy - 460, cx + 2, cy + 460), fill=LINE)
    c.circle(cx, cy, 26, fill=PAPER)
    equalizer(c, 130, 830, 330, 300, 7, seed=55, amber_index=None, fill=MID)
    return c.finish(seed=105)


def mood_dangdut():
    c = Canvas(1600, 1000)
    c.rect((0, 0, 1600, 210), fill=PANEL)
    # Barisan setengah lingkaran berulang, ritme visual kendang.
    for row in range(3):
        y = 330 + row * 215
        offset = 95 if row % 2 else 0
        for i in range(9):
            cx = 60 + offset + i * 190
            fill = PANEL3 if (i + row) % 2 else PANEL2
            if row == 1 and i == 4:
                fill = AMBER
            c.pieslice(cx, y, 92, 0, 180, fill=fill)
            c.arc(cx, y, 92, 0, 180, LINE, width=3)
        c.rect((40, y - 3, 1560, y + 3), fill=LINE)
    waveform(c, 140, 120, 1320, 52, 5.0, seed=66, lines=3, amber_line=-1)
    return c.finish(seed=106)


def mood_pop():
    c = Canvas(1600, 1000)
    c.circle(420, 470, 330, fill=PANEL2)
    c.circle(760, 350, 240, fill=PANEL3)
    c.ring(1080, 620, 300, LINE, width=4)
    c.circle(1080, 620, 300, outline=(44, 44, 48), width=26)
    c.circle(420, 470, 120, fill=AMBER)
    play(c, 432, 470, 110, fill=BG)
    equalizer(c, 880, 880, 560, 260, 11, seed=77, amber_index=None, fill=SOFT)
    c.ring(1350, 230, 90, MID, width=5)
    c.circle(1350, 230, 22, fill=PAPER)
    return c.finish(seed=107)


def mood_rock():
    c = Canvas(1600, 1000)
    c.poly([(0, 0), (560, 0), (240, 1000), (0, 1000)], fill=PANEL)  # bidang miring
    c.hatch((0, 0, 300, 1000), spacing=30, fill=(25, 25, 28))
    vinyl(c, 1520, 130, 430, amber_label=False, arc_start=90)
    jagged(c, 120, 560, 1360, 230, seed=88, amber_span=(20, 27))
    c.rect((110, 880, 1490, 888), fill=LINE)
    for i in range(18):  # takik kecil di garis dasar
        tx = 130 + i * 76
        c.rect((tx, 888, tx + 4, 916), fill=MID)
    return c.finish(seed=108)


def empty_search():
    c = Canvas(1400, 1050)
    c.rect((0, 780, 1400, 1050), fill=PANEL)
    cx, cy, r = 620, 470, 300
    c.circle(cx, cy, r, fill=PANEL)
    c.ring(cx, cy, r, SOFT, width=34)
    c.line([(cx + r * 0.72, cy + r * 0.72), (cx + r * 1.45, cy + r * 1.45)],
           SOFT, width=58)
    waveform(c, cx - 210, cy, 420, 70, 2.0, seed=99, lines=3, amber_line=1)
    concentric_arcs(c, cx, cy, 360, 470, 4, 140, 320)
    return c.finish(seed=201)


def empty_library():
    c = Canvas(1400, 1050)
    c.rect((0, 820, 1400, 1050), fill=PANEL)
    vinyl(c, 930, 430, 320, amber_label=True, arc_start=210)
    # Sampul piringan bersandar: persegi bertumpuk miring.
    for i, (x, fill) in enumerate([(250, PANEL3), (360, PANEL2), (470, (46, 46, 50))]):
        c.poly([(x, 820), (x + 90, 250), (x + 470, 250), (x + 380, 820)],
               fill=fill, outline=LINE, width=3)
    c.poly([(560, 820), (650, 250), (700, 250), (610, 820)], fill=AMBER)
    c.rect((180, 820, 1240, 828), fill=LINE)
    return c.finish(seed=202)


def empty_favorites():
    c = Canvas(1400, 1050)
    c.rect((0, 0, 1400, 260), fill=PANEL)
    vinyl(c, 700, 560, 380, amber_label=False, arc_start=160)
    # Hati geometris di label: dua lingkaran + segitiga.
    hx, hy, hs = 700, 545, 105
    c.circle(hx - hs * 0.52, hy - hs * 0.34, hs * 0.55, fill=AMBER)
    c.circle(hx + hs * 0.52, hy - hs * 0.34, hs * 0.55, fill=AMBER)
    c.poly([(hx - hs * 1.02, hy - hs * 0.12), (hx + hs * 1.02, hy - hs * 0.12),
            (hx, hy + hs * 1.05)], fill=AMBER)
    equalizer(c, 180, 940, 300, 170, 7, seed=111, amber_index=None, fill=MID)
    equalizer(c, 920, 940, 300, 170, 7, seed=112, amber_index=None, fill=MID)
    return c.finish(seed=203)


def empty_history():
    c = Canvas(1400, 1050)
    cx, cy, r = 700, 520, 360
    c.circle(cx, cy, r, fill=PANEL)
    c.ring(cx, cy, r, LINE, width=4)
    for i in range(12):  # takik jam
        a = math.radians(i * 30)
        x1, y1 = cx + math.cos(a) * (r - 46), cy + math.sin(a) * (r - 46)
        x2, y2 = cx + math.cos(a) * (r - 18), cy + math.sin(a) * (r - 18)
        c.line([(x1, y1), (x2, y2)], MID, width=7 if i % 3 == 0 else 4)
    c.arc(cx, cy, r + 56, 120, 395, AMBER, width=12)  # busur putar balik
    tip = math.radians(120)
    tx, ty = cx + math.cos(tip) * (r + 56), cy + math.sin(tip) * (r + 56)
    c.poly([(tx - 6, ty - 44), (tx + 52, ty + 18), (tx - 48, ty + 30)], fill=AMBER)
    c.line([(cx, cy), (cx, cy - 210)], PAPER, width=14)          # jarum menit
    c.line([(cx, cy), (cx + 150, cy + 90)], SOFT, width=18)      # jarum jam
    c.circle(cx, cy, 24, fill=BG)
    c.ring(cx, cy, 24, PAPER, width=5)
    return c.finish(seed=204)


def empty_lyrics():
    c = Canvas(1400, 1050)
    c.rect((880, 0, 1400, 1050), fill=PANEL)
    staff(c, 150, 250, 820, rows=5, gap=52)
    # Baris lirik abstrak: batang-batang tanpa huruf.
    rng = random.Random(121)
    y = 600
    for row in range(4):
        x = 150
        while x < 880:
            w = rng.uniform(70, 190)
            fill = AMBER if (row == 1 and x < 260) else (SOFT if row % 2 else MID)
            c.rrect((x, y, min(x + w, 970), y + 26), 13, fill=fill)
            x += w + 34
        y += 78
    note(c, 1130, 620, 150, fill=PAPER)
    c.ring(1130, 470, 250, PANEL3, width=3)
    c.ring(1130, 470, 205, LINE, width=2)
    return c.finish(seed=205)


def account_banner():
    c = Canvas(1800, 900)
    c.rect((1150, 0, 1800, 900), fill=PANEL)
    vinyl(c, 260, 450, 520, amber_label=True, arc_start=140)
    concentric_arcs(c, 260, 450, 565, 700, 4, 300, 80, amber_index=None)
    equalizer(c, 1230, 700, 470, 420, 10, seed=131, amber_index=7)
    waveform(c, 760, 210, 760, 62, 2.6, seed=132, lines=3, amber_line=-1)
    c.rect((760, 760, 1090, 768), fill=AMBER)
    return c.finish(seed=301)


def playlist_favorites():
    c = Canvas(1200, 1200)
    c.rect((0, 880, 1200, 1200), fill=PANEL)
    c.hatch((0, 880, 1200, 1200), spacing=30, fill=(26, 26, 29))
    vinyl(c, 600, 540, 470, amber_label=False, label_ratio=0.4, arc_start=190)
    hx, hy, hs = 600, 525, 130
    c.circle(hx - hs * 0.52, hy - hs * 0.34, hs * 0.55, fill=AMBER)
    c.circle(hx + hs * 0.52, hy - hs * 0.34, hs * 0.55, fill=AMBER)
    c.poly([(hx - hs * 1.02, hy - hs * 0.12), (hx + hs * 1.02, hy - hs * 0.12),
            (hx, hy + hs * 1.05)], fill=AMBER)
    return c.finish(seed=302)


def playlist_recent():
    c = Canvas(1200, 1200)
    c.rect((0, 0, 1200, 300), fill=PANEL)
    vinyl(c, 600, 620, 460, amber_label=True, arc_start=230)
    c.arc(600, 620, 520, 150, 420, SOFT, width=10)   # busur riwayat
    tip = math.radians(150)
    tx, ty = 600 + math.cos(tip) * 520, 620 + math.sin(tip) * 520
    c.poly([(tx - 52, ty - 20), (tx + 30, ty - 52), (tx + 6, ty + 44)], fill=SOFT)
    equalizer(c, 330, 180, 540, 130, 12, seed=141, amber_index=8, fill=MID,
              base=False)
    return c.finish(seed=303)


ART = [
    ("mood_semua.jpg", mood_semua),
    ("mood_santai.jpg", mood_santai),
    ("mood_semangat.jpg", mood_semangat),
    ("mood_galau.jpg", mood_galau),
    ("mood_fokus.jpg", mood_fokus),
    ("mood_dangdut.jpg", mood_dangdut),
    ("mood_pop.jpg", mood_pop),
    ("mood_rock.jpg", mood_rock),
    ("empty_search.jpg", empty_search),
    ("empty_library.jpg", empty_library),
    ("empty_favorites.jpg", empty_favorites),
    ("empty_history.jpg", empty_history),
    ("empty_lyrics.jpg", empty_lyrics),
    ("account_banner.jpg", account_banner),
    ("playlist_favorites.jpg", playlist_favorites),
    ("playlist_recent.jpg", playlist_recent),
]


def fmt(n):
    return f"{n / 1048576:6.2f} MB" if n >= 1048576 else f"{n / 1024:6.0f} KB"


def main():
    os.makedirs(FONTS_DIR, exist_ok=True)
    os.makedirs(ART_DIR, exist_ok=True)
    total = 0

    print("Font (Noto Sans Display, lisensi OFL):")
    for src_name, dst_name in FONTS:
        src = os.path.join(FONT_SRC, src_name)
        dst = os.path.join(FONTS_DIR, dst_name)
        if os.path.exists(src):
            shutil.copyfile(src, dst)
            size = os.path.getsize(dst)
            total += size
            print(f"  fonts/{dst_name:26s} {fmt(size)}")
        else:
            print(f"  fonts/{dst_name:26s} font sistem {src_name} tidak ada, dilewati")

    print("Artwork (prosedural PIL, JPEG kualitas 90):")
    art_total = 0
    for name, make in ART:
        img = make()
        dst = os.path.join(ART_DIR, name)
        img.save(dst, "JPEG", quality=90, subsampling=1, optimize=True)
        size = os.path.getsize(dst)
        art_total += size
        print(f"  art/{name:26s} {img.width}x{img.height:<5d} {fmt(size)}")

    total += art_total
    print(f"Total artwork: {fmt(art_total)}")
    print(f"Total semua aset (font + artwork): {fmt(total)}")


if __name__ == "__main__":
    main()
