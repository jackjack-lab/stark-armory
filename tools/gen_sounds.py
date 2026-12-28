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


def nano_helmet_close(buf, rng):
    """The dressing in small: a rising run of cells and a soft seal."""
    hiss(buf, rng, 0.0, 0.46, 0.10, 1300, 4600)
    for _ in range(95):
        q = rng.random() ** 0.85
        ping(buf, 0.01 + 0.44 * q, 1500 * 2.6 ** q * rng.uniform(0.75, 1.35), rng.uniform(0.02, 0.05), 0.07 * rng.uniform(0.4, 1))
    for _ in range(14):
        click(buf, rng, rng.uniform(0.02, 0.46), rng.uniform(0.05, 0.14))
    thud(buf, rng, 0.48, 0.35)


def nano_helmet_open(buf, rng):
    """The undressing in small."""
    click(buf, rng, 0.0, 0.25)
    hiss(buf, rng, 0.0, 0.5, 0.14, 3800, 900)
    for _ in range(85):
        q = rng.random() ** 1.2
        ping(buf, 0.01 + 0.46 * q, 3000 * 0.36 ** q * rng.uniform(0.8, 1.25), rng.uniform(0.02, 0.06), 0.07 * rng.uniform(0.4, 1), bend=-3.0)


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


# Flight: loops made of tones that fit a whole number of times in the file, or of noise that goes through its filters twice
# round, so the end runs into the start by itself.
LOOP = 8.0


def tones(rng, low, high, count, slope):
    """Dense tones with random phases: heard as steady noise between two pitches."""
    out = []
    for _ in range(count):
        k = round(low * (high / low) ** rng.random() * LOOP)
        out.append((k, rng.uniform(0, math.tau), (k / LOOP / low) ** slope))
    return out


def lay(parts):
    n = int(LOOP * RATE)
    buf = [0.0] * n
    for k, phase, gain in parts:
        # A rotating vector instead of a sine per sample: ten times faster.
        step, x, y = math.tau * k / n, math.cos(phase) * gain, math.sin(phase) * gain
        c, d = math.cos(step), math.sin(step)
        for i in range(n):
            buf[i] += y
            x, y = x * c - y * d, x * d + y * c
    return level(buf)


def level(buf, window=0.12):
    """Same loudness everywhere: the old loop pulsed, and the pulse came back every two seconds."""
    n, half = len(buf), int(window * RATE / 2)
    total = sum(buf[i % n] ** 2 for i in range(-half, half))
    out = [0.0] * n
    for i in range(n):
        out[i] = buf[i] / math.sqrt(total / (2 * half) + 1e-12)
        total += buf[(i + half) % n] ** 2 - buf[i - half] ** 2
    return out


def band(noise, low, high, order=1):
    """A ring of noise between two pitches. The first lap only settles the filters: the second one closes on itself."""
    out = noise
    for _ in range(order):
        for f, keep_high in ((high, False), (low, True)):
            k, y, src = 1 - math.exp(-math.tau * f / RATE), 0.0, out
            for v in src:
                y += k * (v - y)
            out = []
            for v in src:
                y += k * (v - y)
                out.append(v - y if keep_high else y)
    power = math.sqrt(sum(v * v for v in out) / len(out))
    return [v / power for v in out]


def ring(rng):
    return [rng.gauss(0, 1) for _ in range(int(LOOP * RATE))]


def mix(*layers):
    return [sum(vs) for vs in zip(*([g * v for v in buf] for g, buf in layers))]


def crackle(rng, rate):
    """Sparks and unburnt drops: tiny bursts, most of them faint, a few sharp. They run over the end into the start."""
    n = int(LOOP * RATE)
    out = [0.0] * n
    for _ in range(int(rate * LOOP)):
        at, gain, fade, last = rng.randrange(n), math.exp(rng.gauss(0, 0.45)), rng.uniform(60, 220), 0.0
        soft = rng.uniform(0.12, 0.4)
        for i in range(int(fade * 6)):
            last += soft * (rng.uniform(-1, 1) - last)
            out[(at + i) % n] += gain * last * min(1.0, i / 12) * math.exp(-i / fade)
    return out


def drive(buf, limit):
    """Rounds off the highest peaks, as loud fire does in the air."""
    return [limit * math.tanh(v / limit) for v in buf]


def thrust(rng):
    """A burner at full pressure: a heavy bass that shakes, and a dense flame above it, bright up to 10 kHz and torn by the bass.
    The flame must not swell slowly: that is what makes it wind. The loudness of each part is held to a target in check_loops.py."""
    bass = band(ring(rng), 34, 92, 3)
    flame = mix(*((gain, band(ring(rng), low, high)) for low, high, gain in (
        (230, 500, 0.72), (500, 1000, 0.36), (1000, 2000, 0.32), (2000, 4000, 0.32), (4000, 8000, 0.36), (8000, 13000, 0.22))))
    return level(drive([
        1.75 * b + f * (1 + 0.3 * math.tanh(b)) + 0.12 * c
        for b, f, c in zip(bass, flame, crackle(rng, 60))
    ], 5.0), 1.0)


def turbine(rng):
    """The blast through the nozzle: a steady hoarse breath around the pitch of the blades, no whistle."""
    low, high = band(ring(rng), 420, 760, 2), band(ring(rng), 1050, 2600, 2)
    return level(drive(mix((1.0, low), (0.6, high)), 3.0), 1.0)


def wind(rng):
    return lay(tones(rng, 260, 3200, 130, -0.6))


def muffled(buf, window, cut=420):
    """What gets through the helmet: the same sound, the high part almost gone, the flares still there."""
    k = 1 - math.exp(-math.tau * cut / RATE)
    for _ in range(2):
        y = 0.0
        for v in buf:
            y += k * (v - y)
        out = []
        for v in buf:
            y += k * (v - y)
            out.append(y)
        buf = out
    return level(buf, window)


def helmet(buf):
    """The same fire from inside the helmet: softer above, but still fire."""
    k, y, out = 1 - math.exp(-math.tau * 1150 / RATE), 0.0, []
    for v in buf:
        y += k * (v - y)
    for v in buf:
        y += k * (v - y)
        out.append(y + 0.12 * v)
    return level(out, 1.0)


def roar(buf, rng, a, b, gain, center0, center1, attack=0.25):
    """A flame that comes up and dies away: a wide rush of air with a deeper one below it."""
    for ratio, share in ((1.0, 1.0), (0.32, 1.3), (3.1, 0.34)):
        low = wide = 0.0
        start, n = int(a * RATE), int((b - a) * RATE)
        for i in range(min(n, len(buf) - start)):
            q = i / n
            f = 2 * math.sin(math.pi * min(9000, ratio * center0 * (center1 / center0) ** q) / RATE)
            low += f * wide
            wide += f * (rng.uniform(-1, 1) - low - 1.1 * wide)
            buf[start + i] += gain * share * wide * min(1, q / attack) * (1 - q) ** 0.8


def sparks(buf, rng, a, b, rate, gain):
    """The crackle of the loops, between two moments and dying away."""
    for _ in range(int(rate * (b - a))):
        q = rng.random() ** 1.4
        at, loud, fade, last = int((a + (b - a) * q) * RATE), gain * math.exp(rng.gauss(0, 0.7)) * (1 - 0.7 * q), rng.uniform(25, 160), 0.0
        for i in range(min(int(fade * 6), len(buf) - at)):
            last += 0.3 * (rng.uniform(-1, 1) - last)
            buf[at + i] += loud * last * min(1.0, i / 12) * math.exp(-i / fade)


def flutter(buf, rng, depth=0.25):
    """Lets the whole sound flare like a flame."""
    slow = fast = 0.0
    for i in range(len(buf)):
        slow += 0.0016 * (rng.gauss(0, 1) - slow)
        fast += 0.0016 * (slow - fast)
        buf[i] *= math.exp(depth * 50 * fast)


def press(buf):
    """Without the lonely peaks the rest can be as loud as it should."""
    power = math.sqrt(sum(v * v for v in buf) / len(buf))
    buf[:] = drive([v / power for v in buf], 3.0)


def flight_ignite(buf, rng):
    """Gas that catches: a soft thump of air, then the flame."""
    pulse(buf, 0.03, 105, 38, 0.45, 1.0)
    roar(buf, rng, 0.0, 0.8, 1.5, 700, 230, attack=0.12)
    flutter(buf, rng)
    sparks(buf, rng, 0.05, 0.7, 45, 0.5)
    press(buf)


def flight_shutdown(buf, rng):
    """The flame chokes, sputters and leaves a few sparks."""
    roar(buf, rng, 0.0, 0.7, 1.5, 420, 95, attack=0.03)
    pulse(buf, 0.0, 75, 32, 0.6, 0.6)
    flutter(buf, rng, 0.5)
    sparks(buf, rng, 0.05, 0.95, 38, 0.45)
    press(buf)


def boost_charge(buf, rng):
    """Three seconds, three steps, each a fourth above the last."""
    for k in range(3):
        pulse(buf, k, 82 * 1.335 ** k, 82 * 1.335 ** (k + 1), 1.25, 0.35 + 0.15 * k)
        ping(buf, k, 440 * 1.335 ** k, 0.35, 0.22)
    hiss(buf, rng, 0.0, 2.98, 0.35, 250, 3600)


def boost_launch(buf, rng):
    click(buf, rng, 0.0, 0.9)
    pulse(buf, 0.0, 150, 30, 0.7, 1.0)
    roar(buf, rng, 0.0, 1.15, 1.8, 900, 170, attack=0.04)
    flutter(buf, rng)
    sparks(buf, rng, 0.0, 1.0, 55, 0.6)
    press(buf)


def emergency_brake(buf, rng):
    """Four jets thrown forward at once, the air giving way, then the frame settling."""
    click(buf, rng, 0.0, 0.7)
    pulse(buf, 0.0, 64, 190, 0.3, 0.9)
    pulse(buf, 0.22, 190, 48, 0.75, 0.8)
    hiss(buf, rng, 0.0, 0.95, 0.8, 700, 3000)
    hiss(buf, rng, 0.55, 1.2, 0.35, 1800, 260)
    for k in range(3):
        ping(buf, 0.85 + 0.07 * k, 620 - 70 * k, 0.09, 0.08)


def glasses_on(buf, rng):
    """A tiny coil that wakes up and three glassy notes climbing."""
    pulse(buf, 0.0, 420, 1250, 0.22, 0.22)
    for k in range(3):
        ping(buf, 0.06 + 0.07 * k, 1180 + 390 * k, 0.16, 0.2)


def glasses_off(buf, rng):
    """The same, folding up."""
    pulse(buf, 0.0, 1100, 260, 0.2, 0.2)
    for k in range(2):
        ping(buf, 0.03 + 0.08 * k, 1500 - 560 * k, 0.12, 0.18)


def suit_power_down(buf, rng):
    """Everything that hummed runs down at once; three relays let go behind it."""
    pulse(buf, 0.0, 330, 28, 1.5, 0.8)
    pulse(buf, 0.05, 495, 40, 1.2, 0.35)
    hiss(buf, rng, 0.0, 1.2, 0.22, 1700, 120)
    for k, at in enumerate((0.22, 0.55, 1.0)):
        click(buf, rng, at, 0.5 - 0.1 * k)
        ping(buf, at, 520 - 120 * k, 0.2, 0.14, bend=-0.4)


def suit_power_up(buf, rng):
    """Two seconds, like the start-up: relays, a coil that climbs, a clear note at the end."""
    for k in range(5):
        click(buf, rng, 0.12 + 0.24 * k, 0.4)
        ping(buf, 0.12 + 0.24 * k, 380 * 1.19 ** k, 0.16, 0.12)
    pulse(buf, 0.1, 34, 300, 2.6, 0.75)
    hiss(buf, rng, 0.3, 1.9, 0.2, 200, 2600)
    for f in (440, 660, 880):
        ping(buf, 1.72, f, 0.45, 0.22)


def platform_open(buf, rng):
    """Latches let go, plates slide, a pump settles."""
    for k in range(3):
        click(buf, rng, 0.03 * k, 0.4)
        ping(buf, 0.03 * k, 620 + 90 * k, 0.09, 0.12)
    hiss(buf, rng, 0.08, 0.62, 0.3, 500, 1900)
    pulse(buf, 0.08, 95, 180, 0.5, 0.4)
    thud(buf, rng, 0.6, 0.45)


def platform_screw(buf, rng):
    """A power driver: a whine in short teeth that sinks as the screw goes home."""
    for k in range(34):
        at = 0.018 * k
        f = 820 - 9 * k
        pulse(buf, at, f, f * 0.93, 0.03, 0.42)
        click(buf, rng, at, 0.1)
    hiss(buf, rng, 0.0, 0.6, 0.12, 3200, 1800)
    ping(buf, 0.62, 1900, 0.16, 0.3)


def carousel_turn(buf, rng):
    """A heavy plate on bearings: it starts, runs, and drops into its notch."""
    pulse(buf, 0.0, 55, 92, 0.9, 0.55)
    hiss(buf, rng, 0.0, 1.05, 0.22, 320, 900)
    for k in range(14):
        ping(buf, 0.07 * k + 0.02, 1400 + 40 * k, 0.04, 0.05)
    thud(buf, rng, 1.05, 0.6)


def shield_hit(buf, rng):
    """A field takes a blow: a glassy hum that swells and fades."""
    ping(buf, 0.0, 880, 0.35, 0.4)
    ping(buf, 0.01, 1318, 0.3, 0.22)
    pulse(buf, 0.0, 180, 120, 0.3, 0.5)


def shield_break(buf, rng):
    """The field gives way in splinters."""
    pulse(buf, 0.0, 300, 60, 0.6, 0.7)
    hiss(buf, rng, 0.0, 0.5, 0.5, 2500, 9000)
    for k in range(16):
        ping(buf, 0.03 + 0.035 * k * rng.random() * 1.6, 1600 + 2600 * rng.random(), 0.12, 0.2)


def acheron_shot(buf, rng):
    """A copy of a repulsor that never quite holds its note."""
    for k in range(4):
        pulse(buf, 0.03 * k, 620 - 90 * k + 60 * rng.random(), 110, 0.22, 0.4)
    hiss(buf, rng, 0.0, 0.25, 0.3, 3200, 700)


def acheron_alarm(buf, rng):
    """Two sour tones, the second one late."""
    for k in range(3):
        pulse(buf, 0.42 * k, 410, 395, 0.2, 0.6)
        pulse(buf, 0.42 * k + 0.17, 545, 560, 0.2, 0.5)


def boss_phase(buf, rng):
    """Something big changes its mind: a reactor catching, plates falling into new places."""
    pulse(buf, 0.0, 38, 130, 1.3, 0.9)
    hiss(buf, rng, 0.1, 1.4, 0.35, 260, 2600)
    for k in range(5):
        thud(buf, rng, 0.5 + 0.17 * k, 0.5)


def molten_splash(buf, rng):
    pulse(buf, 0.0, 150, 45, 0.25, 0.8)
    hiss(buf, rng, 0.02, 0.9, 0.7, 5200, 900)
    for _ in range(26):
        click(buf, rng, 0.05 + 0.7 * rng.random(), 0.25)


def sonic_boom(buf, rng):
    """The shock wave going by: an N wave (a sharp rise, a slide down, a sharp rise back), the same off the ground a moment later,
    then the low rumble of the air settling."""
    def n_wave(at, length, gain):
        start, n = int(at * RATE), int(length * RATE)
        smooth = 0.0
        for i in range(-40, n + 400):
            q = i / n
            v = 0.0 if i < 0 or i > n else 1.0 - 2.0 * q
            smooth += (v - smooth) * 0.35  # air rounds the edges a little
            if 0 <= start + i < len(buf):
                buf[start + i] += gain * smooth

    n_wave(0.03, 0.11, 1.0)
    click(buf, rng, 0.03, 0.5)
    click(buf, rng, 0.03 + 0.11, 0.45)
    n_wave(0.37, 0.13, 0.38)
    pulse(buf, 0.03, 70, 28, 0.9, 0.55)
    hiss(buf, rng, 0.05, 2.5, 0.9, 90, 35)
    hiss(buf, rng, 0.03, 0.7, 0.18, 900, 160)


SINGLE = ((nano_helmet_open, 0.62), (nano_helmet_close, 0.66), (acheron_shot, 0.35), (acheron_alarm, 1.3), (boss_phase, 1.6), (molten_splash, 1.0), (shield_hit, 0.6), (shield_break, 1.1), (carousel_turn, 1.25), (platform_open, 0.8), (platform_screw, 0.8), (suit_power_down, 1.6), (suit_power_up, 2.2), (flight_ignite, 0.8), (flight_shutdown, 1.0), (boost_charge, 3.0), (boost_launch, 1.2), (emergency_brake, 1.25), (glasses_on, 0.5), (glasses_off, 0.35), (cloak, 0.85), (uncloak, 0.6), (dash_burst, 0.45), (heavy_punch, 0.4), (claw_slash, 0.45), (boost_run, 1.4), (sonic_wave, 1.0),
          (sonar, 1.4), (sonic_boom, 2.6), (torpedo, 0.95), (energy_blade, 0.75), (grapple, 0.6), (capture, 0.95), (drone_link, 0.95), (split, 0.7))
JOBS = [(name, make, length, i) for name, make, length in (("nano_dress", dress, 1.75), ("nano_undress", undress, 1.1), ("nano_weapon", weapon, 0.7))
        for i in (1, 2, 3)] + [(make.__name__, make, length, 0) for make, length in SINGLE] + [
    (name + inside, make, LOOP, 0) for name, make in (("thruster_loop", thrust), ("flight_turbine", turbine), ("flight_wind", wind))
    for inside in ("", "_inside")]


def build(job):
    name, make, length, variant = job
    if length == LOOP:
        buf = make(random.Random(make.__name__))
        if name.endswith("_inside"):
            buf = muffled(buf, 0.12) if make is wind else helmet(buf)
        # The file is cut where the wave rests near zero: there the encoder has nothing to get wrong.
        near = [abs(v) + 40 * abs(v - buf[i - 1]) for i, v in enumerate(buf)]
        calm = min(range(0, len(buf), 5), key=lambda i: sum(near[(i + d) % len(buf)] for d in range(-60, 61, 6)))
        buf = buf[calm:] + buf[:calm]
    else:
        buf = [0.0] * int(length * RATE)
        make(buf, random.Random(f"{name}{variant}"))
        fade = int(0.02 * RATE)
        for i in range(fade):
            buf[-1 - i] *= i / fade
    top = max(map(abs, buf))
    data = array.array("h", (round(32767 * PEAK * v / top) for v in buf)).tobytes()
    path = OUT / (f"{name}_{variant}.ogg" if variant else f"{name}.ogg")
    try:
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                        "-c:a", "libvorbis", "-q:a", "10" if length == LOOP else "5", str(path)], input=data, check=True)
    except FileNotFoundError:
        # No ffmpeg on this computer: the same ogg through libsndfile.
        import numpy, soundfile
        samples = numpy.frombuffer(data, dtype=numpy.int16)
        soundfile.write(str(path), samples, RATE, format="OGG", subtype="VORBIS")
    return path.name


if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool:
        print(*pool.map(build, [j for j in JOBS if not sys.argv[1:] or j[0] in sys.argv[1:]]), sep="\n")
