import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_42", 'Mark XLII "Costellazione"', 'Mark XLII "Constellation"', dict(p="#1d2742", s="#b7bfca", y="#f0cf4a", d="#0f1424", g="#fff3a6"), metal=("s", "d"))


def stars(*points, close=False):
    """A constellation: dots joined by thin lines, the first star is the brightest."""
    segs = list(zip(points, points[1:])) + ([(points[-1], points[0])] if close else [])

    def draw(a, b):
        for n, (x, y) in enumerate(points):
            d = abs(a - x) + abs(b - y)
            if d < (.42 if n else .6):
                return "y", 4 if d < .25 else 3
        for (x0, y0), (x1, y1) in segs:
            dx, dy = x1 - x0, y1 - y0
            t = max(0, min(1, ((a - x0) * dx + (b - y0) * dy) / (dx * dx + dy * dy)))
            if math.hypot(a - x0 - t * dx, b - y0 - t * dy) < .13:
                return "s", 1
        return None
    return field(draw)


def rim(c):
    """Every piece is a unit of its own: closed by a silver edge."""
    for i in range(c.pw):
        for j in (0, c.ph - 1):
            c.px[j][i] = ("s", 3 if j == 0 else 1)
    for j in range(c.ph):
        for i in (0, c.pw - 1):
            c.px[j][i] = ("s", 3 if i == 0 else 1)


def jet(c):
    c.fill("d")
    if c.w > 1 and c.h > 1:
        c.rect(c.w // 4, c.h // 4, max(1, c.w // 2), max(1, c.h // 2), "g", 3)


b = S.box
S.helmet("p", "s")
b("helmet", (4.9, 24.2, 1.6), (.7, 1.6, 1.6), [jet], pair=True)
# --- chest: separate plates with air between them
b("chest", (-4.2, 11.6, -2.3), (8.4, 12.6, 4.6), ["d"])
b("chest", (.35, 18.3, -3.8), (4.5, 5.5, 1.2), ["p", on("front", rim), on("front", stars((3.8, 22.6), (2.7, 21), (3.4, 19.4), (4.1, 20.4))), on("front", stars((-3.6, 22.4), (-2.6, 20.6), (-3.9, 19.2)))], rot=(0, -8, 0), pivot=(.3, 20, -3.8), pair=True)
b("chest", (-1.8, 19, -4.6), (3.6, 3.6, .8), ["p", on("front", rim)])
b("reactor", (-1.5, 19.3, -4.9), (3, 3, .6), ["s", reactor(0, 20.8, 1.5, 3, "s", heart=.36)])
for x, y, w, h in ((-3.3, 15.4, 3, 2.1), (.3, 15.4, 3, 2.1), (-3, 13, 2.7, 2), (.3, 13, 2.7, 2)):
    b("chest", (x, y, -3.2), (w, h, .8), ["p", on("front", rim)])
b("chest", (3.4, 12.9, -2.3), (1.2, 4.6, 4.6), ["p", on("left right", rim), on("left right", stars((-1.2, 16.4), (.6, 15.4), (.2, 13.8)))], pair=True)
b("chest", (4.1, 18.3, -2.5), (.8, 5.4, 5), ["p", on("left right", rim)], pair=True)
b("chest", (4.5, 14.4, -.6), (.6, 1.2, 1.2), [jet], pair=True)
b("chest", (-4.4, 11.3, -2.6), (8.8, 1.3, 5.2), ["p", on("front back left right", rim)])
b("chest", (-2.8, 23.8, -2.3), (5.6, .7, 4.7), ["s"])
# --- back: a large star chart in four plates and four nozzles
for x, y, w, h, pts in ((-4.3, 18.6, 4, 5, ((-3.4, 22.6), (-2, 21.6), (-1.2, 19.6))), (.3, 18.6, 4, 5, ((1.2, 22.4), (2.6, 20.6), (3.6, 21.8))), (-4, 13, 3.7, 5.2, ((-3.2, 17), (-1.4, 15.8), (-2.4, 14))), (.3, 13, 3.7, 5.2, ((1.2, 14.2), (2, 16.4), (3.4, 15.2)))):
    b("chest", (x, y, 2.6), (w, h, 1.1), ["p", on("back", rim), on("back", stars(*pts))])
b("chest", (-1.1, 17.3, 3.5), (2.2, 2.2, .7), ["s", on("back", field(lambda x, y: ("y", 4) if abs(x) + abs(y - 18.4) < .8 else None))], rot=(0, 0, 45), pivot=(0, 18.4, 3.6))
b("boosters", (1.6, 20, 3.6), (1.6, 1.6, .8), ["s", jet], pair="same")
b("boosters", (1.5, 13.6, 3.6), (1.5, 1.5, .8), ["s", jet], pair="same")
# --- arms: each segment floats on the dark joint with its own mini nozzle
b("arm", (4, 13.6, -2), (3.9, 10.4, 4), ["d"])
b("arm", (4.1, 21, -2.8), (4.7, 3.2, 5.6), ["p", on("front back left up", rim), on("left", stars((-1.6, 23.2), (.2, 22), (1.6, 23)))])
b("arm", (8.6, 21.4, 1), (.8, 1.4, 1.4), [jet])
b("arm", (4.2, 18.6, -2.4), (4.1, 1.9, 4.8), ["p", on("front back left", rim)])
b("arm", (4.1, 13.8, -2.6), (4.5, 4.3, 5.2), ["p", on("front back left", rim), on("left", stars((1.4, 17), (0, 15.6), (-1.4, 16.4), (-.6, 14.6))), on("front", stars((7.4, 17), (6.2, 15.8), (5.2, 14.6)))])
b("arm", (5.4, 14.6, 2.5), (1.6, 1.6, .8), [jet])
b("arm", (8.5, 14.4, -1.2), (.5, 2.4, 2.4), ["s"])
b("hand", (3.9, 11.4, -2.3), (4.3, 2.2, 4.6), ["p", on("front back left", rim)])
b("hand", (5.2, 11, -1), (2, .6, 2), ["s", on("down", "g")])
b("hand", (8.1, 11.8, -.6), (.6, 1.2, 1.2), [jet])
# --- legs
b("leg", (.04, 4.6, -2), (3.8, 7.6, 4), ["d"])
b("leg", (.2, 7.6, -2.6), (4.1, 4.2, 5.2), ["p", on("front back left", rim), on("front", stars((1.2, 11), (2.6, 9.8), (1.8, 8.4))), on("left", stars((-1.6, 8.6), (0, 10), (1.6, 9.2)))])
b("leg", (4.2, 9, .6), (.6, 1.3, 1.3), [jet])
b("leg", (.8, 5.3, -2.9), (2.8, 1.9, 1.2), ["p", on("front", rim), on("front", field(lambda x, y: ("y", 4) if abs(x - 2.2) + abs(y - 6.2) < .5 else None))])
b("boot", (.1, .9, -2.5), (4.1, 4, 5), ["p", on("front back left", rim), on("left", stars((1.4, 4), (-.2, 3), (.4, 1.6)))])
b("boot", (.1, -.4, -2.6), (4.2, 1.1, 5.2), ["s"])
b("boot", (.4, -.4, -4.5), (3.5, 1.6, 2), ["p", on("up front", rim)])
b("boot", (1.4, 2, 2.4), (1.5, 1.5, .8), [jet])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 13.6, 4.3))])
