import math

from suitkit import Suit, field, on, reactor

S = Suit("iron_monger", 'Iron Monger "Locomotiva"', 'Iron Monger "Locomotive"', dict(p="#2e2f33", s="#7d1f1c", b="#b98f3a", d="#141518", g="#ff9c3a"), metal=("p", "b", "d"), mech=True)


def rows(*lines, vertical=False, step=1.05):
    """Rows of rivets, brass on black: only along the seams."""
    def draw(a, b):
        u, v = (b, a) if vertical else (a, b)
        for y in lines:
            d = math.hypot((u + 40) % step - step / 2, v - y)
            if d < .24:
                return "b", 4 if d < .12 else 2
            if d < .36:
                return "d", 1
        return None
    return on("front back left right", field(draw))


def spokes(z0, y0, r):
    """Driving wheel: rim, ten spokes, counterweight."""
    def draw(z, y):
        d, t = math.hypot(z - z0, y - y0), math.atan2(y - y0, z - z0)
        if d > r:
            return None
        if d > r * .82:
            return "b", 3
        if d < r * .25:
            return "b", 4
        return ("d", 1) if .5 < t < 1.6 else ("s", 3) if (t * 10 / math.tau) % 1 < .4 else ("d", 0)
    return on("left", field(draw))


b = S.box
S.helmet("p", "b")
# --- torso: boiler
b("chest", (-5, 11.4, -3.4), (10, 12.4, 6.8), ["d"])
b("chest", (-5.8, 16.4, -4.6), (11.6, 6.8, 9.4), ["p", rows(17, 22.6)])
b("chest", (-4.8, 15.6, -5.6), (9.6, 8, 1.6), ["p"])
b("chest", (-3.9, 16.2, -6.4), (7.8, 6.8, 1.2), ["p", on("front", field(lambda x, y: ("b", 3) if abs(math.hypot(x, y - 19.6) - 3) < .2 else ("b", 2) if abs(math.hypot(x, y - 19.6) - 3) < .34 else None))])
b("reactor", (-2.3, 17.3, -6.8), (4.6, 4.6, .8), ["s", reactor(0, 19.6, 2.3, 9, "b", heart=.5)])
b("chest", (2.6, 19.1, -7.1), (1.6, 1, .9), ["b"])
for y in (17, 21.2):
    b("chest", (-4.6, y, -6.6), (1.2, 1, .9), ["b"])
b("chest", (-5.4, 11.6, -4.2), (10.8, 4.4, 8.6), ["s", rows(12.4, 15.4)])
b("chest", (-5.6, 15.4, -4.8), (11.2, .9, 9.8), ["b"])
b("chest", (-5.6, 11, -4.4), (11.2, 1, 9), ["p"])
# cowcatcher: a wedge of sloping bars
b("chest", (-1, 10.4, -7.4), (2, 4.2, 1.2), ["b"], rot=(-20, 0, 0), pivot=(0, 14.6, -5.6))
for n, (x, h) in enumerate(((1.5, 4), (2.9, 3.7), (4.3, 3.4))):
    b("chest", (x, 14.4 - h, -7 + n * .5), (.9, h, 1), ["s"], rot=(-20, 0, 0), pivot=(x, 14.4, -5.6 + n * .4), pair=True)
b("chest", (-5.2, 13.8, -5.7), (10.4, 1.1, 1.6), ["b"])
# headlamp
b("chest", (-1.2, 23, -6), (2.4, 2, 2), ["b", on("front", field(lambda x, y: ("g", 4) if math.hypot(x, y - 24) < .75 else None))])
b("chest", (-5, 23, .8), (10, 1.4, 4), ["p", rows(23.6)])
# pipes along the boiler and valve wheels
for y in (17.6, 20.4):
    b("chest", (3.7, y, -6), (.8, .8, 1), ["b"], pair=True)
b("chest", (4.2, 16.8, -6.2), (.7, 5.6, .8), ["b"], pair=True)
b("chest", (2.4, 12.4, -4.9), (1.6, 1.6, .9), ["b"], pair=True)
b("chest", (4.2, 12.8, 5), (1, 8.6, 1), ["b"], pair=True)
b("arm", (7.4, 23.7, -1.4), (2, 1, 2.8), ["p"])
b("chest", (-1.8, 11.4, 6.8), (3.6, 1.6, 1), ["s"])
b("leg", (1.6, 5.6, 2.9), (2, 1.6, 1), ["b"])
b("leg", (1.4, 8, -4.3), (2.2, 2.4, .9), ["s"])
# --- back: tender, firebox, stack
b("chest", (-4.6, 12.4, 4.4), (9.2, 10.2, 2.8), ["p", rows(13, 22)])
b("chest", (-2.8, 13.6, 7), (5.6, 4.4, .9), ["b", on("back", field(lambda x, y: ("g", 3) if abs(x) < 2 and abs(y - 15.8) < 1.4 and (x * 1.4) % 1 > .35 else ("d", 0) if abs(x) < 2.2 and abs(y - 15.8) < 1.6 else None))])
b("chest", (-4.4, 19, 6.8), (8.8, 2, 1.2), ["s"])
b("chest", (4, 22, 4), (2.6, 7.6, 2.6), ["p"])
b("chest", (3.7, 27.8, 3.7), (3.2, 1, 3.2), ["b"])
b("chest", (3.4, 29.6, 3.4), (3.8, 2, 3.8), ["p", on("up", field(lambda x, z: ("g", 2) if math.hypot(x - 5.3, z - 5.3) < 1 else ("d", 0) if math.hypot(x - 5.3, z - 5.3) < 1.4 else None))])
b("chest", (3.2, 31.4, 3.2), (4.2, .7, 4.2), ["b"])
b("chest", (-5.6, 22.2, 4.4), (2, 3, 2), ["b"])
b("chest", (-5.2, 25.2, 4.8), (1.2, 1.6, 1.2), ["s"])
b("boosters", (1.3, 10.4, 4.8), (2.6, 2.6, 2.6), ["d", on("down", "g")], pair="same")
# --- arms: driving wheels at the shoulders, connecting rods outside
b("arm", (5.2, 10.6, -2.6), (4.8, 12, 5.2), ["d"])
b("arm", (5.9, 17.8, -3.6), (5.2, 5, 7.2), ["p", rows(18.4)])
b("arm", (10.8, 17.2, -3), (1.2, 6, 6), ["s", spokes(0, 20.2, 3.4)])
b("arm", (10.85, 18.2, -4), (1.1, 4, 8), ["s", spokes(0, 20.2, 3.4)])
b("arm", (12, 19.4, -.8), (.8, 1.6, 1.6), ["b"])
b("arm", (6.4, 23, -2.6), (4.2, .9, 5.2), ["b"])
b("arm", (6, 14.8, -2.9), (4.4, 3.2, 5.8), ["d", on("front left back", field(lambda a, y: ("b", 2) if abs(y - 16.4) < .25 else None))])
b("arm", (12.1, 11, -.6), (.8, 9, 1.2), ["b"], rot=(12, 0, 0), pivot=(12.4, 20.2, 0))
b("arm", (5.5, 7.8, -3.9), (6.6, 6.8, 7.8), ["p", rows(8.4, 13.9)])
b("arm", (5.3, 10.4, -4.1), (7, 1.4, 8.2), ["s"])
b("arm", (11.9, 9.2, 1.2), (1.3, 3.4, 2), ["d"])
b("arm", (6.8, 8.8, -5.2), (3.8, 3.8, 1.6), ["b", on("front", field(lambda x, y: ("d", 0) if math.hypot(x - 8.7, y - 10.7) < 1.1 else None))])
b("hand", (5.6, 4.2, -3.2), (6, 3.8, 6.4), ["d"])
b("hand", (5.4, 6.4, -3.4), (6.4, .9, 6.8), ["b"])
for z in (-3.2, -1, 1.2):
    b("hand", (9.8, 2.8, z), (2, 2.8, 1.9), ["s"])
b("hand", (5.6, 3, -2), (2, 2.4, 3.8), ["s"])
b("hand", (7.4, 3.9, -1.3), (2.4, .7, 2.6), ["b", on("down", "g")])
# --- legs: wheels at knee and ankle joined by a rod
b("leg", (.02, 4.6, -3), (4.8, 7.4, 6), ["d"])
b("leg", (.05, 7, -3.7), (5, 4.4, 7.4), ["p", rows(7.6, 10.8)])
b("leg", (4.9, 6.6, -2.2), (1, 4.4, 4.4), ["s", spokes(0, 8.8, 2.2)])
b("leg", (5.8, 8.2, -.6), (.6, 1.2, 1.2), ["b"])
b("leg", (.6, 5, -4), (3.8, 2, 1.7), ["b"])
b("leg", (1, 7.6, 3.5), (3, 3, .9), ["s"])
b("boot", (.05, .8, -3.8), (5.1, 4.4, 7.6), ["p", rows(4.6)])
b("boot", (.02, 1.4, -4), (5.3, .9, 8), ["s"])
b("boot", (5, 1.2, -1.7), (1, 3.4, 3.4), ["s", spokes(0, 2.9, 1.7)])
b("boot", (5.9, 2.4, -.6), (.6, 1.2, 1.2), ["b"])
b("boot", (5.95, 2.6, -2.6), (.5, .8, 5.2), ["b"])
b("boot", (.02, -.5, -4.2), (5.6, 1.5, 8.6), ["d"])
b("boot", (.2, -.4, -6.4), (4.9, 1.4, 2.6), ["s"])
b("boot", (.5, .8, -5.6), (4.2, 1.6, 2), ["p"])
b("boot", (1.2, 1.6, 3.6), (2.8, 2.4, .9), ["b"])
b("boot", (1.3, -.8, -1.6), (2.6, .5, 3.2), ["d", on("down", "g")])
S.points.update(hand=(8.6, 3.9, 0), core=(0, 19.6, -6.9), thrust=[("boot", (2.6, -.8, 0)), ("chest", (2.6, 10.4, 6.1))])
