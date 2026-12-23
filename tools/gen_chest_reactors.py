"""Draws the four chest reactors (frame, glow, icon) and the icons of their upgrades. Every level has a shape of its own."""
import math
from png import art, mix, save

N = 16
CLEAR = (0, 0, 0, 0)


def square(x, y):
    return max(abs(x), abs(y))


def hexagon(x, y):
    return max(abs(x) * 0.866 + abs(y) * 0.5, abs(y))


def petals(x, y):
    return math.hypot(x, y) / (0.88 + 0.12 * math.cos(6 * math.atan2(y, x)))


def diamond(x, y):
    return (abs(x) + abs(y)) * 0.78


# shape, outer radius, metal, light, which parts of the inside shine
LEVELS = {
    1: (square, 7.4, (150, 122, 84), (255, 214, 150), lambda d, x, y: d < 2.2 or (3.2 < d < 5.2 and min(abs(x), abs(y)) > 1.2)),
    2: (hexagon, 7.6, (196, 168, 92), (150, 226, 255), lambda d, x, y: d < 1.8 or 2.8 < d < 3.7 or 4.6 < d < 5.4),
    3: (petals, 7.6, (168, 184, 190), (140, 255, 214), lambda d, x, y: d < 2.6 or (3.3 < d < 5.6 and math.cos(6 * math.atan2(y, x)) > -0.2)),
    4: (diamond, 7.6, (92, 88, 112), (206, 170, 255), lambda d, x, y: d < 1.6 or 2.4 < d < 3.2 or 3.9 < d < 4.5 or 5.1 < d < 5.7),
}


def shield(x, y):
    """A triangle with round corners, point down."""
    return max(abs(x) * 0.88 + y * 0.5, -y * 1.02, math.hypot(x, y) * 0.86)


def octagon(x, y):
    return max(abs(x), abs(y), (abs(x) + abs(y)) * 0.72)


def drop(x, y):
    """A ring drawn out towards the bottom."""
    return math.hypot(x * 1.12, y - 0.9) if y > 0.9 else math.hypot(x * 1.12, (y - 0.9) * 1.08)


# The nanotech suits: the housing has the colours of the suit.
NANO = {
    "mark_50": (shield, 6.7, (176, 44, 46), (190, 244, 255), lambda d, x, y: d < 1.5 or 2.3 < d < 3.1 or (3.6 < d < 4.8 and abs(x) > 1.2)),
    "mark_85": (octagon, 7.5, (214, 164, 78), (224, 250, 255), lambda d, x, y: d < 2.0 or (2.9 < d < 4.6 and min(abs(x), abs(y)) > 0.6) or 5.2 < d < 5.8),
    "bleeding_edge": (drop, 6.7, (190, 32, 40), (236, 250, 255), lambda d, x, y: d < 1.7 or 2.6 < d < 3.5 or (4.2 < d < 5.0 and y > 0)),
}
for level, (shape, radius, metal, light, shines) in {**LEVELS, **NANO}.items():
    def look(px, py):
        x, y = px - 7.5, py - 7.5
        d = shape(x, y)
        if d > radius:
            return CLEAR, CLEAR
        if d <= radius - 1.7 and shines(d, x, y):
            hot = mix(light, (255, 255, 255), max(0.0, 1 - d / 4))
            return (*mix(hot, (30, 34, 44), 0.35), 255), (*hot, 255)
        shade = 0.42 if d <= radius - 1.7 else 0.78 - 0.035 * (x + y)
        return (*(c * shade for c in metal), 255), CLEAR

    name = f"entity/nano_reactor_{level}" if level in NANO else f"entity/chest_reactor_{level}"
    save(name + ".png", N, N, lambda x, y: look(x, y)[0])
    # Drawn with additive light: black is nothing.
    save(name + "_glow.png", N, N, lambda x, y: look(x, y)[1] if look(x, y)[1][3] else (0, 0, 0, 255))
    icon = "new_element_reactor" if level == 3 else f"nano_reactor_{level}" if level in NANO else f"chest_reactor_{level}"
    save(f"item/{icon}.png", N, N, lambda x, y: look(x, y)[1] if look(x, y)[1][3] else look(x, y)[0])

SHAPES = {
    "capacity": """
................
................
....kkkkkkkk....
...kmmmmmmmmk...
...kmssssssmk...
...kmslllllmk...
...kmslwwllmk...
...kmssssssmk...
...kmslllllmk...
...kmslwwllmk...
...kmssssssmk...
...kmmmmmmmmk...
...kttttttttk...
....kkkkkkkk....
................
................""",
    "generation": """
................
......kkkk......
.....kmllmk.....
...kkkmllmkkk...
..kmmkkwwkkmmk..
..kmlmkwwkmlmk..
.kkkllkwwkllkkk.
.kmllwwwwwwllmk.
.kmllwwwwwwllmk.
.kkkllkwwkllkkk.
..kmlmkwwkmlmk..
..kmmkkwwkkmmk..
...kkkmllmkkk...
.....kmttmk.....
......kkkk......
................""",
    "efficiency": """
................
.kkkkkkkkkkkkkk.
.kmmmmmmmmmmmmk.
.kmsssssssssslk.
.kmskkkkkkkkslk.
.kmskllllllkslk.
.kmsklwwwwlkslk.
.kmsklwllwlkslk.
.kmsklwllwlkslk.
.kmsklwwwwlkslk.
.kmskllllllkslk.
.kmskkkkkkkkslk.
.kmsssssssssslk.
.kttttttttttttk.
.kkkkkkkkkkkkkk.
................""",
}
METAL = [(164, 150, 130), (214, 182, 96), (112, 104, 136)]
LIGHT = {"capacity": (110, 190, 255), "generation": (255, 178, 90), "efficiency": (130, 255, 170)}
for kind, rows in SHAPES.items():
    for tier, metal in enumerate(METAL, 1):
        full = lambda c, s=1.0: (*(v * s for v in c), 255)
        art(f"item/reactor_{kind}_{tier}.png", rows, {
            ".": CLEAR, "k": (26, 28, 36, 255), "m": full(metal), "s": full(metal, 0.62), "t": full(metal, 0.45),
            "l": full(LIGHT[kind], 0.55 + 0.15 * tier), "w": full(mix(LIGHT[kind], (255, 255, 255), 0.25 * tier)),
        })
