"""The slice of the thruster flames: a round white glow, coloured by ThrusterFlame. And a wide soft one, for the air glowing around the nozzle."""
import math
from png import save

SIZE = 32


def glow(x, y):
    d = math.hypot(x - SIZE / 2 + 0.5, y - SIZE / 2 + 0.5) / (SIZE / 2 - 0.5)
    t = min(1, max(0, (d - 0.35) / 0.65))
    return 255, 255, 255, 255 * (1 - t * t * (3 - 2 * t))


save("particle/thruster_flame_0.png", SIZE, SIZE, glow)

HALO = 64


def halo(x, y):
    d = math.hypot(x - HALO / 2 + 0.5, y - HALO / 2 + 0.5) / (HALO / 2 - 0.5)
    return 255, 255, 255, 255 * max(0.0, 1 - d) ** 2.2


save("particle/thruster_flame_1.png", HALO, HALO, halo)


# The jets drawn with a shader pack: grey on black, the light is in the grey (added, black adds nothing) and in the alpha
# (the see-through plume). Soft on purpose: light, not a surface.
def soft(t):
    t = min(1.0, max(0.0, t))
    return t * t * (3 - 2 * t)


def grey(value):
    v = 255 * min(1.0, max(0.0, value))
    return v, v, v, v


def strands(x, y, width, height, seed):
    """Faint threads along the jet, the same at the top and the bottom so it repeats."""
    u = x / width
    v = y / height
    s = 0.0
    for k, (freq, amp) in enumerate(((3, 0.5), (5, 0.3), (9, 0.2))):
        s += amp * math.sin(2 * math.pi * (freq * u + 0.15 * math.sin(2 * math.pi * (v * (k + 1)) + seed + k)))
    return s


def plume(x, y):
    u = (x + 0.5) / 64 * 2 - 1
    bell = math.exp(-(u / 0.5) ** 2) * soft((1 - abs(u)) / 0.15)
    return grey(bell * (0.88 + 0.12 * strands(x, y, 64, 256, 1.3)))


save("particle/jet_plume.png", 64, 256, plume)


def core(x, y):
    u = (x + 0.5) / 32 * 2 - 1
    full = soft((0.95 - abs(u)) / 0.55)
    return grey(full * (0.94 + 0.06 * strands(x, y, 32, 128, 4.1)))


save("particle/jet_core.png", 32, 128, core)


def disk(x, y):
    r = math.hypot(x - 31.5, y - 31.5) / 31.5
    body = soft((0.92 - r) / 0.45)
    ring = 0.25 * math.exp(-((r - 0.72) / 0.07) ** 2)
    return grey(min(1.0, body + ring) * soft((1.0 - r) / 0.08))


save("particle/jet_disk.png", 64, 64, disk)


def glow(x, y):
    r = math.hypot(x - 31.5, y - 31.5) / 31.5
    return grey(max(0.0, 1 - r / 0.94) ** 2)


save("particle/jet_glow.png", 64, 64, glow)
