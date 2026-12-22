import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_20", 'Mark XX "Viandante"', 'Mark XX "Wayfarer"', dict(p="#8a5a3a", s="#8fa37a", c="#eadfc4", d="#2f241d", g="#f7ffb8"), metal=("d",))


def scales(size, ink="p", top=99):
    """Round overlapping scales, lit on the upper rim, dark where the next row covers them."""
    def draw(a, y):
        if y > top:
            return None
        row = math.floor(y / size)
        x = (a / size + (row % 2) * .5) % 1 - .5
        t = y / size - row
        edge = .5 - math.sqrt(max(0, .25 - x * x))
        if abs(t - edge) < .13:
            return ink, 0
        return (ink, 3) if edge < t < edge + .32 else None
    return on("front back left right", field(draw))


def tank(axis_z):
    """Cylinder: light on the left of the middle, dark at the sides, cream bands."""
    def draw(c):
        for i in range(c.pw):
            u = (i + .5) / c.pw
            tone = 1 if u < .15 else 3 if u < .3 else 4 if u < .42 else 3 if u < .6 else 2 if u < .82 else 0
            for j in range(c.ph):
                c.px[j][i] = ("s", tone)
        c.each(lambda a, y: ("c", 3) if abs(y - axis_z) % 3.1 < .4 else None)
    return on("front back left right", draw)


b = S.box
S.helmet("p", "c")
# --- chest: a traveller's harness over scaled plate
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.6, -2.9), (9.6, 6.4, 5.7), ["p", scales(1.6)])
b("chest", (.2, 18.4, -3.8), (4.4, 5, 1.2), ["p", scales(1.5)], rot=(0, -8, 0), pivot=(.2, 20, -3.8), pair=True)
b("chest", (3.2, 17.4, -4.4), (1.2, 6.6, .8), ["c", on("front", field(lambda x, y: ("d", 1) if abs(y - 20.6) < .5 and abs(abs(x) - 3.8) < .35 else None))], pair=True)
b("reactor", (-1.6, 19, -4.6), (3.2, 3.2, .8), ["c", reactor(0, 20.6, 1.6, 10, "c")])
b("chest", (-2.2, 17.4, -4.3), (4.4, 1.2, .8), ["c"])
b("chest", (-3.3, 13, -3.2), (6.6, 3.8, .9), ["s", scales(1.3, "s")])
b("chest", (3, 12.8, -2.7), (1.7, 4.2, 5.4), ["p"], pair=True)
b("chest", (-4.7, 11.3, -2.9), (9.4, 1.5, 5.8), ["c", on("front", field(lambda x, y: ("d", 1) if abs(x) < .8 and abs(y - 12) < .4 else None))])
for x, w in ((-4.3, 2.2), (2, 2.4)):
    b("chest", (x, 11.5, -3.9), (w, 2, 1.2), ["p", on("front", field(lambda a, y: ("c", 3) if y > 12.9 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["s"])
# --- back: two tall tanks with valves and a bedroll between them
b("chest", (-3.2, 13.4, 2.5), (6.4, 9.6, 1.2), ["p"])
b("chest", (.9, 12.6, 3.6), (3.4, 11.6, 3.2), ["s", tank(12.9)], pair=True)
b("chest", (1.3, 12, 3.2), (2.6, 12.9, 4), ["s", tank(12.9)], pair=True)
b("chest", (2.1, 24.8, 4.7), (1, 1.2, 1), ["c"], pair=True)
b("chest", (-2.4, 25.4, 4.9), (4.8, .6, .6), ["d"])
b("chest", (-4.6, 15.2, 3.4), (9.2, 1, 3.9), ["c"])
b("chest", (-4.6, 20.4, 3.4), (9.2, 1, 3.9), ["c"])
b("boosters", (1.8, 11, 4.2), (1.7, 1.3, 1.7), ["d", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.4, -2.9), (4.9, 3.7, 5.8), ["p", scales(1.6)])
b("arm", (4.3, 23.9, -2.4), (4, .9, 4.8), ["s"])
b("arm", (4, 19.6, -3.1), (5.2, 1, 6.2), ["c"])
b("arm", (4.2, 18, -2.5), (4.2, 1.8, 5), ["s", scales(1.2, "s")])
b("arm", (4, 13.8, -2.6), (4.5, 4, 5.2), ["p", scales(1.4, top=17)])
b("arm", (3.95, 17, -2.8), (4.8, .8, 5.6), ["c"])
b("arm", (8.3, 14, -1.1), (1.2, 3, 2.2), ["s", tank(14.4)])
b("hand", (3.8, 11.4, -2.4), (4.4, 2.5, 4.8), ["d", on("front left back", field(lambda a, y: ("c", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs: a tank on each thigh
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.6), (4, 4.5, 5.2), ["p", scales(1.5)])
b("leg", (4, 6.8, -1.5), (2, 4.6, 3), ["s", tank(7.3)])
b("leg", (4.3, 6.4, -1.2), (1.4, 5.5, 2.4), ["s", tank(7.3)])
b("leg", (.02, 9.6, -2.9), (4.4, .8, 5.8), ["c"])
b("leg", (.7, 5.4, -3.1), (3, 2.1, 1.4), ["s"])
b("boot", (.05, -.3, -2.6), (4.3, 5.2, 5.3), ["p", scales(1.5, top=3.4)])
b("boot", (.02, 4, -2.8), (4.45, 1.2, 5.7), ["s"])
b("boot", (.8, 1.4, -3.1), (2.7, 2.6, .8), ["c"])
b("boot", (.3, -.4, -4.6), (3.8, 1.8, 2.2), ["s", on("front", field(lambda x, y: ("c", 2) if y < .3 else None))])
b("boot", (1.1, .4, 2.5), (2, 2.6, .8), ["c"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.6, -4.7), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.6, 11, 5))])
