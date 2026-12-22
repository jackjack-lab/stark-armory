import math

from suitkit import Suit, field, on

S = Suit("mark_40", 'Mark XL "Freccia"', 'Mark XL "Arrow"', dict(p="#dfe3ec", s="#8f9db0", a="#10cfd0", d="#2b3440", g="#6ffff2"), metal=("s", "d"))


def way(y):
    """The single line: x of the turquoise stripe at every height, from the crown to the left foot."""
    if y > 21.5:
        return 0
    if y > 17.5:
        return 0
    if y > 11:
        return (17.5 - y) / 6.5 * 2.1
    return 2.1


def stripe(c):
    def ink(a, b):
        x = a - (way(b) if c.face in ("front", "back") else way(12) if c.box.bone != "helmet" and c.box.bone != "faceplate" and b < 12 else 0)
        return ("a", 3) if abs(x) < .5 else ("s", 1) if abs(x) < 1 else None
    if c.face in ("front", "up", "down") or c.box.bone == "helmet" and c.face == "back":
        c.each(ink)


def cut(*heights):
    """Plate joints: a dark row with a light one under it."""
    def paint(c):
        if c.face in ("up", "down"):
            return
        for h in heights:
            j = int((c.box.at[1] + c.box.size[1] - h) * 2)
            for i in range(c.w):
                c.shade(i, j, -2)
                c.shade(i, j + 1, 1)
    return paint


def swept(c):
    """Air polish: long wedges of shadow running backwards on the flanks."""
    if c.face in ("left", "right"):
        c.each(lambda z, y: -1 if (y * 1.0 - z * .45) % 5 < 1.1 else None)


def arc(x, y):
    """Small arc reactor strung on the line."""
    d = math.hypot(x, y - 20.6)
    if d < .55:
        return "g", 4
    if d < .75:
        return "d", 1
    if d < 1.15:
        return ("d", 1) if (math.atan2(y - 20.6, x) * 8 / math.tau) % 1 < .25 else ("g", 3)
    return ("s", 3) if d < 1.6 else None


b = S.box
S.helmet("p", "s")
# --- chest: a narrow keel
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d", on("front", cut(13, 15, 17)), stripe])
b("chest", (-4.6, 18, -3), (9.2, 6, 5.8), ["p", swept, stripe])
b("chest", (.3, 18.6, -3.9), (4.2, 5, 1.2), ["p", on("front", field(lambda x, y: -1 if x > 3.4 - (y - 18.6) * .3 else None))], rot=(0, -14, 0), pivot=(.3, 21, -3.9), pair=True)
b("chest", (-1, 17.4, -4.4), (2, 6.4, 1.2), ["p", stripe])
b("chest", (-3.6, 14.6, -2.9), (7.2, 2.6, .6), ["p", stripe])
b("chest", (-3.2, 12.4, -2.9), (6.4, 2, .6), ["p", stripe])
b("chest", (4.3, 12, -1.6), (.4, 5, 3.2), ["s", cut(14.5)], pair=True)
b("chest", (-2.6, 24, -2.2), (5.2, .7, 4.6), ["d"])
b("chest", (2.2, 23, -3.4), (2.6, 1.6, 6), ["p"], rot=(0, 0, -20), pair=True)
b("chest", (-4.6, 11.5, -2.8), (9.2, 1.2, 5.6), ["s", stripe])
b("chest", (3.9, 9.4, -1.8), (1, 3, 3.6), ["p", swept], rot=(0, 0, 6), pair="same")
b("reactor", (-1.7, 18.9, -4.7), (3.4, 3.4, .6), ["p", on("front", field(arc))])
b("chest", (-1, 13, 2.4), (2, 10.6, 1), ["s", cut(15, 17, 19, 21)])
b("chest", (-.5, 14.5, 3.2), (1, 8.5, 1.8), ["p", swept], rot=(9, 0, 0), pivot=(0, 23, 3.2))
# --- thrusters flush with the shoulder blades
b("boosters", (1.3, 17.6, 2.6), (2.6, 5, 1.2), ["p"], rot=(0, 0, -8), pair=True)
b("boosters", (1.6, 16, 2.7), (2, 2, 1.4), ["d", on("down", "g")], rot=(0, 0, -8), pivot=(2.6, 20, 3.3), pair=True)
# --- arms: bare shoulders, fins from the elbow
b("arm", (3.9, 13.8, -2.3), (4.2, 9, 4.6), ["d"])
b("arm", (4.3, 18.6, -2.5), (3.9, 3.4, 5), ["p", swept])
b("arm", (4, 21, -2.4), (4.3, 3.1, 4.8), ["p"])
b("arm", (3.6, 22.9, -2.6), (5.2, 1.4, 5.2), ["p", on("up", field(lambda x, z: ("s", 2) if abs(z) < .5 else None))], rot=(0, 0, -20), pivot=(8.6, 24, 0))
b("arm", (4.1, 13.9, -2.6), (4.3, 4.2, 5.2), ["p", on("left", field(lambda z, y: ("a", 2) if abs(y - 16 + z * .3) < .3 else None))])
b("arm", (7.9, 14.2, .4), (.8, 3, 6), ["p", swept], rot=(26, 24, 0), pivot=(8.1, 16, .4))
b("arm", (8, 15.2, 6.4), (.6, 1.6, 2.4), ["a"], rot=(26, 24, 0), pivot=(8.1, 16, .4))
b("hand", (3.8, 11.5, -2.4), (4.5, 2.6, 4.8), ["d", on("front left", field(lambda a, y: ("s", 2) if y < 12.5 else None))])
b("hand", (7.9, 11.8, -1.8), (.7, 2, 3.6), ["p"])
b("hand", (5.2, 11.1, -1), (2, .5, 2), ["s", on("down", field(lambda x, z: ("g", 3) if abs(x - 6.2) + abs(z) < 1 else None))])
# --- legs: the line runs on the left one only
for side, line in (("l", stripe), ("r", None)):
    b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"], side=side)
    b("leg", (.3, 7.4, -2.8), (3.8, 4.4, 4.4), ["p", on("left right", swept), line], side=side)
    b("leg", (.8, 5.6, -3.1), (2.8, 2.2, 1.2), ["p", line], side=side)
    b("boot", (.1, -.3, -2.6), (4.1, 5.4, 5.1), ["p", cut(1), line], side=side)
    b("boot", (.5, -.4, -4.4), (3.3, 1.6, 2), ["p", on("up front", line)], side=side)
b("leg", (4.1, 7, -1.2), (.5, 4, 3), ["s", swept])
b("boot", (1.6, 2, 2.4), (1, 3, 4.2), ["p", swept], rot=(24, 0, 0), pivot=(2, 3, 2.4))
b("boot", (1.8, 2.8, 6.2), (.6, 1.4, 1.8), ["a"], rot=(24, 0, 0), pivot=(2, 3, 2.4))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11.1, 0), core=(0, 20.4, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.6, 16, 3.4))])
