import math

from suitkit import Suit, field, on, reactor

S = Suit("iron_patriot", 'Iron Patriot "Araldo"', 'Iron Patriot "Herald"', dict(p="#7a1f4e", s="#c3c8d0", w="#f5f1ea", d="#2b1622", g="#fff0c8"), metal=("s",))


def quarters(x0, y0, a="w", b="p"):
    """Quarterly field: two quarters of one colour, two of the other, a silver line between."""
    def draw(x, y):
        if abs(x - x0) < .14 or abs(y - y0) < .14:
            return "s", 3
        return (a, 3) if (x > x0) == (y > y0) else None
    return field(draw)


def chevron(x0, y0, n=1, ink="w", slope=.7, gap=1.3):
    def draw(x, y):
        t = y - y0 + abs(x - x0) * slope
        return (ink, 3) if any(0 < t - k * gap < .55 for k in range(n)) else None
    return field(draw)


def lozenges(step=1.1):
    """Lozengy field in white."""
    return field(lambda x, y: ("w", 3) if (math.floor((x + y * .6) / step) + math.floor((x - y * .6) / step)) % 2 else None)


def plume(c):
    c.each(lambda a, b: -1 if (a * 1.7 + b * .6) % 1 < .3 else 1 if (a * 1.7 + b * .6) % 1 > .8 else None)


b = S.box
S.helmet("p", "s")
# crested helm: a comb with a horsehair plume falling behind
b("helmet", (-.6, 32.9, -4.6), (1.2, 1.2, 9.4), ["s"])
b("helmet", (-.9, 34, -4), (1.8, 2.6, 8.4), ["w", plume])
b("helmet", (-.8, 32.6, 4.2), (1.6, 3.4, 1.4), ["w", plume])
# --- chest: a tabard-shield, pointed below
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 17.4, -2.9), (9.6, 6.6, 5.7), ["p"])
b("chest", (-4.3, 17.2, -4), (8.6, 6.4, 1.3), ["p", on("front", quarters(0, 20.4))])
b("chest", (-3.3, 15.2, -3.95), (6.6, 2.1, 1.2), ["p", on("front", field(lambda x, y: ("s", 3) if abs(x) < .14 else ("w", 3) if x < 0 else None))])
b("chest", (-2.1, 13.6, -3.9), (4.2, 1.7, 1.1), ["p", on("front", field(lambda x, y: ("s", 3) if abs(x) < .14 else ("w", 3) if x < 0 else None))])
b("chest", (-1, 12.5, -3.8), (2, 1.2, 1), ["s"])
b("chest", (-4.7, 23, -4.3), (9.4, .9, 1.6), ["s"])
b("reactor", (-1.6, 18.9, -4.7), (3.2, 3.2, .8), ["s", reactor(0, 20.5, 1.6, 5, "w", heart=.42)])
b("chest", (3, 12.6, -2.7), (1.6, 4.6, 5.4), ["w", on("left right", lozenges()), on("left right", field(lambda z, y: ("p", 2) if (math.floor((z + y * .6) / 1.1) + math.floor((z - y * .6) / 1.1)) % 2 else None))], pair=True)
b("chest", (-4.5, 11.3, -2.7), (9, 1.3, 5.4), ["s"])
b("chest", (-2.8, 23.9, -2.4), (5.6, .8, 4.9), ["s"])
# --- back: standard with a swallow-tailed banner
b("chest", (-3.6, 14.4, 2.6), (7.2, 8.6, 1.1), ["w", on("back", chevron(0, 18.4, 2, "p"))])
b("chest", (3.1, 13, 4.4), (.8, 20.6, .8), ["s"])
b("chest", (2.8, 33.4, 4.2), (1.4, 1.6, 1.2), ["w"])
b("chest", (-3.6, 27.6, 5.4), (6.8, 5, .4), ["p", on("back front", quarters(-.2, 30.1))])
b("chest", (-5.6, 32.4, 5.2), (9.6, .6, .8), ["s"])
b("chest", (-5.4, 30.6, 5.42), (2, 2, .36), ["w"])
b("chest", (-5.4, 27.6, 5.42), (2, 1.8, .36), ["p"])
b("boosters", (1.4, 11.8, 2.5), (1.8, 2.4, 1.5), ["d", on("down", "g")], pair="same")
# --- arms: shield plates on the shoulders
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.8, -2.6), (4.4, 3.3, 5.2), ["p"])
b("arm", (8.3, 20, -2.6), (.9, 4.6, 5.2), ["p", on("left", quarters(0, 22.4))])
b("arm", (8.35, 18.6, -1.7), (.8, 1.5, 3.4), ["w"])
b("arm", (8.4, 17.6, -.8), (.7, 1.1, 1.6), ["s"])
b("arm", (4.3, 24, -2.2), (4.6, .8, 4.4), ["s"])
b("arm", (4.2, 18.2, -2.4), (3.9, 2.3, 4.8), ["s"])
b("arm", (4, 13.8, -2.5), (4.3, 4.3, 5), ["w", on("front left back", field(lambda a, y: ("p", 2) if y > 16.4 else None))])
b("arm", (4.8, 13.6, -3.3), (2.8, 4.2, .9), ["p", on("front", chevron(6.2, 15.6, 1))])
b("arm", (8.2, 14, -1.3), (.7, 2.8, 2.6), ["s"])
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["s", on("front left back", field(lambda a, y: ("p", 2) if y > 13 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: parted per pale, left and right swap colours
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.2, -2.6), (4, 4.7, 5.2), ["p", on("front", chevron(2.2, 9.6, 1))], side="l")
b("leg", (.2, 7.2, -2.6), (4, 4.7, 5.2), ["w", on("front", chevron(-2.2, 9.6, 1, "p"))], side="r")
b("leg", (4, 8.4, -2), (.8, 3.6, 4), ["s"])
b("leg", (.7, 5.1, -3.1), (2.9, 2.3, 1.3), ["s"])
b("leg", (1.4, 4.2, -3), (1.5, 1.1, 1.1), ["s"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["w"], side="l")
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p"], side="r")
b("boot", (.05, 4, -2.7), (4.3, .9, 5.4), ["s"])
b("boot", (.9, 1, -3), (2.4, 2.8, .8), ["s"])
b("boot", (.4, -.4, -4.6), (3.4, 1.4, 2.4), ["s"])
b("boot", (1.6, 1.4, 2.3), (1, .8, 1.8), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.5, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 11.8, 3.2))])
