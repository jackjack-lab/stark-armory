"""Checks the flight sounds: mono, no step where the loop closes, same loudness from start to end, and the timbre of a jet:
a roar without notes in it, and a turbine that whistles high above it."""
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


def timbre(name, a):
    """None when it sounds as it should, otherwise what is wrong."""
    power = spectrum(a)
    at = lambda f: int(f * 65536 / 44100)
    if name == "thruster_loop":
        # 0.56 is pure noise, near 0 is an organ
        flat = []
        low = 100.0
        while low < 4000:
            band = power[at(low):at(low * 1.26)]
            flat.append(math.exp(sum(map(math.log, band)) / len(band)) / (sum(band) / len(band)))
            low *= 1.26
        bright = sum(power[at(500):]) / sum(power)
        print(f"  roar: noise {min(flat):.2f} (at least 0.35), above 500 Hz {bright:.0%} (15-60%)")
        return min(flat) >= 0.35 and 0.15 <= bright <= 0.6
    if name == "flight_turbine":
        top = max(range(at(60), len(power)), key=power.__getitem__) * 44100 / 65536
        print(f"  whistle at {top:.0f} Hz (1200-3500)")
        return 1200 <= top <= 3500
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
    rms = [(sum(x * x for x in a[i:i + w]) / w) ** 0.5 for i in range(0, n - w + 1, w)]
    spread = max(rms) / min(rms) - 1
    ok = mono and seam <= usual * 1.5 and bend <= max(bends[-1], 65) and spread < 0.15 and timbre(path.stem, a)
    bad += not ok
    print(f"{path.stem:24} samples {n} seam {seam} (usual max {usual}) bend {bend} (max {bends[-1]}) loudness spread {spread:.1%} {'OK' if ok else 'BAD'}")
sys.exit(bad > 0)
