#!/usr/bin/env python3
"""Generates the 3D "kit" for every Servant form: extra cube geometry (hair, capes, skirts, armour, crowns, wings, floating
gates ...) that the client renders on top of the player model, plus a 256x256 colour atlas per form.

Coordinates are in Minecraft model space, relative to the pivot of the part a piece is attached to (y points DOWN):
  head pivot = neck (head spans y -8..0), body pivot = shoulder line (body spans y 0..12, z -2..2, back is +z),
  arm pivot = shoulder (arm spans y -2..10), leg pivot = hip (leg spans y 0..12).
Piece: p=part, x/y/z=centre, w/h/d=size, rx/ry/rz=rotation, t=atlas tile, g=glow(full bright), spin=[x,y,z] rad/tick,
       orbit=rad/tick + r=radius (orbits the given centre around the vertical axis).
"""
import json, math, os, random, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_skins import SERVANTS

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "grailtrial")
KITS = os.path.join(ROOT, "kits"); TEX = os.path.join(ROOT, "textures", "entity", "kit")
os.makedirs(KITS, exist_ok=True); os.makedirs(TEX, exist_ok=True)

def hx(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
def mul(c, f): return tuple(max(0, min(255, int(v * f))) for v in c)
def glowcol(c): return tuple(min(255, int(v * 0.5 + 140)) for v in c)

# tile ids
HAIR, HAIR2, A, B, C, ARM, ARM2, BOOT, COAT, SKIRT, HOOD, GLOW, WHITE, BLACK, GOLD, TRIM = range(16)

class Kit:
    def __init__(self, p):
        self.p = p; self.pieces = []
    def add(self, part, x, y, z, w, h, d, t, rx=0, ry=0, rz=0, g=0, spin=None, orbit=None, r=None):
        pc = dict(p=part, x=x, y=y, z=z, w=w, h=h, d=d, t=t, rx=rx, ry=ry, rz=rz)
        if g: pc["g"] = 1
        if spin: pc["spin"] = spin
        if orbit: pc["orbit"] = orbit; pc["r"] = r
        assert w + d <= 32 and h + d <= 64, (self.p["id"], pc)
        self.pieces.append(pc)
    def pair(self, part_l, part_r, *a, **k):
        self.add(part_l, *a, **k); self.add(part_r, *a, **k)

def palette(p):
    A_, B_, C_ = hx(p["a"]), hx(p["b"]), hx(p["c"])
    arm = hx(p["armor"]) if p.get("armor") else mul(A_, 1.1)
    return {HAIR: hx(p["hair"]), HAIR2: mul(hx(p["hair"]), .78), A: A_, B: B_, C: C_,
            ARM: arm, ARM2: mul(arm, .62), BOOT: hx(p["boots"]), COAT: hx(p["coat"]) if p.get("coat") else mul(A_, .9),
            SKIRT: hx(p["skirt"]) if p.get("skirt") else A_, HOOD: hx(p["hood"]) if p.get("hood") else mul(A_, .8),
            GLOW: glowcol(C_), WHITE: (245, 245, 250), BLACK: (22, 22, 28), GOLD: (232, 188, 70), TRIM: mul(C_, .85)}

def atlas(p, name):
    pal = palette(p); rnd = random.Random(name)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 255)); px = im.load()
    for t, col in pal.items():
        ox, oy = (t % 4) * 64, (t // 4) * 64
        for x in range(64):
            for y in range(64):
                f = 1.0 + (0.05 if (y // 8) % 2 == 0 else -0.04) + rnd.uniform(-.035, .035)
                if t in (ARM, ARM2, GOLD, TRIM): f += 0.10 * math.sin(x / 7.0 + y / 5.0)
                if t == GLOW: f = 1.0 + rnd.uniform(-.02, .02)
                px[ox + x, oy + y] = mul(col, f) + (255,)
    im.save(os.path.join(TEX, name + ".png"))

def build(p):
    k = Kit(p); id_ = p["id"]
    style = p.get("style", "short")
    # ---------------------------------------------------------------- footwear always has volume
    for part in ("left_leg", "right_leg"):
        k.add(part, 0, 10.4, 0.25, 4.9, 3.2, 5.3, BOOT)
        k.add(part, 0, 7.6, 0, 4.7, 0.9, 4.7, TRIM)
    # ---------------------------------------------------------------- hair volume
    k.add("head", 0, -5.6, 4.7, 8.8, 9.0, 1.8, HAIR2)          # back of head
    k.add("head", 0, -8.9, 0.2, 8.8, 1.3, 8.8, HAIR)           # crown of hair
    for s in (-1, 1):
        k.add("head", s * 4.9, -3.4, -0.3, 1.2, 7.2, 5.6, HAIR2)   # side locks
        k.add("head", s * 2.0, -6.6, -4.6, 3.0, 1.0, 1.0, HAIR, rz=s * 0.25)  # fringe tufts
    if style == "long":
        hl = p.get("hairlen", 14)
        k.add("body", 0, hl * 0.3 - 1.2, 3.0, 9.4, hl * 0.62, 2.0, HAIR2, rx=0.05)
        k.add("body", 0, hl * 0.78 - 1.0, 3.2, 7.6, hl * 0.42, 1.8, HAIR, rx=0.09)
        k.add("body", 0, hl - 0.6, 3.35, 4.2, 3.0, 1.6, HAIR2, rx=0.12)
        for s in (-1, 1): k.add("body", s * 4.1, 3.0, -0.4, 1.8, 7.5, 3.2, HAIR2)   # front strands
    elif p.get("tail"):
        tl = p.get("hairlen", 8)
        k.add("head", 0, -6.8, 5.3, 2.6, 2.6, 2.6, C)                              # tie
        k.add("head", 0, -3.2, 6.6, 3.4, 5.6 + tl * .25, 2.4, HAIR, rx=0.28)
        k.add("head", 0, 3.0 + tl * .3, 8.0, 2.6, 4.0 + tl * .35, 2.0, HAIR2, rx=0.4)
    # ---------------------------------------------------------------- skirt / coat
    if p.get("skirt"):
        k.add("body", 0, 10.2, 0, 9.4, 3.0, 5.2, SKIRT)
        k.add("body", 0, 12.6, 0, 10.8, 3.0, 6.6, SKIRT)
        k.add("body", 0, 15.0, 0, 12.2, 3.0, 8.0, SKIRT)
        k.add("body", 0, 16.9, 0, 12.4, 0.9, 8.2, TRIM)
    if p.get("coat"):
        k.add("body", 0, 11.2, 2.9, 9.0, 21.0, 1.2, COAT, rx=0.08)                 # long back panel / tails
        k.add("body", 0, 23.0, 3.6, 7.0, 2.0, 0.8, TRIM, rx=0.08)
        for s in (-1, 1):
            k.add("body", s * 4.65, 13.5, -0.2, 1.4, 14.0, 4.6, COAT)             # side flaps
            k.add("body", s * 4.65, 20.3, -0.2, 1.5, 0.9, 4.7, TRIM)
        k.add("body", 0, 0.2, 0, 10.0, 1.8, 5.8, COAT)                              # mantle collar
    # ---------------------------------------------------------------- armour
    if p.get("armor"):
        k.add("body", 0, 2.6, -0.15, 8.9, 5.2, 4.7, ARM)                            # breastplate
        k.add("body", 0, 0.4, -0.15, 9.2, 0.9, 4.9, TRIM)
        k.add("body", 0, 5.4, -0.2, 9.0, 0.7, 4.8, ARM2)
        k.add("body", 0, 9.2, 0, 9.4, 1.2, 4.8, TRIM)                                # belt
        for s in (-1, 1):
            k.add("body", s * 2.4, 11.2, -2.2, 3.4, 3.8, 0.9, ARM, rx=-0.06)         # tassets
        for part in ("left_arm", "right_arm"):
            k.add(part, 0, 7.4, 0, 4.9, 4.2, 4.9, ARM2)                             # gauntlet
            k.add(part, 0, 5.2, 0, 5.1, 0.8, 5.1, TRIM)
        for part in ("left_leg", "right_leg"):
            k.add(part, 0, 4.4, -0.2, 4.8, 3.6, 5.0, ARM)                           # greave
            k.add(part, 0, 6.5, -0.4, 5.0, 0.8, 5.2, TRIM)                          # knee guard
    if p.get("pauldron") or p.get("armor"):
        for part, s in (("left_arm", 1), ("right_arm", -1)):
            k.add(part, s * 0.3, -2.0, 0, 5.8, 3.0, 5.8, ARM)
            k.add(part, s * 0.3, -3.8, 0, 4.6, 1.2, 4.6, TRIM)
            if id_ in ("artoria_alter", "mordred", "emiya_alter", "cu_chulainn_alter", "jeanne_alter", "hassan"):
                k.add(part, s * 1.6, -5.4, 0, 1.0, 3.2, 1.0, ARM2, rz=s * 0.3)  # spikes
    # ---------------------------------------------------------------- headwear
    if p.get("crown"):
        ct = GOLD if id_.startswith(("gilgamesh", "nero")) else C
        k.add("head", 0, -9.0, 0, 8.9, 1.2, 8.9, ct)
        for i, (x, z) in enumerate(((-3.2, -3.6), (-1.1, -3.9), (1.1, -3.9), (3.2, -3.6), (0, 4.0))):
            k.add("head", x, -10.4, z, 1.1, 1.9, 1.1, ct)
    if p.get("horns"):
        for s in (-1, 1):
            k.add("head", s * 3.2, -9.4, -0.8, 1.4, 3.6, 1.4, ARM2, rz=s * 0.5)
            k.add("head", s * 4.7, -11.2, -0.8, 1.1, 2.4, 1.1, ARM2, rz=s * 0.9)
    if p.get("hood"):
        k.add("head", 0, -4.0, 4.8, 9.6, 9.4, 2.2, HOOD, rx=0.04)
        k.add("body", 0, -0.2, 0.4, 11.0, 2.6, 6.6, HOOD)
        k.add("head", 0, -9.1, 0, 9.4, 1.4, 9.4, HOOD)
        k.add("head", 0, -8.4, -2.0, 8.2, 1.0, 5.0, HOOD, rx=-0.2)
    if p.get("mask"):
        k.add("head", 0, -3.6, -4.6, 8.5, 2.2, 0.9, HOOD if id_ == "hassan" else BLACK)
    # ---------------------------------------------------------------- signature pieces
    if id_.startswith("gilgamesh") and id_ != "gilgamesh_child" or id_ == "gilgamesh":
        # golden gates: counter-spinning octagram discs hanging behind the shoulders
        for (x, y, z, sc) in ((-8.5, -5.0, 6.5, 1.0), (8.5, -5.0, 6.5, 1.0), (0, -12.0, 7.0, 1.25)):
            k.add("body", x, y, z, 7 * sc, 7 * sc, 0.8, GOLD, g=1, spin=[0, 0, 0.02])
            k.add("body", x, y, z + 0.1, 7 * sc, 7 * sc, 0.8, GOLD, g=1, spin=[0, 0, -0.02], rz=math.pi / 4)
            k.add("body", x, y, z - 0.2, 3.2 * sc, 3.2 * sc, 0.9, GLOW, g=1, spin=[0, 0, 0.05])
    if id_ == "gilgamesh_child":
        for (x, y, z) in ((-7.0, -4.0, 6.0), (7.0, -4.0, 6.0)):
            k.add("body", x, y, z, 4.6, 4.6, 0.7, GOLD, g=1, spin=[0, 0, 0.03])
            k.add("body", x, y, z + 0.1, 4.6, 4.6, 0.7, GOLD, g=1, spin=[0, 0, -0.03], rz=math.pi / 4)
    if id_ in ("jeanne", "jeanne_alter"):
        col = ARM2 if id_ == "jeanne_alter" else B
        k.add("body", 4.2, 8.0, 3.6, 0.9, 34.0, 0.9, GOLD if id_ == "jeanne" else ARM2, rz=0.04)    # banner pole
        k.add("body", 8.6, -4.0, 3.7, 8.0, 10.0, 0.5, col, rz=0.04, g=0)
        k.add("body", 8.6, -4.0, 3.9, 7.0, 0.9, 0.2, C, rz=0.04, g=1)
    if id_ == "jeanne_alter":
        # embered dragon-witch wings
        for s in (-1, 1):
            k.add("body", s * 5.5, -1.5, 4.0, 1.6, 13.0, 1.2, BLACK, rz=s * 0.75, rx=0.15)
            k.add("body", s * 11.5, -6.0, 4.4, 1.4, 10.0, 1.0, BLACK, rz=s * 1.15, rx=0.15)
            k.add("body", s * 8.0, 0.5, 4.2, 5.5, 8.0, 0.4, ARM2, rz=s * 0.55, rx=0.15)
            k.add("body", s * 12.4, -1.5, 4.4, 4.0, 5.0, 0.4, HOOD, rz=s * 0.9, rx=0.15, g=0)
            k.add("body", s * 5.0, -1.6, 4.1, 1.8, 1.8, 1.0, GLOW, g=1)
    if id_ == "artoria_alter":
        k.add("body", 0, 11.5, 2.9, 9.0, 17.0, 1.0, BLACK, rx=0.1)                 # dark cape
        k.add("head", 0, -9.0, 0, 8.9, 0.7, 8.9, ARM2)
        k.add("body", 0, 6.0, -2.6, 3.0, 3.0, 0.6, GLOW, g=1)                      # chest core glow
    if id_ in ("merlin",):
        for i in range(8):
            a = i * math.pi / 4
            k.add("head", 0, -13.0, 0, 1.6, 1.6, 1.6, GLOW if i % 2 else WHITE, g=1, orbit=0.03, r=7.0, ry=a)
    if id_.startswith("nero"):
        for i in range(9):
            a = (i - 4) * 0.36
            k.add("head", math.sin(a) * 4.9, -8.6, -math.cos(a) * 4.9, 1.8, 1.0, 0.8, GOLD, ry=-a)   # laurel wreath
        if id_ == "nero_caster":
            k.add("head", 0, -5.0, 6.4, 15.0, 15.0, 0.7, GOLD, g=1, spin=[0, 0, 0.012])
            k.add("head", 0, -5.0, 6.5, 15.0, 15.0, 0.7, GOLD, g=1, spin=[0, 0, -0.012], rz=math.pi / 4)
        if id_ == "nero_bride":
            k.add("head", 0, -4.4, 4.6, 9.4, 14.0, 0.5, WHITE, rx=0.05)            # veil
    if id_ == "scathach_skadi":
        for i in range(5):
            a = i * 2 * math.pi / 5
            k.add("body", 0, 4.0 + (i % 2) * 5.0, 0, 1.8, 4.6, 1.8, GLOW, g=1, orbit=0.04 + 0.01 * (i % 2), r=8.5, ry=a, rz=math.pi / 4, spin=[0, 0.05, 0])
    if id_ == "medusa" or id_ == "medusa_lancer":
        k.add("head", 0, -3.6, -4.55, 8.6, 1.9, 0.8, BLACK if id_ == "medusa" else GOLD)       # visor
    if id_ == "heracles":
        for part, s in (("left_arm", 1), ("right_arm", -1)):
            k.add(part, s * 0.5, -2.2, 0, 7.6, 3.8, 7.6, ARM)
        k.add("body", 0, 2.6, -0.3, 10.0, 6.0, 5.6, ARM2)
    if id_ in ("emiya", "emiya_assassin", "emiya_alter"):
        k.add("body", 0, 1.0, 0, 10.4, 2.4, 6.0, COAT if p.get("coat") else A)     # tattered mantle
    if id_ == "cu_chulainn_caster":
        for s in (-1, 1): k.add("head", s * 2.2, -9.4, 1.0, 1.0, 4.0, 1.0, GOLD, rz=s * 0.4)   # druid antler tines
    return k.pieces

def main():
    for p in SERVANTS:
        pcs = build(p)
        json.dump({"id": p["id"], "tex": "grailtrial:textures/entity/kit/%s.png" % p["id"], "pieces": pcs},
                  open(os.path.join(KITS, p["id"] + ".json"), "w"), separators=(",", ":"))
        atlas(p, p["id"])
        print(p["id"], len(pcs), "pieces")

if __name__ == "__main__":
    main()
