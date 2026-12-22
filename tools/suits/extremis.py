import math

from suitkit import Suit, field, on, reactor

S = Suit("extremis", 'Extremis "Filigrana"', 'Extremis "Filigree"', dict(p="#efe6d2", s="#c98a2e", d="#33291f", g="#ffb63d"), metal=("s",))


def capillary(x0, y0, x1, y1, twigs=3, side=1):
    """A glowing capillary with thin gold twigs that curl away from it."""
    n = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / n, (y1 - y0) / n

    def draw(a, b):
        t = (a - x0) * ux + (b - y0) * uy
        s = (a - x0) * uy - (b - y0) * ux
        s -= math.sin(t / n * math.pi * 2) * .28
        if not 0 <= t <= n:
            return None
        if abs(s) < .13:
            return "g", 3
        for k in range(twigs):
            tk = (k + .6) * n / twigs
            way = side if k % 2 else -side
            u, v = t - tk, s * way
            if v > 0 and abs(math.hypot(u, v - .55) - .55) < .13 and (u < .1 or v < .55):
                return "s", 3
        return None
    return field(draw)


b = S.box
S.helmet("p", "p", "s")
# --- under-suit: golden, visible between the plates that float a little above it
b("chest", (-4.1, 11.6, -2.2), (8.2, 12.6, 4.4), ["d", on("front back left right", field(lambda a, y: ("g", 2) if abs(y - 17.3) < .13 or abs(a) < .13 else ("s", 1) if abs(y % 1.8 - .9) < .1 else None))])
# --- chest: thin leaves
b("chest", (.35, 19.8, -3.9), (4.4, 4, .5), ["p", on("front", capillary(1, 20.2, 4.2, 23.2)), on("front", capillary(-1, 20.2, -4.2, 23.2, side=-1))], rot=(0, -10, 0), pivot=(.35, 21, -3.9), pair=True)
b("chest", (.8, 17.8, -3.7), (3.9, 1.6, .5), ["p"], rot=(0, -10, 8), pivot=(.8, 18.6, -3.7), pair=True)
b("chest", (-1.8, 18.8, -4), (3.6, 3.8, .5), ["s"])
b("reactor", (-1.5, 19.2, -4.5), (3, 3, .6), ["p", reactor(0, 20.7, 1.5, 20, "s", heart=.34)])
for y, w in ((15.7, 1.65), (14, 1.5), (12.5, 1.3)):
    b("chest", (.25, y, -3.1), (w * 1.7, 1.3, .5), ["p", on("front", field(lambda x, z: ("s", 3) if abs(abs(x) - 1.6) < .1 else None))], pair=True)
b("chest", (3.7, 13, -2.4), (.6, 4.2, 4.8), ["p", on("left right", capillary(-1.4, 13.4, 1.4, 16.8))], pair=True)
b("chest", (4.3, 18.2, -2.4), (.5, 5.4, 4.8), ["p"], pair=True)
b("chest", (-4.2, 11.3, -2.6), (8.4, .9, 5.2), ["s"])
b("chest", (-2.6, 23.9, -2.2), (5.2, .6, 4.4), ["p"])
b("chest", (2.8, 24, -2.6), (1.8, .5, 5.2), ["s"], rot=(0, 0, 14), pair=True)
# --- back: leaf plates around a glowing spine
b("chest", (-.3, 12.6, 2.4), (.6, 10.8, .7), ["g"])
for y, h, r in ((19.6, 4, 6), (15.8, 3.4, 10), (12.6, 2.8, 14)):
    b("chest", (.6, y, 2.9), (3.7 - (20 - y) * .08, h, .5), ["p", on("back", capillary(1, y + .4, 3.6, y + h - .5, 2)), on("back", capillary(-1, y + .4, -3.6, y + h - .5, 2, -1))], rot=(0, r, 0), pivot=(.6, y, 2.9), pair=True)
b("boosters", (1.4, 17.8, 2.6), (1.8, 1.8, .9), ["s", on("down back", "g")], pair="same")
# --- arms
b("arm", (4.1, 13.6, -1.8), (3.7, 10.4, 3.6), ["d", on("front back left", field(lambda a, y: ("g", 2) if abs(y - 18.2) < .13 or abs(y - 20.6) < .13 else None))])
b("arm", (4.2, 21, -2.6), (4.2, 2.8, .5), ["p"])
b("arm", (4.2, 21, 2.1), (4.2, 2.8, .5), ["p"])
b("arm", (8.3, 20.8, -2.4), (.5, 3.1, 4.8), ["p", on("left", capillary(-2, 21.2, 2, 23.4))])
b("arm", (4.4, 24.1, -2.2), (4, .5, 4.4), ["p", on("up", capillary(4.8, 1.6, 8, -1.6, 2))])
b("arm", (8.9, 21.4, -1.6), (.5, 3.4, 3.2), ["s"], rot=(0, 0, -10))
b("arm", (4.2, 18.6, -2.2), (3.8, 1.6, 4.4), ["p"])
b("arm", (4.1, 13.7, -2.6), (4, 4.1, .5), ["p", on("front", capillary(4.6, 14, 7.6, 17.4))])
b("arm", (4.1, 13.7, 2.1), (4, 4.1, .5), ["p"])
b("arm", (8, 13.5, -2.4), (.5, 4.5, 4.8), ["p", on("left", capillary(-1.8, 13.9, 1.6, 17.6))])
b("hand", (3.9, 11.5, -2.1), (4, 2.1, 4.2), ["p", on("front left back", field(lambda a, y: ("s", 3) if y > 13.1 else None))])
b("hand", (5.1, 11.1, -1), (2, .6, 2), ["s", on("down", "g")])
# --- legs
b("leg", (.04, 4.6, -1.9), (3.8, 7.6, 3.8), ["d", on("front back left", field(lambda a, y: ("g", 2) if abs(y - 7) < .13 else None))])
b("leg", (.3, 7.5, -2.7), (3.6, 4.2, .5), ["p", on("front", capillary(.8, 7.9, 3.4, 11.4))])
b("leg", (3.9, 7.4, -2.3), (.5, 4.4, 4.6), ["p", on("left", capillary(-1.8, 7.8, 1.6, 11.4))])
b("leg", (.3, 7.5, 2.2), (3.6, 4.2, .5), ["p"])
b("leg", (.8, 5.1, -2.6), (2.6, 1.8, .7), ["s"])
b("boot", (.1, -.3, -2.1), (3.8, 1.2, 4.2), ["s"])
b("boot", (.2, 1.1, -2.6), (3.6, 3.8, .5), ["p", on("front", capillary(.7, 1.4, 3.2, 4.6))])
b("boot", (3.9, 1, -2.3), (.5, 4.1, 4.6), ["p", on("left", capillary(1.8, 1.3, -1.6, 4.8))])
b("boot", (.2, 1.1, 2.1), (3.6, 3.8, .5), ["p"])
b("boot", (.1, 1, -2.1), (3.7, 3.9, 4.1), ["d"])
b("boot", (.4, -.4, -4.5), (3.3, 1.1, 2.4), ["p", on("up", capillary(1, -2.4, 3, -4.2, 2))])
b("boot", (4.3, 2.6, -1.4), (.45, 2.8, 2.8), ["s"], rot=(0, 0, -9))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11.1, 0), core=(0, 20.7, -4.6), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 17.8, 3))])
