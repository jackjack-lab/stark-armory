"""Soft steam puffs, the burn mark of the jets, frost on the plates high up, and the reflection at the edges of the visor."""
import math
import random
from png import save

rng = random.Random(34)


def smooth(t):
    t = min(1.0, max(0.0, t))
    return t * t * (3 - 2 * t)


def noise_field(size, cells, seed):
    """Value noise that wraps around, between 0 and 1."""
    r = random.Random(seed)
    grid = [[r.random() for _ in range(cells)] for _ in range(cells)]

    def at(x, y):
        fx, fy = x / size * cells, y / size * cells
        x0, y0 = int(fx) % cells, int(fy) % cells
        x1, y1 = (x0 + 1) % cells, (y0 + 1) % cells
        tx, ty = smooth(fx - int(fx)), smooth(fy - int(fy))
        top = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx
        bottom = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx
        return top + (bottom - top) * ty

    return at


def octaves(size, seed):
    layers = [noise_field(size, c, seed + i) for i, c in enumerate((4, 8, 16))]
    return lambda x, y: (layers[0](x, y) * 0.55 + layers[1](x, y) * 0.3 + layers[2](x, y) * 0.15)


# Steam: four soft puffs, white, coloured by the game.
for index in range(4):
    size = 32
    n = octaves(size, 100 + index * 7)

    def puff(x, y, n=n):
        d = math.hypot(x - 15.5, y - 15.5) / 15.5
        edge = 1 - smooth((d - 0.25 - 0.35 * n(x, y)) / 0.45)
        return 255, 255, 255, 235 * edge * (0.55 + 0.45 * n(x * 2 % size, y * 2 % size))

    save("particle/vapor_%d.png" % index, size, size, puff)

# The mark of the jets: dark and sooty in the middle, broken at the edge.
SCORCH = 64
burn = octaves(SCORCH, 400)


def scorch(x, y):
    d = math.hypot(x - 31.5, y - 31.5) / 31.5
    edge = 1 - smooth((d - 0.35 - 0.3 * burn(x, y)) / 0.35)
    core = 1 - smooth(d / 0.45)
    shade = 18 + 30 * burn(x * 3 % SCORCH, y * 3 % SCORCH)
    return shade, shade * 0.85, shade * 0.7, 230 * edge * (0.6 + 0.4 * core)


save("particle/scorch_0.png", SCORCH, SCORCH, scorch)

# Frost on the outside of the plates, high up: a dusting of single crystals, more of them where the noise gathers them, in
# four stages that each keep the crystals of the one before. Armour textures are 256 pixels, and so is this one: one crystal
# is one pixel of the suit.
FROST = 256
frost_noise = octaves(FROST, 700)
frost_dice = random.Random(778)
frost_roll = [[frost_dice.random() for _ in range(FROST)] for _ in range(FROST)]
frost_shade = [[frost_dice.random() for _ in range(FROST)] for _ in range(FROST)]
for stage, density in enumerate((0.025, 0.05, 0.08, 0.11), start=1):
    def frost(x, y, density=density):
        gather = min(1.0, max(0.0, (frost_noise(x, y) - 0.3) / 0.5))
        if frost_roll[y][x] >= density * (0.25 + 1.5 * gather):
            return 0, 0, 0, 0
        bright = 0.82 + 0.18 * frost_shade[y][x]
        return round(222 * bright), round(238 * bright), round(252 * bright), 255

    save(f"armor/frost_{stage}.png", FROST, FROST, frost)


GLASS = 256


# The glass bends at its edges: a thin light along the top and the sides, and a soft one in a corner.
def glass(x, y):
    u, v = x / (GLASS - 1), y / (GLASS - 1)
    sides = smooth((abs(u - 0.5) * 2 - 0.82) / 0.18) * (0.4 + 0.6 * (1 - v))
    top = smooth((0.1 - v) / 0.1) * (0.3 + 0.7 * (1 - abs(u - 0.5) * 2))
    # Two soft streaks across the top left corner, as if the glass caught the sky there.
    streak = max(0.0, 1 - abs(u + v - 0.26) / 0.025) + 0.6 * max(0.0, 1 - abs(u + v - 0.34) / 0.015)
    corner = streak * smooth((0.3 - u) / 0.15) * smooth((0.3 - v) / 0.15)
    alpha = 255 * min(1.0, 0.55 * sides + 0.45 * top + 0.35 * corner)
    return 235, 245, 255, alpha


save("gui/visor_glass.png", GLASS, GLASS, glass)


# The flash of a shot or of the jets lighting up: smooth enough to be drawn big.
def flash(x, y):
    d = math.hypot(x - 63.5, y - 63.5) / 63.5
    core = 1 - smooth(d / 0.25)
    halo = (1 - smooth(d)) ** 2
    return 255, 255, 255, 255 * min(1.0, 0.75 * halo + core)


save("particle/flash_0.png", 128, 128, flash)
print("ok")
