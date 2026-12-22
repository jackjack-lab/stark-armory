"""Synthesizes the nanotech sounds from nothing: 3 variants each of dressing, undressing and weapon forming.

Layers: a first pulse, a metallic grain swarm that follows the front, scattered micro-clicks, a dry closing hit.
Needs only Python and ffmpeg (for the ogg files).
"""
import array, math, pathlib, random, subprocess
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


JOBS = [(name, make, length, i) for name, make, length in (("nano_dress", dress, 1.75), ("nano_undress", undress, 1.1), ("nano_weapon", weapon, 0.7))
        for i in (1, 2, 3)]


def build(job):
    name, make, length, variant = job
    buf = [0.0] * int(length * RATE)
    make(buf, random.Random(f"{name}{variant}"))
    fade = int(0.02 * RATE)
    for i in range(fade):
        buf[-1 - i] *= i / fade
    top = max(map(abs, buf))
    data = array.array("h", (round(32767 * PEAK * v / top) for v in buf)).tobytes()
    path = OUT / f"{name}_{variant}.ogg"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                    "-c:a", "libvorbis", "-q:a", "5", str(path)], input=data, check=True)
    return path.name


if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool:
        print(*pool.map(build, JOBS), sep="\n")
