import math

from suitkit import Suit, field, on, reactor

S = Suit("thorbuster", 'Thorbuster "Parafulmine"', 'Thorbuster "Lightning Rod"', dict(p="#46505e", s="#f4d71e", w="#efe9da", d="#1b2028", g="#fffb9a"), metal=("p", "d"))


def bolt(x0, y0, x1, y1, teeth=3, amp=.6):
    """Zigzag from one point to another, yellow with a white core."""
    n = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / n, (y1 - y0) / n

    def draw(a, b):
        t = (a - x0) * ux + (b - y0) * uy
        s = (a - x0) * uy - (b - y0) * ux
        if not 0 <= t <= n:
            return None
        k = (t / n * teeth) % 1
        way = abs(k * 2 - 1) * 2 - 1
        d = abs(s - way * amp)
        return ("w", 4) if d < .12 else ("s", 3) if d < .36 else None
    return field(draw)


def rod(bone, x, z, y0, h, ink="s", discs=3, **kw):
    """Lightning rod: ceramic insulators, a spike and a small ball."""
    for n in range(discs):
        S.box(bone, (x - 1 + n * .15, y0 + n * 1.1, z - 1 + n * .15), (2 - n * .3, .7, 2 - n * .3), ["w"], **kw)
    S.box(bone, (x - .5, y0, z - .5), (1, discs * 1.1 + .2, 1), ["d"], **kw)
    S.box(bone, (x - .3, y0 + discs * 1.1, z - .3), (.6, h, .6), [ink], **kw)


b = S.box
S.helmet("p", "s", "d")
b("helmet", (-.4, 33, -1), (.8, 3.6, .8), ["s"])
b("helmet", (-.9, 32.9, -1.5), (1.8, .8, 1.8), ["w"])
# --- chest
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.6, -3), (9.8, 6.4, 5.9), ["p"])
b("chest", (-4.5, 17.8, -3.9), (9, 5.8, 1.1), ["p", on("front", bolt(-4.2, 23.2, -1.4, 18.2)), on("front", bolt(4.2, 23.2, 1.4, 18.2))])
b("chest", (-2, 18.6, -4.5), (4, 4, .8), ["w"])
b("reactor", (-1.6, 19, -4.9), (3.2, 3.2, .8), ["d", reactor(0, 20.6, 1.6, 6, "s", lambda x, y: max(abs(x) * .87 + abs(y) * .5, abs(y)), heart=.5)])
b("chest", (3.4, 22.2, -4.4), (1.4, 1.4, .9), ["w"], pair=True)
b("chest", (-1.1, 12.8, -3.7), (2.2, 5, 1.3), ["p", on("front", bolt(0, 17.6, 0, 13, 2, .5))])
for y in (16.1, 14.7, 13.3):
    b("chest", (1.4, y, -3.2), (2.5, 1, .9), ["w"], pair=True)
b("chest", (1.8, 12.8, -3), (1.6, 4.8, .6), ["d"], pair=True)
b("chest", (3.4, 12.6, -2.6), (1.5, 4.8, 5.2), ["p"], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["s", on("front back", field(lambda x, y: ("d", 1) if abs(x) % 2.4 < .3 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["w"])
# --- back: tesla coil with a torus on top
b("chest", (-2.6, 12.8, 2.8), (5.2, 1.4, 3.4), ["p"])
b("chest", (-1.5, 14.1, 3.2), (3, 8.6, 3), ["s", on("back left right", field(lambda a, y: ("d", 1) if (y * 1.5) % 1 < .34 else None))])
b("chest", (-.7, 22.6, 4), (1.4, 2.2, 1.4), ["w"])
b("chest", (-2.9, 24.6, 3.4), (5.8, 1.5, 2.6), ["p"])
b("chest", (-1.6, 24.62, 2.9), (3.2, 1.46, 3.8), ["p"])
b("chest", (-.3, 26, 4.4), (.6, 4.8, .6), ["s"])
b("chest", (2.4, 14.4, 2.8), (1.6, 7.4, 1.6), ["p", on("back", bolt(3.2, 21.4, 3.2, 14.8, 3, .4)), on("back", bolt(-3.2, 21.4, -3.2, 14.8, 3, .4))], pair=True)
b("boosters", (1.8, 11, 2.8), (2, 1.8, 1.9), ["d", on("down", "g")], pair="same")
# --- shoulders with conducting rods
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.6, -2.8), (4.8, 3.4, 5.6), ["p", on("left", bolt(-2.4, 23.4, 2.4, 21.2, 3, .5))])
rod("arm", 7, -1, 23.9, 4.4)
rod("arm", 7, 1.5, 23.9, 2.6, discs=2)
b("arm", (4.2, 18.4, -2.5), (4.2, .7, 5), ["w"])
b("arm", (4.2, 19.6, -2.5), (4.2, .7, 5), ["w"])
b("arm", (4, 13.8, -2.6), (4.5, 4.2, 5.2), ["p", on("left", bolt(1.8, 17.6, -1.8, 14.2)), on("front", bolt(4.6, 17.6, 7.8, 14.2, 2))])
b("arm", (8.4, 14.6, -1), (.8, 2.4, 2), ["w"])
b("arm", (9, 15.3, -3.4), (.6, .6, 4.4), ["s"])
b("hand", (3.8, 11.4, -2.4), (4.4, 2.5, 4.8), ["d", on("front left back", field(lambda a, y: ("s", 3) if y < 11.9 else None))])
b("hand", (3.7, 12.9, -2.6), (4.8, .7, 5.2), ["w"])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs: earthing
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.1, 4.5, 5.4), ["p", on("left", bolt(-1.4, 11.6, 1.4, 7.8, 3, .5)), on("front", bolt(3.2, 11.6, 1.2, 7.8, 2, .5))])
b("leg", (.8, 5.4, -3.1), (2.8, 2.1, 1.4), ["w"])
b("leg", (4.2, 8.6, -1), (.8, 2.2, 2), ["w"])
b("boot", (.05, -.3, -2.6), (4.3, 5.2, 5.3), ["p", on("left", bolt(1.6, 4.4, -1.2, .4, 2, .5))])
b("boot", (.02, 4.1, -2.8), (4.45, .8, 5.7), ["w"])
b("boot", (.3, -.4, -4.6), (3.8, 1.6, 2.3), ["s", on("front up", field(lambda x, y: ("d", 1) if abs(x - 2.2) < .3 else None))])
b("boot", (4.3, .2, .8), (.6, 4, .6), ["s"], rot=(0, 0, 9))
b("boot", (1.8, .2, 2.4), (.7, 3.8, .7), ["s"], rot=(-10, 0, 0))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.6, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.8, 11, 3.7))])
