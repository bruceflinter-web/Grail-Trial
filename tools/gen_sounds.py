"""Synthesises the cinematic sound set (original, generated here - no recorded or sampled audio).
Writes mono OGG files to assets/grailtrial/sounds/cine and assets/grailtrial/sounds.json."""
import json, os, subprocess, tempfile
import numpy as np
from scipy.signal import fftconvolve, butter, lfilter

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/grailtrial")
SND = os.path.join(OUT, "sounds", "cine")
os.makedirs(SND, exist_ok=True)
rng = np.random.default_rng(7)

def t(sec): return np.arange(int(SR * sec)) / SR
def env(n, a, r, curve=2.0):
    e = np.ones(n); na = max(1, int(a * SR)); nr = max(1, int(r * SR))
    e[:na] = np.linspace(0, 1, na) ** curve
    e[-nr:] *= np.linspace(1, 0, nr) ** curve
    return e
def lp(x, f): b, a = butter(2, f / (SR / 2), "low"); return lfilter(b, a, x)
def hp(x, f): b, a = butter(2, f / (SR / 2), "high"); return lfilter(b, a, x)
def bp(x, f0, f1): b, a = butter(2, [f0 / (SR / 2), f1 / (SR / 2)], "band"); return lfilter(b, a, x)
def reverb(x, sec=1.8, mix=0.35):
    n = int(SR * sec); ir = rng.standard_normal(n) * np.exp(-np.linspace(0, 6, n))
    ir = lp(ir, 5000); w = fftconvolve(x, ir)[: len(x) + n]
    w = w / (np.max(np.abs(w)) + 1e-9) * np.max(np.abs(x))
    y = np.zeros(len(w)); y[: len(x)] += x * (1 - mix); y += w * mix
    return y
def norm(x, peak=0.9): return x / (np.max(np.abs(x)) + 1e-9) * peak
def save(name, x):
    x = norm(np.asarray(x))
    # fade tail
    n = min(len(x), int(0.05 * SR)); x[-n:] *= np.linspace(1, 0, n)
    pcm = (x * 32767).astype("<i2").tobytes()
    with tempfile.NamedTemporaryFile(suffix=".raw", delete=False) as f: f.write(pcm); raw = f.name
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", raw,
                    "-c:a", "libvorbis", "-q:a", "5", os.path.join(SND, name + ".ogg")], check=True)
    os.unlink(raw)

VOW = {"a": [(800, 1), (1150, .5), (2900, .15)], "o": [(450, 1), (800, .4), (2830, .1)], "u": [(325, 1), (700, .2), (2700, .05)]}
def choir(freqs, sec, vowel="a", breath=0.08, vib=5.2):
    tt = t(sec); y = np.zeros_like(tt)
    for k, f in enumerate(freqs):
        for det in (-0.4, 0.0, 0.5):
            ff = f * (1 + det * 0.004) * (1 + 0.004 * np.sin(2 * np.pi * (vib + k * .3) * tt + k))
            ph = 2 * np.pi * np.cumsum(ff) / SR
            saw = sum(np.sin(h * ph) / h for h in range(1, 22))
            y += saw
    out = np.zeros_like(y)
    for fc, g in VOW[vowel]: out += g * bp(y, fc * .85, fc * 1.15)
    out += breath * bp(rng.standard_normal(len(y)), 800, 4000)
    return out * env(len(y), sec * .35, sec * .4, 1.5)

def sweep(f0, f1, sec, harm=6):
    tt = t(sec); f = f0 * (f1 / f0) ** (tt / sec); ph = 2 * np.pi * np.cumsum(f) / SR
    return sum(np.sin(h * ph) / h for h in range(1, harm + 1))
def noise(sec): return rng.standard_normal(int(SR * sec))
def boom(sec=3.0, lowf=70):
    tt = t(sec); f = lowf * np.exp(-tt * 1.4) + 24; ph = 2 * np.pi * np.cumsum(f) / SR
    body = np.sin(ph) * np.exp(-tt * 1.3)
    crunch = lp(noise(sec), 900) * np.exp(-tt * 3.0)
    return body * 1.2 + crunch * .8 + lp(noise(sec), 200) * np.exp(-tt * 1.0) * .6
def bell(f0, sec=3.0):
    tt = t(sec); y = np.zeros_like(tt)
    for r, g, d in [(1, 1, 1.2), (2.76, .6, 1.8), (5.4, .35, 2.6), (8.93, .2, 3.4), (.5, .5, .9)]:
        y += g * np.sin(2 * np.pi * f0 * r * tt) * np.exp(-tt * d)
    return y

S = {}
# --- rises / charges (each ~3-4 s; the cutscene starts them at tick 0) ---
S["charge_holy"] = reverb(norm(sweep(180, 1500, 3.4, 8)) * env(int(3.4 * SR), 3.0, .3) * .6
                          + choir([261.6, 392, 523.3, 659.3], 3.4, "a") * .6)
S["charge_dark"] = reverb(norm(sweep(50, 400, 3.4, 10)) * env(int(3.4 * SR), 3.0, .3) * .7
                          + choir([110, 130.8, 164.8], 3.4, "o", .15) * .7 + lp(noise(3.4), 600) * env(int(3.4 * SR), 3, .3) * .3, 2.2)
S["charge_magic"] = reverb(norm(sweep(300, 2400, 3.2, 4)) * env(int(3.2 * SR), 2.9, .3) * .5
                           + bell(880, 3.2) * env(int(3.2 * SR), .05, .5) * .6 + choir([293.7, 440, 587.3], 3.2, "u") * .5)
S["charge_fire"] = reverb(lp(noise(3.4), 2500) * env(int(3.4 * SR), 3.0, .3) * .6 + norm(sweep(70, 500, 3.4, 12)) * .5, 1.4)
S["charge_ice"] = reverb(bp(noise(3.2), 4000, 9000) * env(int(3.2 * SR), 2.8, .3) * .5 + bell(1318, 3.2) * .5
                         + choir([329.6, 493.9, 659.3], 3.2, "u") * .4)
S["charge_thunder"] = reverb(hp(noise(3.2), 3000) * env(int(3.2 * SR), 3.0, .1, 3.0) * .5 + norm(sweep(60, 900, 3.2, 12)) * .6, 1.0)
# --- choirs / chants ---
S["choir_holy"] = reverb(choir([196, 261.6, 329.6, 392, 523.3], 4.0, "a") , 2.6, .45)
S["choir_dark"] = reverb(choir([98, 116.5, 146.8, 196], 4.0, "o", .12), 2.6, .45)
# --- one-shots ---
S["boom"] = reverb(boom(3.0), 2.0, .3)
S["boom_huge"] = reverb(boom(4.5, 90) + lp(noise(4.5), 300) * np.exp(-t(4.5) * .7) * .8, 3.0, .4)
S["whoosh"] = bp(noise(1.1), 300, 5000) * np.sin(np.pi * np.minimum(1, t(1.1) / 1.1)) ** 2
S["whip"] = hp(noise(.5), 1500) * np.exp(-t(.5) * 9) * 1.0 + sweep(2200, 300, .5, 2) * np.exp(-t(.5) * 8) * .3
S["crack"] = lp(noise(2.6), 1500) * np.exp(-t(2.6) * 1.8) * (rng.random(int(SR * 2.6)) > .985).astype(float).cumsum().clip(0, 1) * 0 + \
             (lp(noise(2.6), 2500) * np.exp(-t(2.6) * 2.4)) * (0.6 + 0.4 * np.sin(2 * np.pi * 14 * t(2.6)))
S["debris"] = sum(np.roll(lp(noise(2.4), 1200) * np.exp(-t(2.4) * 5), int(rng.random() * SR * 1.6)) for _ in range(14))
S["title"] = reverb(bell(392, 3.2) + bell(587, 3.2) * .6 + boom(3.2, 60) * .5, 2.4, .5)
S["shatter"] = reverb(hp(noise(1.8), 3000) * np.exp(-t(1.8) * 3) + bell(2093, 1.8) * .4, 1.2, .35)
S["thunder"] = reverb(hp(noise(.2), 2000) * np.exp(-t(.2) * 30) * 3 if False else
                      np.concatenate([hp(noise(.12), 1800) * np.exp(-t(.12) * 28), np.zeros(int(.02 * SR)),
                                      lp(noise(2.8), 700) * np.exp(-t(2.8) * 1.8)]), 1.6, .3)
S["impact_gold"] = reverb(bell(1046, 2.5) * .8 + boom(2.5, 60) * .6 + hp(noise(2.5), 4000) * np.exp(-t(2.5) * 4) * .3, 2.0, .4)
S["transform"] = reverb(norm(sweep(120, 1400, 1.4, 8)) * env(int(1.4 * SR), 1.3, .1) * .7 + choir([261.6, 329.6, 392], 2.4, "a")[: int(1.4 * SR)] * .5, 1.6, .4)

events = {}
for k, v in S.items():
    save(k, v); events["cine." + k] = {"sounds": [{"name": "grailtrial:cine/" + k}], "subtitle": "grailtrial.subtitle." + k}
with open(os.path.join(OUT, "sounds.json"), "w") as f: json.dump(events, f, indent=1)
print("wrote", len(S), "sounds")
