import math

from suitkit import Suit, field, on, reactor

S = Suit("war_machine_mk2", 'War Machine Mk II "Obice"', 'War Machine Mk II "Howitzer"', dict(p="#c8ab74", s="#7a5636", k="#26241f", d="#2f2a23", g="#ff7a3a"), metal=("d", "k"))


def splinter(seed=0, dark=.34):
    """Splinter camouflage: straight-edged shards; the seams between shards never line up with the plate."""
    def draw(a, b):
        u, v = a + b * .62 + seed * 1.7, b - a * .48 + seed * .9
        i, j = math.floor(u / 2.6), math.floor(v / 1.9)
        fu, fv = u / 2.6 - i, v / 1.9 - j
        n = (i * 73 + j * 151 + seed * 37 + (1 if fu + fv > 1 else 0) * 59) % 100 / 100
        return ("k", 2) if n < dark * .45 else ("s", 2) if n < dark * 1.6 else None
    return on("front back left right up", field(draw))


b = S.box
S.helmet("p", "s")
# --- chest: cast plates, sloped
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5, 17.4, -3), (10, 6.6, 6), ["p", splinter(1)])
b("chest", (-4.4, 20.4, -4.6), (8.8, 3.4, 1.7), ["p", splinter(2)], rot=(16, 0, 0))
b("chest", (-4.4, 17, -4.3), (8.8, 3.2, 1.5), ["p", splinter(3)], rot=(-14, 0, 0))
b("chest", (-2.1, 18.4, -5), (4.2, 4.2, 1.1), ["d"])
b("reactor", (-1.6, 18.9, -5.3), (3.2, 3.2, .6), ["k", reactor(0, 20.5, 1.6, 3, "p", heart=.4)])
b("chest", (-3.6, 12.6, -3.5), (7.2, 4.4, 1.2), ["p", splinter(4), on("front", field(lambda x, y: ("d", 1) if abs(y - 14.8) < .14 else None))])
b("chest", (3.4, 12.6, -2.7), (1.6, 4.6, 5.4), ["s"], pair=True)
b("chest", (-4.7, 11.3, -2.9), (9.4, 1.4, 5.8), ["k", on("front", field(lambda x, y: ("p", 2) if 2 < abs(x) < 3.6 else None))])
b("chest", (-3.2, 23.8, -2.5), (6.4, .8, 5.2), ["s"])
# --- back: rail, cradle, howitzer over the right shoulder
b("chest", (-4.2, 14.6, 2.8), (8.4, 8, 1.6), ["p", splinter(5)])
for x in (-4.2, -1.6):
    b("chest", (x, 13.6, 4.2), (.9, 14.6, 1.1), ["k"], rot=(-8, 0, 0), pivot=(x, 14, 4.6))
for y in (15.6, 19.4, 23.2):
    b("chest", (-4, y, 4 + (y - 15) * .13), (3.1, .8, .9), ["d"])
b("chest", (-4.7, 25.4, 2.6), (4.6, 3.6, 5), ["p", splinter(6)])
b("chest", (-4.9, 26.4, 7.2), (5, 1.6, 1.4), ["k"])
b("shoulder_pods", (-7.6, 26, -1), (2.7, 2.7, 7), ["d"])
b("shoulder_pods", (-7.4, 26.2, -9.4), (2.3, 2.3, 8.6), ["p", splinter(7)])
b("shoulder_pods", (-7.8, 25.8, -11.4), (3.1, 3.1, 2.2), ["k", on("front", field(lambda x, y: ("d", 0) if math.hypot(x + 6.25, y - 27.35) < .85 else None)), on("left right", field(lambda z, y: ("p", 1) if abs(z + 10.3) < .3 else None))])
b("shoulder_pods", (-7.6, 26, -7), (2.7, 2.7, 1.2), ["s"])
b("shoulder_pods", (-5.2, 26.8, .4), (1.2, 1.2, 3), ["k"])
b("chest", (1.2, 15, 4.2), (2.8, 6.6, 1.8), ["s", on("back", field(lambda x, y: ("k", 1) if (y * .7) % 1 < .16 else None))])
b("boosters", (1.4, 11.6, 2.9), (2, 2.6, 2), ["d", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2.3), (4.4, 10.6, 4.6), ["d"])
b("arm", (4, 20.4, -2.9), (5.2, 3.5, 5.8), ["p", splinter(8)])
b("arm", (4.6, 23.8, -2), (3.4, .8, 4), ["k"])
b("arm", (9, 20.8, -1.9), (.9, 2.6, 3.8), ["s"], rot=(0, 0, 7))
b("arm", (4.2, 18.2, -2.5), (4.3, 2.3, 5), ["k", on("left front back", field(lambda a, y: ("s", 2) if abs(y - 19.2) < .25 else None))])
b("arm", (4, 13.6, -2.7), (4.7, 4.6, 5.4), ["p", splinter(9)])
b("arm", (8.6, 14, -2.6), (.9, 3.8, 3), ["d", on("left", field(lambda z, y: ("p", 2) if abs((y - 14) % 1.3 - .65) < .22 and z < -.4 else None))])
b("arm", (4.8, 14, -3.4), (3, 3.6, .9), ["s"])
b("hand", (3.8, 11.3, -2.4), (4.5, 2.5, 4.8), ["s", on("front left back", field(lambda a, y: ("k", 1) if y > 13 else None))])
b("hand", (5.1, 10.9, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: buttresses that spread behind and to the side
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.1, 7.2, -2.7), (4.3, 4.7, 5.4), ["p", splinter(10)])
b("leg", (.7, 5.2, -3.2), (3, 2.2, 1.5), ["k"])
b("leg", (4.3, 7.6, -1.4), (.9, 3.2, 2.8), ["s"])
b("boot", (.05, -.3, -2.7), (4.4, 5.2, 5.5), ["p", splinter(11)])
b("boot", (.02, 4, -2.9), (4.55, 1, 5.8), ["s"])
b("boot", (4.2, .4, -.7), (.9, 4.4, 1.4), ["k"], rot=(0, 0, 17))
b("boot", (4.7, -.4, -1.4), (1.9, .8, 2.8), ["d"])
b("boot", (1.4, .4, 2.4), (1.4, 4.4, .9), ["k"], rot=(-17, 0, 0))
b("boot", (1, -.4, 2.7), (2.2, .8, 2.2), ["d"])
b("boot", (.2, -.4, -4.9), (4.1, 1.8, 2.5), ["s", on("front", field(lambda x, y: ("k", 1) if abs(x - 1.5) < .12 or abs(x - 2.9) < .12 else None))])
b("boot", (1, -.6, -1.4), (2.3, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.5, -5.4), thrust=[("boot", (2.2, -.6, 0)), ("chest", (2.4, 11.6, 3.9))])
