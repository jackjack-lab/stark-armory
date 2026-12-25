"""Checks the flight sounds: mono, no step where the loop closes, same loudness from start to end, and the timbre of a burning jet:
a heavy bass with a dense, bright flame above it, that does not come in gusts."""
import array, cmath, math, pathlib, subprocess, sys


def spectrum(a, size=1 << 16):
    """Power of every frequency step of the first size samples."""
    x = [a[i] * (0.5 - 0.5 * math.cos(math.tau * i / size)) for i in range(size)]
    bits = size.bit_length() - 1
    x = [x[int(f"{i:0{bits}b}"[::-1], 2)] for i in range(size)]
    half = 1
    while half < size:
        turn = [cmath.exp(-1j * math.pi * k / half) for k in range(half)]
        for start in range(0, size, 2 * half):
            for k in range(half):
                u, v = x[start + k], x[start + k + half] * turn[k]
                x[start + k], x[start + k + half] = u + v, u - v
        half *= 2
    return [abs(v) ** 2 + 1e-9 for v in x[:size // 2]]


CENTERS = [40 * 1.587 ** i for i in range(13)]
# Loudness of each band against the mean of the first three, in dB: a heavy bass and above it a flame that stays bright up to 10 kHz.
# With the middle over the bass it is a vacuum cleaner, with the high part gone it is wind.
FIRE = (0, 0, 0, -5, -7, -7, -9, -10, -10, -10, -9, -9, -11)
# From inside the helmet the high part is softer, not missing
HELMET = (0, 0, 0, -5, -7, -8, -11, -13, -15, -18, -20, -22, -25)


def profile(a, size=16384, looks=6):
    """The bands in dB, and how much the part above 500 Hz swells between 2 and 14 times a second, in percent."""
    total, slow = [0.0] * (size // 2), 0.0
    for q in range(looks):
        start = q * (len(a) - size) // looks
        x = a[start:start + size]
        for i, v in enumerate(spectrum(x, size)):
            total[i] += v
        y, k, loud = 0.0, 1 - math.exp(-math.tau * 500 / 44100), [0.0] * (size // 32)
        for i, v in enumerate(x):
            y += k * (v - y)
            loud[i // 32] += abs(v - y)
        mean, n = sum(loud) / len(loud), len(loud)
        swell = spectrum([v - mean for v in loud], n)
        slow += sum(swell[b] for b in range(1, n // 2) if 2 <= b * 44100 / size < 14) / (n * n) * 16 / 3 / mean ** 2
    bands = [10 * math.log10(sum(total[max(1, int(c / 1.26 * size / 44100)):int(c * 1.26 * size / 44100) + 1]) + 1e-9) for c in CENTERS]
    bass = sum(bands[:3]) / 3
    return [v - bass for v in bands], 100 * math.sqrt(slow / looks)


def timbre(name, a):
    """Whether it sounds as it should."""
    if name.startswith("thruster_loop"):
        bands, slow = profile(a)
        wanted = HELMET if name.endswith("_inside") else FIRE
        worst = max(range(13), key=lambda i: abs(bands[i] - wanted[i]))
        print(f"  {name}: {' '.join(f'{v:.0f}' for v in bands)} dB, furthest from the target at {CENTERS[worst]:.0f} Hz by {bands[worst] - wanted[worst]:+.1f} (at most 3.5), gusts {slow:.0f}% (at most 15)")
        return abs(bands[worst] - wanted[worst]) <= 3.5 and slow <= 15
    if name == "flight_turbine":
        # The part of the sound that sits in one single note
        power = spectrum(a)
        at = lambda f: int(f * 65536 / 44100)
        top = max(range(at(60), len(power)), key=power.__getitem__)
        note, slow = sum(power[top - 6:top + 7]) / sum(power), profile(a)[1]
        print(f"  turbine: single note {note:.0%} (at most 25%), gusts {slow:.0f}% (at most 15)")
        return note <= 0.25 and slow <= 15
    return True


OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/sounds"
bad = 0
for path in sorted(OUT.glob("*.ogg")):
    channels = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=channels", "-of", "csv=p=0", str(path)], capture_output=True, text=True)
    mono = channels.stdout.strip() == "1"
    if path.stem.split("_inside")[0] not in ("thruster_loop", "flight_turbine", "flight_wind"):
        if not mono:
            print(path.name, "not mono"); bad += 1
        continue
    a = array.array("h", subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-f", "s16le", "-"], capture_output=True).stdout)
    n, w = len(a), 11025
    steps = sorted(abs(a[i + 1] - a[i]) for i in range(0, n - 1, 7))
    seam, usual = abs(a[0] - a[-1]), steps[int(len(steps) * 0.99)]
    # 65 of 32767 is -54 dB, below hearing under any engine; the second difference catches a corner that the plain step would miss
    bend = abs((a[1] - a[0]) - (a[0] - a[-1]))
    bends = sorted(abs(a[i + 2] - 2 * a[i + 1] + a[i]) for i in range(0, n - 2, 7))
    # A flame may flare, but no slow swell may come back with every round
    w = 44100 if not path.stem.startswith('flight_wind') else w
    rms = [(sum(x * x for x in a[i:i + w]) / w) ** 0.5 for i in range(0, n - w + 1, w)]
    spread = max(rms) / min(rms) - 1
    ok = mono and seam <= usual * 1.5 and bend <= max(bends[-1], 65) and spread < 0.15 and timbre(path.stem, a)
    bad += not ok
    print(f"{path.stem:24} samples {n} seam {seam} (usual max {usual}) bend {bend} (max {bends[-1]}) loudness spread {spread:.1%} {'OK' if ok else 'BAD'}")
sys.exit(bad > 0)
