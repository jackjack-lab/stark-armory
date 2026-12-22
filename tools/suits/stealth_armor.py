import math

from suitkit import Suit, field, on, reactor

S = Suit("stealth_armor", 'Stealth Armor "Cenere"', 'Stealth Armor "Ash"', dict(p="#6d706c", s="#2b3f36", d="#1c211f", g="#9fd6b4"))


def weave(c):
    """Coarse cloth: over and under, barely visible."""
    for j in range(c.ph):
        for i in range(c.pw):
            if (i + j) % 4 == 0 and (i // 2 + j // 2) % 2:
                ink, tone = c.px[j][i][0], c.px[j][i][1]
                c.px[j][i] = (ink, max(0, tone - 1))


def frayed(under="s", deep=1.1, seed=1):
    """Lower edge worn to threads: strands of different length over the darker layer."""
    def draw(c):
        if c.face in ("up", "down"):
            return
        n = max(1, int(deep * 4))
        for i in range(c.pw):
            v = (i * 7 + seed * 13 + (i // 3) * 5) % 11 / 11
            for j in range(max(0, c.ph - int(n * (.25 + v))), c.ph):
                c.px[j][i] = (under, 2 if i % 3 else 1)
    return draw


def seam(x0, y0, x1, y1):
    """Hand stitching."""
    n = math.hypot(x1 - x0, y1 - y0)

    def draw(a, b):
        t = ((a - x0) * (x1 - x0) + (b - y0) * (y1 - y0)) / n
        d = abs((a - x0) * (y1 - y0) - (b - y0) * (x1 - x0)) / n
        return ("d", 1) if 0 <= t <= n and d < .13 and (t * 1.6) % 1 < .6 else None
    return field(draw)


b = S.box
S.helmet("s", "p", "d")
# hood: open in front, it leaves the whole mask in sight
b("helmet", (-5.3, 32.9, -4.4), (10.6, .8, 9.8), ["p", weave])
b("helmet", (5.1, 25.4, -3.6), (.8, 7.8, 9), ["p", weave, frayed()], pair=True)
b("helmet", (-5.3, 25, 5), (10.6, 8.4, .9), ["p", weave, frayed(seed=3)])
b("helmet", (-5.6, 32.4, -5.5), (11.2, 1.5, 1.4), ["s", weave])
b("helmet", (-2, 30.6, 5.4), (4, 2.8, 2.2), ["p", weave], rot=(-24, 0, 0))
b("helmet", (-1, 30, 7.2), (2, 1.8, 1.8), ["s", weave], rot=(-36, 0, 0))
# --- chest: soft slats, wrapped like bandages
b("chest", (-4, 11.6, -2.2), (8, 12.6, 4.4), ["d"])
b("chest", (-4.5, 18, -2.7), (9, 6, 5.3), ["p", weave, frayed(seed=5)])
b("chest", (-4.7, 21.6, -3.3), (9.4, 2.4, 6.5), ["p", weave, frayed(deep=1.4, seed=2)])
b("chest", (-4, 18.2, -3.4), (3.6, 3.4, .9), ["s", weave])
b("chest", (.4, 18.2, -3.4), (3.6, 3.4, .9), ["s", weave, on("front", seam(.8, 18.6, 3.6, 21.4))])
b("reactor", (-1.2, 19.4, -3.9), (2.4, 1.2, .8), ["d", on("front", field(lambda x, y: ("g", 2) if abs(y - 20) < .22 and abs(x) < .9 else None))])
for n, (y, r) in enumerate(((16.2, 5), (14.6, -4), (13, 3))):
    b("chest", (-3.9 + n * .2, y, -2.9), (7.8 - n * .4, 1.7, 5.6), ["p" if n % 2 == 0 else "s", weave, frayed("d", .5, n)], rot=(0, 0, r))
b("chest", (-4.4, 11.2, -2.6), (8.8, 1.4, 5.2), ["s", weave])
b("leg", (2, 8.6, -3.1), (1.4, 3.2, .7), ["p", weave, frayed(seed=7)], rot=(0, 0, 6))
# --- back: short torn cloak in three layers, quiver of smoke tubes
b("chest", (-4.4, 17.4, 3), (8.8, 6, .7), ["p", weave, frayed(deep=1.8, seed=4)], rot=(-5, 0, 0), pivot=(0, 23.4, 3))
b("chest", (-3.9, 13.4, 2.9), (7.8, 6, .6), ["s", weave, frayed("d", 1.8, 6)], rot=(-5, 0, 0), pivot=(0, 23.4, 3))
b("chest", (-3.2, 10.2, 2.7), (6.4, 5, .5), ["p", weave, frayed("d", 2.4, 8)], rot=(-7, 0, 0), pivot=(0, 23.4, 3))
for x in (-2.6, -1.2, .2):
    b("chest", (x, 17.6, 4), (1.1, 6.4, 1.1), ["d", on("back up", field(lambda a, y: ("p", 2) if y > 22.6 else None))], rot=(0, 0, -24), pivot=(0, 20, 4.4))
b("chest", (-3, 19.4, 3.8), (6, 1.2, 1.7), ["s", weave], rot=(0, 0, -24), pivot=(0, 20, 4.4))
b("boosters", (1.3, 14.8, 2.1), (1.5, 1.8, .8), ["d", on("down", field(lambda x, z: ("g", 1)))], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 21.4, -2.6), (4.4, 2.8, 5.2), ["p", weave, frayed(deep=1.2, seed=9)])
b("arm", (4, 19.6, -2.4), (4.2, 2.6, 4.8), ["s", weave, frayed("d", 1, 10)])
b("arm", (4, 18.2, -2.2), (4, 1.7, 4.4), ["p", weave])
for n, y in enumerate((16.6, 15.2, 13.8)):
    b("arm", (3.95, y, -2.4 + n * .05), (4.2 - n * .1, 1.3, 4.8 - n * .1), ["p" if n != 1 else "s", weave], rot=(0, 0, (4, -3, 3)[n]))
b("arm", (5, 15.6, 2.2), (1.4, 1.6, 1.1), ["s", weave])
b("arm", (5.6, 13, 2.8), (.7, 3.4, .5), ["p", weave, frayed(seed=11)], rot=(12, 0, 0))
b("hand", (3.8, 11.4, -2.1), (4, 2.5, 4.2), ["s", weave, on("front left back", field(lambda a, y: ("d", 2) if y < 12.2 else None))])
b("hand", (5, 11.1, -1), (1.9, .6, 2), ["d", on("down", "g")])
# --- legs: wrapped shins, padded soles
b("leg", (.02, 4.6, -2), (3.9, 7.6, 4), ["d"])
b("leg", (.1, 8.4, -2.5), (4, 3.5, 5), ["p", weave, frayed(deep=1.2, seed=12)])
b("leg", (.1, 6.6, -2.3), (3.9, 2.6, 4.6), ["s", weave, frayed("d", .9, 13)])
b("leg", (4, 7.6, -1.4), (.9, 2.8, 2.6), ["p", weave])
for n, y in enumerate((4, 2.6, 1.2)):
    b("boot", (.08, y, -2.3 + n * .06), (4 - n * .08, 1.35, 4.6 - n * .1), ["p" if n % 2 == 0 else "s", weave], rot=(0, 0, (3, -3, 2)[n]))
b("boot", (.05, .2, -2.5), (4.2, 1.4, 5), ["s", weave])
b("boot", (.05, -.6, -2.8), (4.3, 1, 5.8), ["d"])
b("boot", (.3, -.55, -4.7), (3.7, 1.7, 2.4), ["p", weave])
b("boot", (1, -.75, -1.4), (2.2, .4, 2.8), ["d", on("down", field(lambda x, z: ("g", 1)))])
S.points.update(hand=(6, 11.1, 0), core=(0, 20, -4), thrust=[("boot", (2.1, -.75, 0)), ("chest", (2, 14.8, 2.5))])
