import math

from suitkit import Suit, field, on

S = Suit("mark_3", 'Mark III "Falco"', 'Mark III "Falcon"', dict(p="#1f5f60", c="#b9683a", w="#e9dcbd", d="#1c2a30", g="#ffc558"), metal=("c", "d"))


def feathers(size, ink="p"):
    """Angular feathers: rows of points hanging down, every other row moved by half a feather."""
    def draw(a, b):
        row = int((b + 40) // size)
        x = (a + 40 + (row % 2) * size / 2) % size - size / 2
        y = (b + 40) % size
        if abs(y - abs(x) * 1.1) < .22:
            return ink, 0
        return (ink, 3) if abs(x) < .15 and y > abs(x) * 1.1 else None
    return on("front back left right", field(draw))


def trim(c):
    """Copper rim on the lower edge."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "c", 3)


def arc(x, y):
    """Arc reactor: bright heart, ring with ten coils, copper bezel."""
    d, turn = math.hypot(x, y - 20.5), math.atan2(y - 20.5, x)
    if d < .7:
        return "g", 4
    if d < .9:
        return "d", 1
    if d < 1.3:
        return ("d", 1) if (turn * 10 / math.tau) % 1 < .3 else ("g", 3)
    return ("d", 0) if d < 1.5 else ("c", 3) if y > 20.5 else ("c", 1)


def worn(c):
    """Rubbed bare at the bottom corners."""
    if c.face in ("front", "left") and c.h > 2:
        c.set(0, c.h - 1, "c", 4)
        c.set(c.w - 1, c.h - 2, "c", 4)


b = S.box
S.helmet("p", "c")
# --- chest: two wings of plate that meet in a beak under the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.4, -3), (9.8, 6.7, 6), ["p", on("back left right", feathers(3.2))])
b("chest", (.4, 17.8, -4.1), (4.4, 5.8, 1.6), ["p", on("front", field(lambda x, y: ("c", 3) if abs(y - 18.4 - x * .55) < .2 else -1 if abs(y - 19 - x * .55) < .2 else None))], rot=(0, -13, 0), pivot=(.4, 20, -4.1), pair=True)
b("chest", (1.8, 22.9, -3.9), (3, 1.4, 3), ["c"], rot=(0, 0, -8), pair=True)
b("chest", (-1.9, 18.6, -4.5), (3.8, 3.8, 1), ["p"])
b("reactor", (-1.6, 18.9, -4.8), (3.2, 3.2, .6), ["c", on("front", field(arc))])
b("chest", (-1.4, 16.6, -4.6), (2.8, 2, 1.3), ["c", on("front", field(lambda x, y: ("d", 1) if y < 16.6 + abs(x) * .9 else 1 if abs(x) < .2 else None))])
b("chest", (-.6, 15.6, -4.9), (1.2, 2.2, 1), ["c", worn], rot=(10, 0, 0), pivot=(0, 17.8, -4.5))
for y, w in ((15.3, 3.3), (13.6, 3)):
    b("chest", (.15, y, -3.1), (w, 1.5, .7), ["p", trim], pair=True)
b("chest", (3.3, 13.4, -2.8), (1.5, 4, 5.5), ["c", on("front left right", field(lambda a, y: -2 if (y - a * .3) % 1.3 < .25 else None))], pair=True)
b("chest", (-4.8, 11.4, -2.9), (9.6, 1.9, 5.8), ["d", on("front", field(lambda x, y: ("c", 3) if abs(x) < 2.4 and abs(x) % 1.6 > .25 and 11.8 < y < 12.9 else None))])
b("chest", (3.8, 9.6, -1.7), (1.3, 3.4, 3.4), ["p", trim, on("left", field(lambda z, y: ("g", 3) if abs(z) < .5 and abs(y - 11.4) < .5 else None))], pair="same")
b("chest", (-3.2, 23.9, -2.6), (6.4, .9, 5.4), ["c"])
# back: shoulder blades, spine, folded tail
b("chest", (.9, 17.8, 2.8), (3.6, 5.6, 1.1), ["p", feathers(2.4), trim], rot=(0, 8, 0), pair=True)
b("chest", (-.9, 13, 2.4), (1.8, 10.6, 1.4), ["c", on("back", field(lambda x, y: -2 if y % 1.6 < .25 else None))])
b("chest", (-1.4, 7.4, 3), (2.8, 5.6, .6), ["p", feathers(2.8), trim], rot=(-14, 0, 0), pivot=(0, 12.6, 3))
b("chest", (1.3, 8.4, 2.7), (2.4, 4.6, .6), ["c", worn], rot=(-12, 0, 14), pivot=(1.4, 12.6, 3), pair=True)
b("boosters", (1.6, 18.6, 3.7), (2.2, 3, 1.1), ["d", on("back", field(lambda x, y: ("c", 2) if y > 20.6 else None)), on("down", "g")], pair="same")
# --- shoulders: a round cap, then three layers of feathers opening like a fan
b("arm", (3.9, 13.6, -2.3), (4.4, 10.6, 4.6), ["d"])
b("arm", (4, 21.6, -3), (5, 3.1, 6), ["p", trim])
b("arm", (4.6, 24.4, -2.2), (3.6, .6, 4.4), ["c"])
b("arm", (4.2, 18.2, -2.6), (4.4, 3.2, 5.2), ["c", on("left front", field(lambda a, y: -2 if abs(y - 19.6) < .2 else None))])
for k, (z, long, ink) in enumerate(((-3.7, 4, "w"), (-1, 5, "p"), (1.9, 6, "c"))):
    for n, tilt in enumerate((74, 48, 22)):
        size = long - n * .7
        b("arm", (6.6, 23.4 - size, z + n * .3), (2, size, .8), [ink, on("front back", field(lambda a, b: -1 if abs(a - 7.6) < .2 else None)), trim], rot=(0, 0, tilt - k * 5), pivot=(7.2, 23.4 - n * .9, z))
b("arm", (4, 13.8, -2.8), (4.7, 4, 5.6), ["p", on("front left back", field(lambda a, y: ("c", 3) if y > 17.2 else -2 if abs(y - 15.2) < .2 else None))])
b("arm", (7.9, 13.5, -1.4), (1.8, 4.8, 2.6), ["c", on("down front", field(lambda a, b: ("d", 0) if abs(a - 8.8) < .5 and (abs(b) < .7 or abs(b - 16) < .6) else None))], side="r")
b("arm", (8.4, 14, -1.6), (.8, 2.8, 3.2), ["c", worn], side="l")
b("hand", (3.8, 11.5, -2.4), (4.6, 2.5, 4.8), ["p", worn, on("front", field(lambda x, y: -2 if (x - 3.8) % 1.2 < .2 and y < 12.6 else None))])
b("hand", (5.2, 11, -1), (2, .6, 2), ["c", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.2, 8, -2.7), (4.3, 4, 5.4), ["c", on("front left back", field(lambda a, y: -2 if abs(y - 9.6 - abs(a - 2) * .5) < .2 else ("p", 2) if y > 11.2 else None))])
b("leg", (.1, 5, -2.8), (4.3, 1.4, 5.5), ["p", trim])
b("leg", (.8, 6, -3.3), (3, 2.2, 1.4), ["p", worn])
b("leg", (1.4, 6.8, -3.8), (1.8, 1.2, .7), ["w"])
b("boot", (.1, -.3, -2.7), (4.2, 5.6, 5.4), ["p", on("front left back", field(lambda a, y: ("c", 3) if abs(y - 3.4 - abs(a - 2) * .3) < .25 else ("c", 2) if y < .7 else None))])
for x in (.3, 1.7, 3.1):
    b("boot", (x, -.4, -4.9), (1, 1.5, 2.4), ["c", worn])
b("boot", (1.6, 0, 2.6), (1.1, 1.3, 1.8), ["c", worn])
b("boot", (.9, -.6, -1.4), (2.4, .4, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.5, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.7, 18.6, 4.2))])
