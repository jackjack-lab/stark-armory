from suitkit import Suit, field, on, reactor

S = Suit("mark_38", 'Mark XXXVIII "Golem"', 'Mark XXXVIII "Golem"', dict(p="#a86a48", s="#6d6f73", l="#c99770", d="#2f2623", g="#ffc861"), metal=("s",), mech=True)


def bricks(long=2.6, high=1.3, seed=0, miss=2):
    """Interlocking bricks: rows out of step, a few bricks of another clay, some joints filled."""
    def draw(a, y):
        row = int((y + 40) // high)
        x = (a + 40 + (row % 2) * long / 2) / long
        n = (int(x) * 31 + row * 17 + seed) % 9
        if (y + 40) % high < .2 or (x - int(x)) * long < .2:
            return None if n < miss else ("d", 1)
        t = 1 if (y + 40) % high > high - .24 else 0
        return ("l", 2 + t) if n == 4 else ("p", 1 + t) if n == 7 else t or None
    return on("front back left right", field(draw))


def strap(c):
    """Iron strap with square nails."""
    if c.face not in ("up", "down"):
        for i in range(1, c.w, 4):
            c.set(i, c.h // 2, "s", 4)
            c.set(i, min(c.h - 1, c.h // 2 + 1), "d", 1)


b = S.box
S.helmet("p", "s")
# --- torso: a tower of brick with the head sunk in it
b("chest", (-5.2, 11.4, -3.4), (10.4, 12.4, 6.8), ["d"])
b("chest", (-5.9, 17.6, -5), (11.8, 5, 10), ["p", bricks(seed=1)])
b("chest", (-5.6, 14.6, -4.4), (11.2, 3.2, 8.8), ["p", bricks(seed=5)])
b("chest", (-5.3, 12, -3.9), (10.6, 2.8, 7.8), ["p", bricks(seed=8)])
b("chest", (-6, 17, -5.2), (12, .9, 10.4), ["s", strap])
b("chest", (-5.4, 11.2, -4.1), (10.8, 1.1, 8.2), ["s", strap])
for x, y, w in ((-5.7, 19, 2.8), (-5.5, 20.6, 2.6), (2.9, 18.6, 2.6), (2.8, 20.2, 2.9), (-5, 15.2, 2.8), (2, 15.4, 3), (-1.4, 12.6, 2.8), (-5.2, 12.9, 2.4)):
    b("chest", (x, y, -5.6 if y > 17 else -4.9 if y > 14.5 else -4.4), (w, 1.4, 1.2), ["l" if int(w * 10) % 4 == 0 else "p"])
b("chest", (-2.6, 17.9, -5.9), (5.2, 4.7, 1.4), ["s"])
b("reactor", (-2.1, 18.1, -6.2), (4.2, 4.2, .7), ["s", reactor(0, 20.2, 2.1, 8, "l", lambda x, y: max(abs(x), abs(y), (abs(x) + abs(y)) * .74), heart=.5)])
for x in (-2.5, 1.7):
    for y in (17.95, 21.8):
        b("chest", (x, y, -6.2), (.8, .8, .6), ["l"])
# parapet around the head, behind and at the sides, low in front
b("chest", (-6.4, 22.4, 5.2), (12.8, 6, 2.2), ["p", bricks(seed=11)])
b("chest", (-6.6, 28, 5), (13.2, 1, 2.6), ["s", strap])
b("chest", (6.4, 22.4, -4.6), (1.8, 2.6, 10), ["p", bricks(seed=13)], pair=True)
b("chest", (6.3, 24.8, -4.8), (2, .9, 11), ["s", strap], pair=True)
for x in (-6.2, -3.4, -.8, 1.8, 4.6):
    b("chest", (x, 29, 5.2), (1.6, 1.3, 2.2), ["l" if x in (-3.4, 4.6) else "p"])
# --- back: kiln and flues
b("chest", (-4.6, 13, 4.8), (9.2, 8.6, 2.6), ["p", bricks(seed=17)])
b("chest", (-3.2, 14, 7), (6.4, 5.6, 1), ["s"])
b("chest", (-2.4, 14.8, 7.6), (4.8, 3.8, .8), ["d", on("back", field(lambda x, y: ("g", 2) if (y * 1.2) % 1 < .4 and abs(x) < 2 else None))])
b("chest", (4.4, 14.4, 5), (1.8, 6.6, 1.8), ["s"], pair=True)
b("boosters", (1.4, 10.8, 5), (2.8, 2.4, 2.6), ["s", on("down", "g")], pair="same")
# --- arms down to the ground
b("arm", (5 + .8.2, 9, -2.6), (5, 14, 5.2), ["d"])
b("arm", (5 + .8.3, 18.6, -4), (6.8, 5.2, 8), ["p", bricks(seed=19)])
b("arm", (5 + .8.1, 18, -4.2), (7.2, .9, 8.4), ["s", strap])
b("arm", (6 + .8.4, 23.7, -3), (5, 1.1, 6), ["l"])
b("arm", (12 + .8, 19.6, -2.4), (1, 3.2, 4.8), ["p"])
b("arm", (12 + .8.8, 20.4, -1.1), (.8, 1.6, 2.2), ["s"])
b("arm", (5 + .8.8, 14.6, -3), (5, 3.6, 6), ["p", bricks(2, 1.2, 23)])
b("arm", (10 + .8.6, 15, -1.4), (1, 2.6, 2.8), ["l"])
b("arm", (5 + .8.3, 7, -4), (7, 7.8, 8), ["p", bricks(seed=29)])
b("arm", (5 + .8.1, 13.9, -4.2), (7.4, 1.1, 8.4), ["s", strap])
b("arm", (5 + .8.1, 6.6, -4.2), (7.4, 1, 8.4), ["s", strap])
for y, z in ((8.2, -2.8), (10.4, -.4), (12, 1.4)):
    b("arm", (12 + .8.2, y, z), (.9, 1.3, 2.4), ["l" if y == 10.4 else "p"])
for x, y in ((6, 11.6), (8.6, 9.8), (6.8, 8.2)):
    b("arm", (x + .8, y, -4.7), (2.4, 1.3, 1.2), ["p" if x != 8.6 else "l"])
    b("arm", (x + .8 + .4, y + .3, 3.6), (2.4, 1.3, 1), ["p"])
b("hand", (5 + .8.6, 2.6, -3.6), (6.4, 4.4, 7.2), ["p", bricks(2.4, 1.3, 31)])
b("hand", (5 + .8.4, 4.9, -3.8), (6.8, .8, 7.6), ["s"])
for z in (-3.4, -1.1, 1.2):
    b("hand", (10 + .8, .3, z), (2.2, 3, 2), ["l"])
b("hand", (5 + .8.6, .5, -2.6), (2.2, 2.8, 4), ["p"])
b("hand", (7 + .8.4, 2.2, -1.4), (2.6, .7, 2.8), ["s", on("down", "g")])
# --- legs: short pillars
b("leg", (.02, 4.6, -3), (4.8, 7.4, 6), ["d"])
b("leg", (.05, 7.4, -3.8), (5, 4, 7.6), ["p", bricks(2.2, 1.3, 37)])
b("leg", (.02, 6.6, -4), (5.2, .9, 8), ["s", strap])
b("leg", (.8, 8.4, -4.4), (2.2, 1.3, 1), ["l"])
b("leg", (2.4, 10, -4.4), (2.2, 1.3, 1), ["p"])
b("leg", (.6, 4.8, -4), (3.8, 2, 1.6), ["s"])
b("leg", (1, 8, 3.6), (3, 2.6, 1), ["p"])
b("boot", (.05, 1, -3.8), (5.1, 4.2, 7.6), ["p", bricks(2.2, 1.3, 41)])
b("boot", (.02, 4.3, -4), (5.3, .9, 8), ["s", strap])
b("boot", (.02, -.5, -4.2), (5.5, 1.8, 8.8), ["s", on("front left back", field(lambda a, y: ("d", 1) if abs(y - .5) < .15 else None))])
b("boot", (.2, -.4, -6.2), (2.4, 2.4, 2.8), ["p"])
b("boot", (2.8, -.4, -6.2), (2.4, 2.4, 2.8), ["l"])
b("boot", (5, 1.8, -1.6), (.9, 2.2, 3.2), ["p"])
b("boot", (1.2, 1.6, 3.6), (2.8, 2.4, 1), ["l"])
b("boot", (1.3, -.8, -1.6), (2.6, .5, 3.2), ["d", on("down", "g")])
S.points.update(hand=(9.5, 2.2, 0), core=(0, 20.2, -6.3), thrust=[("boot", (2.6, -.8, 0)), ("chest", (2.8, 10.8, 6.3))])
