import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_47", 'Mark XLVII "Marionetta"', 'Mark XLVII "Marionette"', dict(p="#f3efe6", s="#2f62b8", d="#4a4038", g="#bfe0ff"))


def threads(*curves):
    """Thin painted threads: each is (x0, y0, x1, y1, belly), ending in a small bud."""
    def draw(a, b):
        for x0, y0, x1, y1, belly in curves:
            for k in range(25):
                t = k / 24
                x = x0 + (x1 - x0) * t + belly * math.sin(t * math.pi)
                y = y0 + (y1 - y0) * t
                d = math.hypot(a - x, b - y)
                if d < (.36 if k == 24 else .13):
                    return "s", 3 if k == 24 else 2
        return None
    return field(draw)


def ball(bone, x, y, z, r, ink="s", **kw):
    """Ball joint: three crossed boxes."""
    for w, h, d in ((r, r * .62, r * .62), (r * .62, r, r * .62), (r * .62, r * .62, r)):
        S.box(bone, (x - w, y - h, z - d), (2 * w, 2 * h, 2 * d), [ink], **kw)


b = S.box
S.helmet("p", "p", "s")
b("helmet", (1.8, 32.9, -.4), (.5, 4.8, .5), ["d"], rot=(0, 0, -10), pair=True)
b("helmet", (2.4, 37.3, -.65), (1, 1, 1), ["s"], rot=(0, 0, -10), pivot=(2.05, 35.3, -.15), pair=True)
# --- chest: egg-shaped porcelain, belly on a ball
b("chest", (-2.4, 11.8, -2.1), (4.8, 6, 4.2), ["d"])
b("chest", (-4.5, 17.4, -2.7), (9, 6.5, 5.4), ["p", on("back", threads((0, 18, -3.2, 22.6, -.8), (0, 18, 3.2, 22.6, .8), (0, 18, 0, 22, 0)))])
b("chest", (-3.9, 17.8, -3.7), (7.8, 5.6, 1.2), ["p", on("front", threads((-1.6, 18.3, -3.2, 22.6, -.5), (1.6, 18.3, 3.2, 22.6, .5), (-2.2, 18.2, -3.4, 19.6, .3), (2.2, 18.2, 3.4, 19.6, -.3)))])
b("chest", (-3, 16.6, -3.2), (6, 1.2, 6), ["p"])
b("reactor", (-1.4, 19.2, -4.3), (2.8, 2.8, .7), ["p", reactor(0, 20.6, 1.4, 16, "s", heart=.4)])
ball("chest", 0, 15, 0, 3)
b("chest", (-3.7, 11.2, -2.6), (7.4, 2.4, 5.2), ["p", on("front", threads((0, 11.4, -2.6, 13, -.3), (0, 11.4, 2.6, 13, .3)))])
b("chest", (-2.4, 23.8, -2.1), (4.8, .8, 4.2), ["s"])
# --- back: the control cross and its strings
b("chest", (-.6, 17.6, 2.6), (1.2, 5.6, .9), ["s"])
b("chest", (-5.6, 25.6, 5), (11.2, .8, .8), ["d"])
b("chest", (-.4, 21.8, 5.1), (.8, 7.4, .7), ["d"])
b("chest", (-.4, 21.6, 3.3), (.8, .8, 2.2), ["d"])
for x in (-5.2, 4.9):
    b("chest", (x, 23.8, 5.2), (.3, 2, .3), ["p"])
b("chest", (4, 19, 5.2), (.3, 6.7, .3), ["p"], rot=(-14, 0, 6), pivot=(4.1, 25.6, 5.3), pair=True)
b("boosters", (1.3, 14.8, 2.3), (1.6, 2, 1.2), ["d", on("down", "g")], pair="same")
# --- arms: ball, tube, ball, tube, ball
b("arm", (4.6, 13.8, -1.4), (2.8, 9, 2.8), ["d"])
ball("arm", 6.1, 22.2, 0, 2.6)
b("arm", (4.2, 23.6, -1.8), (3.8, .9, 3.6), ["p"])
b("arm", (4.3, 18.6, -1.9), (3.6, 2.2, 3.8), ["p", on("left front", threads((0, 18.8, .9, 20.4, .3)))])
ball("arm", 6.1, 17.6, 0, 2.1)
b("arm", (4.1, 13, -2.2), (4, 3.6, 4.4), ["p", on("left", threads((-1.4, 13.2, 1.2, 16, .5), (.2, 13.2, -1.2, 15.4, -.3)))])
b("hand", (4, 10.8, -1.9), (3.9, 2.4, 3.8), ["p"])
for z in (-1.9, -.5, .9):
    b("hand", (7.2, 9.6, z), (.9, 1.8, 1), ["p"])
b("hand", (3.95, 12, -2.1), (4.2, .7, 4.2), ["s"])
b("hand", (5, 10.4, -.9), (2, .6, 1.8), ["s", on("down", "g")])
# --- legs
b("leg", (.5, 4.6, -1.4), (2.9, 7.4, 2.8), ["d"])
b("leg", (.1, 7.2, -2.3), (3.9, 4.4, 4.6), ["p", on("front", threads((1, 7.5, 3, 11, .4), (2.6, 7.5, 1.2, 9.8, -.3))), on("left", threads((-1, 7.5, 1.2, 11, .4)))])
ball("leg", 2, 6.1, 0, 2.1)
b("boot", (.2, .4, -2.1), (3.7, 4.2, 4.2), ["p", on("left", threads((1, .8, -1, 4, -.4)))])
b("boot", (.1, 1, -2.4), (3.9, .8, 4.8), ["s"])
b("boot", (.3, -.4, -4.2), (3.5, 1.5, 6.6), ["p", on("up", field(lambda x, z: ("s", 3) if math.hypot(x - 2, z + 3.4) < .5 else None))])
b("boot", (.9, -.6, -1.4), (2.2, .4, 2.8), ["s", on("down", "g")])
S.points.update(hand=(6, 10.4, 0), core=(0, 20.6, -4.4), thrust=[("boot", (2, -.6, 0)), ("chest", (2.1, 14.8, 2.9))])
