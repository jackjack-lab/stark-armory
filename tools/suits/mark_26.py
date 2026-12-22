"""Mark XXVI "Gamma": the construction suit rebuilt in green. Emerald sleeves and cuisses, black trunk, shock hammers with ringed heads."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_26", 'Mark XXVI "Diapason"', 'Mark XXVI "Tuning Fork"', dict(p="#3c7a45", s="#a9aeac", k="#34383a", e="#245230", d="#17191a", g="#f4fff2"), metal=("s", "k", "d"))
b = S.box
S.helmet("e", "p")
slot = lambda x, y: max(abs(x) * 2.6, abs(y))
b("chest", (-4.3, 11.8, -2.5), (8.6, 12.2, 5), ["d"])
b("chest", (-4.9, 18.4, -3.1), (9.8, 5.4, 6.2), ["k", plates("front back", ("p", 2, [(2.6, 23.8), (4.9, 23.8), (4.9, 21.6)]), ("/", [(4.9, 20), (3.4, 18.4)]))])
b("chest", (.2, 17.9, -4.2), (4.1, 4.8, 1.5), ["k", plates("front", ("+", [(1.4, 22.2), (4, 22)]), ("e", 2, [(2.8, 20.2), (4.3, 20.6), (4.3, 17.9), (2, 17.9)]))], rot=(0, -10, 0), pivot=(0, 20, -4.2), pair=True)
b("chest", (-.8, 17.6, -4.4), (1.6, 5, 1), ["s"])
b("reactor", (-.6, 18.5, -4.8), (1.2, 3.1, .7), ["k", reactor(0, 20.05, 1.45, 6, "s", slot, .75)])
b("chest", (2.4, 22.9, -3.1), (2.3, 1.3, 5), ["p"], rot=(0, 0, -11), pair=True)
# belly: ribs of a black accordion between green flanks
for y in (16.6, 15.4, 14.2, 13):
    b("chest", (-2.2, y, -3.5), (4.4, 1.05, 1), ["k", plates("front", ("+", [(0, y + .8), (2.2, y + .8)]))])
b("chest", (2.2, 13, -2.9), (2.2, 5, 5.7), ["e", plates("front left right", ("p", 2, [(-3, 17.8), (5, 17.8), (5, 16.6), (-3, 15.6)]), mid=None)], pair=True)
b("chest", (-4.4, 11.3, -2.9), (8.8, 1.8, 5.8), ["k", plates("front", ("p", 2, [(1.6, 13.1), (4.4, 13.1), (4.4, 11.3), (2.8, 11.3)]))])
b("chest", (-1.1, 10.7, -3.1), (2.2, 1.5, .9), ["s"])
# back: gas bottles of the compressor lying across
b("chest", (-3.8, 18.4, 2.8), (7.6, 4.9, .9), ["k"])
for y in (15, 17.4):
    b("chest", (-3.2, y, 3), (6.4, 2, 1.9), ["p", on("back up down", field(lambda x, z: ("s", 2) if 2.3 < abs(x) < 2.7 else None)), on("left right", "s")])
b("chest", (-.6, 13, 2.8), (1.2, 9.4, 2.4), ["k"])
b("boosters", (1.6, 12.8, 2.8), (1.8, 1.2, 1.4), ["d", on("down", "g")], pair="same")
# arms
b("arm", (4.1, 13.6, -2.1), (4.1, 10.4, 4.2), ["d"])
b("arm", (4.1, 20.7, -2.9), (4.8, 3.1, 5.8), ["p", plates("left", ("k", 2, [(-.7, 23.8), (.7, 23.8), (.7, 20.7), (-.7, 20.7)]))])
b("arm", (4.6, 23.7, -2.1), (3.6, .8, 4.2), ["k"])
b("arm", (4.2, 18.6, -2.4), (4.1, 1.9, 4.8), ["p"])
b("arm", (4, 16.6, -3), (5.2, 1.9, 6), ["k", rivets("s", (0, .5), (1, .5))])
b("arm", (4, 13, -3.3), (5.8, 3.5, 6.6), ["p", plates("front back", ("k", 2, [(5.4, 16.4), (8.4, 16.4), (7.6, 14.2), (6.2, 14.2)]), mid=None), plates("left", ("e", 2, [(-3.3, 14.2), (3.3, 14.2), (3.3, 13), (-3.3, 13)]))])
b("arm", (9.6, 13.6, -2), (1, 4.6, 4), ["s", on("left", field(lambda z, y: ("k", 1) if abs(z) < .8 and 14.4 < y < 17.4 else None))])
b("arm", (4.6, 13.8, -3.9), (1.2, 3.6, .9), ["s"])
b("arm", (8, 13.8, -3.9), (1.2, 3.6, .9), ["s"])
b("arm", (4.4, 12.2, -2.9), (5, 1, 5.8), ["s"])
b("hand", (4.7, 11.3, -2.5), (4.4, 1, 5), ["k"])
b("hand", (4.3, 10.4, -2.9), (5.2, 1, 5.8), ["p", on("front left back", field(lambda a, y: ("s", 2) if y > 11.1 else None))])
b("hand", (4.9, 9.9, -2.3), (4, .6, 4.6), ["d", on("down", field(lambda x, z: ("g", 3) if 1.2 < max(abs(x - 6.9), abs(z)) < 1.6 else None))])
# legs
b("leg", (.02, 4.6, -2.2), (4.1, 7.6, 4.4), ["d"])
b("leg", (.1, 7.2, -2.7), (4.3, 4.8, 5.4), ["k", plates("left", ("p", 2, [(-1.8, 12), (1.8, 12), (1.8, 8), (-1.8, 8)]))])
b("leg", (.6, 7.8, -3.2), (3.3, 4, .9), ["p", plates("front", ("e", 2, [(0, 11.2), (.9, 11.2), (.9, 8.6), (0, 8.6)]), mid=2.25)])
b("leg", (.5, 5.4, -3), (3.5, 2.1, 1.1), ["k", plates("front", ("s", 2, [(0, 7), (.5, 7), (.5, 5.8), (0, 5.8)]), mid=2.25)])
b("leg", (.3, 4.9, 1.7), (3.6, 2.4, .9), ["e"])
b("boot", (.05, .8, -2.7), (4.3, 4.7, 5.4), ["k", plates("front", ("p", 2, [(1.4, 5.5), (2.3, 5.5), (2.3, .8), (1.8, .8)]), mid=2.2), plates("left", ("p", 2, [(-2.7, 3), (2.7, 3), (2.7, 1.6), (-2.7, 1.6)]))])
b("boot", (1.1, 1.4, -3), (2.2, 3.8, .7), ["e", plates("front", ("/", [(0, 3.2), (1.1, 3.8)]), mid=2.2)])
b("boot", (4.1, 2.6, -1.4), (.8, 2.6, 2.8), ["s"], rot=(0, 0, 5))
b("boot", (.6, 1.4, 2.4), (3.1, 3.8, .9), ["p"])
b("boot", (0, -.3, -2.9), (4.4, 1.5, 5.8), ["p", on("front left back", field(lambda a, y: ("k", 1) if y < .3 else None))])
b("boot", (.9, -.7, -1.3), (2.5, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.9, 9.9, 0), core=(0, 20, -4.9), thrust=[("boot", (2.2, -.7, 0)), ("chest", (2.5, 12.8, 3.5))])
