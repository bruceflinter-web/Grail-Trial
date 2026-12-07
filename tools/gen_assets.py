#!/usr/bin/env python3
"""Generates every texture/model used by Grail Trial (all art is original and procedurally drawn).
Run from the repo root:  python3 tools/gen_assets.py
Reads src/main/java/com/grailtrial/data/Servants.java so new abilities automatically get icons."""
import json, math, os, re, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageChops

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/grailtrial")
JAVA = os.path.join(ROOT, "src/main/java/com/grailtrial/data/Servants.java")
random.seed(7)

PALS = {
    "gold": 0xFFD84A, "orange": 0xFF8A3D, "red": 0xFF3030, "pink": 0xFF8FC0, "purple": 0x9B5BFF,
    "blue": 0x5FA8FF, "cyan": 0x4FE0D0, "green": 0x7BE07B, "white": 0xF5F5FF, "dark": 0x7A2FD0,
}
CLASS_COLORS = {"SABER": 0x5B9BFF, "ARCHER": 0xE5604D, "LANCER": 0x3FC7E8, "RIDER": 0xD08BF0,
                "CASTER": 0x8F7BFF, "ASSASSIN": 0x9AA3B8, "BERSERKER": 0xE8843A, "RULER": 0xF3E7A8, "AVENGER": 0xC2283C}
CLASS_GLYPH = {"SABER": "sword", "ARCHER": "bow", "LANCER": "spear", "RIDER": "wings",
               "CASTER": "rune", "ASSASSIN": "dagger", "BERSERKER": "axe", "RULER": "banner", "AVENGER": "flame"}


def rgb(c): return ((c >> 16) & 255, (c >> 8) & 255, c & 255)
def mix(a, b, t): return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))
def white(c, t): return mix(c, (255, 255, 255), t)
def dark(c, t): return mix(c, (0, 0, 0), t)

def save(img, *parts):
    path = os.path.join(ASSETS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

def radial(size, cx, cy, sigma, color, strength=1.0):
    ys, xs = np.mgrid[0:size, 0:size]
    d2 = (xs - cx) ** 2 + (ys - cy) ** 2
    a = np.exp(-d2 / (2 * sigma ** 2)) * strength
    arr = np.zeros((size, size, 4), np.uint8)
    arr[..., 0], arr[..., 1], arr[..., 2] = color
    arr[..., 3] = np.clip(a * 255, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")

def glow_layer(mask, color, blur, strength=1.0):
    g = mask.filter(ImageFilter.GaussianBlur(blur)).point(lambda v: min(255, int(v * strength)))
    layer = Image.new("RGBA", mask.size, color + (0,))
    layer.putalpha(g)
    return layer

def colorize(mask, top, bottom):
    w, h = mask.size
    arr = np.zeros((h, w, 4), np.uint8)
    t = np.linspace(0, 1, h)[:, None]
    for i in range(3):
        arr[..., i] = (top[i] * (1 - t) + bottom[i] * t).astype(np.uint8)
    arr[..., 3] = np.array(mask)
    return Image.fromarray(arr, "RGBA")

# ============================================================ FX SPRITES (256x256) ============================================================
S = 256

def sprite_circle(base):
    c = rgb(base); hi = white(c, .6)
    m = Image.new("L", (S, S), 0); d = ImageDraw.Draw(m)
    cx = cy = 128
    d.ellipse([cx - 122, cy - 122, cx + 122, cy + 122], outline=255, width=6)
    d.ellipse([cx - 112, cy - 112, cx + 112, cy + 112], outline=255, width=2)
    d.ellipse([cx - 84, cy - 84, cx + 84, cy + 84], outline=255, width=4)
    d.ellipse([cx - 42, cy - 42, cx + 42, cy + 42], outline=255, width=3)
    d.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=255)
    for i in range(36):
        a = math.radians(i * 10)
        r0, r1 = 88, 108 if i % 3 else 104
        if i % 3 == 0:
            r0, r1 = 90, 106
            d.line([(cx + math.cos(a) * r0, cy + math.sin(a) * r0), (cx + math.cos(a) * r1, cy + math.sin(a) * r1)], fill=255, width=4)
        else:
            d.line([(cx + math.cos(a) * 96, cy + math.sin(a) * 96), (cx + math.cos(a) * 104, cy + math.sin(a) * 104)], fill=255, width=2)
    for k in range(2):  # hexagram
        pts = [(cx + math.cos(math.radians(90 + k * 60 + i * 120)) * 84, cy + math.sin(math.radians(90 + k * 60 + i * 120)) * 84) for i in range(3)]
        d.polygon(pts, outline=255, width=3)
    for i in range(6):
        a = math.radians(i * 60 + 30)
        x, y = cx + math.cos(a) * 62, cy + math.sin(a) * 62
        d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=255)
    for i in range(12):  # outer runes (small angular glyphs)
        a = math.radians(i * 30 + 15)
        x, y = cx + math.cos(a) * 117, cy + math.sin(a) * 117
        d.line([(x - 3, y - 3), (x + 3, y + 3)], fill=255, width=2)
        d.line([(x - 3, y + 3), (x + 3, y - 3)], fill=255, width=2)
    img = glow_layer(m, c, 5, 1.6)
    img = Image.alpha_composite(img, glow_layer(m, c, 2, 1.2))
    return Image.alpha_composite(img, colorize(m, hi, white(c, .25)))

def sprite_ring(base):
    c = rgb(base)
    m = Image.new("L", (S, S), 0); d = ImageDraw.Draw(m)
    d.ellipse([128 - 118, 128 - 118, 128 + 118, 128 + 118], outline=255, width=14)
    core = Image.new("L", (S, S), 0); dc = ImageDraw.Draw(core)
    dc.ellipse([128 - 118, 128 - 118, 128 + 118, 128 + 118], outline=255, width=5)
    img = glow_layer(m, c, 7, 1.7)
    img = Image.alpha_composite(img, colorize(m, c, c))
    return Image.alpha_composite(img, colorize(core, (255, 255, 255), white(c, .8)))

def sprite_slash(base):
    c = rgb(base)
    R = 108
    def crescent(T, span):
        pts = []
        N = 90
        for i in range(N + 1):
            th = math.radians(-span + 2 * span * i / N)
            pts.append((128 + math.sin(th) * R, 128 - math.cos(th) * R))
        for i in range(N, -1, -1):
            th = math.radians(-span + 2 * span * i / N)
            taper = max(0.0, math.cos(th * 90 / span)) ** 0.7
            r = R - T * taper
            pts.append((128 + math.sin(th) * r, 128 - math.cos(th) * r))
        m = Image.new("L", (S, S), 0)
        ImageDraw.Draw(m).polygon(pts, fill=255)
        return m
    outer = crescent(46, 78)
    inner = crescent(22, 70)
    img = glow_layer(outer, c, 7, 1.8)
    img = Image.alpha_composite(img, colorize(outer, c, dark(c, .1)))
    return Image.alpha_composite(img, colorize(inner, (255, 255, 255), white(c, .85)))

def sprite_star(base):
    c = rgb(base)
    img = radial(S, 128, 128, 38, c, 0.85)
    m = Image.new("L", (S, S), 0); d = ImageDraw.Draw(m)
    def spike(angle, length, width):
        a = math.radians(angle)
        tip = (128 + math.cos(a) * length, 128 + math.sin(a) * length)
        tip2 = (128 - math.cos(a) * length, 128 - math.sin(a) * length)
        n = (-math.sin(a) * width, math.cos(a) * width)
        d.polygon([tip, (128 + n[0], 128 + n[1]), tip2, (128 - n[0], 128 - n[1])], fill=255)
    spike(90, 124, 11); spike(0, 124, 11); spike(45, 84, 7); spike(135, 84, 7)
    for ang in (22, 67, 112, 157):
        spike(ang, 58, 4)
    core = radial(S, 128, 128, 14, (255, 255, 255), 1.4)
    img = Image.alpha_composite(img, glow_layer(m, c, 4, 1.4))
    img = Image.alpha_composite(img, colorize(m, white(c, .7), c))
    return Image.alpha_composite(img, core)

def gen_fx_sprites():
    kinds = {"circle": sprite_circle, "ring": sprite_ring, "slash": sprite_slash, "star": sprite_star}
    for pname, pc in PALS.items():
        for kind, fn in kinds.items():
            img = fn(pc)
            save(img, "textures/item/fx", f"{kind}_{pname}.png")
            name = f"fx_{kind}_{pname}"
            model = {
                "textures": {"0": f"grailtrial:item/fx/{kind}_{pname}", "particle": f"grailtrial:item/fx/{kind}_{pname}"},
                "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "shade": False,
                              "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#0"},
                                        "south": {"uv": [0, 0, 16, 16], "texture": "#0"}}}],
            }
            with open(os.path.join(ASSETS, "models/item", name + ".json"), "w") as f:
                json.dump(model, f, indent=1)
            with open(os.path.join(ASSETS, "items", name + ".json"), "w") as f:
                json.dump({"model": {"type": "minecraft:model", "model": f"grailtrial:item/{name}"}}, f, indent=1)

# ============================================================ GLYPHS (draw into an L mask, 256x256) ============================================================
def rot(mask, deg):
    return mask.rotate(deg, resample=Image.BICUBIC, center=(128, 128))

def poly(d, pts): d.polygon(pts, fill=255)

def g_sword(d, big=False):
    w = 20 if big else 14
    poly(d, [(128, 22), (128 + w, 56), (128 + w, 168), (128 - w, 168), (128 - w, 56)])
    d.line([(128, 52), (128, 160)], fill=0, width=4 if big else 3)
    gw = 52 if big else 42
    d.rounded_rectangle([128 - gw, 168, 128 + gw, 184], radius=7, fill=255)
    if big:
        poly(d, [(128 - gw, 168), (128 - gw - 16, 154), (128 - gw + 6, 176)])
        poly(d, [(128 + gw, 168), (128 + gw + 16, 154), (128 + gw - 6, 176)])
    d.rounded_rectangle([121, 184, 135, 214], radius=4, fill=255)
    d.ellipse([114, 210, 142, 236], fill=255)

def g_crossblades(d):
    a = Image.new("L", (256, 256), 0); g_sword(ImageDraw.Draw(a))
    a = a.resize((200, 200)); full = Image.new("L", (256, 256), 0); full.paste(a, (28, 28))
    r1, r2 = rot(full, 40), rot(full, -40)
    m = ImageChops.lighter(r1, r2)
    d._image.paste(m, (0, 0))

def g_beam(d):
    poly(d, [(36, 112), (210, 70), (222, 128), (210, 186), (36, 144)])
    d.ellipse([22, 98, 70, 158], fill=255)
    d.ellipse([46, 112, 62, 144], fill=0)
    for y in (84, 172):
        d.line([(120, 128), (230, y if y < 128 else y)], fill=255, width=5)
    for i in range(5):
        x = 90 + i * 28
        d.ellipse([x - 4, 120 - 0, x + 4, 128 + 4], fill=0)

def g_shield(d):
    poly(d, [(128, 26), (214, 58), (206, 140), (128, 230), (50, 140), (42, 58)])
    d.line([(128, 54), (128, 196)], fill=0, width=9)
    d.line([(74, 104), (182, 104)], fill=0, width=9)

def g_dome(d):
    d.pieslice([34, 70, 222, 258], 180, 360, fill=255)
    d.pieslice([64, 100, 192, 228], 180, 360, fill=0)
    d.pieslice([92, 128, 164, 200], 180, 360, fill=255)
    d.rectangle([30, 166, 226, 186], fill=255)

def g_spear(d):
    poly(d, [(128, 14), (150, 62), (128, 118), (106, 62)])
    d.line([(128, 40), (128, 98)], fill=0, width=4)
    d.rectangle([122, 112, 134, 232], fill=255)
    d.polygon([(122, 196), (90, 232), (122, 222)], fill=255); d.polygon([(134, 196), (166, 232), (134, 222)], fill=255)
    d.rectangle([108, 124, 148, 134], fill=255)

def g_volley(d):
    for i, x in enumerate((60, 98, 128, 158, 196)):
        top = 40 + abs(i - 2) * 18
        d.rectangle([x - 4, top, x + 4, top + 100], fill=255)
        poly(d, [(x, top + 130), (x - 12, top + 96), (x + 12, top + 96)])
    d.arc([40, 6, 216, 62], 180, 360, fill=255, width=8)

def g_chains(d):
    for cx, cy, a in ((92, 104, 40), (164, 152, 40)):
        t = Image.new("L", (256, 256), 0); dd = ImageDraw.Draw(t)
        dd.rounded_rectangle([cx - 44, cy - 24, cx + 44, cy + 24], radius=24, outline=255, width=14)
        d._image.paste(ImageChops.lighter(d._image, t.rotate(a, center=(cx, cy), resample=Image.BICUBIC)), (0, 0))
    t = Image.new("L", (256, 256), 0); dd = ImageDraw.Draw(t)
    dd.rounded_rectangle([60, 88, 196, 168], radius=36, outline=255, width=14)
    d._image.paste(ImageChops.lighter(d._image, t.rotate(40, center=(128, 128), resample=Image.BICUBIC)), (0, 0))

def g_heart(d, plus=True):
    d.ellipse([40, 54, 132, 146], fill=255); d.ellipse([124, 54, 216, 146], fill=255)
    poly(d, [(46, 112), (210, 112), (128, 224)])
    if plus:
        d.rectangle([118, 86, 138, 146], fill=0); d.rectangle([98, 106, 158, 126], fill=0)

def g_heartbreak(d):
    g_heart(d, False)
    d.line([(138, 60), (118, 108), (146, 134), (122, 214)], fill=0, width=9)

def g_burst(d):
    pts = []
    for i in range(24):
        r = 112 if i % 2 == 0 else 58
        a = math.radians(i * 15 - 90)
        pts.append((128 + math.cos(a) * r, 128 + math.sin(a) * r))
    poly(d, pts)
    d.ellipse([88, 88, 168, 168], fill=0); d.ellipse([108, 108, 148, 148], fill=255)

def g_dash(d):
    for k, x in enumerate((44, 100, 156)):
        poly(d, [(x, 48), (x + 40, 128), (x, 208), (x + 22, 208), (x + 62, 128), (x + 22, 48)])
    for y in (70, 186):
        d.rectangle([14, y - 4, 70, y + 4], fill=255)

def g_leap(d):
    d.arc([30, 70, 226, 266], 200, 330, fill=255, width=12)
    poly(d, [(206, 112), (232, 96), (226, 142)])
    g = [(96, 214), (128, 168), (160, 214)]
    pts = []
    for i in range(16):
        r = 34 if i % 2 == 0 else 14
        a = math.radians(i * 22.5)
        pts.append((128 + math.cos(a) * r, 206 + math.sin(a) * r * 0.5))
    poly(d, pts)
    poly(d, [(66, 94), (96, 40), (126, 94), (102, 94), (102, 150), (90, 150), (90, 94)])

def g_blink(d):
    for i in range(3):
        r0 = 100 - i * 30
        d.arc([128 - r0, 128 - r0, 128 + r0, 128 + r0], 20 + i * 70, 300 + i * 70, fill=255, width=12 - i * 2)
    d.ellipse([114, 114, 142, 142], fill=255)
    for a in (35, 165, 275):
        x, y = 128 + math.cos(math.radians(a)) * 112, 128 + math.sin(math.radians(a)) * 112
        d.ellipse([x - 9, y - 9, x + 9, y + 9], fill=255)

def g_eye(d):
    pts = [(24, 128)]
    for i in range(0, 21):
        x = 24 + i * 10.4; t = (x - 24) / 208
        pts.append((x, 128 - 78 * math.sin(math.pi * t)))
    for i in range(20, -1, -1):
        x = 24 + i * 10.4; t = (x - 24) / 208
        pts.append((x, 128 + 78 * math.sin(math.pi * t)))
    poly(d, pts)
    d.ellipse([80, 80, 176, 176], fill=0)
    d.ellipse([98, 98, 158, 158], fill=255)
    d.ellipse([118, 108, 138, 148], fill=0)

def g_skull(d):
    d.ellipse([44, 28, 212, 176], fill=255)
    d.rounded_rectangle([82, 150, 174, 226], radius=14, fill=255)
    d.ellipse([70, 96, 118, 144], fill=0); d.ellipse([138, 96, 186, 144], fill=0)
    poly(d, [(128, 140), (114, 168), (142, 168)]) if False else None
    d._image.paste(0, (0, 0)) if False else None
    for x in (104, 128, 152):
        d.rectangle([x - 3, 190, x + 3, 226], fill=0)

def g_star(d):
    pts = []
    for i in range(10):
        r = 112 if i % 2 == 0 else 46
        a = math.radians(i * 36 - 90)
        pts.append((128 + math.cos(a) * r, 130 + math.sin(a) * r))
    poly(d, pts)

def g_pillar(d):
    poly(d, [(100, 10), (156, 10), (172, 176), (84, 176)])
    d.ellipse([30, 164, 226, 226], fill=255); d.ellipse([60, 176, 196, 212], fill=0)
    d.ellipse([88, 184, 168, 206], fill=255)
    for x in (56, 200):
        poly(d, [(x, 60), (x + 8, 80), (x, 100), (x - 8, 80)])

def g_flame(d):
    poly(d, [(128, 16), (170, 84), (206, 140), (190, 200), (128, 236), (66, 200), (50, 140), (86, 96), (100, 56)])
    d.polygon([(128, 110), (156, 156), (146, 200), (128, 214), (110, 200), (100, 156)], fill=0)
    d.polygon([(128, 148), (140, 176), (128, 200), (116, 176)], fill=255)

def g_bolt(d):
    poly(d, [(150, 14), (70, 130), (118, 130), (94, 242), (190, 104), (138, 104)])

def g_rune(d):
    d.ellipse([24, 24, 232, 232], outline=255, width=10)
    d.line([(100, 60), (100, 200)], fill=255, width=14)
    d.line([(100, 96), (170, 60)], fill=255, width=14)
    d.line([(100, 140), (170, 104)], fill=255, width=14)
    d.line([(156, 150), (156, 200)], fill=255, width=10)

def g_flower(d):
    for i in range(6):
        a = math.radians(i * 60)
        cx, cy = 128 + math.cos(a) * 52, 128 + math.sin(a) * 52
        t = Image.new("L", (256, 256), 0)
        ImageDraw.Draw(t).ellipse([cx - 28, cy - 46, cx + 28, cy + 46], fill=255)
        t = t.rotate(-(i * 60 + 90) + 180, center=(cx, cy), resample=Image.BICUBIC)
        d._image.paste(ImageChops.lighter(d._image, t), (0, 0))
    d.ellipse([100, 100, 156, 156], fill=0); d.ellipse([112, 112, 144, 144], fill=255)

def g_petal(d):
    for i in range(7):
        a = math.radians(i * (360 / 7) - 90)
        cx, cy = 128 + math.cos(a) * 62, 128 + math.sin(a) * 62
        t = Image.new("L", (256, 256), 0)
        ImageDraw.Draw(t).ellipse([cx - 24, cy - 44, cx + 24, cy + 44], fill=255)
        t = t.rotate(-math.degrees(a) - 90 + 180 + 90, center=(cx, cy), resample=Image.BICUBIC)
        d._image.paste(ImageChops.lighter(d._image, t), (0, 0))
    d.ellipse([104, 104, 152, 152], fill=255)

def g_crown(d):
    poly(d, [(30, 200), (30, 74), (82, 124), (128, 40), (174, 124), (226, 74), (226, 200)])
    d.rectangle([30, 206, 226, 230], fill=255)
    for x in (30, 128, 226):
        d.ellipse([x - 12, (74 if x != 128 else 40) - 22, x + 12, (74 if x != 128 else 40) + 2], fill=255)
    for x in (82, 128, 174):
        d.ellipse([x - 10, 160, x + 10, 180], fill=0)

def g_banner(d):
    d.rectangle([60, 24, 72, 232], fill=255)
    poly(d, [(72, 40), (214, 56), (180, 100), (214, 144), (72, 128)])
    d.ellipse([56, 12, 76, 32], fill=255)
    d.polygon([(120, 62), (146, 92), (120, 122), (104, 92)], fill=0)

def g_dagger(d):
    for ang, dx in ((-26, 0), (0, 0), (26, 0)):
        t = Image.new("L", (256, 256), 0); dd = ImageDraw.Draw(t)
        poly(dd, [(128, 30), (140, 70), (140, 150), (116, 150), (116, 70)])
        dd.rounded_rectangle([100, 150, 156, 162], radius=4, fill=255)
        dd.rectangle([122, 162, 134, 206], fill=255)
        dd.ellipse([118, 202, 138, 224], fill=255)
        t = t.rotate(ang, center=(128, 200), resample=Image.BICUBIC)
        d._image.paste(ImageChops.lighter(d._image, t), (0, 0))

def g_axe(d):
    d.rectangle([121, 34, 135, 232], fill=255)
    poly(d, [(128, 40), (210, 28), (230, 80), (210, 128), (128, 110)])
    poly(d, [(128, 40), (46, 28), (26, 80), (46, 128), (128, 110)])
    d.polygon([(190, 56), (206, 80), (190, 104), (170, 80)], fill=0)
    d.polygon([(66, 56), (50, 80), (66, 104), (86, 80)], fill=0)

def g_wings(d):
    for s in (1, -1):
        pts = [(128 + s * 10, 150)]
        for i, (x, y) in enumerate([(54, 120), (34, 84), (62, 74), (46, 40), (88, 52), (80, 18), (118, 46)]):
            pts.append((128 + s * (x - 128) * -1 if s == -1 else x, y))
        pts = [(128 + s * (abs(px - 128) if s == 1 else abs(px - 128)), py) for px, py in pts]
        pts = [(128 - s * (128 - abs(px - 128) - 0) if False else (128 + s * (128 - min(px, 256 - px))), py) for px, py in pts]
        poly(d, [(128 + s * 8, 160), (128 + s * 94, 126), (128 + s * 112, 82), (128 + s * 84, 88), (128 + s * 98, 46), (128 + s * 64, 60), (128 + s * 66, 24), (128 + s * 30, 70), (128 + s * 8, 110)])
    d.rectangle([122, 100, 134, 200], fill=255)

def g_moon(d):
    d.ellipse([40, 30, 216, 206], fill=255)
    d.ellipse([84, 18, 250, 184], fill=0)
    for x, y, r in ((170, 70, 8), (190, 116, 5), (150, 40, 5)):
        d.ellipse([x - r, y - r, x + r, y + r], fill=255)

def g_hood(d):
    poly(d, [(128, 20), (200, 80), (216, 232), (40, 232), (56, 80)])
    d.ellipse([74, 84, 182, 190], fill=0)
    d.ellipse([92, 122, 116, 140], fill=255); d.ellipse([140, 122, 164, 140], fill=255)

def g_wind(d):
    for y, w, off in ((70, 150, 0), (118, 180, 20), (166, 130, 0)):
        d.arc([30 + off, y - 36, 30 + off + w, y + 36], 180, 360, fill=255, width=12)
        d.arc([30 + off + w - 60, y - 22, 30 + off + w + 20, y + 22], 270, 90, fill=255, width=12) if False else None
        d.ellipse([30 + off + w - 18, y - 38, 30 + off + w + 18, y - 2], outline=255, width=11)
    d.line([(46, 196), (176, 196)], fill=255, width=11)

def g_roar(d):
    d.pieslice([20, 60, 120, 196], 130, 230, fill=255) if False else None
    poly(d, [(26, 90), (92, 128), (26, 166)])
    for i, r in enumerate((52, 92, 132)):
        d.arc([26 - r + 40, 128 - r, 26 + r + 40, 128 + r], -48, 48, fill=255, width=14 - i * 2)
    poly(d, [(70, 100), (110, 116), (110, 140), (70, 156)])

def g_buff(d):
    for i, y in enumerate((34, 94, 154)):
        poly(d, [(128, y), (210, y + 54), (210, y + 82), (128, y + 28), (46, y + 82), (46, y + 54)])

def g_bow(d):
    d.arc([-30, 20, 150, 236], 280, 80, fill=255, width=14) if False else None
    d.arc([40, 24, 230, 232], 110, 250, fill=255, width=16)
    d.line([(96, 36), (96, 220)], fill=255, width=4)
    d.line([(40, 128), (222, 128)], fill=255, width=8)
    poly(d, [(236, 128), (206, 108), (206, 148)])
    poly(d, [(40, 128), (62, 112), (62, 144)])

def g_slash(d):
    R = 118
    pts = []
    for i in range(61):
        th = math.radians(-70 + 140 * i / 60)
        pts.append((128 + math.sin(th) * R, 172 - math.cos(th) * R))
    for i in range(60, -1, -1):
        th = math.radians(-70 + 140 * i / 60)
        r = R - 44 * max(0, math.cos(th * 90 / 70)) ** 0.7
        pts.append((128 + math.sin(th) * r, 172 - math.cos(th) * r))
    poly(d, pts)

def g_greatsword(d):
    for i in range(9):
        a = math.radians(-90 + (i - 4) * 18)
        d.line([(128 + math.cos(a) * 70, 150 + math.sin(a) * 70), (128 + math.cos(a) * 124, 150 + math.sin(a) * 124)], fill=255, width=6)
    t = Image.new("L", (256, 256), 0); g_sword(ImageDraw.Draw(t), big=True)
    d._image.paste(ImageChops.lighter(d._image, t), (0, 0))
    # carve a dark halo around the sword so the rays read as separate
    return

GLYPHS = {
    "sword": lambda d: g_sword(d), "greatsword": g_greatsword, "crossblades": g_crossblades, "beam": g_beam,
    "shield": g_shield, "dome": g_dome, "spear": g_spear, "volley": g_volley, "chains": g_chains,
    "heart": g_heart, "heartbreak": g_heartbreak, "burst": g_burst, "dash": g_dash, "leap": g_leap,
    "blink": g_blink, "eye": g_eye, "skull": g_skull, "star": g_star, "pillar": g_pillar, "flame": g_flame,
    "bolt": g_bolt, "rune": g_rune, "flower": g_flower, "petal": g_petal, "crown": g_crown, "banner": g_banner,
    "dagger": g_dagger, "axe": g_axe, "wings": g_wings, "moon": g_moon, "hood": g_hood, "wind": g_wind,
    "roar": g_roar, "buff": g_buff, "bow": g_bow, "slash": g_slash,
}

# ---- improved glyph set (overrides the first-pass shapes above) ----
def _rot_paste(d, t, angle, center=(128, 128)):
    t = t.rotate(angle, center=center, resample=Image.BICUBIC)
    d._image.paste(ImageChops.lighter(d._image, t), (0, 0))

def _leaf(dd, cx, cy, angle, r0, r1, w):
    a = math.radians(angle)
    ux, uy = math.cos(a), math.sin(a)
    nx, ny = -uy, ux
    mid = (r0 + r1) / 2
    pts = [(cx + ux * r0, cy + uy * r0), (cx + ux * mid + nx * w, cy + uy * mid + ny * w),
           (cx + ux * r1, cy + uy * r1), (cx + ux * mid - nx * w, cy + uy * mid - ny * w)]
    dd.polygon(pts, fill=255)

def g_axe2(d):
    t = Image.new("L", (256, 256), 0); dd = ImageDraw.Draw(t)
    dd.rectangle([121, 26, 135, 238], fill=255)
    dd.polygon([(135, 44), (176, 26), (222, 46), (240, 100), (214, 146), (176, 128), (135, 116)], fill=255)
    dd.polygon([(135, 60), (172, 48), (204, 64), (214, 96), (196, 116), (170, 108), (135, 100)], fill=0)
    dd.polygon([(128, 6), (140, 32), (116, 32)], fill=255)
    dd.rectangle([117, 214, 139, 244], fill=255)
    _rot_paste(d, t, 30)

def g_wings2(d):
    for sgn in (1, -1):
        for i in range(6):
            ang = (-8 + i * 20) * sgn
            base = -90 if sgn == 1 else -90
            a = math.radians(-100 + i * 17) if sgn == 1 else math.radians(-80 - i * 17)
            length = 118 - i * 11
            _leaf(d, 128 + sgn * 10, 160, math.degrees(a), 8, length, 15)
    d.ellipse([112, 120, 144, 190], fill=255)

def g_chains2(d):
    def link(cx, cy, ang, w, h, th):
        t = Image.new("L", (256, 256), 0)
        ImageDraw.Draw(t).rounded_rectangle([cx - w // 2, cy - h // 2, cx + w // 2, cy + h // 2], radius=h // 2, outline=255, width=th)
        _rot_paste(d, t, ang, (cx, cy))
    link(88, 88, 45, 104, 60, 16)
    link(168, 168, 45, 104, 60, 16)
    link(128, 128, -45, 92, 56, 15)

def g_pillar2(d):
    d.rectangle([100, 0, 156, 176], fill=255)
    d.rectangle([116, 0, 140, 176], fill=0)
    d.ellipse([28, 162, 228, 232], outline=255, width=12)
    d.ellipse([84, 178, 172, 216], fill=255)
    for x, y in ((50, 70), (206, 96), (66, 130), (196, 40)):
        poly(d, [(x, y - 16), (x + 6, y), (x, y + 16), (x - 6, y)])
        poly(d, [(x - 16, y), (x, y - 6), (x + 16, y), (x, y + 6)])

def g_petal2(d):
    for i in range(7):
        _leaf(d, 128, 128, i * (360 / 7) - 90, 26, 118, 30)
    d.ellipse([92, 92, 164, 164], fill=0)
    d.ellipse([104, 104, 152, 152], fill=255)

def g_leap2(d):
    d.arc([22, 56, 234, 312], 205, 335, fill=255, width=14)
    poly(d, [(222, 188), (190, 140), (252, 140)])
    d.ellipse([22, 130, 46, 154], fill=255)
    pts = []
    for i in range(20):
        r = 40 if i % 2 == 0 else 15
        a = math.radians(i * 18)
        pts.append((222 + math.cos(a) * r, 214 + math.sin(a) * r * 0.55))
    poly(d, pts)

def g_beam2(d):
    d.rectangle([60, 94, 242, 162], fill=255)
    poly(d, [(60, 94), (60, 162), (30, 128)])
    for y in (60, 76):
        d.line([(86, 128), (240, y + (0 if y < 70 else 8))], fill=255, width=5)
    for y in (180, 196):
        d.line([(86, 128), (240, y - (0 if y > 190 else 8))], fill=255, width=5)
    pts = []
    for i in range(16):
        r = 56 if i % 2 == 0 else 22
        a = math.radians(i * 22.5)
        pts.append((44 + math.cos(a) * r, 128 + math.sin(a) * r))
    poly(d, pts)
    d.rectangle([120, 118, 238, 138], fill=0)

def g_slash2(d):
    R = 124
    pts = []
    for i in range(61):
        th = math.radians(-72 + 144 * i / 60)
        pts.append((128 + math.sin(th) * R, 176 - math.cos(th) * R))
    for i in range(60, -1, -1):
        th = math.radians(-72 + 144 * i / 60)
        r = R - 60 * max(0, math.cos(th * 90 / 72)) ** 0.7
        pts.append((128 + math.sin(th) * r, 176 - math.cos(th) * r))
    poly(d, pts)
    for x, y in ((70, 190), (190, 200), (128, 214)):
        poly(d, [(x, y - 10), (x + 4, y), (x, y + 10), (x - 4, y)])

GLYPHS.update({"axe": g_axe2, "wings": g_wings2, "chains": g_chains2, "pillar": g_pillar2, "petal": g_petal2,
               "leap": g_leap2, "beam": g_beam2, "slash": g_slash2})

GLYPH_ROT = {"sword": -40, "spear": 40, "dagger": 0}

# ability id -> glyph (unknown ids fall back to their class glyph)
ABILITY_GLYPH = {
    "invisible_air": "wind", "mana_burst": "burst", "avalon": "shield", "charisma": "crown", "excalibur": "greatsword",
    "excalibur_morgan": "greatsword", "prana_dash": "dash", "rebellion_leap": "leap", "red_lightning": "bolt",
    "clarent_blood_arthur": "greatsword", "pride_of_rebellion": "buff", "gladiolus": "slash", "aestus_estus": "flame",
    "laus_saint_claudius": "burst", "invictus_spiritus": "flower", "imperial_privilege": "crown", "niten_ichiryu": "crossblades",
    "iai_dash": "dash", "shukuchi": "blink", "ichi_no_tachi": "sword", "tengan": "eye", "gate_of_babylon": "volley",
    "enkidu": "chains", "vimana_descent": "leap", "golden_rule": "shield", "enuma_elish": "beam", "caladbolg": "sword",
    "kanshou_bakuya": "crossblades", "rho_aias": "petal", "hawks_eye": "eye", "unlimited_blade_works": "volley",
    "broken_phantasm": "burst", "gae_bolg": "spear", "rune_ansuz": "rune", "piercing_thrust": "spear", "agility": "wind",
    "battle_continuation": "heart", "gae_bolg_alt": "spear", "gate_of_skye": "blink", "spear_flurry": "slash",
    "land_of_shadows": "moon", "primordial_rune": "rune", "breaker_gorgon": "eye", "nail_chain": "chains",
    "bellerophon": "wings", "pegasus_leap": "wings", "cybele": "star", "divine_words": "star", "rule_breaker": "dagger",
    "temple": "dome", "sky_magic": "pillar", "hecatic_graea": "volley", "spatial_shift": "blink", "garden_of_avalon": "flower",
    "dream_sleep": "moon", "flower_barrage": "petal", "illusion_step": "blink", "starfall": "star",
    "presence_concealment": "hood", "shadow_step": "blink", "venom_daggers": "dagger", "delusional_heartbeat": "heartbreak",
    "self_modification": "heart", "axe_sweep": "axe", "mad_enhancement": "leap", "hundred_heads": "burst",
    "berserk_roar": "roar", "nine_lives": "heart", "luminosite_eternelle": "banner", "divine_judgement": "pillar",
    "saint_charisma": "crown", "saints_grace": "heart", "banner_charge": "banner",
}
EXTRA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "glyph_map.json")
if os.path.exists(EXTRA):
    ABILITY_GLYPH.update(json.load(open(EXTRA)))

def make_glyph(name):
    m = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(m)
    GLYPHS[name](d)
    if name in GLYPH_ROT:
        m = rot(m, GLYPH_ROT[name])
    return m

def render_icon(glyph, base, size=64, frame=True):
    c = rgb(base)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if frame:
        bg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        bd = ImageDraw.Draw(bg)
        bd.rounded_rectangle([6, 6, 249, 249], radius=40, fill=dark(c, .86) + (255,))
        # vertical gradient + glow
        grad = np.zeros((S, S, 4), np.uint8)
        t = np.linspace(0, 1, S)[:, None]
        for i in range(3):
            grad[..., i] = (dark(c, .8)[i] * (1 - t) + dark(c, .93)[i] * t)
        grad[..., 3] = 255
        gimg = Image.fromarray(grad, "RGBA")
        maskr = Image.new("L", (S, S), 0); ImageDraw.Draw(maskr).rounded_rectangle([6, 6, 249, 249], radius=40, fill=255)
        bg = Image.new("RGBA", (S, S), (0, 0, 0, 0)); bg.paste(gimg, (0, 0), maskr)
        bg = Image.alpha_composite(bg, radial(S, 128, 128, 80, c, 0.45))
        img = Image.alpha_composite(img, bg)
        bm = Image.new("L", (S, S), 0); bd2 = ImageDraw.Draw(bm)
        bd2.rounded_rectangle([6, 6, 249, 249], radius=40, outline=255, width=9)
        img = Image.alpha_composite(img, colorize(bm, white(c, .55), dark(c, .1)))
        inner = Image.new("L", (S, S), 0)
        ImageDraw.Draw(inner).rounded_rectangle([17, 17, 238, 238], radius=30, outline=255, width=2)
        il = Image.new("RGBA", (S, S), (255, 255, 255, 0)); il.putalpha(inner.point(lambda v: v * 0.35))
        img = Image.alpha_composite(img, il)
    gm = make_glyph(glyph)
    sc = 0.72 if frame else 0.9
    gm = gm.resize((int(S * sc), int(S * sc)), Image.LANCZOS)
    full = Image.new("L", (S, S), 0); full.paste(gm, ((S - gm.width) // 2, (S - gm.height) // 2))
    outline = full.filter(ImageFilter.MaxFilter(7)).point(lambda v: 255 if v > 40 else 0)
    img = Image.alpha_composite(img, glow_layer(full, c, 10, 1.7))
    img = Image.alpha_composite(img, colorize(outline, dark(c, .75), dark(c, .85)))
    img = Image.alpha_composite(img, colorize(full, white(c, .85), white(c, .1)))
    return img.resize((size, size), Image.LANCZOS)

def initial_badge(text, base, size=96):
    c = rgb(base)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bm = Image.new("L", (S, S), 0); d = ImageDraw.Draw(bm)
    d.ellipse([10, 10, 246, 246], fill=255)
    bg = colorize(bm, dark(c, .75), dark(c, .9))
    img = Image.alpha_composite(img, bg)
    img = Image.alpha_composite(img, radial(S, 128, 110, 90, c, 0.5))
    ring = Image.new("L", (S, S), 0); ImageDraw.Draw(ring).ellipse([10, 10, 246, 246], outline=255, width=10)
    img = Image.alpha_composite(img, glow_layer(ring, c, 6, 1.4))
    img = Image.alpha_composite(img, colorize(ring, white(c, .6), c))
    return img

def parse_servants():
    src = open(JAVA, encoding="utf-8").read()
    servants = []
    for m in re.finditer(r'list\.add\([sv]\("([a-z_]+)",\s*(?:"[a-z_]+",\s*"[^"]*",\s*)?"([^"]+)",\s*"([^"]*)",\s*ServantClass\.([A-Z]+),(.*?)\)\);\n', src, re.S):
        sid, name, title, cls, body = m.groups()
        abil = re.findall(r'a\("([a-z_]+)",\s*"[^"]*",\s*"[^"]*",\s*\d+,\s*(0x[0-9A-Fa-f]+)', body)
        servants.append((sid, name, cls, [(a, int(c, 16)) for a, c in abil]))
    return servants

def gen_icons():
    servants = parse_servants()
    n = 0
    for cls, col in CLASS_COLORS.items():
        save(render_icon(CLASS_GLYPH[cls], col, 64), "textures/gui/class", cls.lower() + ".png")
        save(render_icon(CLASS_GLYPH[cls], col, 32), "textures/gui/class32", cls.lower() + ".png")
    for sid, name, cls, abil in servants:
        ccol = CLASS_COLORS[cls]
        # servant crest: class glyph on a ring, first-letter-free so it is generic art
        if abil and sid.count("_") and any(sid.startswith(o[0] + "_") for o in servants if o[0] != sid):
            ccol = abil[-1][1]
        crest = render_icon(CLASS_GLYPH[cls], ccol, 64)
        save(crest, "textures/gui/servant", sid + ".png")
        save(render_icon(CLASS_GLYPH[cls], ccol, 32), "textures/gui/servant32", sid + ".png")
        for aid, col in abil:
            g = ABILITY_GLYPH.get(aid, CLASS_GLYPH[cls])
            save(render_icon(g, col, 64), "textures/gui/ability", aid + ".png")
            save(render_icon(g, col, 32), "textures/gui/ability32", aid + ".png")
            n += 1
    print("icons:", n, "servants:", len(servants))

def gen_misc():
    # frame textures used by the wheel/HUD (soft ring + slot)
    save(render_icon("star", 0xFFD84A, 64), "textures/gui", "unknown.png")

if __name__ == "__main__":
    gen_fx_sprites()
    gen_icons()
    gen_misc()
    print("done")
