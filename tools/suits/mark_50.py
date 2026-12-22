import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_50", 'Mark L "Mercurio"', 'Mark L "Mercury"', dict(p="#bcc4ce", s="#1f6bff", d="#2b3240", g="#a9d4ff"), metal=("p", "s", "d"), nano=True)


def liquid(phase=0.):
    """Quicksilver: long soft reflections that never end on a plate edge."""
    def draw(a, b):
        t = math.sin(a * .55 + phase + math.sin(b * .42 + phase) * 1.3) + .5 * math.sin(b * .8 - a * .3)
        return 1 if t > .95 else -1 if t < -.95 else None
    return field(draw)


def stream(*pts, wide=.17):
    """A flow line through the points, swollen in the middle."""
    def draw(a, b):
        for n, ((x0, y0), (x1, y1)) in enumerate(zip(pts, pts[1:])):
            dx, dy = x1 - x0, y1 - y0
            t = max(0, min(1, ((a - x0) * dx + (b - y0) * dy) / (dx * dx + dy * dy)))
            d = math.hypot(a - x0 - t * dx, b - y0 - t * dy)
            if d < wide + (.12 if 0 < n < len(pts) - 2 else 0):
                return "s", 4 if d < .09 else 2
        return None
    return field(draw)


b = S.box
S.helmet("p", "p", "s")
# --- chest: no straps and no steps, volumes that run into each other
b("chest", (-4.1, 11.6, -2.3), (8.2, 12.6, 4.6), ["d"])
b("chest", (-4.7, 18, -2.8), (9.4, 6, 5.4), ["p", liquid()])
b("chest", (.1, 18.6, -3.9), (4.5, 5, 1.4), ["p", liquid(1), on("front", stream((.8, 19, ), (2, 20), (3, 21.6), (4.4, 22.4))), on("front", stream((-.8, 19), (-2, 20), (-3, 21.6), (-4.4, 22.4)))], rot=(0, -13, 0), pivot=(.1, 20, -3.9), pair=True)
b("chest", (.5, 17.4, -3.4), (3.6, 1.8, 1), ["p", liquid(2)], rot=(0, -10, 12), pair=True)
# drop-shaped heart
b("chest", (-1.8, 18.4, -4.6), (3.6, 3.4, .8), ["p", liquid(3)])
b("chest", (-1.1, 21.6, -4.5), (2.2, 1.3, .7), ["p"])
b("chest", (-.5, 22.8, -4.4), (1, 1.1, .6), ["p"])
b("reactor", (-1.5, 18.6, -4.9), (3, 4.2, .6), ["s", reactor(0, 20, 1.45, 1, "s", lambda x, y: math.hypot(x * (1 + max(0, y) * .55), y if y < 0 else y * .56), heart=.55)])
b("chest", (-3.4, 15.2, -3), (6.8, 2.6, 5.8), ["p", liquid(4), on("front", stream((-3, 17.4), (-1.6, 16.4), (0, 15.4)), ), on("front", stream((3, 17.4), (1.6, 16.4), (0, 15.4)))])
b("chest", (-3, 13, -2.8), (6, 2.4, 5.5), ["p", liquid(5), on("front", stream((0, 15.3), (0, 13.2)))])
b("chest", (-3.7, 11.3, -2.6), (7.4, 1.9, 5.2), ["p", liquid(6)])
b("chest", (3.1, 12.8, -1.9), (1.1, 4.9, 3.8), ["d"], pair=True)
b("chest", (-2.6, 23.8, -2.3), (5.2, .8, 4.6), ["p"])
# --- back: two drops that are about to let go
b("chest", (-1, 13, 2.4), (2, 10.4, 1.3), ["p", liquid(2), on("back", stream((0, 23), (0, 13.2)))])
b("chest", (1.1, 18.6, 2.5), (3.2, 4.6, 1.9), ["p", liquid(3), on("back", stream((1.4, 22.8), (2.8, 21), (2.6, 18.8))), on("back", stream((-1.4, 22.8), (-2.8, 21), (-2.6, 18.8)))], pair=True)
b("chest", (1.6, 16.2, 2.6), (2.2, 2.6, 1.7), ["p", liquid(1)], pair=True)
b("chest", (2.1, 14.4, 2.7), (1.2, 2, 1.3), ["p"], pair=True)
b("boosters", (2.2, 13.4, 2.8), (1, 1.1, 1), ["s", on("down back", "g")], pair="same")
# --- arms: teardrop shoulders, forearms that flow over the hand
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 20.8, -2.6), (4.3, 3.2, 5.2), ["p", liquid(2), on("left", stream((-2.2, 23.4), (-.6, 22), (1.2, 22), (2.4, 21)))])
b("arm", (4.4, 23.7, -1.9), (3.4, .9, 3.8), ["p"])
b("arm", (8, 21.4, -1.7), (1.1, 2, 3.4), ["p", liquid(4)])
b("arm", (8.6, 19.2, -.8), (.8, 2.6, 1.6), ["p"], rot=(0, 0, -7))
b("arm", (4.2, 18.4, -2.2), (3.8, 2.6, 4.4), ["p", liquid(5)])
b("arm", (4, 13.6, -2.4), (4.2, 4.6, 4.8), ["p", liquid(6), on("left", stream((1.6, 18), (.6, 16.6), (-.8, 15.4), (-1, 13.8))), on("front", stream((7.6, 18), (6.6, 16.4), (6.4, 13.8)))])
b("arm", (8, 14.4, -1.3), (.8, 3, 2.6), ["p", liquid(1)])
b("arm", (4.9, 14.2, -2.9), (2.4, 2.8, .8), ["p", liquid(2)])
b("hand", (3.9, 11.4, -2.1), (4, 2.4, 4.2), ["p", liquid(3), on("left", stream((-1, 13.6), (-.6, 11.6)))])
b("hand", (5.1, 11, -1), (1.9, .6, 2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2), (3.8, 7.6, 4), ["d"])
b("leg", (.1, 7, -2.5), (4, 4.9, 5), ["p", liquid(1), on("front", stream((3.6, 11.6), (2.6, 10), (2.2, 8.4), (2.2, 7.2))), on("left", stream((-1.6, 11.6), (.4, 10), (.8, 7.2)))])
b("leg", (4, 8.4, -1.4), (.6, 2.6, 2.8), ["p", liquid(3)])
b("leg", (.5, 5, -2.7), (3, 2.4, 1.1), ["p", liquid(4)])
b("boot", (.1, -.3, -2.3), (3.9, 5.2, 4.6), ["p", liquid(5), on("left", stream((.8, 4.6), (0, 3), (-1, 1.4), (-1.8, .4)))])
b("boot", (.6, 1.6, -2.8), (2.8, 2.6, .8), ["p", liquid(6), on("front", stream((2, 4), (2, 1.8)))])
b("boot", (1, 1.4, 2.2), (2, 3, .9), ["p"])
b("boot", (1.5, .4, 2.3), (1, 1.4, 1.1), ["p"])
b("boot", (.4, -.4, -4), (3.3, 1.5, 2), ["p", liquid(2)])
b("boot", (1, -.4, -4.8), (2.1, 1, 1), ["p"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["s", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.7, 13.4, 3.3))])
