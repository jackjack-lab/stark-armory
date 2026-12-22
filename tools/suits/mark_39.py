from suitkit import Suit, field, on, reactor

S = Suit("mark_39", 'Mark XXXIX "Razzo"', 'Mark XXXIX "Rocket"', dict(p="#eef0f0", s="#24262b", r="#d02a26", d="#17191d", g="#ffe9b0"), metal=("d",))


def checker(a0, b0, w, h, step=.9):
    """Tracking checks: only inside one rectangle, the rest of the plate stays white."""
    def draw(a, b):
        x, y = a - a0, b - b0
        if 0 <= x < w and 0 <= y < h:
            return ("s", 2) if (int(x / step) + int(y / step)) % 2 else ("p", 3)
        return None
    return field(draw)


def booster(c):
    """Round booster skin: light at one third, dark at the far edge."""
    if c.face in ("up", "down"):
        c.fill("p")
        return
    for i in range(c.pw):
        u = (i + .5) / c.pw
        for j in range(c.ph):
            c.px[j][i] = ("p", 2 if u < .15 else 4 if u < .45 else 3 if u < .65 else 2 if u < .85 else 1)


b = S.box
S.helmet("p", "s", "s")
# --- chest: fairing
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 17.6, -2.9), (9.6, 6.4, 5.7), ["p"])
b("chest", (-4.4, 17.8, -3.8), (8.8, 5.8, 1.1), ["p", on("front", field(lambda x, y: ("r", 3) if 18 < y < 18.7 else ("s", 1) if abs(y - 22.8) < .12 else None))])
b("chest", (-1.9, 19, -4.4), (3.8, 3.8, .8), ["s"])
b("reactor", (-1.6, 19.3, -4.7), (3.2, 3.2, .6), ["p", reactor(0, 20.9, 1.6, 4, "r", heart=.5)])
b("chest", (2.4, 21, -4.2), (1.8, 1.8, .7), ["p", on("front", checker(2.4, 21, 1.8, 1.8, .6)), on("front", checker(-4.2, 21, 1.8, 1.8, .6))], pair=True)
b("chest", (-3.4, 14.8, -3.2), (6.8, 2.5, .9), ["p", on("front", field(lambda x, y: ("s", 1) if abs(x) < .12 else None))])
b("chest", (-3, 12.7, -3.1), (6, 1.9, .9), ["s"])
b("chest", (3.3, 12.6, -2.6), (1.4, 5, 5.2), ["p", on("left right", field(lambda z, y: ("r", 3) if 13.4 < y < 14 else None))], pair=True)
b("chest", (-4.5, 11.3, -2.8), (9, 1.3, 5.6), ["r", on("front", field(lambda x, y: ("p", 3) if abs(x) < .9 else None))])
b("chest", (-2.9, 23.8, -2.4), (5.8, .7, 5), ["s"])
# --- back: two boosters taller than the head
b("chest", (-1.6, 13.4, 2.6), (3.2, 9.6, 1.6), ["s", on("back", field(lambda x, y: ("r", 3) if abs(y - 18) < .3 else None))])
b("chest", (1.4, 14, 3.4), (4, 16.4, 3), ["p", booster, on("back", checker(1.4, 24.6, 4, 2.7)), on("back", checker(-5.4, 24.6, 4, 2.7)), on("back front left right", field(lambda a, y: ("r", 3) if abs(y - 23.6) < .45 else ("s", 1) if abs(y - 19) < .12 or abs(y - 29) < .12 else None))], pair=True)
b("chest", (1.9, 13.8, 2.9), (3, 16.8, 4), ["p", booster, on("back", checker(1.4, 24.6, 4, 2.7)), on("back", checker(-5.4, 24.6, 4, 2.7)), on("back front left right", field(lambda a, y: ("r", 3) if abs(y - 23.6) < .45 else ("s", 1) if abs(y - 19) < .12 or abs(y - 29) < .12 else None))], pair=True)
b("chest", (1.9, 30.4, 3.4), (3, 1.8, 3), ["r"], pair=True)
b("chest", (2.5, 32.2, 4), (1.8, 1.6, 1.8), ["r"], pair=True)
b("chest", (3.1, 33.8, 4.6), (.6, 1.4, .6), ["s"], pair=True)
for y in (15.4, 21.4):
    b("chest", (-1.6, y, 3.6), (3.2, 1, 1.4), ["s"])
b("boosters", (1.7, 11.4, 3), (3.4, 2.4, 3.6), ["s", on("down", "g")], pair="same")
b("chest", (4.9, 13.4, 6), (1.2, 3.6, .6), ["r"], pair=True)
b("chest", (3.1, 13.4, 6.8), (.6, 4, 1.8), ["r"], pair=True)
# --- arms: plain cylinders, one checked cap
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.8, -2.7), (4.5, 3.3, 5.4), ["p", on("left", checker(-1.8, 21.6, 3.6, 1.8))])
b("arm", (4.4, 24, -2.1), (3.6, .7, 4.2), ["r"])
b("arm", (4.2, 18.4, -2.4), (4.1, 2.4, 4.8), ["s"])
b("arm", (4, 13.8, -2.6), (4.4, 4.4, 5.2), ["p", on("left front back", field(lambda a, y: ("r", 3) if 17 < y < 17.6 else ("s", 1) if abs(y - 14.6) < .12 else None))])
b("arm", (8.3, 14.6, -1), (.7, 2.6, 2), ["s"])
b("arm", (4.9, 14.4, -3.1), (2.5, 2.2, .7), ["p"])
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["s", on("front left back", field(lambda a, y: ("p", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: stage by stage, four little fins on the boots
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("front left back", field(lambda a, y: ("s", 1) if abs(y - 8.2) < .12 else ("r", 3) if 11 < y < 11.5 else None))])
b("leg", (.8, 5.5, -3), (2.7, 2, 1.2), ["s"])
b("leg", (4.1, 8.8, -.8), (.6, 1.6, 1.6), ["r"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", checker(-1.8, 2.6, 3.6, 1.8)), on("front back left", field(lambda a, y: ("r", 3) if y < .5 else None))])
b("boot", (.05, 4.4, -2.7), (4.3, .8, 5.4), ["s"])
b("boot", (4, .2, -.4), (1.3, 2.6, .6), ["r"], rot=(0, 0, 8))
b("boot", (1.8, .2, 2.3), (.6, 2.6, 1.6), ["r"], rot=(-8, 0, 0))
b("boot", (.4, -.4, -4.5), (3.4, 1.7, 2.2), ["p", on("up", field(lambda x, z: ("s", 1) if z < -4 else None))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.9, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (3.4, 11.4, 4.8))])
