"""War Machine Mk I: a Mark II rebuilt by Hammer. Slabs bolted over grey steel, belt-fed minigun on the right shoulder, missile box on the left, guns on the wrists."""
import math

from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("war_machine_mk1", 'War Machine Mk I "Corazziere"', 'War Machine Mk I "Cuirassier"', dict(p="#50545a", s="#8d9298", k="#2f3237", y="#b99146", r="#8a2a26", d="#191b1e", g="#ffd9d0"), metal=("p", "s", "k", "y", "d"))
b = S.box
S.helmet("p", "s")
b("chest", (-4.4, 11.8, -2.6), (8.8, 12.2, 5.2), ["d"])
b("chest", (-4.9, 18, -3.2), (9.8, 5.8, 6.4), ["p", on("front", rivets("s", (0, 1), (1, 1))), plates("back", ("/", [(0, 20.8), (4.9, 20.8)]))])
b("chest", (.05, 18.4, -4.4), (4.3, 4.5, 1.6), ["p", plates("front", ("/", [(2.4, 22.9), (2.4, 18.4)]), ("k", 2, [(2.8, 20), (4.3, 20), (4.3, 18.4), (2.8, 18.4)]), ("s", 2, [(3, 22.4), (4, 22.4), (4, 21.6), (3, 21.6)])), on("front", rivets("s", (1, 0)))], rot=(0, -6, 0), pivot=(0, 20, -4.4), pair=True)
b("chest", (-1.7, 18.6, -4.9), (3.4, 3.6, .8), ["k", on("front", rivets("s", (0, 0), (1, 0), (0, 1), (1, 1)))])
b("reactor", (-1.2, 19.2, -5.2), (2.4, 2.4, .7), ["k", reactor(0, 20.4, 1.15, 8, "r", heart=.55)])
b("chest", (2.4, 22.9, -3.2), (2.2, 1.2, 5.2), ["k"], rot=(0, 0, -6), pair=True)
b("chest", (-2.4, 15.2, -3.7), (4.8, 2.9, 1), ["k", plates("front", ("p", 2, [(0, 17.8), (1.8, 17.8), (1.8, 16.8), (0, 16.8)]))])
b("chest", (-2, 13, -3.6), (4, 2.1, 1), ["p", on("front", rivets("s", (0, .5), (1, .5)))])
b("chest", (2.2, 13, -3), (2.2, 4.9, 5.9), ["p", plates("front left right", ("/", [(-3, 14.6), (5, 14.6)]), ("/", [(-3, 16.4), (5, 16.4)]), mid=None)], pair=True)
b("chest", (-4.5, 11.2, -3), (9, 1.9, 6), ["k", on("front", field(lambda x, y: ("s", 2) if abs(x) > 1.6 and (abs(x) - 1.6) % 1.1 < .7 and 11.7 < y < 12.6 else None))])
b("chest", (-1.1, 10.6, -3.3), (2.2, 1.5, .9), ["p"])
# back: ammunition drum and struts of the shoulder gun
b("chest", (-4, 18.2, 3), (8, 5, 1), ["p"])
b("chest", (-3.9, 14.4, 3.2), (4.4, 5.4, 2.4), ["k", on("back", field(lambda x, y: ("y", 2) if math.hypot(x + 1.7, y - 17.1) < .6 else ("p", 2) if 1.6 < math.hypot(x + 1.7, y - 17.1) < 2 else None))])
b("chest", (1, 14.8, 3), (2.9, 4.4, 1.8), ["p", on("back", rivets("s", (0, 0), (1, 0), (0, 1), (1, 1)))])
b("chest", (-5.6, 20.4, 4), (1.6, 5.8, 1.6), ["s"])
b("chest", (4, 20.4, 4), (1.6, 5.4, 1.6), ["s"])
b("boosters", (1.3, 12.8, 3), (1.8, 1.5, 1.5), ["d", on("down", "g")], pair="same")
# minigun, right shoulder: six barrels, housing, belt
b("shoulder_pods", (-8.6, 26, 1), (3, 3, 5), ["p", plates("left right", ("/", [(3, 29), (3, 26)])), on("back", rivets("s", (0, 0), (1, 1)))])
b("shoulder_pods", (-8.3, 26.3, -2.2), (2.4, 2.4, 3.4), ["k"])
for x, y in ((-8.2, 27.1), (-7.5, 28.1), (-6.7, 27.1), (-7.5, 26.3)):
    b("shoulder_pods", (x, y, -9.6), (.8, .8, 7.6), ["s"])
b("shoulder_pods", (-8.4, 26.2, -8.8), (2.6, 2.6, .8), ["k"])
b("shoulder_pods", (-6.8, 24.6, 2.4), (1.2, 2.4, 2.8), ["k", on("front left back right", field(lambda a, y: ("y", 3) if y % .7 < .45 else ("k", 1)))])
# missile box, left shoulder
b("shoulder_pods", (5.8, 26.2, -.6), (3, 2.4, 5.2), ["p", on("front", field(lambda x, y: ("d", 0) if (x - 5.8) % 1 > .25 and (y - 26.2) % 1.1 > .3 else None)), on("left up", rivets("s", (0, 0), (1, 1)))])
# arms
b("arm", (4.1, 13.6, -2.3), (4.2, 10.4, 4.6), ["d"])
b("arm", (4.2, 20.4, -3.2), (4.9, 3.4, 6.4), ["p", plates("left", ("k", 2, [(-3.2, 21.4), (3.2, 21.4), (3.2, 20.4), (-3.2, 20.4)])), on("front back", rivets("s", (0, 1), (1, 1)))])
b("arm", (4.8, 23.7, -2.2), (3.6, .8, 4.4), ["k"])
b("arm", (4.2, 17, -2.5), (4.1, 3, 5), ["k", plates("left", ("p", 2, [(-1.6, 19.6), (1.6, 19.6), (1.6, 17.6), (-1.6, 17.6)]))])
b("arm", (4, 13.2, -2.9), (5, 4.1, 5.8), ["p", plates("front", ("/", [(4, 15.6), (9, 15.6)]), mid=None), on("left", rivets("s", (0, 0), (1, 0), (0, 1), (1, 1)))])
b("arm", (9, 13.6, -4.2), (1.1, 1.3, 6.4), ["k", on("front", "d")])
b("arm", (9, 15.4, -4.2), (1.1, 1.3, 6.4), ["k", on("front", "d")])
b("arm", (8.9, 13.4, -.6), (1.6, 3.6, 2.6), ["s"])
b("hand", (4.1, 11.3, -2.3), (4.4, 2.1, 4.6), ["k", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.1 < .22 and y < 12.6 else None))])
b("hand", (4.6, 12.1, -2.7), (3.4, .9, .9), ["p"])
b("hand", (5.2, 10.9, -1), (2, .5, 2), ["s", on("down", "g")])
# legs
b("leg", (.02, 4.6, -2.2), (4.1, 7.6, 4.4), ["d"])
b("leg", (.1, 7.2, -2.7), (4.3, 4.8, 5.4), ["p", plates("front", ("/", [(0, 9.4), (2.3, 9.4)]), ("/", [(1.4, 12), (1.4, 9.4)]), mid=2.25), plates("left", ("k", 2, [(-1.6, 11.4), (1.6, 11.4), (1.6, 8.6), (-1.6, 8.6)]))])
b("leg", (4.2, 7.8, -1.6), (1, 3.4, 3.2), ["s", on("left", field(lambda z, y: ("k", 1) if y % 1.1 < .35 else None))])
b("leg", (.5, 5.4, -3), (3.5, 2.1, 1.2), ["k", on("front", rivets("s", (0, .5), (1, .5)))])
b("leg", (.3, 4.9, 1.7), (3.6, 2.4, .9), ["k"])
b("boot", (.05, .9, -2.6), (4.3, 4.5, 5.2), ["p", plates("front", ("/", [(0, 3.2), (2.2, 3.2)]), mid=2.2), plates("left", ("/", [(-2.6, 3.2), (2.6, 3.2)]))])
b("boot", (.8, 1.2, -3), (2.8, 3.8, .8), ["k", plates("front", ("p", 2, [(0, 4.6), (1, 4.6), (1, 2.6), (0, 2.6)]), mid=2.2)])
b("boot", (4.1, 1.2, -1.4), (.7, 3.4, 2.8), ["s"])
b("boot", (.7, 1.4, 2.3), (2.9, 3.8, .9), ["p"])
b("boot", (0, -.3, -2.85), (4.4, 1.5, 5.6), ["k"])
b("boot", (.9, -.7, -1.3), (2.5, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.3, 10.9, 0), core=(0, 20.4, -5.3), thrust=[("boot", (2.2, -.7, 0)), ("chest", (2.2, 12.8, 3.7))])
