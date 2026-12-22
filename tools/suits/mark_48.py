import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_48", 'Mark XLVIII "Rinoceronte"', 'Mark XLVIII "Rhinoceros"', dict(p="#8d857b", s="#e2c524", l="#aaa196", d="#2c2926", g="#ffe95c"), metal=("d",), mech=True)


def folds(*heights, bend=.25):
    """Hide folded over the joints: a dark crease with a light lip under it."""
    def draw(a, y):
        for h in heights:
            t = y - h - abs(a) * bend * .5 - math.sin(a * .8) * .15
            if 0 < t < .22:
                return "d", 2
            if -.3 < t <= 0:
                return "l", 3
        return None
    return on("front back left right", field(draw))


def hazard(c):
    """Sulphur and black, only on edges that hit things."""
    if c.face not in ("up", "down"):
        c.each(lambda a, b: ("d", 1) if ((a + b) * .7) % 1 < .45 else ("s", 3))


b = S.box
S.helmet("p", "s")
# --- torso: a prow that comes to an edge in front
b("chest", (-5, 11.4, -3.4), (10, 12.4, 6.8), ["d"])
b("chest", (-5.8, 17, -4.2), (11.6, 6.4, 9), ["p", folds(18.4, 21.4)])
b("chest", (.2, 15.2, -6.6), (6, 8, 3), ["p", folds(17, 19.8)], rot=(0, -28, 0), pivot=(.2, 19, -6.8), pair=True)
b("chest", (.1, 13.2, -5.6), (4.6, 3, 2.4), ["l"], rot=(0, -28, 0), pivot=(.1, 14, -5.8), pair=True)
b("chest", (-.9, 13, -8.2), (1.8, 5, 2.4), ["s", hazard])
b("chest", (-.6, 17.4, -9.8), (1.2, 1.8, 3.4), ["l"], rot=(-24, 0, 0), pivot=(0, 17.6, -7))
b("chest", (-.4, 18.8, -10.8), (.8, 2.6, 1.4), ["s"], rot=(-24, 0, 0), pivot=(0, 17.6, -7))
b("chest", (-2.3, 19.4, -7.6), (4.6, 4, 1.6), ["d"])
b("reactor", (-1.9, 19.5, -7.9), (3.8, 3.8, .7), ["s", reactor(0, 21.4, 1.9, 5, "s", heart=.5)])
b("chest", (-5.2, 11.6, -4), (10.4, 5.4, 8.2), ["p", folds(13, 15)])
b("chest", (-5.4, 11, -4.2), (10.8, 1.2, 8.6), ["d"])
b("chest", (-2, 10.6, -4.8), (4, 1.6, 1.2), ["s", hazard])
b("chest", (-5, 22.8, 1), (10, 1.6, 4), ["l"])
# --- back: hump and exhausts
b("chest", (-4.8, 16.6, 4.6), (9.6, 7.6, 2.8), ["p", folds(18.4, 21)])
b("chest", (-3.4, 18, 7.2), (6.8, 5, 1.4), ["l", folds(19.6)])
b("chest", (-3.8, 12.4, 4), (7.6, 4, 2.4), ["d"])
b("chest", (3.4, 13, 6), (1.8, 6, 1.8), ["d"], rot=(14, 0, 0), pair=True)
b("boosters", (.9, 11, 4.8), (3, 2.8, 3), ["d", on("down", "g")], pair="same")
# plates of hide that overlap like roof tiles
for y in (12, 14.2):
    b("chest", (2, y, -4.7), (2.8, 1.8, 1), ["l"], rot=(-8, 0, 0), pair=True)
for y in (17.6, 20):
    b("chest", (3.2, y, 4.6), (1.8, 2, 3.3), ["l"], pair=True)
for y in (17.2, 19.6, 22):
    b("chest", (-1.4, y, 8.2), (2.8, 1.8, .9), ["s" if y > 21 else "p"], rot=(12, 0, 0))
# --- slanted missile ramps
b("chest", (6.4, 24, -4), (5.6, 3.6, 8.4), ["p"], rot=(18, 0, 0), pivot=(9, 24, 1), pair="same")
b("chest", (6.2, 27.4, -4.2), (6, .7, 8.8), ["s"], rot=(18, 0, 0), pivot=(9, 24, 1), pair="same")
b("chest", (6.8, 24.4, -4.7), (4.8, 2.8, 1), ["d", on("front", field(lambda x, y: ("g", 3) if math.hypot((abs(x) - 6.8) % 1.6 - .8, (y - 24.4) % 1.4 - .7) < .42 else ("p", 1) if math.hypot((abs(x) - 6.8) % 1.6 - .8, (y - 24.4) % 1.4 - .7) < .6 else None))], rot=(18, 0, 0), pivot=(9, 24, 1), pair="same")
b("chest", (5, 21.8, -1.6), (3.6, 2.6, 4.4), ["d"], pair="same")
# --- arms
b("arm", (5.2, 10.6, -2.6), (4.8, 12, 5.2), ["d"])
b("arm", (5.9, 17.4, -4), (6, 5, 8), ["p", folds(18.6, 20.6)])
b("arm", (11.4, 18, -2.8), (1.2, 3.4, 5.6), ["l"])
b("arm", (6, 14.6, -3), (4.6, 3, 6), ["p", folds(15.8)])
b("arm", (5.5, 7.8, -4), (6.6, 6.8, 8), ["p", folds(9.4, 12.2)])
b("arm", (11.8, 9, -3), (1.1, 4.4, 6), ["l", folds(11)])
b("arm", (6.2, 8.4, -4.9), (5, 5, 1.2), ["l"])
b("arm", (5.3, 7.4, -4.2), (7, 1, 8.4), ["s", hazard])
b("arm", (7.8, 12, -5.4), (1.6, 1.6, 1.4), ["s"])
b("hand", (5.6, 4.2, -3.4), (6.2, 3.8, 6.8), ["d"])
b("hand", (5.8, 3.4, -4.2), (5.8, 3, 1.4), ["l"])
for z in (-3.4, -1.1, 1.2):
    b("hand", (10, 2.6, z), (2, 3, 2), ["p"])
b("hand", (7.4, 3.9, -1.3), (2.4, .7, 2.6), ["s", on("down", "g")])
for y in (8.8, 11):
    b("arm", (7, y, 3.6), (3.6, 1.8, .9), ["l"], rot=(10, 0, 0))
b("arm", (7.2, 22.2, -2.6), (3.4, 1, 5.2), ["l"])
for z in (-2.6, 1.4):
    b("arm", (12.4, 19, z), (.7, 1.2, 1.2), ["d"])
b("arm", (12.2, 18.8, -1), (.9, 1.6, 2), ["s"])
# --- legs like columns, three-toed feet
b("leg", (.02, 4.6, -3), (4.8, 7.4, 6), ["d"])
b("leg", (.05, 6.6, -3.9), (5.1, 5, 7.8), ["p", folds(8, 10)])
b("leg", (.7, 7.4, -4.6), (3.6, 3.4, 1.2), ["l"])
b("leg", (5, 7.6, -2.2), (.9, 3, 4.4), ["l"])
b("leg", (.6, 4.8, -4), (3.8, 2, 1.6), ["d", on("front", field(lambda x, y: ("s", 3) if abs(y - 5.8) < .25 else None))])
b("leg", (1, 8, 3.5), (3, 2.4, .9), ["l"], rot=(10, 0, 0))
b("boot", (5.1, 1.6, -2), (.9, 2.6, 4), ["l"])
b("boot", (.05, .8, -4), (5.3, 4.4, 8), ["p", folds(2.4, 4)])
b("boot", (.02, 4.6, -4.2), (5.5, .7, 8.4), ["l"])
b("boot", (.02, -.5, -4.2), (5.6, 1.5, 8.6), ["d"])
for x, z in ((.1, -6.2), (1.95, -6.8), (3.8, -6.2)):
    b("boot", (x, -.45, z), (1.7, 2, 3), ["l"])
    b("boot", (x + .3, -.4, z - .6), (1.1, 1, .9), ["s"])
b("boot", (1.2, 1.4, 3.8), (2.8, 2.6, 1), ["l"])
b("boot", (1.3, -.8, -1.6), (2.6, .5, 3.2), ["d", on("down", "g")])
S.points.update(hand=(8.6, 3.9, 0), core=(0, 21.4, -8), thrust=[("boot", (2.6, -.8, 0)), ("chest", (2.4, 11, 6.3))])
