"""Thorbuster: made to stand against a god. Gold limbs, red bands on breast and belly, globe shoulders, Asgardian crystal in a hexagon, runes on the belt."""
import math

from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("thorbuster", 'Thorbuster "Parafulmine"', 'Thorbuster "Lightning Rod"', dict(p="#d3a03c", s="#a3231f", l="#b7bbc1", k="#5b1716", d="#2b211b", g="#e2f6ff"), metal=("p", "s", "l", "d"))
b = S.box
S.helmet("s", "p")
hexa = lambda x, y: max(abs(x), abs(x) * .5 + abs(y) * .87)
runes = field(lambda x, y: ("g", 3) if 11.7 < y < 12.7 and abs(x) > 1.6 and ((abs(x) - 1.6) % .9 < .28 or abs(y - 11.9 - ((abs(x) - 1.6) % .9)) < .16) else None)
b("chest", (-4.6, 11.8, -2.7), (9.2, 12.2, 5.4), ["d"])
b("chest", (-5, 18, -3.3), (10, 5.7, 6.6), ["s", plates("back", ("p", 2, [(0, 21.4), (5, 21.4), (5, 20.2), (0, 20.2)]))])
b("chest", (.1, 20.6, -4.6), (4.4, 2.6, 1.6), ["p", plates("front", ("/", [(2.4, 23.2), (2.8, 20.6)]), ("+", [(3, 22.8), (4.3, 22.6)]))], rot=(0, -9, 0), pivot=(0, 20, -4.6), pair=True)
b("chest", (.1, 17.6, -4.5), (4.3, 2.8, 1.5), ["s", plates("front", ("/", [(2.2, 20.4), (1.8, 17.6)]))], rot=(0, -9, 0), pivot=(0, 20, -4.5), pair=True)
b("chest", (-2, 18.4, -5), (4, 4.2, .9), ["p", on("front", rivets("l", (0, 0), (1, 0), (0, 1), (1, 1)))])
b("reactor", (-1.6, 18.9, -5.4), (3.2, 3.2, .8), ["l", reactor(0, 20.5, 1.5, 6, "l", hexa, .65)])
b("chest", (2.4, 23, -3.3), (2.4, 1.3, 5.6), ["p"], rot=(0, 0, -7), pair=True)
# belly: three broad red bands over gold
b("chest", (-4.3, 12.8, -3.2), (8.6, 4.8, 6.3), ["p"])
for y in (16.2, 14.6, 13):
    b("chest", (-3.6, y, -3.9), (7.2, 1.1, 1), ["s", on("front", rivets("p", (0, .5), (1, .5)))])
b("chest", (-1, 12.9, -4.2), (2, 4.6, .8), ["p", plates("front", ("/", [(0, 16), (1, 16)]), ("/", [(0, 14.4), (1, 14.4)]))])
b("chest", (-4.7, 11, -3.3), (9.4, 1.9, 6.6), ["k", on("front back", runes)])
b("chest", (-1.3, 10.6, -3.7), (2.6, 2.2, 1), ["p"])
# back: two conductor rods in steel collars
b("chest", (-3.8, 16.4, 3.1), (7.6, 6.8, 1), ["p", plates("back", ("/", [(0, 19.6), (3.8, 19.6)]))])
b("chest", (1.4, 15, 3.8), (1.4, 10.6, 1.4), ["l", on("back", field(lambda x, y: ("g", 3) if y > 24.4 else -2 if y % 1.6 < .35 else None))], pair=True)
b("chest", (1, 17.4, 3.7), (2.2, 1.2, 1.9), ["s"], pair=True)
b("chest", (1, 21.2, 3.7), (2.2, 1.2, 1.9), ["s"], pair=True)
b("boosters", (1.2, 12.9, 3), (1.9, 1.7, 1.6), ["d", on("down", "g")], pair="same")
# arms: globes
b("arm", (4.1, 13.6, -2.4), (4.3, 10.4, 4.8), ["d"])
b("arm", (4.2, 20.2, -3.5), (5.6, 3.2, 7), ["p", plates("left", ("s", 2, [(-3.5, 21), (3.5, 21), (3.5, 20.2), (-3.5, 20.2)]))])
b("arm", (4.4, 23, -2.9), (4.8, 1.2, 5.8), ["p"])
b("arm", (5, 24, -1.8), (3.2, .8, 3.6), ["s"])
b("arm", (9.5, 20.8, -2.2), (.9, 2.4, 4.4), ["p", on("left", field(lambda z, y: ("s", 2) if math.hypot(z, y - 22) < .8 else None))])
b("arm", (4.8, 19.4, -2.8), (4, 1.1, 5.6), ["p"])
b("arm", (4.2, 17, -2.6), (4.3, 2.6, 5.2), ["p", plates("left front", ("/", [(-3, 18.2), (9, 18.2)]), mid=None)])
b("arm", (4, 13, -3), (5, 4.2, 6), ["p", plates("front", ("/", [(4, 14.4), (9, 14.4)]), mid=None), plates("left", ("l", 2, [(-1.4, 16.2), (1.4, 16.2), (1.4, 14.8), (-1.4, 14.8)]))])
b("arm", (3.95, 15.8, -3.2), (5.2, .9, 6.4), ["s"])
b("arm", (5, 13.4, -3.6), (3, 2, .9), ["l"])
b("hand", (4.1, 11.3, -2.5), (4.6, 2, 5), ["s", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.15 < .22 and y < 12.6 else None))])
b("hand", (4.5, 12, -2.9), (3.8, 1, .9), ["l"])
b("hand", (5.3, 10.9, -1), (2, .5, 2), ["l", on("down", "g")])
# legs
b("leg", (.02, 4.6, -2.3), (4.1, 7.6, 4.6), ["d"])
b("leg", (.1, 7.2, -2.9), (4.4, 4.8, 5.8), ["p", plates("front", ("/", [(1.4, 12), (1.8, 9.4), (1.2, 7.2)]), mid=2.3), plates("left", ("s", 2, [(-.8, 12), (.8, 12), (.8, 7.2), (-.8, 7.2)]))])
b("leg", (1, 8.8, -3.3), (2.6, 2.6, .8), ["p"])
b("leg", (.5, 5.4, -3.2), (3.6, 2.1, 1.3), ["s", on("front", field(lambda x, y: ("l", 2) if hexa(abs(x) - 2.3, y - 6.5) < .7 else None))])
b("leg", (.3, 4.9, 1.8), (3.7, 2.4, .9), ["d"])
b("boot", (.05, .8, -2.8), (4.4, 4.7, 5.6), ["p", plates("front", ("/", [(0, 2.8), (2.3, 2.8)]), mid=2.25), plates("left", ("/", [(-2.8, 2.8), (2.8, 2.8)]))])
b("boot", (.02, 4.2, -3), (4.5, .9, 6), ["s"])
b("boot", (1.1, 1.2, -3.1), (2.3, 2.6, .7), ["l", plates("front", ("p", 2, [(0, 3.4), (.7, 3.4), (.7, 1.8), (0, 1.8)]), mid=2.25)])
b("boot", (4.3, 1, -1.6), (.8, 2.6, 3.2), ["s"])
b("boot", (.7, 1.2, 2.5), (3, 2.8, .9), ["p"])
b("boot", (0, -.3, -2.95), (4.5, 1.5, 5.9), ["s"])
b("boot", (.9, -.7, -1.4), (2.5, .5, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.4, 10.9, 0), core=(0, 20.5, -5.5), thrust=[("boot", (2.2, -.7, 0)), ("chest", (2.2, 12.9, 3.8))])
