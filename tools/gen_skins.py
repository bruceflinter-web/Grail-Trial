#!/usr/bin/env python3
"""Generates 64x64 player skins (classic 4px-arm layout) for every Servant. Original pixel art, one outfit per Servant."""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "grailtrial", "textures", "skin")
os.makedirs(OUT, exist_ok=True)

def hx(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255, 255)
def shade(c, f): return (max(0, min(255, int(c[0]*f))), max(0, min(255, int(c[1]*f))), max(0, min(255, int(c[2]*f))), 255)

class Skin:
    def __init__(self): self.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); self.px = self.im.load()
    def rect(self, x, y, w, h, c):
        for i in range(x, x+w):
            for j in range(y, y+h):
                if 0 <= i < 64 and 0 <= j < 64: self.px[i, j] = c
    def box(self, u, v, w, h, d, c, top=None, front=None, back=None, side=None, bottom=None):
        """paint the 6 faces of a body part"""
        self.rect(u+d, v, w, d, top or c)
        self.rect(u+d+w, v, w, d, bottom or shade(c, .7))
        self.rect(u, v+d, d, h, side or shade(c, .85))
        self.rect(u+d, v+d, w, h, front or c)
        self.rect(u+d+w, v+d, d, h, side or shade(c, .85))
        self.rect(u+2*d+w, v+d, w, h, back or shade(c, .9))
    def front_rect(self, u, v, w, h, d, dx, dy, rw, rh, c):
        self.rect(u+d+dx, v+d+dy, rw, rh, c)
    def all_faces_band(self, u, v, w, h, d, y0, y1, c):
        """horizontal band across the 4 side faces, y0..y1 inclusive in part-local rows"""
        for yy in range(y0, y1+1):
            self.rect(u, v+d+yy, 2*d+2*w, 1, c)

def make(p):
    s = Skin()
    skin, hair, eye = hx(p["skin"]), hx(p["hair"]), hx(p["eye"])
    A, B, C = hx(p["a"]), hx(p["b"]), hx(p["c"])  # main, secondary, accent
    # --- base body (all skin tone) ---
    s.box(0, 0, 8, 8, 8, skin)
    s.box(16, 16, 8, 12, 4, skin)
    s.box(40, 16, 4, 12, 4, skin)
    s.box(32, 48, 4, 12, 4, skin)
    s.box(0, 16, 4, 12, 4, skin)
    s.box(16, 48, 4, 12, 4, skin)
    # --- face ---
    s.rect(9, 12, 2, 1, eye); s.rect(13, 12, 2, 1, eye)
    s.rect(9, 11, 2, 1, shade(hair, 1.0)); s.rect(13, 11, 2, 1, shade(hair, 1.0))   # brows
    s.rect(11, 14, 2, 1, shade(skin, .8))                                          # mouth
    if p.get("mask"): s.rect(8, 11, 8, 3, hx(p["mask"])); s.rect(9, 12, 2, 1, eye); s.rect(13, 12, 2, 1, eye)
    # --- hair (base head layer = fringe + sides, hat layer = volume) ---
    s.rect(8, 8, 8, 3, hair); s.rect(8, 8, 1, 6, hair); s.rect(15, 8, 1, 6, hair)  # front fringe
    s.rect(0, 8, 8, 4, hair); s.rect(16, 8, 8, 4, hair)                              # sides upper
    s.rect(24, 8, 8, 8, hair)                                                        # back of head
    s.rect(8, 0, 8, 8, hair)                                                         # top
    s.box(32, 0, 8, 8, 8, (0, 0, 0, 0), top=hair, front=(0, 0, 0, 0), back=hair, side=hair, bottom=(0, 0, 0, 0))
    s.rect(32+8, 8, 8, 2, hair)  # overlay fringe slightly lower
    style = p.get("style", "short")
    if style in ("long", "twin"):
        for yy in range(8, 8+p.get("hairlen", 8)):                                   # long back hair on overlay back
            s.rect(32+24, yy, 8, 1, shade(hair, 0.95))
        s.rect(32, 8, 8, 6, hair); s.rect(48, 8, 8, 6, hair)
    if p.get("tail"):
        s.rect(32+24+3, 8, 2, 14, shade(hair, .9))
    if p.get("hood"):
        H = hx(p["hood"]); s.box(32, 0, 8, 8, 8, H, top=H, front=(0, 0, 0, 0)); s.rect(40, 8, 8, 2, H); s.rect(40, 8, 1, 8, H); s.rect(47, 8, 1, 8, H)
        s.rect(41, 10, 6, 5, (0, 0, 0, 0)); s.rect(41, 10, 6, 5, skin if not p.get("mask") else hx(p["mask"]))
        s.rect(42, 12, 1, 1, eye); s.rect(45, 12, 1, 1, eye)
    if p.get("crown"):
        K = hx(p["crown"]); s.rect(40, 8, 8, 1, K); s.rect(40, 7, 8, 1, shade(K, .8))
        for i in (41, 43, 45): s.rect(i, 6, 1, 1, K)
    if p.get("horns"):
        K = hx(p["horns"]); s.rect(32+1, 0, 1, 2, K); s.rect(32+14, 0, 1, 2, K)
    # --- torso / outfit ---
    s.box(16, 16, 8, 12, 4, A, front=A, back=shade(A, .9))
    s.rect(20+2, 20, 4, 12, B)                                  # chest panel
    s.rect(20+3, 20, 2, 12, C)                                  # trim line
    s.rect(16, 16+4+9, 16, 2, shade(C, .9))                      # belt
    s.rect(20+3, 16+4+9, 2, 2, hx(0xFFFFFF) if p.get("buckle", True) else C)
    s.box(16, 32, 8, 12, 4, (0, 0, 0, 0), top=(0,0,0,0), front=(0,0,0,0), back=(0,0,0,0), side=(0,0,0,0), bottom=(0,0,0,0))
    if p.get("coat"):  # jacket layer, long coat/cape
        K = hx(p["coat"]); s.box(16, 32, 8, 12, 4, K, front=K, back=shade(K, .85)); s.rect(20+3, 36, 2, 12, shade(K, 1.15))
    if p.get("armor"):
        M = hx(p["armor"]); s.rect(20, 20, 8, 4, M); s.rect(20, 20, 8, 1, shade(M, 1.2)); s.rect(20, 23, 8, 1, shade(M, .75))
        s.rect(20+3, 24, 2, 2, C)
    # --- arms ---
    for (u, v, uo, vo, left) in ((40, 16, 40, 32, False), (32, 48, 48, 48, True)):
        sl = A if p.get("sleeves", True) else skin
        s.box(u, v, 4, 12, 4, sl)
        s.rect(u+4, v+4+7, 4, 5, skin if p.get("gloves") is None else hx(p["gloves"]))  # forearm / glove
        s.all_faces_band(u, v, 4, 12, 4, 0, 1, B)
        s.all_faces_band(u, v, 4, 12, 4, 6, 6, C)
        if p.get("gloves"): 
            for yy in range(8, 12): s.rect(u, v+4+yy, 16, 1, hx(p["gloves"]))
        s.box(uo, vo, 4, 12, 4, (0, 0, 0, 0), top=(0,0,0,0), front=(0,0,0,0), back=(0,0,0,0), side=(0,0,0,0), bottom=(0,0,0,0))
        if p.get("pauldron"):
            M = hx(p["pauldron"]); s.rect(uo, vo, 16, 1, (0,0,0,0)); s.box(uo, vo, 4, 4, 4, M, top=shade(M, 1.2))
    # --- legs ---
    for (u, v, uo, vo) in ((0, 16, 0, 32), (16, 48, 0, 48)):
        s.box(u, v, 4, 12, 4, B)
        s.all_faces_band(u, v, 4, 12, 4, 0, 1, A)
        s.all_faces_band(u, v, 4, 12, 4, 7, 11, shade(hx(p["boots"]), 1.0))
        s.all_faces_band(u, v, 4, 12, 4, 7, 7, C)
        s.box(uo, vo, 4, 12, 4, (0, 0, 0, 0), top=(0,0,0,0), front=(0,0,0,0), back=(0,0,0,0), side=(0,0,0,0), bottom=(0,0,0,0))
        if p.get("skirt"):
            K = hx(p["skirt"]); s.box(uo, vo, 4, 6, 4, K)
    # shading noise for texture
    rnd = random.Random(p["id"])
    for x in range(64):
        for y in range(64):
            c = s.px[x, y]
            if c[3] and rnd.random() < .12:
                f = 0.93 if rnd.random() < .5 else 1.06
                s.px[x, y] = shade(c, f)
    return s.im

SERVANTS = [
 dict(id="artoria", skin=0xFFE2CC, hair=0xF2D77A, eye=0x2FA06B, a=0x2E5FA8, b=0xF0F0FA, c=0xE0B84A, boots=0x8A8FA0, armor=0xAEB8CC, style="tail", tail=True, hairlen=6, crown=None, skirt=0x24488A, coat=None),
 dict(id="mordred", skin=0xFFD9C0, hair=0xE6C65A, eye=0x2FA06B, a=0xB2262E, b=0x2A2A32, c=0xD8D8E0, boots=0x2A2A32, armor=0xC8C8D2, style="tail", tail=True, pauldron=0xC8C8D2, buckle=False),
 dict(id="nero", skin=0xFFE0CC, hair=0xE8C860, eye=0x2FA06B, a=0xC81E2C, b=0xF8F0E0, c=0xF2C94C, boots=0xE0B84A, style="short", skirt=0xA81824, crown=0xF2C94C),
 dict(id="musashi", skin=0xFFDCC4, hair=0x241818, eye=0xC8A04A, a=0x3F6E8F, b=0xE8E4D8, c=0xB22A2A, boots=0x2A2A32, style="tail", tail=True, hairlen=6, coat=0x3F6E8F),
 dict(id="gilgamesh", skin=0xF2CFA8, hair=0xF2E4A0, eye=0xC8281E, a=0x1A1A1E, b=0xD8A93A, c=0xF2C94C, boots=0xD8A93A, armor=0xE8B93A, pauldron=0xE8B93A),
 dict(id="emiya", skin=0xE0B890, hair=0xE8E8EC, eye=0x808890, a=0x8E1E1E, b=0x1E1E24, c=0xE8E8EC, boots=0x2A2A32, armor=0x2A2A32, coat=0x8E1E1E),
 dict(id="cu_chulainn", skin=0xF2CFB0, hair=0x1E4FB8, eye=0xC8281E, a=0x2F3F8A, b=0x1A1A28, c=0xD84A4A, boots=0x2A2A32, style="tail", tail=True, hairlen=8, gloves=0x1A1A28),
 dict(id="scathach", skin=0xF2D2C0, hair=0x6A2A8A, eye=0xC8281E, a=0x2A1438, b=0x6A2A8A, c=0xD84A8A, boots=0x2A1438, style="long", hairlen=14, gloves=0x2A1438),
 dict(id="medusa", skin=0xF2D8E0, hair=0x7A3FA8, eye=0xB878D8, a=0x14141C, b=0x2A2A38, c=0x9A4FD8, boots=0x14141C, style="long", hairlen=18, mask=0x14141C),
 dict(id="medea", skin=0xF2D8C8, hair=0x3A2A6A, eye=0xB898E8, a=0x4A2A7A, b=0x2A1A4A, c=0xD8B84A, boots=0x2A1A4A, hood=0x4A2A7A, coat=0x3A2468),
 dict(id="merlin", skin=0xFFE6D6, hair=0xF2F0F8, eye=0xB868D8, a=0xF2F0F8, b=0xBFA8E8, c=0xE890C8, boots=0xBFA8E8, style="long", hairlen=18, coat=0xF2F0F8),
 dict(id="hassan", skin=0xD8B898, hair=0x1A1A1E, eye=0xC8281E, a=0x1A1A22, b=0x3A3A4A, c=0xE8E8EC, boots=0x14141C, hood=0x1A1A22, mask=0xE8E8EC, gloves=0x14141C, buckle=False),
 dict(id="heracles", skin=0xC8A07E, hair=0x1E1E22, eye=0xC8281E, a=0x6A5A4A, b=0x4A3F34, c=0xD8D8E0, boots=0x4A3F34, sleeves=False, armor=0x8A8A94, style="short"),
 dict(id="jeanne", skin=0xFFE2D2, hair=0xF2E2A0, eye=0x6A8ADA, a=0x2E4FA8, b=0xF8F8FF, c=0xE0B84A, boots=0x8A90A8, armor=0xAEB8CC, style="tail", tail=True, hairlen=12, skirt=0x2E4FA8),
]

SERVANTS += [
 dict(id="artoria_alter", skin=0xE8D4C8, hair=0xD8D0A0, eye=0xE0B020, a=0x1E1E28, b=0x3A2A5A, c=0x8A3FD0, boots=0x1E1E28, armor=0x3A3A4A, style="tail", tail=True, hairlen=6, skirt=0x14141C, pauldron=0x3A3A4A),
 dict(id="artoria_lancer", skin=0xFFE2CC, hair=0xF6E6A0, eye=0x2FA06B, a=0xF6F0E0, b=0x2A3F6A, c=0xE8C050, boots=0xE8C050, armor=0xF2E8C8, style="tail", tail=True, hairlen=10, coat=0xF6F0E0, pauldron=0xE8C050),
 dict(id="artoria_lily", skin=0xFFE8D6, hair=0xF8E8A0, eye=0x3F9FD0, a=0xFFFFFF, b=0x5A8AD8, c=0xE8C050, boots=0xC8D0E0, style="short", skirt=0xFFFFFF, buckle=False),
 dict(id="nero_bride", skin=0xFFE0CC, hair=0xF0D878, eye=0x2FA06B, a=0xF8F4F0, b=0xFFFFFF, c=0xFF8FB0, boots=0xF8F4F0, style="short", skirt=0xF8F4F0, crown=0xFF8FB0, coat=0xFFE6F0),
 dict(id="nero_caster", skin=0xFFE0CC, hair=0xF0D878, eye=0x2FA06B, a=0xFFC040, b=0xC8201E, c=0xFFF0A0, boots=0xC8201E, style="short", skirt=0xE8A020, crown=0xFFE060, coat=0xC8201E),
 dict(id="gilgamesh_caster", skin=0xF2CFA8, hair=0xF2E4A0, eye=0xC8281E, a=0xF2F0E8, b=0x2A6A8A, c=0xD8A93A, boots=0xD8A93A, coat=0xF2F0E8, crown=0xE8B93A, style="short"),
 dict(id="gilgamesh_child", skin=0xF8D8B0, hair=0xF2E4A0, eye=0xC8281E, a=0xE8B93A, b=0xF2F0E8, c=0xC8201E, boots=0xC8A030, style="short", skirt=0xC8201E),
 dict(id="emiya_assassin", skin=0xE0B890, hair=0xE8E8EC, eye=0x808890, a=0x2A2A32, b=0x14141C, c=0xC02A2A, boots=0x14141C, hood=0x2A2A32, mask=0x1A1A22, gloves=0x14141C, buckle=False),
 dict(id="emiya_alter", skin=0xC8A888, hair=0xE8E8EC, eye=0xE0B020, a=0x14141C, b=0x2A2A32, c=0xA02030, boots=0x14141C, armor=0x3A3A44, coat=0x14141C, pauldron=0xA02030),
 dict(id="cu_chulainn_alter", skin=0xC8A090, hair=0x1A1A38, eye=0xE02A4A, a=0x1E1830, b=0x2A1E4A, c=0x8A5FF0, boots=0x14141C, gloves=0x1A1428, style="tail", tail=True, hairlen=10, armor=0x3A2A5A, pauldron=0x3A2A5A, horns=0x6A3FD0),
 dict(id="cu_chulainn_caster", skin=0xF2CFB0, hair=0x1E4FB8, eye=0xC8281E, a=0x2F7A5A, b=0xE8E0C8, c=0xD8B84A, boots=0x6A4A2A, hood=0x2F7A5A, coat=0x2F7A5A, buckle=True),
 dict(id="scathach_skadi", skin=0xF8E4E0, hair=0x9AD0F0, eye=0xE06A7A, a=0xF0F8FF, b=0x6AA8D8, c=0xFFFFFF, boots=0x6AA8D8, style="long", hairlen=16, coat=0xE8F4FF, crown=0xBFEFFF),
 dict(id="medusa_lancer", skin=0xF2D8E0, hair=0x8A4FD0, eye=0xE8A8FF, a=0xF0E8F8, b=0x5A2A8A, c=0xE8C050, boots=0x5A2A8A, style="long", hairlen=20, armor=0xE8C050, crown=0xE8C050),
 dict(id="jeanne_alter", skin=0xE8D4D0, hair=0xF2F0E8, eye=0xE0A020, a=0x14141C, b=0x6A1020, c=0xE02A1A, boots=0x14141C, style="tail", tail=True, hairlen=12, armor=0x2A2A32, coat=0x14141C, pauldron=0x6A1020),
]
if __name__ == "__main__":
    for p in SERVANTS:
        make(p).save(os.path.join(OUT, p["id"] + ".png"))
    print("wrote", len(SERVANTS), "skins to", os.path.abspath(OUT))
