import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_12", 'Mark XII "Girasole"', 'Mark XII "Sunflower"', dict(p="#d8901f", s="#1f3f78", d="#22242e", g="#fff2a8"), metal=("s", "d"))


def cells(a0, b0, w, h, step=1.1):
    """Solar cells: blue squares split by thin silver-blue tracks, one corner catching the sun."""
    def ink(a, b):
        x, y = a - a0, b - b0
        if not (0 <= x < w and 0 <= y < h):
            return None
        fx, fy = x % step, y % step
        if fx < .24 or fy < .24:
            return "s", 4
        if abs(fx - fy) < .13:
            return "s", 3
        return "s", 1 if (int(x / step) + int(y / step)) % 2 else 2
    return field(ink)


def petal(c):
    """Rib in the middle and a pale tip."""
    if c.face in ("front", "back"):
        for j in range(c.h):
            c.shade(c.w // 2, j, -2)
        for i in range(c.w):
            c.set(i, 0, "p", 4)


b = S.box
S.helmet("p", "s")
# --- chest: the flower head, seeds around the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.6, -3), (9.6, 6.4, 5.8), ["p"])
b("chest", (-4.4, 17.8, -3.9), (8.8, 5.6, 1.3), ["p"])
for k in range(12):
    a = k * 30
    b("chest", (-.6, 22, -4.4 + .06 * (k % 2)), (1.2, 1.7, .5), ["p"], rot=(0, 0, a), pivot=(0, 20.3, -4.4))
b("chest", (-2, 18.3, -4.8), (4, 4, .8), ["s"])
b("reactor", (-1.6, 18.7, -5.1), (3.2, 3.2, .6), ["s", reactor(0, 20.3, 1.6, 12, "p")])
b("chest", (-3.5, 13, -3.2), (7, 3.6, 1), ["p", on("front", cells(-3.1, 13.4, 6.2, 2.9))])
b("chest", (3.1, 12.6, -2.6), (1.6, 4.8, 5.2), ["s", on("left right front", field(lambda a, y: ("p", 2) if y > 16.4 or y < 13.2 else None))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["p", on("front", field(lambda x, y: ("s", 2) if abs(x) < 1.1 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["s"])
# --- back: seven solar petals open behind the shoulders
b("chest", (-3.2, 14.4, 2.6), (6.4, 8.4, 1.5), ["s", on("back", field(lambda x, y: ("p", 2) if abs(abs(x) - 2.6) < .25 else None))])
b("chest", (-1.8, 18.2, 3.9), (3.6, 3.6, .9), ["p"])
for k, a in enumerate((-78, -52, -26, 0, 26, 52, 78)):
    z = 4.4 + .12 * (k % 2)
    b("chest", (-1.2, 22.4, z), (2.4, 7.6 if k % 2 else 8.4, .5), ["p", petal, on("back front", cells(-.75, 23.2, 1.5, 6))], rot=(8, 0, a), pivot=(0, 19.8, 4.4))
b("chest", (-.8, 19.2, 4.6), (1.6, 1.6, .7), ["s", on("back", "g")])
b("boosters", (1.3, 12.2, 2.5), (1.9, 2.6, 1.7), ["p", on("down", "g")], pair="same")
# --- arms: a small panel on each cap
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.8, -2.8), (4.8, 3.3, 5.6), ["p"])
b("arm", (4.6, 23.9, -2.4), (4.6, .6, 4.8), ["s", on("up", cells(4.9, -2.1, 4.2, 4.2))], rot=(0, 0, -16))
b("arm", (8.6, 19.8, -1.9), (.6, 3.9, 3.8), ["p", on("left", cells(-1.6, 20.2, 3.3, 3.2))])
b("arm", (4.2, 18.6, -2.5), (4.2, 1.8, 5), ["s"])
b("arm", (4, 13.8, -2.6), (4.5, 4.2, 5.2), ["p", on("front back", field(lambda x, y: ("s", 2) if abs(y - 17.2) < .3 else None))])
b("arm", (8.3, 14.1, -2.1), (.6, 3.6, 4.2), ["p", on("left", cells(-1.7, 14.4, 3.4, 3))])
b("arm", (5, 14.3, -3.1), (2.6, 2.4, .7), ["s"])
b("hand", (3.8, 11.4, -2.4), (4.5, 2.5, 4.8), ["s", on("front left back", field(lambda a, y: ("p", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["p", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.2, 4.5, 5.4), ["p", on("front", cells(1, 8.2, 2.4, 2.7)), on("back", cells(.9, 8.2, 2.7, 2.7))])
b("leg", (4.2, 8, -1.5), (.5, 3.2, 3), ["s"])
b("leg", (.7, 5.4, -3.2), (3, 2.2, 1.5), ["s"])
b("leg", (1.3, 6, -3.6), (1.8, 1, .7), ["p"])
b("boot", (.05, -.3, -2.6), (4.3, 5.3, 5.3), ["p", on("left", cells(-1.7, 1.2, 3.4, 2.6)), on("back", cells(.6, 1.2, 3.3, 2.6))])
b("boot", (.02, 4.4, -2.8), (4.45, .8, 5.7), ["s"])
b("boot", (.8, 1.2, -3.1), (2.8, 3, .8), ["s"])
b("boot", (.3, -.4, -4.6), (3.8, 1.5, 2.2), ["s", on("up", field(lambda x, z: ("p", 2) if abs(x - 2.2) < .4 else None))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.3, -5.2), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 12.2, 3.3))])
