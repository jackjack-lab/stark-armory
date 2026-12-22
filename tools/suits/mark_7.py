import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_7", 'Mark VII "Alveare"', 'Mark VII "Hive"', dict(p="#e0a02c", s="#5b3a22", d="#2a1d16", g="#fff0a0"), metal=("d",))


def comb(size, keep):
    """Uneven honeycomb: some cells are empty, some full of honey, some missing altogether."""
    def ink(a, b):
        row = round(b / (size * .86))
        x = a / size - (.5 if row % 2 else 0)
        col = round(x)
        dx, dy = abs(x - col) * size, abs(b - row * size * .86)
        n = (row * 7 + col * 13 + 91) % 10
        if n >= keep:
            return None
        d = max(dx, dx * .5 + dy * .86)
        if d > size * .43:
            return "s", 1
        if n % 3 == 0:
            return ("d", 1) if d > size * .24 else ("s", 2)
        return ("p", 4) if d < size * .2 and dy < size * .2 else ("p", 3) if n % 3 == 1 else None
    return field(ink)


def cells(xs, ys, r):
    """Launcher mouths: hexagons with a warhead inside."""
    def ink(a, b):
        for n, x in enumerate(xs):
            for y in ys:
                dx, dy = abs(a - x), abs(b - y - (r * .9 if n % 2 else 0))
                d = max(dy, dy * .5 + dx * .86)
                if d < r * .4:
                    return "p", 4
                if d < r * .72:
                    return "d", 0
                if d < r:
                    return "p", 2
        return None
    return field(ink)


b = S.box
S.helmet("s", "p")
# --- chest
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.4, -3), (9.8, 6.6, 5.9), ["s"])
b("chest", (.25, 18, -4), (4.5, 5.6, 1.4), ["p", on("front", comb(1.5, 5))], rot=(0, -9, 0), pivot=(.3, 20, -4), pair=True)
b("chest", (-1.9, 18.6, -4.5), (3.8, 3.6, .9), ["s"])
b("reactor", (-1.7, 18.7, -4.8), (3.4, 3.4, .6), ["s", reactor(0, 20.4, 1.7, 6, "p")])
b("chest", (-1.2, 16.6, -4), (2.4, 1.8, 1.2), ["s"])
for x, y, ink in ((-1.1, 14.8, "p"), (-3.3, 15.2, "s"), (1.1, 15.2, "s"), (-1.1, 12.9, "s"), (-3.2, 13.2, "p"), (1, 13.2, "p")):
    b("chest", (x, y, -3.3), (2.2, 1.7, .9), [ink])
    b("chest", (x + .4, y - .15, -3.45), (1.4, 2, .9), [ink])
b("chest", (3.4, 12.6, -2.6), (1.4, 5, 5.2), ["p", on("left right", comb(1.6, 5))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.4, 5.6), ["s", on("front", field(lambda x, y: ("p", 3) if abs(x) < 1 else None))])
b("chest", (-3, 23.9, -2.4), (6, .7, 5), ["s"])
# --- back: compact pack, a block of comb with two lids
b("chest", (-4, 14.6, 2.8), (8, 8.6, 2.6), ["s"])
b("chest", (-3.5, 15.4, 5), (7, 7, 1), ["p", on("back", comb(1.9, 7))])
b("chest", (-2.4, 14, 4.6), (4.8, 1.8, 1.2), ["s"])
b("chest", (4, 16, 3.2), (.8, 5.4, 1.8), ["p"], pair=True)
b("chest", (.4, 22.8, 3), (3, .9, 2.2), ["p"], rot=(10, 0, 0), pair=True)
b("boosters", (1.1, 12.9, 3), (2.4, 1.9, 2.2), ["d", on("down", "g")], pair="same")
# --- shoulders: launchers standing on the arm, seven cells each
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.4, -2.9), (4.7, 3.6, 5.8), ["p", on("left", comb(1.6, 5))])
b("arm", (5.2, 22.4, -3.6), (4.6, 4.2, 6.4), ["s", on("front", cells((6.1, 7.5, 8.9), (23.2, 24.9), .82)), on("back left", comb(1.5, 4))])
b("arm", (5, 26.2, -3.3), (5, .7, 5.8), ["p"])
b("arm", (9.6, 23.2, -2), (.6, 2.4, 3), ["p"])
b("arm", (4.2, 18.6, -2.6), (4.3, 1.8, 5.2), ["s"])
b("arm", (4, 13.6, -2.8), (4.7, 4.2, 5.6), ["p", on("left back", comb(1.5, 5)), on("front", comb(1.4, 3))])
b("arm", (4.9, 14.2, -3.3), (2.8, 2.6, .8), ["s", on("front", field(lambda x, y: ("d", 0) if y < 14.9 else None))])
b("arm", (8.5, 14.2, -1.4), (.7, 2.8, 2.8), ["s"])
b("hand", (3.8, 11.2, -2.4), (4.5, 2.5, 4.8), ["s", on("front left", field(lambda a, y: ("p", 2) if y < 11.9 else None))])
b("hand", (5.1, 10.8, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: a small launcher on each thigh
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.2, 4.5, 5.4), ["p", on("front back", comb(1.5, 4))])
b("leg", (4.1, 7.6, -2.2), (1.4, 4, 4.4), ["s", on("left", cells((-1.2, 0, 1.2), (8.6, 10), .7))])
b("leg", (4.3, 11.4, -2), (1.1, .6, 4), ["p"])
b("leg", (.6, 5.4, -3.2), (3.2, 2.2, 1.5), ["s"])
b("leg", (1.2, 5.1, -3.4), (2, 2.8, 1.5), ["s"])
b("boot", (.05, -.3, -2.6), (4.3, 5.3, 5.3), ["p", on("left back", comb(1.6, 5))])
b("boot", (.02, 4.3, -2.8), (4.45, .9, 5.7), ["s"])
b("boot", (.8, 1.2, -3.2), (2.8, 3.2, .9), ["s", on("front", field(lambda x, y: ("p", 2) if abs(y - 2.8) < .3 else None))])
b("boot", (.3, -.4, -4.7), (3.8, 1.6, 2.3), ["s"])
b("boot", (1, .8, 2.4), (2.2, 2.6, 1.1), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.8, 0), core=(0, 20.4, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 12.9, 4.1))])
