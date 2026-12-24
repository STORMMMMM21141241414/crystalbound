"""Computes all sounds of the bosses, writes them as ogg together with sounds.json and the class ModSounds.

    python3 tools/make_sounds.py [name...]

Needs numpy and ffmpeg. The lengths belong to the ticks in the fights and BossEffect (20 ticks are one second).
"""
import json
import subprocess
import sys
from pathlib import Path

import numpy as np

SR = 44100
ROOT = Path(__file__).parent.parent
ASSETS = ROOT / "src/main/resources/assets/crystalbound"
SOUNDS = {}


# ---------------------------------------------------------------- building blocks
def time(length):
    return np.arange(int(length * SR)) / SR


def curve(t, *points):
    """Straight lines through (time, value)."""
    return np.interp(t, [p[0] for p in points], [p[1] for p in points])


def sweep(t, *points):
    """Phase of a tone whose pitch follows the points on a logarithmic scale."""
    return 2 * np.pi * np.cumsum(np.exp(curve(t, *[(a, np.log(b)) for a, b in points]))) / SR


def saw(phase, partials=40):
    top = np.gradient(phase).max() * SR / (2 * np.pi)
    return sum(np.sin(phase * n) / n for n in range(1, min(partials, int(14000 / top)) + 1))


def shape(signal, gain):
    """A filter that changes over time: gain(frequencies, seconds) for every window."""
    size = 2048
    hop = size // 4
    window = np.hanning(size + 1)[:size]
    padded = np.concatenate([np.zeros(size), signal, np.zeros(size * 2)])
    out = np.zeros_like(padded)
    frequencies = np.fft.rfftfreq(size, 1 / SR)
    for start in range(0, len(padded) - size, hop):
        spectrum = np.fft.rfft(padded[start:start + size] * window)
        out[start:start + size] += np.fft.irfft(spectrum * gain(frequencies, (start - size / 2) / SR), size) * window
    return out[size:size + len(signal)] / 1.5


def low(signal, *points):
    return shape(signal, lambda f, s: 1 / (1 + (f / np.interp(s, [p[0] for p in points], [p[1] for p in points])) ** 4))


def band(signal, width, *points):
    """Around a moving middle, {width} in octaves."""
    return shape(signal, lambda f, s: np.exp(-(np.log2(np.maximum(f, 1) / np.interp(s, [p[0] for p in points], [p[1] for p in points])) / width) ** 2))


def high(signal, cut):
    return shape(signal, lambda f, s: 1 / (1 + (cut / np.maximum(f, 1)) ** 4))


def noise(rng, length):
    return rng.standard_normal(int(length * SR))


def fade(t, attack, release):
    return np.minimum(1, t / attack) * np.minimum(1, np.maximum(0, t[-1] - t) / release)


def hall(signal, rng, seconds, amount, dark=2500):
    """Echo of a wide stone arena."""
    t = time(seconds)
    answer = low(rng.standard_normal(len(t)) * np.exp(-t * 6.9 / seconds), (0, dark), (seconds, dark / 5))
    answer[:int(0.02 * SR)] = 0
    answer /= np.sqrt(np.sum(answer ** 2))
    size = len(signal) + len(answer)
    wet = np.fft.irfft(np.fft.rfft(signal, size) * np.fft.rfft(answer, size), size)[:size]
    return np.concatenate([signal, np.zeros(len(answer))]) + wet * amount


def drive(signal, amount):
    return np.tanh(signal / np.max(np.abs(signal)) * amount)


def mix(*parts):
    """(start in seconds, volume, signal)..."""
    out = np.zeros(max(int(s * SR) + len(x) for s, _, x in parts))
    for start, volume, x in parts:
        at = int(start * SR)
        out[at:at + len(x)] += x / np.max(np.abs(x)) * volume
    return out


def boom(rng, length, start=120, end=26, bright=7000):
    """Pressure wave: a falling bass, a roll of fire and a hard crack in front."""
    t = time(length)
    bass = np.sin(sweep(t, (0, start), (0.12 * length, start * 0.45), (length, end))) * np.exp(-t * 4.2 / length)
    fire = low(noise(rng, length), (0, bright), (0.1 * length, bright / 5), (length, 90)) * np.exp(-t * 5 / length)
    crack = high(noise(rng, 0.05), 900) * np.exp(-time(0.05) * 90)
    return mix((0, 1, drive(bass, 2.2)), (0, 0.85, drive(fire, 2)), (0, 0.6, crack))


def rubble(rng, length, count, tone=700):
    """Stones that fall and bounce, fewer and fewer."""
    parts = []
    for _ in range(count):
        size = rng.uniform(0.3, 1)
        t = time(0.06 + 0.12 * size)
        pitch = tone * rng.uniform(0.6, 1.8) / size
        stone = (np.sin(2 * np.pi * pitch * t) * 0.4 + band(rng.standard_normal(len(t)), 0.7, (0, pitch * 1.6))) * np.exp(-t * 40 / size)
        parts.append((length * rng.beta(1.2, 3), size ** 2, stone))
    return mix(*parts)


def crackle(rng, length, rate, sharp=2500):
    """Electric sparks or burning wood."""
    clicks = (rng.random(int(length * SR)) < rate / SR) * rng.standard_normal(int(length * SR))
    return high(np.convolve(clicks, np.exp(-np.arange(400) / 60) * rng.standard_normal(400))[:len(clicks)], sharp)


def throat(rng, length, pitch, growl, formants, breath, rough=0.16):
    """A voice: a torn tone that beats against itself, shaped by a throat that opens and closes."""
    t = time(length)
    wobble = np.interp(t, np.linspace(0, length, int(length * 30)), rng.standard_normal(int(length * 30)))
    base = sweep(t, *pitch) + np.cumsum(wobble) * rough * 0.02
    tone = saw(base) + 0.8 * saw(base * 0.5 + 1) + 0.5 * saw(base * 1.012 + 2)
    beat = 0.55 + 0.45 * np.sin(sweep(t, *growl) + 1.5 * wobble)
    source = tone / np.max(np.abs(tone)) * beat + noise(rng, length) * breath * (0.5 + 0.5 * beat)

    def mouth(f, s):
        gain = 0.05 / (1 + (f / 400) ** 2) + 0.004
        for width, volume, points in formants:
            middle = np.interp(s, [p[0] for p in points], [p[1] for p in points])
            gain = gain + volume * np.exp(-((f - middle) / (middle * width)) ** 2)
        return gain
    return shape(source, mouth)


def sound(name, subtitle, *seeds):
    """Every seed gives a variant, the game picks one at random."""
    def add(function):
        SOUNDS[name] = (function, subtitle, seeds or (1,))
        return function
    return add


# ---------------------------------------------------------------- voices
@sound("solareth_roar", "Solareth roars", 1, 2)
def solareth_roar(rng):
    p = rng.uniform(0.94, 1.06)
    voice = throat(rng, 2.6, [(0, 95 * p), (0.25, 210 * p), (0.9, 235 * p), (1.8, 170 * p), (2.6, 70 * p)], [(0, 22), (1, 34), (2.6, 15)],
                   [(0.3, 1, [(0, 350), (0.3, 850), (1.7, 760), (2.6, 300)]), (0.22, 0.8, [(0, 900), (0.3, 1900), (1.7, 1500), (2.6, 700)]), (0.15, 0.45, [(0, 2600), (2.6, 2400)])], 0.5)
    t = time(2.6)
    scream = np.sin(sweep(t, (0, 420 * p), (0.3, 980 * p), (1.4, 860 * p), (2.6, 330 * p)) + 3 * np.sin(2 * np.pi * 47 * t)) * fade(t, 0.3, 1.3)
    return hall(mix((0, 1, drive(voice * fade(t, 0.08, 0.9), 3)), (0, 0.22, scream), (0, 0.4, low(noise(rng, 2.6), (0, 180), (2.6, 90)) * fade(t, 0.2, 1))), rng, 2.2, 0.55)


@sound("noctyrr_roar", "Noctyrr roars", 1, 2)
def noctyrr_roar(rng):
    p = rng.uniform(0.94, 1.06)
    voice = throat(rng, 3, [(0, 48 * p), (0.35, 92 * p), (1.2, 84 * p), (2.1, 62 * p), (3, 34 * p)], [(0, 14), (1, 23), (3, 9)],
                   [(0.35, 1, [(0, 180), (0.4, 480), (2, 400), (3, 170)]), (0.25, 0.7, [(0, 600), (0.4, 1150), (2, 900), (3, 420)]), (0.2, 0.3, [(0, 2300), (3, 1900)])], 0.42, 0.3)
    t = time(3)
    sub = np.sin(sweep(t, (0, 38), (0.4, 52), (3, 27))) * fade(t, 0.15, 1.2)
    return hall(mix((0, 1, drive(voice * fade(t, 0.1, 1), 4)), (0, 0.6, sub), (0, 0.2, crackle(rng, 3, 90) * fade(t, 0.2, 1))), rng, 2.6, 0.6, 1800)


@sound("dragon_attack", "Dragon snarls", 1, 2, 3)
def dragon_attack(rng):
    p = rng.uniform(0.85, 1.15)
    voice = throat(rng, 0.8, [(0, 80 * p), (0.12, 150 * p), (0.8, 60 * p)], [(0, 30), (0.8, 19)],
                   [(0.3, 1, [(0, 400), (0.15, 800), (0.8, 320)]), (0.25, 0.6, [(0, 1100), (0.15, 1700), (0.8, 800)])], 0.6)
    return hall(drive(voice * fade(time(0.8), 0.03, 0.45), 3.5), rng, 0.9, 0.35)


@sound("dragon_hurt", "Dragon hurts", 1, 2, 3)
def dragon_hurt(rng):
    p = rng.uniform(0.85, 1.2)
    voice = throat(rng, 0.55, [(0, 190 * p), (0.08, 240 * p), (0.55, 95 * p)], [(0, 38), (0.55, 24)],
                   [(0.3, 1, [(0, 900), (0.55, 420)]), (0.2, 0.7, [(0, 2100), (0.55, 1200)])], 0.5)
    return hall(drive(voice * fade(time(0.55), 0.015, 0.4), 2.5), rng, 0.7, 0.3)


@sound("dragon_death", "Dragon falls")
def dragon_death(rng):
    t = time(3.6)
    voice = throat(rng, 3.6, [(0, 130), (0.4, 190), (1.2, 110), (2.2, 70), (3.6, 26)], [(0, 28), (3.6, 7)],
                   [(0.35, 1, [(0, 700), (0.5, 900), (3.6, 180)]), (0.25, 0.6, [(0, 1700), (3.6, 500)])], 0.55, 0.4)
    return hall(mix((0, 1, drive(voice * fade(t, 0.05, 1.8), 3)), (0.4, 0.4, np.sin(sweep(t, (0, 60), (3.6, 22))) * fade(t, 0.5, 2))), rng, 3, 0.7, 1500)


@sound("awaken", "Something ancient wakes")
def awaken(rng):
    t = time(3.4)
    rumble = low(noise(rng, 3.4), (0, 60), (3, 260), (3.4, 700)) * curve(t, (0, 0), (3.1, 1), (3.4, 0.2)) ** 2
    choir = sum(np.sin(sweep(t, (0, f * 0.8), (3.4, f))) for f in (55, 82.5, 110, 131, 165)) * curve(t, (0, 0), (3, 1), (3.4, 0)) ** 1.5
    return hall(mix((0, 1, drive(rumble, 2.5)), (0, 0.5, choir), (1, 0.35, rubble(rng, 2.4, 40))), rng, 2.4, 0.6)


# ---------------------------------------------------------------- body
@sound("wing", "Wings beat", 1, 2)
def wing(rng):
    t = time(0.65)
    gust = band(noise(rng, 0.65), 1.1, (0, 140), (0.22, 520), (0.65, 130)) * np.sin(np.pi * np.minimum(1, t / 0.65) ** 0.7) ** 2
    thump = np.sin(sweep(t, (0, 85), (0.65, 38))) * np.exp(-((t - 0.2) / 0.09) ** 2)
    return hall(mix((0, 1, gust), (0, 0.8, thump)), rng, 0.6, 0.3)


@sound("step", "Giant footsteps", 1, 2, 3)
def step(rng):
    t = time(0.5)
    thud = np.sin(sweep(t, (0, 95 * rng.uniform(0.9, 1.1)), (0.1, 48), (0.5, 30))) * np.exp(-t * 11)
    grit = low(noise(rng, 0.5), (0, 1800), (0.15, 500), (0.5, 200)) * np.exp(-t * 15)
    return hall(mix((0, 1, drive(thud, 2)), (0, 0.5, grit), (0.05, 0.16, rubble(rng, 0.4, 7))), rng, 0.8, 0.35)


@sound("bite", "Jaws snap", 1, 2)
def bite(rng):
    snap = high(noise(rng, 0.09), 1300) * np.exp(-time(0.09) * 60)
    bone = np.sin(sweep(time(0.16), (0, 520), (0.16, 170))) * np.exp(-time(0.16) * 32)
    return hall(mix((0, 1, snap), (0.005, 0.9, bone), (0.035, 0.7, snap[::1] * 0.8), (0, 0.8, boom(rng, 0.45, 150, 45, 2500))), rng, 0.7, 0.35)


@sound("swipe", "Claws slash", 1, 2, 3)
def swipe(rng):
    t = time(0.5)
    air = band(noise(rng, 0.5), 0.6, (0, 300), (0.2, 2400 * rng.uniform(0.8, 1.2)), (0.5, 500)) * np.sin(np.pi * t / 0.5) ** 3
    body = band(noise(rng, 0.5), 0.8, (0, 120), (0.22, 420), (0.5, 120)) * np.sin(np.pi * t / 0.5) ** 2
    return hall(mix((0, 1, air), (0, 0.9, body)), rng, 0.5, 0.25)


@sound("slam", "Ground breaks", 1, 2, 3)
def slam(rng):
    return hall(mix((0, 1, boom(rng, 1.5, 105 * rng.uniform(0.9, 1.1), 24, 3500)), (0.06, 0.5, rubble(rng, 1.4, 45))), rng, 1.6, 0.4, 1600)


@sound("shockwave", "Shockwave rolls")
def shockwave(rng):
    t = time(1.7)
    roll = low(noise(rng, 1.7), (0, 900), (0.4, 420), (1.7, 110)) * np.exp(-t * 2) * (0.7 + 0.3 * np.sin(sweep(t, (0, 26), (1.7, 9))))
    return hall(mix((0, 1, boom(rng, 2.2, 90, 20, 5000)), (0.05, 0.8, roll), (0.15, 0.3, rubble(rng, 1.7, 35))), rng, 1.8, 0.4, 1500)


@sound("collapse", "Pillar collapses")
def collapse(rng):
    parts = [(0, 1, boom(rng, 1.6, 95, 25, 4500)), (0.1, 0.8, rubble(rng, 2.8, 150, 520))]
    for at in (0.45, 0.8, 1.05, 1.5, 1.9):
        parts.append((at + rng.uniform(-0.08, 0.08), rng.uniform(0.35, 0.7), boom(rng, 0.7, 80 * rng.uniform(0.8, 1.3), 34, 1600)))
    return hall(mix(*parts), rng, 1.8, 0.4, 1800)


# ---------------------------------------------------------------- sun
@sound("sun_warning", "Ground heats up", 1, 2)
def sun_warning(rng):
    t = time(0.9)
    return mix((0, 1, band(noise(rng, 0.9), 0.5, (0, 500), (0.9, 2600)) * fade(t, 0.5, 0.15)), (0, 0.5, np.sin(sweep(t, (0, 220), (0.9, 520))) * fade(t, 0.4, 0.2)), (0, 0.3, crackle(rng, 0.9, 60)))


@sound("sun_strike", "Pillar of fire erupts", 1, 2, 3)
def sun_strike(rng):
    t = time(1.6)
    roar = band(noise(rng, 1.6), 1.3, (0, 1500), (0.3, 700), (1.6, 220)) * np.exp(-t * 2.6) * (0.75 + 0.25 * np.sin(sweep(t, (0, 31), (1.6, 14))))
    return hall(mix((0, 1, boom(rng, 1.4, 130 * rng.uniform(0.9, 1.15), 28)), (0, 0.8, roar), (0.1, 0.3, crackle(rng, 1.4, 45) * np.exp(-time(1.4) * 1.5)), (0.12, 0.3, rubble(rng, 1.2, 20))), rng, 1.5, 0.35)


@sound("breath_charge", "Solareth inhales")
def breath_charge(rng):
    t = time(1.1)
    air = band(noise(rng, 1.1), 0.8, (0, 250), (1, 2300), (1.1, 3000)) * curve(t, (0, 0), (1, 1), (1.1, 0)) ** 2
    glow = saw(sweep(t, (0, 70), (1.1, 290)), 12) * curve(t, (0, 0), (1, 1), (1.1, 0)) ** 2
    return hall(mix((0, 1, air), (0, 0.5, glow)), rng, 0.5, 0.25)


@sound("breath", "Solareth breathes fire")
def breath(rng):
    t = time(2.2)
    flutter = 0.65 + 0.35 * np.interp(t, np.linspace(0, 2.2, 70), rng.uniform(-1, 1, 70))
    jet = band(noise(rng, 2.2), 1.5, (0, 1700), (0.3, 850), (1.8, 700), (2.2, 250))
    deep = low(noise(rng, 2.2), (0, 260), (2.2, 120))
    beam = saw(sweep(t, (0, 190), (0.15, 92), (2.2, 74)), 20) * (0.7 + 0.3 * np.sin(2 * np.pi * 37 * t))
    shell = fade(t, 0.04, 0.45)
    return hall(mix((0, 1, drive(jet * flutter, 2.5) * shell), (0, 0.9, drive(deep * flutter, 2) * shell), (0, 0.4, beam * shell), (0, 0.8, boom(rng, 0.8, 140, 40)), (0, 0.25, crackle(rng, 2.2, 90) * shell)), rng, 1.3, 0.35)


@sound("feather", "Burning feathers fly", 1, 2, 3)
def feather(rng):
    parts = []
    for i in range(6):
        t = time(0.45)
        whistle = band(noise(rng, 0.45), 0.3, (0, 3400 * rng.uniform(0.8, 1.2)), (0.45, 900)) * np.exp(-t * 7)
        parts.append((i * 0.022, rng.uniform(0.6, 1), whistle))
    t = time(0.5)
    parts.append((0, 0.9, band(noise(rng, 0.5), 0.9, (0, 900), (0.5, 250)) * np.exp(-t * 8)))
    return hall(mix(*parts), rng, 0.8, 0.3)


@sound("nova_charge", "A sun is born")
def nova_charge(rng):
    # Bursts after 120 ticks, so it has to be silent for a blink at 5.85 seconds.
    t = time(6)
    grow = curve(t, (0, 0.05), (5.7, 1), (5.85, 0), (6, 0)) ** 1.6
    beat = 0.6 + 0.4 * np.sin(sweep(t, (0, 1.5), (5.85, 16)))
    chord = sum(saw(sweep(t, (0, f), (5.85, f * 3)), 10) for f in (55, 82.7, 110.6))
    wind = band(noise(rng, 6), 0.7, (0, 200), (5.85, 4200))
    shine = np.sin(sweep(t, (0, 440), (5.85, 1760)) + 2 * np.sin(sweep(t, (0, 5), (5.85, 40))))
    return mix((0, 1, drive(chord * beat * grow, 1.8)), (0, 0.8, wind * grow), (0, 0.25, shine * grow ** 2), (0, 0.7, low(noise(rng, 6), (0, 60), (5.85, 200)) * grow))


@sound("nova", "The sun bursts")
def nova(rng):
    t = time(5)
    storm = low(noise(rng, 5), (0, 5000), (0.6, 1100), (5, 110)) * np.exp(-t * 1.1) * (0.8 + 0.2 * np.sin(sweep(t, (0, 19), (5, 6))))
    ring = sum(np.sin(2 * np.pi * f * t) for f in (311, 466, 622, 933)) * np.exp(-t * 2.2)
    return hall(mix((0, 1, boom(rng, 4.5, 140, 17, 12000)), (0.08, 0.7, boom(rng, 3.5, 70, 18, 3000)), (0, 0.85, drive(storm, 2.5)), (0.02, 0.18, ring), (0.7, 0.35, rubble(rng, 3.4, 130))), rng, 3.5, 0.55, 1800)


# ---------------------------------------------------------------- storm
@sound("storm_warning", "Air crackles", 1, 2)
def storm_warning(rng):
    t = time(0.9)
    hum = np.sign(np.sin(sweep(t, (0, 90), (0.9, 210)))) * fade(t, 0.5, 0.1)
    return mix((0, 1, crackle(rng, 0.9, 160) * curve(t, (0, 0.2), (0.9, 1))), (0, 0.3, low(hum, (0, 900), (0.9, 2500))))


@sound("storm_strike", "Lightning strikes", 1, 2, 3)
def storm_strike(rng):
    # Several cracks right after each other, then thunder.
    parts = [(0, 0.9, boom(rng, 1.5, 100, 24, 9000))]
    at = 0
    for i in range(7):
        length = rng.uniform(0.03, 0.09)
        parts.append((at, 1 - i * 0.1, high(noise(rng, length), 700) * np.exp(-time(length) * 45)))
        at += rng.uniform(0.012, 0.07)
    t = time(2.2)
    roll = low(noise(rng, 2.2), (0, 900), (2.2, 110)) * np.interp(t, np.linspace(0, 2.2, 16), rng.uniform(0.2, 1, 16)) * np.exp(-t * 1.7)
    parts += [(0.1, 0.8, roll), (0, 0.25, crackle(rng, 0.7, 260) * np.exp(-time(0.7) * 4))]
    return hall(mix(*parts), rng, 1.8, 0.4, 2000)


@sound("lance_charge", "Lightning gathers")
def lance_charge(rng):
    # 12 ticks, the length of the warning.
    t = time(0.6)
    zap = saw(sweep(t, (0, 160), (0.55, 1500), (0.6, 1700)), 14) * (0.5 + 0.5 * np.sign(np.sin(sweep(t, (0, 30), (0.6, 85)))))
    return mix((0, 1, zap * curve(t, (0, 0.1), (0.55, 1), (0.6, 0))), (0, 0.7, crackle(rng, 0.6, 320) * curve(t, (0, 0), (0.55, 1), (0.6, 0))))


@sound("lance", "Lightning lance tears the air", 1, 2)
def lance(rng):
    t = time(0.8)
    ray = saw(sweep(t, (0, 2600), (0.1, 480), (0.8, 70)), 12) * np.exp(-t * 5.5) * (0.7 + 0.3 * np.sin(2 * np.pi * 71 * t))
    return hall(mix((0, 1, storm_strike(rng)), (0, 0.7, drive(ray, 2.5))), rng, 1.2, 0.25)


@sound("overload_charge", "Noctyrr overloads")
def overload_charge(rng):
    t = time(2.5)
    grow = curve(t, (0, 0.1), (2.4, 1), (2.5, 0)) ** 1.4
    engine = saw(sweep(t, (0, 38), (2.5, 160)), 24) * (0.55 + 0.45 * np.sin(sweep(t, (0, 7), (2.5, 34))))
    return hall(mix((0, 1, drive(engine * grow, 3)), (0, 0.6, crackle(rng, 2.5, 330) * grow), (0, 0.5, band(noise(rng, 2.5), 0.6, (0, 300), (2.5, 3500)) * grow)), rng, 0.6, 0.25)


@sound("overload", "Lightning floods the arena", 1, 2)
def overload(rng):
    first, second = storm_strike(rng), storm_strike(rng)
    return hall(mix((0, 1, boom(rng, 2.4, 125, 20, 9000)), (0, 0.8, first), (0.09, 0.6, second), (0.2, 0.3, rubble(rng, 1.8, 50))), rng, 2, 0.35, 1800)


# ---------------------------------------------------------------- sky
def bell(t, pitch, decay):
    return sum(v * np.sin(2 * np.pi * pitch * n * t) * np.exp(-t * decay * (0.6 + n * 0.4)) for n, v in ((1, 1), (2, 0.6), (2.76, 0.5), (5.4, 0.25)))


def choir(rng, length, pitches):
    """Many voices that sing "ah", never quite together."""
    t = time(length)
    voices = 0
    for pitch in pitches:
        for _ in range(3):
            drift = 1 + 0.004 * np.sin(2 * np.pi * rng.uniform(4, 6) * t + rng.uniform(0, 6)) + rng.uniform(-0.004, 0.004)
            voices = voices + saw(2 * np.pi * np.cumsum(pitch * drift) / SR, 20)
    return shape(voices, lambda f, s: sum(v * np.exp(-((f - m) / w) ** 2) for m, w, v in ((750, 160, 1), (1200, 200, 0.7), (2700, 350, 0.3))) + 0.08 / (1 + (f / 300) ** 2))


@sound("sun_pillar", "Pillar of light falls", 1, 2, 3)
def sun_pillar(rng):
    # Falls for a moment, strikes, and rings on.
    t = time(2.2)
    root = 220 * rng.choice([1, 1.125, 1.335])
    voices = choir(rng, 2.2, (root, root * 1.5, root * 2)) * curve(t, (0, 0), (0.05, 1), (0.8, 0.6), (2.2, 0))
    chime = bell(t, root * 4, 2.2) + 0.6 * bell(t, root * 6, 3)
    roar = band(noise(rng, 2.2), 1.2, (0, 2400), (0.3, 800), (2.2, 250)) * np.exp(-t * 2.2)
    return hall(mix((0, 1, boom(rng, 1.7, 145, 26, 9000)), (0, 0.55, voices), (0.02, 0.35, chime), (0, 0.6, roar), (0.15, 0.25, rubble(rng, 1.4, 25))), rng, 2, 0.4, 3500)


@sound("great_pillar", "The heavens come down")
def great_pillar(rng):
    t = time(5)
    voices = choir(rng, 5, (73.4, 110, 146.8, 220, 293.7, 440)) * curve(t, (0, 0), (0.04, 1), (2, 0.7), (5, 0))
    storm = low(noise(rng, 5), (0, 6000), (0.5, 1300), (5, 130)) * np.exp(-t * 1.2)
    bells = bell(t, 146.8, 0.8) + 0.7 * bell(t, 220, 1) + 0.4 * bell(t, 587, 1.6)
    return hall(mix((0, 1, boom(rng, 4, 150, 18, 12000)), (0.09, 0.7, boom(rng, 3, 80, 20, 3500)), (0, 0.8, drive(storm, 2.2)), (0, 0.7, voices), (0, 0.45, bells), (0.6, 0.3, rubble(rng, 3, 110))), rng, 3.5, 0.5, 2600)


@sound("constellation", "Stars align")
def constellation(rng):
    # Rises for 26 ticks, until the rays strike.
    parts = []
    for i, step in enumerate((0, 3, 7, 10, 12, 15, 19, 22, 24)):
        parts.append((0.07 + i * 0.125, 0.4 + i * 0.07, bell(time(1), 440 * 2 ** (step / 12), 5)))
    t = time(1.4)
    air = band(noise(rng, 1.4), 0.5, (0, 600), (1.3, 5200)) * curve(t, (0, 0), (1.28, 1), (1.4, 0)) ** 2
    tone = saw(sweep(t, (0, 110), (1.3, 440)), 12) * curve(t, (0, 0), (1.28, 1), (1.4, 0)) ** 2
    return hall(mix(*parts, (0, 0.6, air), (0, 0.5, tone)), rng, 1.2, 0.35, 5000)


@sound("tempest", "A thunderstorm rages")
def tempest(rng):
    # As long as the storm: 172 ticks.
    length = 8.6
    t = time(length)
    shell = curve(t, (0, 0), (1.2, 0.5), (7.6, 1), (8.6, 0))
    gusts = np.interp(t, np.linspace(0, length, 24), rng.uniform(0.35, 1, 24))
    wind = band(noise(rng, length), 0.6, *[(x, rng.uniform(350, 1300)) for x in np.linspace(0, length, 14)]) * gusts
    rain = high(noise(rng, length), 3000) * 0.4
    parts = [(0, 0.8, wind * shell), (0, 0.18, rain * shell), (0, 0.3, crackle(rng, length, 120) * shell)]
    at = 0.8
    while at < 7.4:
        roll = time(2.4)
        thunder = low(noise(rng, 2.4), (0, 1100), (2.4, 120)) * np.interp(roll, np.linspace(0, 2.4, 18), rng.uniform(0.2, 1, 18)) * np.exp(-roll * 1.5)
        parts.append((at, 0.5 + 0.05 * at, drive(thunder, 2)))
        at += rng.uniform(0.35, 0.95) * (1.3 - at / 10)
    return hall(mix(*parts), rng, 2, 0.3, 2500)


# ---------------------------------------------------------------- Gulgrath
def bubbles(rng, length, count, pitch=260):
    """Air that breaks through mud: every bubble is a short tone that rises."""
    parts = []
    for _ in range(count):
        size = rng.uniform(0.4, 1)
        t = time(0.05 + 0.09 * size)
        p = pitch * rng.uniform(0.7, 1.9) / size
        parts.append((length * rng.random(), size ** 2, np.sin(sweep(t, (0, p), (t[-1], p * 1.9))) * np.maximum(0, np.sin(np.pi * t / t[-1])) ** 0.7))
    return mix(*parts)


def splash(rng, length, bright=2600):
    """Heavy, wet mud: a dull clap, then drops."""
    t = time(length)
    clap = low(noise(rng, length), (0, bright), (0.15 * length, bright / 4), (length, 160)) * np.exp(-t * 9 / length)
    return mix((0, 1, clap), (0.05, 0.5, bubbles(rng, length * 0.8, int(26 * length), 340)))


def croak(rng, length, pitch, rate, open_):
    """The throat of a toad: a row of hard pulses that ring in a big hollow sac."""
    t = time(length)
    beat = np.maximum(0, np.sin(sweep(t, *rate))) ** 3
    voice = throat(rng, length, pitch, [(0, 30), (length, 24)], [(0.3, 1, [(0, 190), (length * 0.4, 190 * open_), (length, 170)]), (0.22, 0.7, [(0, 520), (length * 0.4, 520 * open_), (length, 430)]), (0.2, 0.25, [(0, 1500), (length, 1300)])], 0.35, 0.25)
    return drive(voice / np.max(np.abs(voice)) * (0.12 + 0.88 * beat), 3)


@sound("gulgrath_roar", "Gulgrath bellows", 1, 2)
def gulgrath_roar(rng):
    p = rng.uniform(0.94, 1.06)
    t = time(2.6)
    voice = croak(rng, 2.6, [(0, 50 * p), (0.3, 98 * p), (1.6, 84 * p), (2.6, 42 * p)], [(0, 13), (0.5, 24), (1.8, 19), (2.6, 9)], 2.3)
    sub = np.sin(sweep(t, (0, 44), (0.4, 66), (2.6, 30))) * fade(t, 0.12, 1)
    return hall(mix((0, 1, voice * fade(t, 0.07, 0.8)), (0, 0.55, sub), (0.2, 0.35, bubbles(rng, 2.2, 50, 190))), rng, 2.2, 0.5, 1500)


@sound("croak", "Gulgrath croaks", 1, 2, 3)
def small_croak(rng):
    p = rng.uniform(0.88, 1.12)
    t = time(0.75)
    return hall(croak(rng, 0.75, [(0, 62 * p), (0.2, 88 * p), (0.75, 58 * p)], [(0, 17), (0.75, 23)], 1.7) * fade(t, 0.04, 0.25), rng, 0.9, 0.35, 1500)


@sound("gulgrath_hurt", "Gulgrath hurts", 1, 2, 3)
def gulgrath_hurt(rng):
    p = rng.uniform(0.88, 1.15)
    t = time(0.42)
    voice = croak(rng, 0.42, [(0, 130 * p), (0.07, 165 * p), (0.42, 70 * p)], [(0, 34), (0.42, 20)], 2)
    return hall(mix((0, 1, voice * fade(t, 0.015, 0.25)), (0, 0.5, splash(rng, 0.3, 1800))), rng, 0.7, 0.3, 1600)


@sound("gulgrath_death", "Gulgrath sinks")
def gulgrath_death(rng):
    t = time(3.6)
    voice = croak(rng, 3.6, [(0, 96), (0.4, 122), (1.8, 74), (3.6, 26)], [(0, 26), (1.4, 16), (3.6, 4)], 2.2)
    return hall(mix((0, 1, voice * fade(t, 0.06, 1.6)), (1.2, 0.6, bubbles(rng, 3.2, 70, 170)), (0, 0.4, low(noise(rng, 3.6), (0, 260), (3.6, 80)) * fade(t, 0.3, 1.6))), rng, 2.4, 0.5, 1300)


@sound("tongue", "Tongue shoots out", 1, 2)
def tongue(rng):
    t = time(0.4)
    whip = band(noise(rng, 0.4), 0.55, (0, 420), (0.1, 2600), (0.4, 900)) * np.interp(t, [0, 0.02, 0.12, 0.4], [0, 1, 0.6, 0])
    stretch = np.sin(sweep(t, (0, 120), (0.12, 520), (0.4, 300)) + 2 * np.sin(2 * np.pi * 31 * t)) * np.exp(-t * 9)
    return hall(mix((0, 1, whip), (0, 0.6, stretch), (0, 0.7, splash(rng, 0.25, 3200))), rng, 0.7, 0.3, 2200)


@sound("tongue_hit", "Tongue sticks", 1, 2)
def tongue_hit(rng):
    t = time(0.3)
    pop = np.sin(sweep(t, (0, 900), (0.05, 170), (0.3, 90))) * np.exp(-t * 18)
    return hall(mix((0, 1, splash(rng, 0.35, 5200)), (0, 0.9, pop)), rng, 0.6, 0.25, 2400)


@sound("gulp", "Giant maw snaps shut", 1, 2)
def gulp(rng):
    t = time(0.3)
    swallow = np.sin(sweep(t, (0, 260), (0.12, 95), (0.3, 190))) * fade(t, 0.02, 0.12)
    return hall(mix((0, 1, boom(rng, 0.45, 160, 55, 2600)), (0.01, 0.8, splash(rng, 0.4, 3400)), (0.2, 0.7, swallow)), rng, 0.8, 0.3, 1600)


@sound("belly", "Belly hits the ground", 1, 2)
def belly(rng):
    return hall(mix((0, 1, boom(rng, 1.4, 92 * rng.uniform(0.92, 1.08), 24, 2200)), (0.01, 0.9, splash(rng, 1.1, 3600)), (0.12, 0.45, rubble(rng, 1.2, 30, 420)), (0.2, 0.4, bubbles(rng, 1.2, 34, 200))), rng, 1.5, 0.4, 1400)


@sound("inflate", "Throat swells")
def inflate(rng):
    t = time(1.1)
    air = band(noise(rng, 1.1), 0.5, (0, 240), (1.1, 900)) * np.interp(t, [0, 0.9, 1.1], [0.1, 1, 0])
    skin = np.sin(sweep(t, (0, 55), (1.1, 150)) + 1.6 * np.sin(sweep(t, (0, 9), (1.1, 27)))) * np.interp(t, [0, 0.9, 1.1], [0.2, 1, 0])
    return hall(mix((0, 0.6, air), (0, 1, drive(skin, 2)), (0.1, 0.4, bubbles(rng, 0.9, 16, 300))), rng, 0.7, 0.25, 1600)


@sound("spit", "Gulgrath spits mud", 1, 2, 3)
def spit(rng):
    t = time(0.4)
    p = rng.uniform(0.9, 1.12)
    push = np.sin(sweep(t, (0, 230 * p), (0.09, 88 * p), (0.4, 60 * p))) * np.exp(-t * 11)
    return hall(mix((0, 1, drive(push, 2.5)), (0, 0.8, splash(rng, 0.4, 3000)), (0, 0.5, croak(rng, 0.4, [(0, 120 * p), (0.4, 62 * p)], [(0, 40), (0.4, 22)], 1.8) * fade(t, 0.01, 0.25))), rng, 0.8, 0.3, 1700)


@sound("splat", "Mud bursts", 1, 2, 3)
def splat(rng):
    return hall(mix((0, 1, splash(rng, 0.8, 4200)), (0, 0.8, boom(rng, 0.6, 105 * rng.uniform(0.9, 1.15), 36, 1700)), (0.1, 0.5, bubbles(rng, 1, 26, 240))), rng, 0.9, 0.3, 1600)


@sound("bog_warning", "Mud bubbles", 1, 2)
def bog_warning(rng):
    t = time(0.9)
    hum = np.sin(sweep(t, (0, 70), (0.9, 120))) * np.interp(t, [0, 0.7, 0.9], [0.1, 0.8, 0])
    return mix((0, 1, bubbles(rng, 0.8, 24, 300)), (0, 0.5, hum))


@sound("dig", "Gulgrath digs in")
def dig(rng):
    parts = [(at, 0.8 + 0.2 * rng.random(), splash(rng, 0.45, 2000 + 700 * rng.random())) for at in (0, 0.16, 0.31, 0.45, 0.6)]
    return hall(mix(*parts, (0, 0.7, rubble(rng, 1.4, 70, 360)), (0.3, 0.9, boom(rng, 1.4, 70, 26, 700))), rng, 1.2, 0.35, 1100)


@sound("burrow", "Something digs under the ground")
def burrow(rng):
    t = time(1.6)
    roll = low(noise(rng, 1.6), (0, 320), (1.6, 260)) * (0.55 + 0.45 * np.sin(sweep(t, (0, 11), (1.6, 13)))) * fade(t, 0.35, 0.5)
    return mix((0, 1, roll), (0.1, 0.45, rubble(rng, 1.3, 50, 300)), (0.1, 0.4, bubbles(rng, 1.3, 20, 160)))


@sound("erupt", "Gulgrath bursts out of the ground")
def erupt(rng):
    t = time(1.6)
    voice = croak(rng, 1.6, [(0, 70), (0.2, 132), (1.6, 58)], [(0, 30), (1.6, 14)], 2.4) * fade(t, 0.03, 0.8)
    return hall(mix((0, 1, boom(rng, 2.2, 115, 22, 4200)), (0, 0.75, splash(rng, 1.4, 4000)), (0.05, 0.6, rubble(rng, 2, 110, 420)), (0.03, 0.6, voice)), rng, 1.9, 0.45, 1600)


# ---------------------------------------------------------------- the eight beasts
def gong(t, pitch, decay, shimmer=5):
    """Beaten metal: partials that do not fit together and beat slowly."""
    rows = ((1, 1), (1.52, 0.7), (2.03, 0.6), (2.74, 0.5), (3.76, 0.35), (5.1, 0.25), (6.8, 0.15))
    return sum(v * np.sin(2 * np.pi * pitch * n * t + 0.6 * np.sin(2 * np.pi * shimmer * t * n * 0.3)) * np.exp(-t * decay * (0.5 + 0.35 * n)) for n, v in rows)


def glass(rng, length, count, pitch=2400):
    """Splinters of crystal or ice."""
    parts = []
    for _ in range(count):
        t = time(rng.uniform(0.08, 0.3))
        p = pitch * rng.uniform(0.6, 2)
        parts.append((length * rng.beta(1, 3), rng.uniform(0.3, 1), (np.sin(2 * np.pi * p * t) + 0.5 * np.sin(2 * np.pi * p * 2.76 * t)) * np.exp(-t * 26)))
    return mix(*parts)


# base pitch, how torn, first and second formant, breath, what sounds along
VOICES = {
    "vespergong": ("Vespergong shrieks", "Vespergong hurts", "Vespergong falls", 210, 46, 1100, 2700, 0.35, lambda rng, n: gong(time(n), 190, 1.6)),
    "cindrak": ("Cindrak roars", "Cindrak hurts", "Cindrak goes out", 72, 21, 520, 1250, 0.6, lambda rng, n: crackle(rng, n, 70, 1500)),
    "mycelia": ("Mycelia moans", "Mycelia hurts", "Mycelia withers", 118, 9, 380, 900, 0.5, lambda rng, n: bubbles(rng, n, int(24 * n), 520)),
    "prismara": ("Prismara screeches", "Prismara hurts", "Prismara shatters", 320, 74, 1700, 3600, 0.25, lambda rng, n: glass(rng, n, int(22 * n))),
    "ossuron": ("Ossuron bellows", "Ossuron hurts", "Ossuron falls apart", 44, 12, 300, 720, 0.45, lambda rng, n: rubble(rng, n, int(26 * n), 900)),
    "karkathel": ("Karkathel gurgles", "Karkathel hurts", "Karkathel breaks", 88, 31, 620, 1500, 0.55, lambda rng, n: bubbles(rng, n, int(40 * n), 330)),
    "hrimgard": ("Hrimgard trumpets", "Hrimgard hurts", "Hrimgard falls", 150, 27, 780, 1650, 0.3, lambda rng, n: band(noise(rng, n), 0.5, (0, 2600), (n, 900)) * 0.6),
    "nihilex": ("Nihilex whispers", "Nihilex hurts", "Nihilex collapses", 56, 5, 450, 2100, 0.8, lambda rng, n: np.sin(sweep(time(n), (0, 220), (n, 160)) + 3 * np.sin(2 * np.pi * 3.7 * time(n)))),
    # Dry wood, and the flame in its lantern.
    "morrowick": ("Morrowick groans", "Morrowick hurts", "Morrowick goes out", 50, 15, 340, 980, 0.5, lambda rng, n: mix((0, 1, crackle(rng, n, 45, 900)), (0, 0.7, creak(rng, n)))),
    # A horn, and somebody who speaks through it.
    "herald": ("Herald of the Cosmos calls", "Herald of the Cosmos hurts", "Herald of the Cosmos falls silent", 146, 6, 520, 1240, 0.12, lambda rng, n: sum(np.sin(2 * np.pi * 146.8 * k * time(n) + 0.3 * np.sin(2 * np.pi * 5 * time(n))) / k for k in (1, 2, 3, 4, 6)) * 0.5),
    # A human voice, and somebody else who sings along.
    "saint": ("The Saint cries out", "The Saint hurts", "The Saint falls silent", 128, 4, 640, 1180, 0.1, lambda rng, n: sum(np.sin(2 * np.pi * f * time(n) + 0.4 * np.sin(2 * np.pi * 4.4 * time(n))) for f in (256, 384, 515)) * 0.3),
    # Stone that grinds on stone, and a choir far below.
    "mournhild": ("Mournhild mourns", "Mournhild hurts", "Mournhild crumbles", 62, 8, 360, 860, 0.4, lambda rng, n: mix((0, 0.8, rubble(rng, n, int(18 * n), 420)), (0, 0.5, sum(np.sin(2 * np.pi * f * time(n) + 0.5 * np.sin(2 * np.pi * 3.1 * time(n) + f)) for f in (155.6, 185, 233.1)) * 0.4))),
    # A deep chant in the wind.
    "skaelor": ("Skaelor chants", "Skaelor hurts", "Skaelor falls silent", 88, 4, 340, 760, 0.25, lambda rng, n: mix((0, 0.7, sum(np.sin(2 * np.pi * f * time(n) + 0.5 * np.sin(2 * np.pi * 4 * time(n))) for f in (87.3, 130.8, 174.6, 261.6)) * 0.35), (0, 0.6, band(noise(rng, n), 0.4, (0, 400), (n / 2, 1300), (n, 500))))),
    # A rattle, and a long hiss above it.
    "vipressa": ("Vipressa hisses", "Vipressa hurts", "Vipressa falls", 96, 27, 620, 1500, 0.6, lambda rng, n: mix((0, 0.9, high(noise(rng, n), 2200) * fade(time(n), n * 0.25, n * 0.4)), (0, 0.5, crackle(rng, n, 34, 3200)))),
    # A voice inside a helmet, with ringing steel.
    "rosmarrow": ("Rosmarrow roars", "Rosmarrow hurts", "Rosmarrow falls", 74, 31, 480, 1250, 0.45, lambda rng, n: mix((0, 0.5, bell(time(n), 196, 2.2)), (0, 0.3, bell(time(n), 415, 3)), (0, 0.5, low(noise(rng, n), (0, 700)) * fade(time(n), n * 0.2, n * 0.4)))),
    # A song below the water, sung by more than one.
    "lethewyn": ("Lethewyn wails", "Lethewyn hurts", "Lethewyn falls", 132, 46, 540, 1300, 0.35, lambda rng, n: mix((0, 0.9, choir(rng, n, (196, 233, 294))), (0, 0.5, bubbles(rng, n, int(n * 14), 260)))),
    # A fire that rings: the light of a star, made audible.
    "orrevane": ("Orrevane blazes", "Orrevane cracks", "Orrevane goes out", 62, 27, 420, 1500, 0.4, lambda rng, n: mix((0, 0.7, bell(time(n), 523, 2.4)), (0, 0.4, bell(time(n), 784, 3)), (0, 0.6, crackle(rng, n, 40, 0.8)), (0, 0.4, choir(rng, n, (131, 196, 262))))),
    # Hollow stone that sings when it is rubbed.
    "tzakuru": ("Tzakuru judges", "Tzakuru cracks", "Tzakuru falls apart", 74, 3, 420, 980, 0.2, lambda rng, n: mix((0, 0.7, sum(np.sin(2 * np.pi * f * time(n) + 0.8 * np.sin(2 * np.pi * 2.3 * time(n) + f)) for f in (196, 293.7, 392, 466)) * 0.3), (0, 0.6, rubble(rng, n, int(9 * n), 640)))),
    # Clockwork, and a low bell inside.
    "horolith": ("Horolith strikes", "Horolith jams", "Horolith stops", 66, 11, 380, 1500, 0.15, lambda rng, n: mix((0, 0.7, gong(time(n), 98, 1.3, 3)), (0, 0.6, ticking(rng, n, 11)))),
    # Sheets that flutter in a draught.
    "calligrave": ("Calligrave rustles", "Calligrave hurts", "Calligrave tears", 82, 24, 700, 2300, 0.85, lambda rng, n: rustle(rng, n)),
    # The bellow of a stag, with a cold breath of those who run behind it.
    "cervane": ("Cervane bellows", "Cervane hurts", "Cervane falls", 104, 19, 460, 1080, 0.3, lambda rng, n: np.sin(sweep(time(n), (0, 620), (n * 0.4, 880), (n, 540)) + 2 * np.sin(2 * np.pi * 5.2 * time(n))) * 0.7 + 0.4 * low(noise(rng, n), (0, 700), (n, 1600))),
    # Something thick that boils in a large pot.
    "vatmother": ("Vatmother boils over", "Vatmother hurts", "Vatmother dries up", 58, 11, 300, 760, 0.35, lambda rng, n: mix((0, 1, bubbles(rng, n, int(46 * n), 170)), (0, 0.5, bubbles(rng, n, int(22 * n), 420)))),
    # Six pipes of an organ.
    "achroma": ("Achroma sings", "Achroma hurts", "Achroma falls silent", 220, 5, 900, 2600, 0.15, lambda rng, n: sum(np.sin(2 * np.pi * f * time(n) + 0.3 * np.sin(2 * np.pi * 5.2 * time(n) + f)) + 0.4 * np.sin(4 * np.pi * f * time(n)) for f in (220, 277.2, 329.6, 440, 554.4, 659.3)) * 0.2),
    # Dry wood and a horn far away.
    "morthane": ("Morthane calls the hunt", "Morthane hurts", "Morthane falls apart", 104, 13, 460, 1120, 0.7, lambda rng, n: mix((0, 0.8, creak(rng, n)), (0, 0.5, sum(np.sin(2 * np.pi * 116.5 * k * time(n)) / k for k in (1, 2, 3, 4, 5)) * fade(time(n), n * 0.2, n * 0.4)))),
    # Bellows, and chains that hang on him.
    "pyrrhex": ("Pyrrhex roars", "Pyrrhex hurts", "Pyrrhex goes cold", 46, 16, 380, 940, 0.55, lambda rng, n: mix((0, 0.7, crackle(rng, n, 60, 1300)), (0, 0.6, glass(rng, n, int(16 * n), 1300)))),
    # A queen, and wood that grows.
    "nadirra": ("Nadirra laughs", "Nadirra hurts", "Nadirra lets go", 176, 7, 700, 1700, 0.3, lambda rng, n: mix((0, 0.7, creak(rng, n)), (0, 0.5, sum(np.sin(2 * np.pi * f * time(n) + 0.6 * np.sin(2 * np.pi * 4.6 * time(n))) for f in (185, 220, 277.2)) * 0.35))),
}


def rustle(rng, length, speed=26):
    """Stiff paper that is moved: many short folds, each a little different."""
    t = time(length)
    folds = np.interp(t, np.linspace(0, length, int(length * speed) + 2), rng.uniform(0, 1, int(length * speed) + 2)) ** 3
    return mix((0, 1, high(noise(rng, length), 1800) * folds), (0, 0.6, crackle(rng, length, 60, 2600)))


def ticking(rng, length, speed):
    """The works of a clock: a hard click and a softer one, always in turn."""
    parts, at, n = [], 0.0, 0
    while at < length - 0.06:
        t = time(0.06)
        pitch = (2300, 1700)[n % 2] * rng.uniform(0.97, 1.03)
        parts.append((at, 1 if n % 2 == 0 else 0.65, np.sin(2 * np.pi * pitch * t) * np.exp(-t * 110) + 0.5 * noise(rng, 0.06) * np.exp(-t * 180)))
        at += 1 / speed
        n += 1
    return mix(*parts)


def creak(rng, length):
    """Old wood that bends: single cracks, faster and slower."""
    t = time(length)
    pulse = np.maximum(0, np.sin(sweep(t, (0, rng.uniform(16, 24)), (length * 0.4, rng.uniform(34, 48)), (length, 13)))) ** 9
    return pulse * (np.sin(sweep(t, (0, 410), (length * 0.5, 560), (length, 300))) + 0.5 * low(noise(rng, length), (0, 1800), (length, 1200)))


def beast(rng, name, length, *pitch):
    """The voice of a beast. {pitch}: (part of the length, factor)."""
    _, _, _, base, growl, first, second, breath, extra = VOICES[name]
    p = rng.uniform(0.94, 1.06)
    t = time(length)
    points = [(a * length, base * p * f) for a, f in pitch]
    open_ = [(a * length, first * (0.5 + 0.5 * f)) for a, f in pitch]
    bright = [(a * length, second * (0.5 + 0.5 * f)) for a, f in pitch]
    voice = throat(rng, length, points, [(0, growl), (length * 0.4, growl * 1.4), (length, growl * 0.7)], [(0.3, 1, open_), (0.24, 0.75, bright), (0.18, 0.3, [(0, second * 1.7), (length, second * 1.5)])], breath, 0.25)
    shell = fade(t, min(0.1, length * 0.06), length * 0.4)
    return mix((0, 1, drive(voice * shell, 3)), (0, 0.4, extra(rng, length) * 1.0), (0, 0.4, np.sin(sweep(t, (0, 62), (length, 32))) * shell))


def beast_sounds(name):
    roar, hurt, death = VOICES[name][:3]
    sound(name + "_roar", roar, 1, 2)(lambda rng: hall(beast(rng, name, 2.5, (0, 0.5), (0.13, 1.05), (0.4, 1.15), (0.7, 0.85), (1, 0.4)), rng, 2.2, 0.5, 2200))
    sound(name + "_hurt", hurt, 1, 2, 3)(lambda rng: hall(beast(rng, name, 0.5, (0, 1.2), (0.15, 1.6), (1, 0.7)), rng, 0.7, 0.3))
    sound(name + "_death", death)(lambda rng: hall(beast(rng, name, 3.6, (0, 1.1), (0.1, 1.5), (0.4, 0.8), (0.7, 0.5), (1, 0.22)), rng, 2.8, 0.6, 1700))


# The seeds of a sound come from its place in the list, so whatever is new comes last.
STORY = ("morrowick", "herald", "calligrave", "cervane", "saint", "mournhild", "tzakuru", "skaelor", "horolith", "vipressa", "rosmarrow", "lethewyn", "orrevane", "vatmother", "achroma", "morthane", "pyrrhex", "nadirra")
for beast_name in VOICES:
    if beast_name not in STORY:
        beast_sounds(beast_name)


@sound("vespergong_call", "Sound beats through the canyon", 1, 2)
def vespergong_call(rng):
    t = time(1.3)
    p = rng.uniform(0.95, 1.05)
    ring = gong(t, 262 * p, 2.6, 8)
    chirp = saw(sweep(t[:int(0.2 * SR)], (0, 700 * p), (0.2, 2600 * p)), 6) * np.exp(-t[:int(0.2 * SR)] * 14)
    return hall(mix((0, 1, ring), (0, 0.45, chirp), (0, 0.8, boom(rng, 0.7, 150, 48, 2200))), rng, 1.6, 0.5, 3500)


def warning(name, subtitle, function):
    """0.9 seconds that grow, as for all marks on the ground."""
    @sound(name, subtitle, 1, 2)
    def add(rng):
        t = time(0.9)
        return mix((0, 1, function(rng, t) * curve(t, (0, 0.15), (0.75, 1), (0.9, 0))), (0, 0.25, band(noise(rng, 0.9), 0.5, (0, 300), (0.9, 1500)) * fade(t, 0.5, 0.15)))


warning("canyon_warning", "Air hums", lambda rng, t: gong(t, 330 * rng.uniform(0.95, 1.05), 0.4, 11))
warning("ash_warning", "Ground glows", lambda rng, t: crackle(rng, 0.9, 140, 1200) / 3 + low(noise(rng, 0.9), (0, 200), (0.9, 700)))
warning("spore_warning", "Something grows", lambda rng, t: np.sin(sweep(t, (0, 110), (0.9, 260)) + 2 * np.sin(sweep(t, (0, 13), (0.9, 34)))) + 0.4 * noise(rng, 0.9) * np.maximum(0, np.sin(2 * np.pi * 17 * t)) ** 6)
warning("crystal_warning", "Crystal sings", lambda rng, t: sum(np.sin(2 * np.pi * f * t + np.sin(2 * np.pi * 7 * t)) for f in (988, 1319, 1976)))
warning("bone_warning", "Bones rattle", lambda rng, t: low(noise(rng, 0.9), (0, 2600), (0.9, 3000)) * np.maximum(0, np.sin(sweep(t, (0, 9), (0.9, 19)))) ** 12 * 3 + 0.4 * np.sin(sweep(t, (0, 60), (0.9, 90))))
warning("tide_warning", "Water gathers", lambda rng, t: bubbles(rng, 1.2, 60, 380)[:len(t)] + 0.5 * low(noise(rng, 0.9), (0, 300), (0.9, 1300)))
warning("frost_warning", "Ice creaks", lambda rng, t: np.sin(sweep(t, (0, 1500), (0.9, 420)) + 5 * np.sin(sweep(t, (0, 60), (0.9, 23)))) + 0.7 * crackle(rng, 0.9, 40, 3000))
warning("void_warning", "Emptiness opens", lambda rng, t: np.sin(sweep(t, (0, 520), (0.9, 70)) + 3 * np.sin(sweep(t, (0, 6), (0.9, 28)))) + 0.5 * np.sin(sweep(t, (0, 45), (0.9, 130))))


def strike(name, subtitle, function, bass=110, bright=4500):
    @sound(name, subtitle, 1, 2, 3)
    def add(rng):
        return hall(mix((0, 1, boom(rng, 1.2, bass * rng.uniform(0.9, 1.12), 27, bright)), (0, 0.9, function(rng))), rng, 1.3, 0.35, 3000)


strike("canyon_strike", "Sound breaks stone", lambda rng: gong(time(1.4), 174 * rng.uniform(0.9, 1.1), 3.2, 9), 130)
strike("ash_strike", "Lava bursts", lambda rng: mix((0, 1, low(noise(rng, 1.3), (0, 3800), (0.3, 900), (1.3, 160)) * np.exp(-time(1.3) * 3)), (0.05, 0.5, crackle(rng, 1.2, 110, 1400) * np.exp(-time(1.2) * 2)), (0.05, 0.5, bubbles(rng, 1, 20, 150))))
strike("roots", "Roots break out", lambda rng: mix((0, 1, rubble(rng, 0.9, 50, 520)), (0, 0.7, saw(sweep(time(0.5), (0, 90), (0.5, 240)), 14) * np.exp(-time(0.5) * 6) * (0.5 + 0.5 * np.sin(2 * np.pi * 43 * time(0.5))))), 100, 2600)
strike("spore_strike", "Spores burst", lambda rng: mix((0, 1, band(noise(rng, 0.9), 0.9, (0, 900), (0.9, 2600)) * np.exp(-time(0.9) * 5)), (0.02, 0.5, bubbles(rng, 0.7, 26, 620))), 90, 1600)
strike("crystal_strike", "Crystal shatters", lambda rng: mix((0, 1, glass(rng, 1, 46)), (0, 0.5, high(noise(rng, 0.2), 2500) * np.exp(-time(0.2) * 25))), 140, 6000)
strike("bone_strike", "Bones splinter", lambda rng: mix((0, 1, rubble(rng, 1, 60, 1300)), (0, 0.9, np.sin(sweep(time(0.25), (0, 620), (0.25, 210))) * np.exp(-time(0.25) * 22))), 95, 3200)
strike("tide_strike", "A wave breaks", lambda rng: mix((0, 1, splash(rng, 1.3, 6500)), (0.05, 0.6, band(noise(rng, 1.3), 1, (0, 3000), (1.3, 700)) * np.exp(-time(1.3) * 2.6))), 95, 2600)
strike("frost_strike", "Ice bursts", lambda rng: mix((0, 1, glass(rng, 0.8, 40, 1700)), (0, 0.8, rubble(rng, 0.8, 24, 1500)), (0, 0.4, high(noise(rng, 0.9), 3000) * np.exp(-time(0.9) * 5))), 125, 6500)
strike("void_strike", "The void strikes", lambda rng: np.sin(sweep(time(1.4), (0, 420), (0.12, 60), (1.4, 24)) + 2.5 * np.sin(sweep(time(1.4), (0, 90), (1.4, 11)))) * np.exp(-time(1.4) * 2.6), 80, 1500)


@sound("web", "A net is shot", 1, 2)
def web(rng):
    t = time(0.5)
    whip = band(noise(rng, 0.5), 0.4, (0, 900), (0.12, 4200), (0.5, 1300)) * np.exp(-t * 7)
    string = np.sin(sweep(t, (0, 1400), (0.5, 330)) + 1.5 * np.sin(2 * np.pi * 57 * t)) * np.exp(-t * 8)
    return hall(mix((0, 1, whip), (0, 0.5, string), (0.05, 0.4, glass(rng, 0.4, 9, 3000))), rng, 0.8, 0.3, 4000)


@sound("heartbeat", "A giant heart beats")
def heartbeat(rng):
    # Both beats, the second one is the strike four ticks later.
    def beat(pitch):
        t = time(0.45)
        return np.sin(sweep(t, (0, pitch), (0.08, pitch * 0.55), (0.45, pitch * 0.3))) * np.exp(-t * 9)
    return hall(mix((0, 0.7, drive(beat(130), 2)), (0.2, 1, drive(beat(105), 2.5)), (0.2, 0.4, boom(rng, 0.9, 90, 26, 900))), rng, 1.4, 0.4, 900)


@sound("shell", "The temple holds", 1, 2, 3)
def shell(rng):
    t = time(0.7)
    return hall(mix((0, 1, gong(t, 410 * rng.uniform(0.9, 1.1), 7)), (0, 0.7, rubble(rng, 0.5, 10, 1100)), (0, 0.6, boom(rng, 0.4, 190, 70, 2500))), rng, 0.8, 0.3, 3500)


def stream(name, subtitle, length, function, dark):
    """Something that pours out of a mouth."""
    @sound(name, subtitle)
    def add(rng):
        t = time(length)
        flutter = 0.7 + 0.3 * np.interp(t, np.linspace(0, length, int(length * 34)), rng.uniform(-1, 1, int(length * 34)))
        shell = fade(t, 0.05, 0.4)
        return hall(mix((0, 1, function(rng, t) * flutter * shell), (0, 0.6, low(noise(rng, length), (0, dark), (length, dark / 2)) * shell), (0, 0.5, boom(rng, 0.6, 130, 42, 2500))), rng, 1.2, 0.35, 3500)


stream("water_jet", "Karkathel spouts water", 1.9, lambda rng, t: band(noise(rng, 1.9), 1.1, (0, 3200), (0.3, 1900), (1.9, 1200)) + 0.4 * bubbles(rng, 2.2, 130, 420)[:len(t)], 300)
stream("ice_breath", "Hrimgard breathes frost", 2, lambda rng, t: band(noise(rng, 2), 0.7, (0, 1800), (1, 3600), (2, 2200)) + 0.35 * np.sin(sweep(t, (0, 900), (2, 1300)) + 4 * np.sin(2 * np.pi * 9 * t)), 220)
stream("gaze", "Nihilex looks", 2.1, lambda rng, t: drive(saw(sweep(t, (0, 48), (0.1, 96), (2.1, 88)), 24) * (0.6 + 0.4 * np.sin(2 * np.pi * 23 * t)), 2) + 0.5 * np.sin(sweep(t, (0, 1900), (2.1, 1500)) + 6 * np.sin(2 * np.pi * 31 * t)), 160)


@sound("blizzard", "A blizzard gathers")
def blizzard(rng):
    # Bursts after 136 ticks.
    length = 6.8
    t = time(length)
    grow = curve(t, (0, 0.1), (6.4, 1), (6.65, 0.1), (6.8, 0)) ** 1.3
    gusts = np.interp(t, np.linspace(0, length, 26), rng.uniform(0.4, 1, 26))
    howl = band(noise(rng, length), 0.16, *[(x, rng.uniform(420, 900) + 90 * x) for x in np.linspace(0, length, 16)])
    howl /= np.max(np.abs(howl))
    wind = band(noise(rng, length), 1, (0, 400), (length, 1800))
    wind /= np.max(np.abs(wind))
    return hall(mix((0, 1, (wind + 0.8 * howl) * gusts * grow), (0, 0.3, glass(rng, 6, 60, 2800)), (0, 0.5, low(noise(rng, length), (0, 70), (length, 240)) * grow)), rng, 1.2, 0.3, 4000)


# ---------------------------------------------------------------- the story
beast_sounds("morrowick")
warning("lantern_warning", "A flame flickers", lambda rng, t: low(noise(rng, 0.9), (0, 500), (0.9, 1500)) * (0.55 + 0.45 * np.sin(sweep(t, (0, 9), (0.9, 27)))) + 0.5 * gong(t, 620 * rng.uniform(0.95, 1.05), 1.2, 6) + crackle(rng, 0.9, 60, 1600) / 4)
strike("lantern_strike", "Fire bursts from a lantern", lambda rng: mix((0, 1, low(noise(rng, 1.2), (0, 5200), (0.3, 1300), (1.2, 220)) * np.exp(-time(1.2) * 3.4)), (0, 0.55, gong(time(1.1), 510 * rng.uniform(0.9, 1.1), 4)),
                                                                          (0.04, 0.4, glass(rng, 0.7, 16, 2200)), (0.05, 0.4, crackle(rng, 1, 70, 1500) * np.exp(-time(1) * 2))), 105, 4200)
beast_sounds("herald")
warning("cosmos_warning", "Stars hum", lambda rng, t: sum(np.sin(2 * np.pi * f * t + np.sin(2 * np.pi * 3 * t)) for f in (220, 331, 442, 663)) * 0.5)
strike("cosmos_strike", "A star bursts", lambda rng: mix((0, 1, low(noise(rng, 1.2), (0, 3800), (0.3, 900), (1.2, 160)) * np.exp(-time(1.2) * 3)), (0, 0.6, gong(time(1.2), 330 * rng.uniform(0.95, 1.05), 2.5, 7)), (0.03, 0.35, glass(rng, 0.8, 14, 2800))), 70, 3400)
beast_sounds("calligrave")
warning("paper_warning", "Paper rustles", lambda rng, t: rustle(rng, 0.9, 40)[:len(t)] + 0.25 * np.sin(sweep(t, (0, 190), (0.9, 420))))
strike("paper_strike", "Paper tears", lambda rng: mix((0, 1, high(noise(rng, 0.6), 1500) * np.maximum(0, np.sin(sweep(time(0.6), (0, 120), (0.6, 46)))) ** 2 * np.exp(-time(0.6) * 4)), (0, 0.6, rustle(rng, 0.8, 50)), (0, 0.7, high(noise(rng, 0.08), 900) * np.exp(-time(0.08) * 40))), 125, 5200)


@sound("paper_fold", "Paper folds itself", 1, 2)
def paper_fold(rng):
    # Three creases, one after the other, the last one is pressed flat.
    parts = [(0, 0.5, rustle(rng, 0.7, 34))]
    for n, at in enumerate((0.05, 0.24, 0.46)):
        t = time(0.2)
        parts.append((at, 0.6 + 0.2 * n, band(noise(rng, 0.2), 0.7, (0, 1300 + 500 * n), (0.2, 3600)) * np.exp(-t * 20)))
    return hall(mix(*parts, (0.46, 0.5, boom(rng, 0.4, 170, 60, 2500))), rng, 0.9, 0.3, 4500)


@sound("ink", "Ink splashes", 1, 2)
def ink(rng):
    return hall(mix((0, 1, splash(rng, 0.7, 2600)), (0, 0.6, bubbles(rng, 0.6, 14, 260)), (0, 0.5, boom(rng, 0.5, 130, 45, 1200))), rng, 0.8, 0.3, 2500)


beast_sounds("cervane")
warning("antler_warning", "Hooves scrape", lambda rng, t: low(noise(rng, 0.9), (0, 900), (0.9, 2200)) * np.maximum(0, np.sin(sweep(t, (0, 5), (0.9, 11)))) ** 4 * 2 + 0.4 * np.sin(sweep(t, (0, 410), (0.9, 830)) + 1.5 * np.sin(2 * np.pi * 6 * t)))
strike("antler_strike", "Antlers strike", lambda rng: mix((0, 1, rubble(rng, 0.8, 26, 700)), (0, 0.8, np.sin(sweep(time(0.3), (0, 480), (0.3, 170))) * np.exp(-time(0.3) * 18)), (0, 0.35, gong(time(1), 690 * rng.uniform(0.95, 1.05), 5, 4))), 90, 3000)


@sound("herd", "A herd gallops", 1, 2)
def herd(rng):
    # Many hooves that come closer and run past.
    length = 3.2
    t = time(length)
    near = curve(t, (0, 0.15), (1.2, 1), (2, 0.9), (length, 0))
    hooves = []
    for _ in range(13):
        at = rng.uniform(0, 0.3)
        pace = rng.uniform(0.36, 0.44)
        while at < length - 0.4:
            for step in (0, 0.07, 0.15):
                k = time(0.16)
                hooves.append((at + step, rng.uniform(0.4, 1), np.sin(sweep(k, (0, rng.uniform(110, 170)), (0.16, 48))) * np.exp(-k * 30) + 0.25 * noise(rng, 0.16) * np.exp(-k * 60)))
            at += pace
    thunder = np.pad(mix(*hooves), (0, len(t)))[:len(t)]
    wind = band(noise(rng, length), 0.4, (0, 500), (1.4, 1500), (length, 600)) * 0.35
    return hall(mix((0, 1, (thunder / np.max(np.abs(thunder)) + wind) * near), (0, 0.18, np.sin(sweep(t, (0, 500), (1.4, 760), (length, 430)) + 2 * np.sin(2 * np.pi * 4.5 * t)) * near)), rng, 1.6, 0.4, 3000)


@sound("wisp", "A ghost light bursts", 1, 2)
def wisp(rng):
    t = time(0.9)
    return hall(mix((0, 1, np.sin(sweep(t, (0, 1250), (0.12, 640), (0.9, 420)) + 1.5 * np.sin(2 * np.pi * 9 * t)) * np.exp(-t * 6)), (0, 0.6, high(noise(rng, 0.4), 1400) * np.exp(-time(0.4) * 11)), (0, 0.5, boom(rng, 0.5, 140, 50, 1800))), rng, 1.2, 0.4, 4000)


# ---------------------------------------------------------------- output


beast_sounds("saint")
beast_sounds("mournhild")
warning("grave_warning", "The ground opens", lambda rng, t: low(noise(rng, 0.9), (0, 260), (0.9, 900)) * (0.6 + 0.4 * np.sin(sweep(t, (0, 9), (0.9, 24)))) * 2 + 0.3 * np.sin(sweep(t, (0, 92), (0.9, 156))))
strike("grave_strike", "Stone hits earth", lambda rng: mix((0, 1, rubble(rng, 0.8, 18, 420)), (0, 0.9, low(noise(rng, 0.5), (0, 1500), (0.5, 180)) * np.exp(-time(0.5) * 9)), (0, 0.3, gong(time(0.9), 210 * rng.uniform(0.95, 1.05), 7, 4))), 70, 2400)


@sound("grave_open", "Somebody climbs out of the ground", 1, 2)
def grave_open(rng):
    return hall(mix((0, 1, rubble(rng, 1.1, 24, 520)), (0.1, 0.7, low(noise(rng, 1), (0, 700), (0.5, 1500), (1, 300)) * fade(time(1), 0.2, 0.5)), (0.2, 0.4, creak(rng, 0.8))), rng, 1.2, 0.35, 2600)


@sound("grave_bell", "A death bell tolls", 1, 2)
def grave_bell(rng):
    t = time(3.4)
    p = rng.uniform(0.98, 1.02)
    # The hum note, the strike and a minor third above it.
    tones = sum(a * np.sin(2 * np.pi * 110 * p * k * t) * np.exp(-t * d) for a, k, d in ((0.8, 0.5, 0.7), (1, 1, 1.1), (0.7, 1.19, 1.5), (0.5, 1.5, 2), (0.6, 2, 2.4), (0.3, 2.74, 3.5), (0.2, 4.1, 6)))
    return hall(mix((0, 1, tones), (0, 0.5, boom(rng, 0.4, 160, 60, 2600))), rng, 2.6, 0.45, 3200)


@sound("souls", "Souls pour out", 1, 2)
def souls(rng):
    length = 3
    t = time(length)
    voices = sum(np.sin(sweep(t, (0, f), (1.2, f * rng.uniform(1.1, 1.5)), (length, f * 0.7)) + 2.2 * np.sin(2 * np.pi * rng.uniform(3, 6) * t)) for f in (270, 341, 420, 566)) * 0.16
    wind = band(noise(rng, length), 0.35, (0, 500), (1, 1700), (length, 600))
    return hall((voices + wind) * curve(t, (0, 0), (0.3, 1), (2.3, 0.9), (length, 0)), rng, 1.8, 0.45, 3600)

beast_sounds("tzakuru")
warning("jade_warning", "Jade hums", lambda rng, t: sum(np.sin(sweep(t, (0, f), (0.9, f * 1.5))) for f in (330, 495, 742)) * 0.3 * (0.6 + 0.4 * np.sin(sweep(t, (0, 7), (0.9, 20)))))
strike("jade_strike", "Jade cracks", lambda rng: mix((0, 1, rubble(rng, 0.7, 20, 900)), (0, 0.6, gong(time(0.9), 520 * rng.uniform(0.95, 1.05), 6, 4)), (0, 0.5, boom(rng, 0.5, 130, 45, 1600))), 80, 3000)


@sound("mask_change", "A mask is put on", 1, 2)
def mask_change(rng):
    t = time(1.1)
    turn = low(noise(rng, 0.7), (0, 300), (0.35, 1900), (0.7, 400)) * fade(time(0.7), 0.15, 0.3)
    return hall(mix((0, 0.7, turn), (0.1, 0.5, rubble(rng, 0.6, 9, 700)), (0.55, 1, gong(t, 330 * rng.uniform(0.98, 1.02), 4, 3))), rng, 1.8, 0.4, 3400)


@sound("mask_break", "A mask breaks", 1, 2)
def mask_break(rng):
    return hall(mix((0, 1, rubble(rng, 1.1, 34, 1200)), (0, 0.8, crackle(rng, 0.7, 70, 2200)), (0, 0.6, gong(time(1.2), 620 * rng.uniform(0.97, 1.03), 7, 5)), (0, 0.6, boom(rng, 0.6, 120, 40, 1500))), rng, 1.6, 0.4, 3600)

beast_sounds("skaelor")
warning("sky_warning", "Wind gathers", lambda rng, t: band(noise(rng, 0.9), 0.3, (0, 400), (0.9, 2200)) * fade(t, 0.3, 0.1) * 1.4 + 0.25 * np.sin(sweep(t, (0, 520), (0.9, 780))))
strike("sky_strike", "Wind cuts", lambda rng: mix((0, 1, band(noise(rng, 0.5), 0.5, (0, 3200), (0.5, 500)) * np.exp(-time(0.5) * 8)), (0, 0.7, boom(rng, 0.5, 120, 45, 1500)), (0, 0.3, gong(time(1), 610 * rng.uniform(0.95, 1.05), 5, 3))), 90, 3200)


@sound("gale", "A storm rises", 1, 2)
def gale(rng):
    length = 4
    t = time(length)
    wind = band(noise(rng, length), 0.35, (0, 300), (0.7, 1500), (2.8, 1100), (length, 300)) + 0.6 * band(noise(rng, length), 0.2, (0, 700), (1.2, 2600), (length, 800))
    return hall(wind * curve(t, (0, 0), (0.6, 1), (3, 0.8), (length, 0)) * (0.8 + 0.2 * np.sin(2 * np.pi * 1.7 * t)), rng, 1.6, 0.35, 3600)


@sound("sky_bell", "A temple bell rings", 1, 2)
def sky_bell(rng):
    t = time(3)
    p = rng.uniform(0.99, 1.01)
    tones = sum(a * np.sin(2 * np.pi * 174.6 * p * k * t) * np.exp(-t * d) for a, k, d in ((0.8, 0.5, 0.8), (1, 1, 1.2), (0.6, 1.5, 1.7), (0.6, 2, 2.2), (0.4, 2.52, 3), (0.25, 3.98, 5)))
    return hall(mix((0, 1, tones), (0, 0.35, boom(rng, 0.3, 200, 80, 2600))), rng, 2.6, 0.45, 3600)


@sound("platform_crack", "Stone cracks", 1, 2)
def platform_crack(rng):
    return hall(mix((0, 1, crackle(rng, 1.6, 30, 900)), (0.2, 0.7, rubble(rng, 1.4, 16, 500)), (0, 0.6, low(noise(rng, 1.6), (0, 90), (1.6, 220)) * fade(time(1.6), 0.6, 0.2))), rng, 1.6, 0.35, 2600)


@sound("platform_break", "A platform breaks", 1, 2)
def platform_break(rng):
    return hall(mix((0, 1, boom(rng, 1.2, 110, 28, 1200)), (0, 1, rubble(rng, 2.4, 44, 480)), (0.4, 0.4, band(noise(rng, 1.8), 0.4, (0, 900), (1.8, 200)))), rng, 2.2, 0.4, 2600)


beast_sounds("horolith")
warning("clock_warning", "Something is wound up", lambda rng, t: 0.5 * np.sin(sweep(t, (0, 180), (0.9, 420))) * (0.5 + 0.5 * np.sin(sweep(t, (0, 14), (0.9, 38)))))
strike("clock_strike", "Brass strikes the ground", lambda rng: mix((0, 1, gong(time(0.9), 340 * rng.uniform(0.95, 1.05), 8, 5)), (0, 0.8, boom(rng, 0.5, 130, 45, 1800)), (0, 0.4, rubble(rng, 0.5, 12, 1500))), 78, 3200)


@sound("clock_tick", "A clock ticks", 1, 2)
def clock_tick(rng):
    t = time(0.35)
    p = rng.uniform(0.97, 1.03)
    click = (np.sin(2 * np.pi * 920 * p * t) + 0.6 * np.sin(2 * np.pi * 2150 * p * t)) * np.exp(-t * 42) + 0.6 * noise(rng, 0.35) * np.exp(-t * 120)
    return hall(mix((0, 1, click), (0, 0.6, boom(rng, 0.25, 190, 80, 2600))), rng, 1, 0.35, 3800)


@sound("clock_chime", "A great clock strikes", 1, 2)
def clock_chime(rng):
    t = time(3)
    p = rng.uniform(0.99, 1.01)
    tones = sum(a * np.sin(2 * np.pi * 130.8 * p * k * t) * np.exp(-t * d) for a, k, d in ((0.7, 0.5, 0.8), (1, 1, 1.2), (0.6, 1.2, 1.7), (0.5, 1.5, 2.2), (0.7, 2, 2.5), (0.35, 2.67, 3.6), (0.25, 4, 6)))
    return hall(mix((0, 1, tones), (0, 0.6, boom(rng, 0.4, 170, 60, 3000)), (0, 0.25, gong(time(0.8), 660, 9, 3))), rng, 2.4, 0.45, 3800)


@sound("rewind", "Time runs backwards")
def rewind(rng):
    length = 1.9
    t = time(length)
    # A bell and the works, both the wrong way round and faster and faster.
    bell_ = (np.sin(2 * np.pi * 196 * t) + 0.6 * np.sin(2 * np.pi * 294 * t) + 0.4 * np.sin(2 * np.pi * 523 * t)) * np.exp(-t * 2.2)
    clicks = [(length - 0.12 - x, 0.8, ticking(rng, 0.09, 12)) for x in np.cumsum(np.linspace(0.05, 0.2, 13))]
    air = band(noise(rng, length), 0.5, (0, 400), (length, 3600)) * curve(t, (0, 0), (length - 0.1, 1), (length, 0)) ** 2
    return hall(mix((0, 1, bell_[::-1] * fade(t, 0.3, 0.03)), *clicks, (0, 0.5, air)), rng, 1, 0.3, 4200)


beast_sounds("vipressa")
warning("venom_warning", "A snake rattles", lambda rng, t: high(noise(rng, 0.9), 2600) * np.maximum(0, np.sin(sweep(t, (0, 16), (0.9, 34)))) ** 3 * 1.6 + 0.2 * np.sin(sweep(t, (0, 240), (0.9, 420))))
strike("venom_strike", "Fangs strike", lambda rng: mix((0, 1, high(noise(rng, 0.35), 1500) * np.exp(-time(0.35) * 16)), (0, 0.9, boom(rng, 0.4, 150, 55, 1700)), (0.03, 0.5, bubbles(rng, 0.6, 16, 700))), 90, 2800)


@sound("hiss", "A snake hisses", 1, 2)
def hiss(rng):
    t = time(1.1)
    return hall(high(noise(rng, 1.1), 2400) * fade(t, 0.15, 0.5) * (0.85 + 0.15 * np.sin(2 * np.pi * 22 * t)), rng, 0.9, 0.25, 5000)


@sound("venom", "Poison streams", 1, 2)
def venom(rng):
    length = 3
    t = time(length)
    return hall(mix((0, 1, band(noise(rng, length), 0.4, (0, 900), (0.5, 2600), (length, 1200)) * fade(t, 0.15, 0.7)), (0, 0.6, bubbles(rng, length, 70, 500))), rng, 1.1, 0.3, 3600)


@sound("skin_break", "Old skin tears", 1, 2)
def skin_break(rng):
    return hall(mix((0, 1, rustle(rng, 1, 34)), (0, 0.7, crackle(rng, 0.8, 60, 1800)), (0, 0.4, boom(rng, 0.4, 130, 60, 1200))), rng, 1, 0.3, 3400)


beast_sounds("rosmarrow")
warning("rose_warning", "A sword is raised", lambda rng, t: 0.7 * high(noise(rng, 0.9), 3200) * np.interp(t, [0, 0.7, 0.9], [0, 0.8, 0]) + 0.6 * np.sin(sweep(t, (0, 620), (0.9, 1240))) * np.interp(t, [0, 0.7, 0.9], [0, 0.6, 0]))
strike("rose_strike", "Heavy steel hits", lambda rng: mix((0, 0.7, bell(time(0.7), 310, 6)), (0, 1, boom(rng, 0.6, 130, 38, 1500)), (0.02, 0.5, crackle(rng, 0.4, 60, 2200))), 84, 2600)


@sound("steel", "Steel rings", 1, 2)
def steel(rng):
    t = time(1.1)
    return hall(mix((0, 1, bell(t, 540 * rng.uniform(0.95, 1.05), 4)), (0, 0.5, bell(t, 1270, 7)), (0, 0.5, high(noise(rng, 0.2), 3000) * np.exp(-time(0.2) * 26))), rng, 1, 0.3, 6000)


@sound("petals", "Petals fly", 1, 2)
def petals(rng):
    return hall(mix((0, 1, high(rustle(rng, 0.9, 46), 900)), (0, 0.8, band(noise(rng, 0.6), 0.5, (0, 700), (0.2, 2600), (0.6, 900)) * fade(time(0.6), 0.05, 0.4))), rng, 0.9, 0.3, 4500)


@sound("thorns", "Thorns break out of the ground", 1, 2)
def thorns(rng):
    return hall(mix((0, 1, creak(rng, 1.6)), (0, 0.9, rubble(rng, 1.6, 50, 500)), (0, 0.9, boom(rng, 0.9, 90, 28, 1400)), (0.1, 0.6, crackle(rng, 1.4, 50, 1600))), rng, 1.4, 0.35, 3000)


beast_sounds("lethewyn")
warning("soul_warning", "Somebody hums below the water", lambda rng, t: 0.8 * choir(rng, 0.9, (294, 440)) * np.interp(t, [0, 0.7, 0.9], [0, 1, 0]) + 0.3 * low(noise(rng, 0.9), (0, 500)))
strike("soul_strike", "Dark water breaks", lambda rng: mix((0, 1, boom(rng, 0.7, 110, 32, 1300)), (0.01, 0.9, splash(rng, 0.8, 3000)), (0.05, 0.5, bubbles(rng, 0.7, 20, 340))), 92, 2600)


@sound("soul_tide", "The water rises", 1, 2)
def soul_tide(rng):
    length = 3.2
    t = time(length)
    return hall(mix((0, 1, band(noise(rng, length), 0.7, (0, 180), (1.6, 900), (length, 240)) * fade(t, 1.2, 1.4)), (0.3, 0.6, splash(rng, 1.6, 2200)), (0.4, 0.4, choir(rng, 2.6, (147, 220))), (0.5, 0.4, bubbles(rng, 2.2, 50, 240))), rng, 1.6, 0.45, 2600)


@sound("forget", "A memory fades", 1, 2)
def forget(rng):
    length = 1.8
    t = time(length)
    return hall(mix((0, 1, bell(t, 660, 1.6)[::-1] * fade(t, 0.9, 0.4)), (0, 0.8, choir(rng, length, (330, 311, 494)) * fade(t, 0.6, 0.9)), (0.9, 0.4, high(noise(rng, 0.8), 2600) * fade(time(0.8), 0.1, 0.6))), rng, 1.7, 0.5, 4200)


beast_sounds("orrevane")
warning("star_warning", "A star begins to glow", lambda rng, t: 0.7 * bell(t, 988, 2) * np.interp(t, [0, 0.5, 0.9], [0.2, 1, 0]) + 0.4 * high(noise(rng, 0.9), 3000) * np.interp(t, [0, 0.8, 0.9], [0, 0.7, 0]))
strike("star_strike", "A star strikes the ground", lambda rng: mix((0, 1, boom(rng, 0.8, 130, 30, 1900)), (0, 0.7, crackle(rng, 0.8, 60, 0.9)), (0.01, 0.4, bell(time(0.8), 659, 4))), 96, 3400)


@sound("star_lance", "Light shoots out", 1, 2)
def star_lance(rng):
    length = 1.0
    t = time(length)
    return hall(mix((0, 1, np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, 0.4, 1], [1900, 520, 300])) / SR) * np.exp(-t * 5)), (0, 0.8, high(noise(rng, length), 2400) * np.exp(-t * 8)), (0, 0.8, boom(rng, length, 120, 40, 1500))), rng, 0.8, 0.3, 4800)


@sound("comet", "A comet comes down", 1, 5)
def comet(rng):
    length = 2.2
    t = time(length)
    rise = np.interp(t, [0, 1.65, 1.72, length], [0.1, 1, 0.3, 0])
    return hall(mix((0, 1, band(noise(rng, length), 0.6, (0, 700), (1.6, 2600), (length, 300)) * rise), (0, 0.5, np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, 1.65, length], [880, 260, 120])) / SR) * rise), (0, 0.5, crackle(rng, length, 50, 0.8) * rise)), rng, 1.2, 0.35, 4200)


@sound("star_pull", "Everything is pulled in", 1, 3)
def star_pull(rng):
    length = 2.6
    t = time(length)
    swell = np.interp(t, [0, 2.3, 2.45, length], [0, 1, 0.1, 0])
    return hall(mix((0, 1, band(noise(rng, length), 0.8, (0, 120), (2.3, 1600), (length, 1600)) * swell), (0, 0.6, choir(rng, length, (98, 147, 156)) * swell), (0, 0.5, np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, length], [40, 160])) / SR) * swell)), rng, 1.4, 0.4, 3000)


@sound("star_burst", "A star bursts", 1, 6)
def star_burst(rng):
    length = 3.0
    t = time(length)
    return hall(mix((0, 1, boom(rng, length, 150, 22, 2600)), (0, 0.7, high(noise(rng, length), 1800) * np.exp(-t * 3)), (0.05, 0.6, rubble(rng, 1.8, 16, 500)), (0, 0.5, bell(t, 392, 1.6)), (0.1, 0.4, crackle(rng, 2.2, 40, 0.9))), rng, 2.4, 0.5, 5200)


@sound("flesh", "Something huge moves", 1, 4)
def flesh_moves(rng):
    length = 2.4
    t = time(length)
    return hall(mix((0, 1, creak(rng, length) * fade(t, 0.3, 1.2)), (0, 0.9, low(noise(rng, length), (0, 240), (length, 120)) * fade(t, 0.5, 1.2)), (0.2, 0.5, bubbles(rng, 1.8, 18, 120)), (0, 0.6, np.sin(2 * np.pi * 43 * t) * fade(t, 0.4, 1.4))), rng, 1.6, 0.4, 1800)


# ---- the Nether ----
beast_sounds("vatmother")
warning("vat_warning", "Slime swells", lambda rng, t: mix((0, 1, bubbles(rng, 0.9, 26, 210)))[:len(t)])
strike("vat_strike", "Slime slaps down", lambda rng: mix((0, 1, splash(rng, 0.8, 1500)), (0, 0.7, bubbles(rng, 0.7, 20, 260))), 90, 2200)


@sound("drain", "Water rushes down", 1, 2)
def drain(rng):
    length = 2.4
    t = time(length)
    return hall(mix((0, 0.8, glass(rng, 0.3, 5, 700)), (0.1, 1, band(noise(rng, length), 0.6, (0, 1500), (length, 260)) * fade(t, 0.2, 1.6)), (0.2, 0.7, bubbles(rng, 2, 60, 200))), rng, 1.2, 0.4, 3000)


@sound("valve", "A valve turns", 1, 2)
def valve(rng):
    return hall(mix((0, 1, creak(rng, 0.8)), (0.75, 0.9, gong(time(0.6), 240, 7)), (0.8, 0.5, high(noise(rng, 0.9), 2500) * fade(time(0.9), 0.05, 0.8))), rng, 0.9, 0.35, 4000)


beast_sounds("achroma")
warning("quartz_warning", "Quartz hums", lambda rng, t: 0.5 * (np.sin(2 * np.pi * 440 * t) + np.sin(2 * np.pi * 660 * t)) + 0.3 * bell(t, 1320, 3))
strike("quartz_strike", "Quartz breaks", lambda rng: mix((0, 1, glass(rng, 0.8, 24, 1900)), (0, 0.5, bell(time(0.7), 880, 5))), 100, 4600)


@sound("quartz_chime", "A pillar rings", 1)
def quartz_chime(rng):
    t = time(2.0)
    return hall(mix((0, 1, bell(t, 523.25, 2.4)), (0, 0.4, np.sin(2 * np.pi * 1046.5 * t) * np.exp(-t * 4))), rng, 1.4, 0.4, 6000)


@sound("beat", "A beat", 1)
def beat(rng):
    t = time(0.25)
    return mix((0, 1, np.sin(2 * np.pi * 1180 * t) * np.exp(-t * 60)), (0, 0.6, np.sin(sweep(t, (0, 190), (0.2, 70))) * np.exp(-t * 26)))


@sound("choir_high", "A high note", 1, 2)
def choir_high(rng):
    t = time(1.6)
    return hall(mix((0, 1, choir(rng, 1.6, (659.3, 880, 1318.5)) * fade(t, 0.15, 0.9)), (0, 0.4, bell(t, 1760, 2.4))), rng, 1.6, 0.5, 6500)


@sound("choir_low", "A low note", 1, 2)
def choir_low(rng):
    t = time(1.8)
    return hall(mix((0, 1, choir(rng, 1.8, (73.4, 110, 146.8)) * fade(t, 0.1, 1.1)), (0, 0.8, boom(rng, 1.2, 90, 36, 1200))), rng, 1.6, 0.45, 2400)


@sound("quartz_crack", "Her shell cracks", 1, 3)
def quartz_crack(rng):
    return hall(mix((0, 1, glass(rng, 1.6, 60, 1500)), (0, 0.7, rubble(rng, 1.4, 18, 1200)), (0.02, 0.6, boom(rng, 0.8, 130, 40, 2600))), rng, 1.5, 0.45, 5600)


beast_sounds("morthane")
warning("thorn_warning", "A bow bends", lambda rng, t: creak(rng, 0.9))
strike("thorn_strike", "An arrow hits", lambda rng: mix((0, 1, high(noise(rng, 0.4), 1500) * np.exp(-time(0.4) * 18)), (0, 0.8, rubble(rng, 0.5, 6, 700))), 120, 3800)


@sound("trap", "A trap snaps shut", 1, 2)
def trap(rng):
    return hall(mix((0, 1, glass(rng, 0.3, 8, 900)), (0, 0.9, gong(time(0.5), 520, 9)), (0, 0.6, boom(rng, 0.3, 200, 80, 4000))), rng, 0.6, 0.25, 4500)


@sound("whistle", "Somebody whistles for hounds", 1, 2)
def whistle(rng):
    length = 1.1
    t = time(length)
    tone = np.sin(sweep(t, (0, 1500), (0.35, 2300), (0.5, 2250), (length, 1350)))
    return hall(mix((0, 1, tone * fade(t, 0.06, 0.4)), (0, 0.3, high(noise(rng, length), 3000) * fade(t, 0.05, 0.5))), rng, 1.8, 0.5, 5000)


@sound("glint", "Something glints", 1)
def glint(rng):
    t = time(0.9)
    return hall(mix((0, 1, bell(t, 2637, 5)), (0.05, 0.6, bell(t, 3520, 6))), rng, 1.0, 0.4, 9000)


beast_sounds("pyrrhex")
warning("forge_warning", "Metal glows", lambda rng, t: mix((0, 1, crackle(rng, 0.9, 40, 1800)), (0, 0.5, np.sin(2 * np.pi * 74 * t)))[:len(t)])
strike("forge_strike", "Hot metal hits", lambda rng: mix((0, 1, crackle(rng, 0.8, 80, 1200)), (0, 0.6, gong(time(0.7), 310, 5))), 84, 3600)


@sound("anvil", "A hammer strikes the anvil", 1, 2)
def anvil(rng):
    p = rng.uniform(0.97, 1.03)
    t = time(1.6)
    return hall(mix((0, 1, bell(t, 740 * p, 3)), (0, 0.8, gong(t, 415 * p, 4)), (0, 0.8, boom(rng, 0.5, 160, 50, 3600))), rng, 1.4, 0.4, 5200)


@sound("whip", "A chain whip cracks", 1, 2)
def whip(rng):
    t = time(0.7)
    return hall(mix((0, 0.8, band(noise(rng, 0.7), 0.5, (0, 500), (0.3, 3000), (0.7, 900)) * fade(t, 0.28, 0.3)), (0.3, 1, high(noise(rng, 0.2), 1800) * np.exp(-time(0.2) * 40)), (0.3, 0.5, glass(rng, 0.4, 9, 1100))), rng, 0.9, 0.3, 5200)


@sound("chain_break", "A chain breaks", 1, 2)
def chain_break(rng):
    return hall(mix((0, 1, gong(time(1.2), 196, 3)), (0, 0.9, glass(rng, 1.0, 26, 900)), (0, 0.8, boom(rng, 0.7, 150, 40, 3000)), (0.2, 0.6, rubble(rng, 1.0, 12, 1500))), rng, 1.5, 0.4, 4600)


beast_sounds("nadirra")
warning("root_warning", "Roots creak", lambda rng, t: mix((0, 1, creak(rng, 0.9)), (0, 0.4, low(noise(rng, 0.9), (0, 200), (0.9, 700))))[:len(t)])
strike("root_strike", "Roots break through", lambda rng: mix((0, 1, rubble(rng, 0.8, 14, 620)), (0, 0.8, creak(rng, 0.6))), 96, 2800)


@sound("gravity", "Floor and ceiling change places", 1, 2)
def gravity(rng):
    length = 1.9
    t = time(length)
    return hall(mix((0, 1, np.sin(sweep(t, (0, 60), (0.7, 240), (length, 38))) * fade(t, 0.3, 1.0)), (0, 0.8, band(noise(rng, length), 0.6, (0, 300), (0.7, 2200), (length, 200)) * fade(t, 0.5, 1.0)), (0.7, 0.8, boom(rng, 1.1, 110, 28, 1500))), rng, 1.6, 0.45, 3000)


# ---- Legendary gear ----
@sound("legend_strike", "Golden light rings", 3, 1)
def legend_strike(rng):
    t = time(0.9)
    p = rng.uniform(0.96, 1.05)
    return hall(mix((0, 1, bell(t, 784 * p, 5)), (0.03, 0.6, bell(time(0.8), 1174 * p, 6)), (0, 0.35, high(noise(rng, 0.25), 3500) * np.exp(-time(0.25) * 22))), rng, 1, 0.35, 6500)


@sound("legend_move", "Golden light breaks out", 1, 2)
def legend_move(rng):
    t = time(1.6)
    return hall(mix((0, 1, boom(rng, 1, 190, 50, 2600)), (0, 0.6, band(noise(rng, 1.6), 0.6, (0, 700), (0.4, 3600), (1.6, 900)) * np.exp(-t * 2.4)), (0.04, 0.6, bell(t, 587, 2.6)), (0.1, 0.4, bell(time(1.5), 880, 3))), rng, 1.6, 0.4, 5600)


@sound("legend_drop", "Something Legendary appears", 1, 3)
def legend_drop(rng):
    parts = [(0.16 * i, 0.8, bell(time(2.4), f, 1.8)) for i, f in enumerate((392, 494, 587, 784))]
    return hall(mix(*parts, (0, 0.5, choir(rng, 2.6, (196, 247, 294)) * fade(time(2.6), 0.3, 1.4)), (0, 0.3, high(noise(rng, 2), 5000) * np.exp(-time(2) * 1.6))), rng, 2.4, 0.5, 6000)


JAVA = '''package io.github.crystalbound;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The sounds of the bosses. Written by tools/make_sounds.py. */
public final class ModSounds {
%s

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		Identifier id = Crystalbound.id("boss." + name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	static void register() {
	}
}
'''


def finish(signal):
    # Less of what only big speakers can play, more of what every headphone does.
    signal = shape(signal, lambda f, s: (f > 18) * (0.35 + 0.65 / (1 + (75 / np.maximum(f, 1)) ** 4)) * (1 + 2.2 / (1 + (420 / np.maximum(f, 1)) ** 2)))
    signal = signal / np.max(np.abs(signal))
    # Loud parts are pressed together, so that it has weight without clipping.
    signal = np.tanh(signal * 1.7) / np.tanh(1.7) * 0.93
    last = np.nonzero(np.abs(signal) > 0.004)[0][-1]
    signal = signal[:last + 1]
    end = min(len(signal), int(0.06 * SR))
    signal[-end:] *= np.linspace(1, 0, end)
    return signal


def main():
    folder = ASSETS / "sounds/boss"
    folder.mkdir(parents=True, exist_ok=True)
    events, fields = {}, []
    language = ASSETS / "lang/en_us.json"
    text = {k: v for k, v in json.loads(language.read_text()).items() if not k.startswith("subtitles.crystalbound.boss.") or k.split(".")[-1] in SOUNDS}
    for number, (name, (function, subtitle, seeds)) in enumerate(SOUNDS.items()):
        files = []
        for i, seed in enumerate(seeds):
            file = name + (str(i + 1) if len(seeds) > 1 else "")
            files.append(f"crystalbound:boss/{file}")
            if len(sys.argv) > 1 and name not in sys.argv[1:]:
                continue
            signal = finish(function(np.random.default_rng(1000 * number + seed)))
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact",
                            "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "5", str(folder / f"{file}.ogg")], input=signal.astype(np.float32).tobytes(), check=True)
            print(f"{file:20} {len(signal) / SR:5.2f} s")
        events[f"boss.{name}"] = {"subtitle": f"subtitles.crystalbound.boss.{name}", "sounds": files}
        text[f"subtitles.crystalbound.boss.{name}"] = subtitle
        fields.append(f'\tpublic static final SoundEvent {name.upper()} = sound("{name}");')
    (ASSETS / "sounds.json").write_text(json.dumps(events, indent=2) + "\n")
    language.write_text(json.dumps(text, indent=2, ensure_ascii=False) + "\n")
    (ROOT / "src/main/java/io/github/crystalbound/ModSounds.java").write_text(JAVA % "\n".join(fields))


if __name__ == "__main__":
    main()
