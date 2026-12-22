"""Synthesizes the sounds of nanotech and of the signature abilities from nothing.

Usage: python tools/gen_sounds.py [name ...]

Layers: a first pulse, a metallic grain swarm that follows the front, scattered micro-clicks, a dry closing hit.
Needs only Python and ffmpeg (for the ogg files).
"""
import array, math, pathlib, random, subprocess, sys
from concurrent.futures import ProcessPoolExecutor

RATE = 44100
PEAK = 0.8
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/sounds"


def ping(buf, at, freq, length, gain, bend=0.0):
    """A tiny struck piece of metal: three inharmonic partials dying away."""
    start, n = int(at * RATE), int(length * RATE)
    for ratio, share in ((1.0, 0.6), (2.76, 0.28), (5.4, 0.12)):
        f = freq * ratio
        if f > 15000:
            continue
        for i in range(min(n, len(buf) - start)):
            t = i / RATE
            buf[start + i] += gain * share * math.exp(-6 * i / n) * math.sin(math.tau * (f + bend * f * t) * t)


def click(buf, rng, at, gain):
    start, last = int(at * RATE), 0.0
    for i in range(min(90, len(buf) - start)):
        noise = rng.uniform(-1, 1)
        buf[start + i] += gain * (noise - last) * math.exp(-i / 14)
        last = noise


def pulse(buf, at, f0, f1, length, gain):
    start, n, phase = int(at * RATE), int(length * RATE), 0.0
    for i in range(min(n, len(buf) - start)):
        q = i / n
        phase += math.tau * (f0 * (f1 / f0) ** q) / RATE
        buf[start + i] += gain * math.sin(phase) * min(1, i / 120) * (1 - q) ** 1.6


def hiss(buf, rng, a, b, gain, center0, center1):
    """Band-passed noise under the grains, its pitch following the front."""
    low = band = 0.0
    start, n = int(a * RATE), int((b - a) * RATE)
    for i in range(min(n, len(buf) - start)):
        q = i / n
        f = 2 * math.sin(math.pi * (center0 + (center1 - center0) * q) / RATE)
        low += f * band
        band += f * (rng.uniform(-1, 1) - low - 0.35 * band)
        buf[start + i] += gain * band * math.sin(math.pi * q) ** 0.7


def thud(buf, rng, at, gain):
    pulse(buf, at, 190, 60, 0.11, gain)
    click(buf, rng, at, gain * 0.7)
    ping(buf, at, 1250 * rng.uniform(0.95, 1.05), 0.09, gain * 0.35)


def dress(buf, rng):
    pulse(buf, 0.0, 70, 240, 0.28, 0.7)
    hiss(buf, rng, 0.05, 1.5, 0.10, 900, 4200)
    for _ in range(330):
        q = rng.random() ** 0.85
        ping(buf, 0.08 + 1.38 * q, 900 * 4.2 ** q * rng.uniform(0.75, 1.35), rng.uniform(0.02, 0.06), 0.07 * rng.uniform(0.4, 1))
    for _ in range(55):
        click(buf, rng, rng.uniform(0.1, 1.48), rng.uniform(0.05, 0.16))
    thud(buf, rng, 1.52, 0.6)


def undress(buf, rng):
    """Falling and liquid, drawn back into the reactor; ends on a soft swallow instead of a hit."""
    click(buf, rng, 0.0, 0.3)
    hiss(buf, rng, 0.0, 0.95, 0.16, 3600, 500)
    for _ in range(190):
        q = rng.random() ** 1.3
        ping(buf, 0.02 + 0.86 * q, 2600 * 0.28 ** q * rng.uniform(0.8, 1.25), rng.uniform(0.03, 0.08), 0.07 * rng.uniform(0.4, 1), bend=-3.0)
    pulse(buf, 0.72, 260, 55, 0.33, 0.6)


def weapon(buf, rng):
    pulse(buf, 0.0, 140, 420, 0.09, 0.5)
    for _ in range(95):
        q = rng.random()
        ping(buf, 0.02 + 0.3 * q, 1700 * 2.6 ** q * rng.uniform(0.8, 1.25), rng.uniform(0.015, 0.04), 0.09 * rng.uniform(0.4, 1))
    for _ in range(12):
        click(buf, rng, rng.uniform(0.03, 0.33), rng.uniform(0.08, 0.2))
    thud(buf, rng, 0.36, 0.55)
    ping(buf, 0.36, 2350 * rng.uniform(0.96, 1.04), 0.3, 0.22)


def cloak(buf, rng):
    """A shimmer that folds away upwards."""
    hiss(buf, rng, 0.0, 0.75, 0.14, 700, 6500)
    for k in range(60):
        q = k / 60
        ping(buf, 0.6 * q, 1100 * 3.4 ** q * rng.uniform(0.95, 1.05), 0.12, 0.07 * (1 - q))
    pulse(buf, 0.0, 320, 90, 0.35, 0.25)


def uncloak(buf, rng):
    hiss(buf, rng, 0.0, 0.5, 0.16, 6000, 500)
    for k in range(40):
        q = k / 40
        ping(buf, 0.4 * q, 3600 * 0.3 ** q * rng.uniform(0.95, 1.05), 0.1, 0.07)
    pulse(buf, 0.3, 90, 260, 0.2, 0.3)


def dash_burst(buf, rng):
    click(buf, rng, 0.0, 0.5)
    hiss(buf, rng, 0.0, 0.42, 0.5, 2600, 350)
    pulse(buf, 0.0, 210, 55, 0.3, 0.5)


def heavy_punch(buf, rng):
    pulse(buf, 0.0, 170, 38, 0.32, 1.0)
    click(buf, rng, 0.0, 0.9)
    hiss(buf, rng, 0.0, 0.12, 0.5, 1800, 300)
    for f in (420, 655, 1130):
        ping(buf, 0.01, f * rng.uniform(0.97, 1.03), 0.25, 0.16)


def claw_slash(buf, rng):
    for k in range(3):
        at = 0.05 * k
        hiss(buf, rng, at, at + 0.2, 0.45, 3000 + 700 * k, 6500)
        ping(buf, at + 0.03, 2900 + 420 * k, 0.3, 0.12, bend=0.4)


def boost_run(buf, rng):
    """Two hot stages catching one after the other, then a long roar."""
    for at, gain in ((0.0, 0.6), (0.16, 0.9)):
        pulse(buf, at, 120, 45, 0.4, gain)
        click(buf, rng, at, gain)
    hiss(buf, rng, 0.05, 1.35, 0.8, 380, 900)
    hiss(buf, rng, 0.16, 1.1, 0.25, 1500, 3800)


def sonic_wave(buf, rng):
    """A chord of close, falling tones that beat against each other."""
    for f in (311, 318, 466, 474):
        pulse(buf, 0.0, f * 2.2, f * 0.6, 0.95, 0.3)
    hiss(buf, rng, 0.0, 0.6, 0.35, 2400, 250)
    pulse(buf, 0.0, 85, 35, 0.6, 0.7)


def sonar(buf, rng):
    for at, gain in ((0.0, 1.0), (0.42, 0.34), (0.8, 0.12)):
        ping(buf, at, 1180, 0.75, gain)
        pulse(buf, at, 1180, 1150, 0.55, gain * 0.5)


def torpedo(buf, rng):
    pulse(buf, 0.0, 95, 42, 0.3, 0.9)
    hiss(buf, rng, 0.0, 0.85, 0.5, 900, 260)
    for _ in range(38):
        at = 0.1 + 0.7 * rng.random()
        pulse(buf, at, 300 * rng.uniform(0.8, 1.6), 900 * rng.uniform(0.8, 1.5), 0.045, 0.12)


def energy_blade(buf, rng):
    for f in (138, 139.7, 277):
        pulse(buf, 0.0, f * 0.55, f, 0.7, 0.45)
    hiss(buf, rng, 0.0, 0.3, 0.3, 700, 5200)
    ping(buf, 0.12, 2100, 0.45, 0.18)


def grapple(buf, rng):
    thud(buf, rng, 0.0, 0.7)
    for k in range(16):
        click(buf, rng, 0.05 + 0.021 * k, 0.28)
        ping(buf, 0.05 + 0.021 * k, 1500 + 70 * k, 0.03, 0.12)
    thud(buf, rng, 0.42, 0.5)


def capture(buf, rng):
    for k, at in enumerate((0.0, 0.09, 0.18, 0.27)):
        thud(buf, rng, at, 0.5 + 0.12 * k)
    for f in (196, 247.5, 249):
        pulse(buf, 0.27, f, f * 1.02, 0.6, 0.3)


def drone_link(buf, rng):
    for k, f in enumerate((523, 659, 784, 1046)):
        pulse(buf, 0.11 * k, f, f * 1.01, 0.16, 0.4)
        click(buf, rng, 0.11 * k, 0.25)
    pulse(buf, 0.46, 90, 620, 0.4, 0.6)
    hiss(buf, rng, 0.44, 0.9, 0.2, 900, 4200)


def split(buf, rng):
    """Every joint of the suit letting go."""
    for k in range(12):
        at = 0.018 * k + rng.uniform(0, 0.02)
        thud(buf, rng, at, 0.34)
        ping(buf, at, rng.uniform(900, 2600), 0.14, 0.14)
    hiss(buf, rng, 0.05, 0.6, 0.35, 700, 2400)


SINGLE = ((cloak, 0.85), (uncloak, 0.6), (dash_burst, 0.45), (heavy_punch, 0.4), (claw_slash, 0.45), (boost_run, 1.4), (sonic_wave, 1.0),
          (sonar, 1.4), (torpedo, 0.95), (energy_blade, 0.75), (grapple, 0.6), (capture, 0.95), (drone_link, 0.95), (split, 0.7))
JOBS = [(name, make, length, i) for name, make, length in (("nano_dress", dress, 1.75), ("nano_undress", undress, 1.1), ("nano_weapon", weapon, 0.7))
        for i in (1, 2, 3)] + [(make.__name__, make, length, 0) for make, length in SINGLE]


def build(job):
    name, make, length, variant = job
    buf = [0.0] * int(length * RATE)
    make(buf, random.Random(f"{name}{variant}"))
    fade = int(0.02 * RATE)
    for i in range(fade):
        buf[-1 - i] *= i / fade
    top = max(map(abs, buf))
    data = array.array("h", (round(32767 * PEAK * v / top) for v in buf)).tobytes()
    path = OUT / (f"{name}_{variant}.ogg" if variant else f"{name}.ogg")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                    "-c:a", "libvorbis", "-q:a", "5", str(path)], input=data, check=True)
    return path.name


if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool:
        print(*pool.map(build, [j for j in JOBS if not sys.argv[1:] or j[0] in sys.argv[1:]]), sep="\n")
