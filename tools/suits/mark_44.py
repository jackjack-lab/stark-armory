from suitkit import Suit, field, on, reactor

S = Suit("mark_44", 'Mark XLIV "Fortezza"', 'Mark XLIV "Fortress"', dict(p="#59667a", s="#b8693c", l="#7d8a9d", d="#1f242e", g="#ffb45e"), metal=("s", "d"), mech=True)


def ashlar(seed=0):
    """Dressed stone seen from afar: a few long joints and arrow slits, large quiet areas."""
    def draw(a, y):
        row = int((y + 40) // 2.6)
        if (y + 40) % 2.6 < .18 and (row + seed) % 3:
            return "d", 2
        x = (a + 40 + (row * 1.7 + seed) % 3.4) % 5.2
        return ("d", 2) if x < .18 and (row + seed) % 2 else None
    return on("front back left right", field(draw))


def slit(*spots):
    """Arrow slits, lit from inside."""
    def draw(a, y):
        for x, b in spots:
            if abs(a - x) < .16 and abs(y - b) < 1:
                return "g", 3
            if abs(a - x) < .42 and abs(y - b) < 1.3:
                return "d", 0
        return None
    return field(draw)


def door(c):
    """Copper-bound gate: vertical boards, three straps, nails."""
    def ink(x, y):
        if abs(y - 13.4) < .35 or abs(y - 15.6) < .35 or abs(y - 22.6) < .35:
            return ("s", 4) if abs(abs(x) % 1.4 - .7) < .16 and abs(y % 1 - .5) < .3 else ("s", 2)
        return ("d", 1) if abs(x) % 1.3 < .16 else None
    c.each(ink)


def merlons(bone, x0, x1, y, z0, z1, gap=2.2, axis="x", **kw):
    """Battlements along one side."""
    n = max(2, round((x1 - x0) / gap))
    w = (x1 - x0) / (2 * n - 1)
    for k in range(n):
        at = x0 + 2 * k * w
        if axis == "x":
            S.box(bone, (at, y, z0), (w, 1.5, z1 - z0), ["l"], **kw)
        else:
            S.box(bone, (z0, y, at), (z1 - z0, 1.5, w), ["l"], **kw)


b = S.box
S.helmet("p", "s")
# --- torso: gatehouse
b("chest", (-5, 11.4, -3.4), (10, 12.4, 6.8), ["d"])
b("chest", (-5.8, 16.6, -4.4), (11.6, 6.4, 8.8), ["p", ashlar(1)])
b("chest", (-5.4, 11.8, -4), (10.8, 5, 8), ["p", ashlar(2)])
b("chest", (-5.9, 16, -4.7), (11.8, .9, 9.4), ["s"])
b("chest", (3.4, 11.6, -5.6), (2.3, 11.4, 2.4), ["p", on("front", slit((4.55, 20), (4.55, 14.6), (-4.55, 20), (-4.55, 14.6)))], pair=True)
b("chest", (3.2, 23, -5.8), (2.7, .8, 2.8), ["l"], pair=True)
b("chest", (-3.4, 12, -4.8), (6.8, 11, .9), ["p", on("front", door)])
b("chest", (-3.5, 22.6, -5.4), (7, 1, 1.6), ["s"])
b("chest", (-2.6, 17.4, -5.6), (5.2, 4.8, 1.2), ["s"])
b("reactor", (-2.2, 17.6, -5.9), (4.4, 4.4, .7), ["d", reactor(0, 19.8, 2.2, 12, "s", heart=.4)])
b("chest", (-.4, 13.2, -5.3), (.8, 2.6, .8), ["s"])
b("chest", (-5.6, 11, -4.4), (11.2, 1, 8.8), ["s"])
for x in (-4.6, -1.2, 2.2):
    b("chest", (x, 9.4, -4.2), (2.4, 1.8, 1.2), ["l"])
# --- back: keep with buttresses
b("chest", (-4.4, 12.6, 4.2), (8.8, 10.6, 3), ["p", ashlar(3), on("back", slit((-2.4, 19.6), (0, 17), (2.4, 19.6)))])
b("chest", (-4.7, 23, 4), (9.4, .9, 3.6), ["s"])
merlons("chest", -4.6, 4.6, 23.9, 6.4, 7.5)
for x in (-4.9, 3.5):
    b("chest", (x, 12, 6.6), (1.4, 8, 1.6), ["l"], rot=(7, 0, 0))
b("boosters", (1.3, 10.4, 4.6), (2.6, 2.6, 2.4), ["s", on("down", "g")], pair="same")
# --- shoulder towers
b("chest", (6.8, 22.4, -2.8), (5.6, 7, 5.6), ["p", ashlar(4), on("front back left right", slit((9.6, 26), (-9.6, 26), (0, 26)))], pair="same")
b("chest", (6.5, 22.2, -3.1), (6.2, .9, 6.2), ["s"], pair="same")
b("chest", (6.4, 29.3, -3.2), (6.4, .9, 6.4), ["l"], pair="same")
for x in (6.4, 8.8, 11.2):
    for z in (-3.2, 1.6):
        b("chest", (x, 30.2, z), (1.6, 1.5, 1.6), ["l"], pair="same")
b("chest", (11.2, 30.2, -.8), (1.6, 1.5, 1.6), ["l"], pair="same")
b("chest", (8.5, 29.9, -1.1), (2.2, 1, 2.2), ["d", on("up", "g")], pair="same")
b("chest", (5, 21.4, -2), (2.6, 1.6, 4), ["d"], pair="same")
# --- arms: ramparts
b("arm", (5.2, 11, -2.6), (4.8, 11.6, 5.2), ["d"])
b("arm", (6, 18.4, -3.6), (5.8, 3.6, 7.2), ["p", ashlar(5)])
b("arm", (5.8, 17.8, -3.8), (6.2, .8, 7.6), ["s"])
b("arm", (11.8, 18.8, -1.6), (.9, 2.6, 3.2), ["l"])
b("arm", (6.2, 15.6, -2.9), (4.4, 2.4, 5.8), ["d", on("front left back", field(lambda a, y: ("s", 2) if abs(y - 16.7) < .25 else None))])
b("arm", (5.6, 8.6, -4), (6.6, 6.4, 8), ["p", ashlar(6), on("left", slit((-1.6, 11.6), (1.6, 11.6)))])
b("arm", (5.4, 14.6, -4.2), (7, .8, 8.4), ["s"])
merlons("arm", -4.2, 4.2, 15.4, 11.2, 12.4, axis="z")
b("arm", (5.4, 8.2, -4.2), (7, .9, 8.4), ["s"])
b("arm", (6.6, 9.4, -4.8), (4.4, 4.6, 1), ["l"])
b("arm", (7.6, 10.4, -6.2), (2.4, 2.4, 1.8), ["s", on("front", field(lambda x, y: ("d", 0) if (x - 8.8) ** 2 + (y - 11.6) ** 2 < .7 else None))])
b("hand", (5.6, 5.2, -3.2), (6, 3.6, 6.4), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 7 else None))])
for z in (-3.4, -1.1, 1.2):
    b("hand", (9.8, 3.6, z), (2, 3, 2), ["l"])
b("hand", (5.6, 4, -2), (2, 2.4, 3.6), ["l"])
b("hand", (7.4, 4.9, -1.3), (2.4, .7, 2.6), ["s", on("down", "g")])
# --- legs: bastions that widen towards the ground
b("leg", (.02, 4.6, -3), (4.8, 7.4, 6), ["d"])
b("leg", (.05, 7.2, -3.7), (5, 4.2, 7.4), ["p", ashlar(7)])
b("leg", (.02, 6.6, -3.9), (5.2, .8, 7.8), ["s"])
b("leg", (5, 8, -1.8), (.9, 2.8, 3.6), ["l"])
b("leg", (.6, 4.8, -4.1), (3.8, 2, 1.8), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x - 2.5) < .5 and abs(y - 5.8) < .5 else None))])
b("leg", (1, 7.8, 3.5), (3, 3, .9), ["l"])
b("boot", (.05, 1.4, -3.9), (5.2, 3.8, 7.8), ["p", ashlar(8), on("left", slit((0, 3.4)))])
b("boot", (.02, 4.3, -4.1), (5.4, .8, 8.2), ["s"])
b("boot", (.02, -.5, -4.4), (5.9, 2, 8.9), ["l"])
b("boot", (.02, 1.3, -4.6), (5.5, .5, 9.2), ["s"])
b("boot", (.3, -.4, -6.4), (4.8, 2.3, 2.4), ["p"])
b("boot", (1.6, 1.7, -5.6), (2.2, .8, 1.4), ["s"])
b("boot", (1, 1.6, 3.7), (3, 2.4, .9), ["l"])
b("boot", (1.3, -.8, -1.6), (2.6, .5, 3.2), ["d", on("down", "g")])
S.points.update(hand=(8.6, 4.9, 0), core=(0, 19.8, -6), thrust=[("boot", (2.6, -.8, 0)), ("chest", (2.6, 10.4, 5.8))])
