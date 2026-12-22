"""Mark XXXVIII "Igor": heavy lifter. A hump rising behind the head, the face in a silver frame, blue shells with diagonal silver bars."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_38", 'Mark XXXVIII "Golem"', 'Mark XXXVIII "Golem"', dict(p="#3d5c8f", s="#aeb6bf", k="#263654", d="#1a1e26", g="#eef8ff"), metal=("p", "s", "k", "d"), mech=True)
b = S.box
S.helmet("p", "s")
bars = lambda lo, hi: on("front left back", field(lambda a, y: ("s", 2) if lo < y < hi and (y - a * .8 + 40) % 2.4 < .9 else None))
slab = lambda x, y: max(abs(x), abs(y) * 1.5)
b("chest", (-5.2, 11.4, -3.4), (10.4, 12.4, 6.8), ["d"])
b("chest", (-5.9, 16.6, -4.6), (11.8, 6.8, 9.6), ["p", plates("back left right", ("/", [(-5.9, 19), (5.9, 19)]))])
b("chest", (.02, 19.4, -5.9), (5, 4, 1.6), ["p", plates("front", ("/", [(1.6, 23.4), (2.6, 21), (5, 20.4)]), ("+", [(2.4, 22.8), (4.8, 22.8)]))], rot=(0, -9, 0), pivot=(0, 20, -5.9), pair=True)
b("chest", (.02, 16.4, -5.6), (4.8, 3.1, 1.4), ["p", plates("front", ("s", 2, [(3.2, 19.5), (4.8, 19.5), (4.8, 18.4)]), ("/", [(1.8, 16.4), (4.8, 17.4)]))], rot=(0, -7, 0), pivot=(0, 18, -5.6), pair=True)
b("chest", (-1.9, 16.8, -6), (3.8, 2.6, .9), ["s"])
b("reactor", (-1.5, 17.1, -6.4), (3, 2, .7), ["k", reactor(0, 18.1, 1.4, 6, "s", slab, .75)])
# silver frame round the face
b("chest", (-4.6, 22.9, -6.2), (9.2, 1, 1.4), ["s", rivets("k", (0, 0), (1, 0))])
b("chest", (5.3, 22.8, -5.2), (1, 4.6, 2.2), ["s"], pair=True)
b("chest", (6.4, 22.6, -4.4), (1.2, 4, 9.6), ["p", plates("left right", ("/", [(-1, 26.6), (-1, 22.6)]))], pair=True)
# the hump
b("chest", (-6.6, 20.6, 5.2), (13.2, 8.4, 3.4), ["p", plates("back", ("/", [(2.6, 29), (2.6, 20.6)]), ("k", 2, [(3.6, 27.6), (5.6, 27.6), (5.6, 23), (3.6, 23)]))])
b("chest", (-5.4, 29, 5.4), (10.8, 2.6, 2.9), ["p", plates("back", ("/", [(0, 30.2), (5.4, 30.2)]))])
b("chest", (-4, 31.5, 5.8), (8, 1.2, 2), ["k"])
b("chest", (-1.6, 15, 8.2), (3.2, 15.4, 1.2), ["s", on("back", field(lambda x, y: ("k", 2) if y % 2 < .5 else None))])
b("chest", (2.4, 22, 8.3), (3, 5, 1), ["k", on("back", field(lambda x, y: ("d", 0) if y % 1.1 < .5 and 2.8 < abs(x) < 5 else None))], pair=True)
b("chest", (-5, 13, 4.8), (10, 7.8, 2.8), ["p", plates("back", ("/", [(0, 16.4), (5, 17.6)]))])
b("boosters", (1.8, 11.2, 5), (2.8, 2.4, 2.6), ["s", on("down", "g")], pair="same")
# belly
for k, y in enumerate((14.8, 13.2, 11.7)):
    b("chest", (.02, y, -4.6 + k * .2), (4.2 - k * .2, 1.7, 1.2), ["k", plates("front", ("+", [(0, y + 1.3), (4.2, y + 1.3)]))], rot=(0, 0, 9), pivot=(0, y, -4), pair=True)
b("chest", (3.8, 12, -4), (1.8, 5, 8), ["p", plates("front left right", ("s", 2, [(-4, 14), (6, 14), (6, 13.2), (-4, 13.2)]), mid=None)], pair=True)
b("chest", (-5.2, 10.9, -4), (10.4, 1.7, 8), ["s", plates("front", ("k", 2, [(0, 12.6), (2, 12.6), (1.4, 10.9), (0, 10.9)]))])
# arms
b("arm", (6, 9, -2.6), (5, 14, 5.2), ["d"])
b("arm", (6.1, 18.4, -4.2), (7, 5.6, 8.4), ["p", plates("left", ("/", [(-4.2, 20), (4.2, 20)]), ("s", 2, [(-2, 24), (2, 24), (1.2, 22), (-1.2, 22)])), plates("front back", ("/", [(9, 24), (9, 18.4)]), mid=None)])
b("arm", (7.2, 23.9, -3.2), (4.8, 1.2, 6.4), ["k"])
b("arm", (12.9, 19.4, -2.4), (1, 3, 4.8), ["s", rivets("k", (0, 0), (1, 0), (0, 1), (1, 1))])
b("arm", (6.6, 15.2, -3), (5, 3.4, 6), ["k", on("front left back", field(lambda a, y: -2 if y % 1.1 < .3 else None))])
for z in (-2.6, 1.2):
    b("arm", (11.4, 14.6, z), (1, 4.6, 1.4), ["s"])
b("arm", (6, 7.2, -4.2), (7.6, 8, 8.4), ["p", bars(8.6, 13.6)])
b("arm", (5.9, 14.2, -4.5), (7.9, 1.2, 9), ["s", on("front left back", field(lambda a, y: ("k", 1) if a % 1.8 < .4 else None))])
b("arm", (13.4, 8.4, -2.2), (.9, 4.6, 4.4), ["k", plates("left", ("s", 2, [(-1.4, 12.2), (1.4, 12.2), (1.4, 11), (-1.4, 11)]))])
b("arm", (7.6, 9, -4.9), (4, 4.4, 1), ["k", plates("front", ("s", 2, [(8.2, 12.8), (11, 12.8), (11, 12), (8.2, 12)]), mid=None)])
b("arm", (7.6, 8.6, 4), (4, 5, 1), ["k"])
b("hand", (6.3, 3.4, -3.6), (6.6, 4, 7.2), ["k", plates("front left back", ("s", 2, [(-4, 7.4), (14, 7.4), (14, 6.6), (-4, 6.6)]), mid=None)])
for z in (-3.4, -1.1, 1.2):
    b("hand", (10.8, .9, z), (2.2, 3.2, 2), ["s", plates("left front", ("/", [(-4, 2.4), (14, 2.4)]), mid=None)])
b("hand", (6.4, 1.2, -2.4), (2, 2.8, 4), ["s"])
b("hand", (8.4, 3, -1.4), (2.6, .7, 2.8), ["p", on("down", "g")])
# legs, short
b("leg", (.02, 4.6, -3), (4.8, 7.4, 6), ["d"])
b("leg", (.05, 7, -3.9), (5.1, 4.6, 7.8), ["p", bars(7.6, 11.2)])
b("leg", (4.9, 7.6, -2.4), (.9, 3.4, 4.8), ["k"])
b("leg", (.6, 5, -4.2), (3.9, 2.2, 1.6), ["s", plates("front", ("k", 2, [(0, 6.8), (1.1, 6.8), (1.1, 5.6), (0, 5.6)]), mid=2.55)])
b("leg", (.9, 5, 2.6), (3.2, 2.4, 1.2), ["k"])
b("boot", (.05, .9, -3.9), (5.2, 4.4, 7.8), ["p", plates("front", ("s", 2, [(1.6, 5.3), (2.6, 5.3), (2.6, 3.4)]), ("/", [(0, 2.6), (2.6, 2.6)]), mid=2.6), plates("left", ("s", 2, [(-2.6, 4.6), (-1.2, 4.6), (1.4, 1.6), (0, 1.6)]))])
b("boot", (1.2, 1.4, -4.4), (2.8, 3.2, 1), ["k", rivets("s", (0, 0), (1, 0))])
b("boot", (5.1, 1.2, -1.8), (.9, 3, 3.6), ["s"])
b("boot", (1.2, 1.4, 3.6), (2.8, 3.4, 1.1), ["k"])
b("boot", (0, -.5, -4.2), (5.4, 1.8, 8.5), ["k", on("front left back", field(lambda a, y: ("s", 2) if y > .7 else None))])
b("boot", (1.3, -.9, -1.6), (2.6, .5, 3.2), ["d", on("down", "g")])
# hydraulic lines between hump and shoulders, tool rail, chain hooks
for y in (21.4, 23, 24.6):
    b("chest", (6.4, y, 5.6), (1.2, .9, 2.2), ["s"], pair=True)
for x in (.6, 2.6, 4.4):
    b("chest", (x, 26.6, 8.4), (1, 1, .8), ["s"], pair=True)
for y in (8.4, 10.2, 12):
    b("arm", (5.5, y, -2), (.7, 1, 4), ["k"])
b("chest", (3.4, 13.6, 7.4), (1.2, 6.6, 1), ["s"], pair=True)
b("chest", (4.6, 17, -5.2), (1.2, 5.4, 1), ["k"], pair=True)
for x in (7, 9.4, 11.2):
    b("arm", (x, 24.9, -2), (1, .8, 4), ["s"])
for z in (-3.2, -.6, 2):
    b("leg", (5.6, 8, z), (.6, 2.4, 1.2), ["s"])
for x in (.5, 3.4):
    b("boot", (x, 3.4, -4.3), (1, 1.4, .8), ["s"])
b("leg", (1.4, 8.4, -4.4), (2.2, 2.4, .9), ["k"])
b("leg", (1, 7.8, 3.6), (3, 2.8, 1), ["k"])
S.points.update(hand=(9.5, 3, 0), core=(0, 18.1, -6.5), thrust=[("boot", (2.6, -.9, 0)), ("chest", (3.2, 11.2, 6.3))])
