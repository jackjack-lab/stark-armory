"""Space Armor: the great hydro-suit of the comics. Swollen red shells, gold bellows at the joints, fuel pipes from the breast to a rocket pack."""
import math

from suitkit import Suit, field, on, plates, reactor

S = Suit("space_armor", 'Space Armor "Eclissi"', 'Space Armor "Eclipse"', dict(p="#ab2320", s="#d6a03a", l="#e9cf8d", k="#64181a", d="#2a1e1c", g="#fff4d4"), metal=("p", "s", "l"))
b = S.box
S.helmet("p", "s")
bellows = on("front left back right", field(lambda a, y: -2 if y % .9 < .28 else 1 if y % .9 > .65 else None))
b("chest", (-4.6, 11.8, -2.8), (9.2, 12.2, 5.6), ["s", bellows])
b("chest", (-5, 17.6, -3.5), (10, 6.1, 7), ["p", plates("back", ("/", [(0, 20.6), (5, 20.6)]))])
b("chest", (-4.4, 18.4, -4.9), (8.8, 4.6, 1.6), ["p", plates("front", ("/", [(2.4, 23), (3, 20.6), (2.4, 18.4)]), ("k", 2, [(3.4, 19.4), (4.4, 19.4), (4.4, 18.4), (3.4, 18.4)]))])
b("chest", (-2.1, 18.5, -5.4), (4.2, 4.2, .8), ["s"])
b("reactor", (-1.75, 18.85, -5.75), (3.5, 3.5, .8), ["l", reactor(0, 20.6, 1.7, 12, "s", heart=.6)])
b("chest", (-3, 22.9, -4), (6, 1.1, 1.4), ["s"])
b("chest", (2.6, 22.9, -3.4), (2.3, 1.4, 6), ["p"], rot=(0, 0, -8), pair=True)
# pipes over the breast, down the flank, into the pack
b("chest", (3.2, 21.4, -5.4), (1.1, 1.1, 1.8), ["l"], pair=True)
b("chest", (3.2, 16.2, -5.2), (1.1, 6, 1.1), ["l", on("front", field(lambda x, y: ("s", 1) if y % 2 < .4 else None))], pair=True)
b("chest", (3.4, 16, -4.4), (1, 1.1, 8.6), ["l"], pair=True)
b("chest", (-2.4, 12.6, -3.9), (4.8, 4.8, 1.3), ["p", plates("front", ("/", [(0, 15.4), (2.4, 15.4)]), ("s", 2, [(0, 14.6), (1.2, 14.6), (1.2, 13.4), (0, 13.4)]))])
b("chest", (-4.7, 11, -3.3), (9.4, 1.9, 6.6), ["p", plates("front", ("l", 2, [(3, 12.4), (4, 12.4), (4, 11.5), (3, 11.5)]))])
b("chest", (-1.2, 10.6, -3.5), (2.4, 1.5, .9), ["p"])
# pack: three bottles over a big bell
b("chest", (-4, 14, 3.3), (8, 9.4, 1.4), ["k"])
b("chest", (-1.3, 14.8, 4.5), (2.6, 8.8, 2.2), ["p", plates("back", ("l", 2, [(0, 21.6), (1.3, 21.6), (1.3, 21), (0, 21)]))])
b("chest", (1.7, 15.4, 4.3), (2.2, 7.4, 2.2), ["s", on("back", field(lambda x, y: ("p", 2) if 18.2 < y < 19.8 else None))], pair=True)
b("chest", (2, 22.7, 4.6), (1.6, 1, 1.6), ["l"], pair=True)
b("boosters", (.9, 12.4, 3.6), (2.6, 2.2, 2.6), ["s", on("down", field(lambda x, z: ("g", 4) if math.hypot(abs(x) - 2.2, z - 4.9) < .9 else None))], pair="same")
# arms
b("arm", (4.1, 13.6, -2.4), (4.4, 10.4, 4.8), ["s", bellows])
b("arm", (4.2, 20, -3.4), (5.4, 3.6, 6.8), ["p", plates("left", ("s", 2, [(-3.4, 20.8), (3.4, 20.8), (3.4, 20), (-3.4, 20)]), ("l", 2, [(-1, 22.8), (1, 22.8), (1, 21.8), (-1, 21.8)]))])
b("arm", (4.8, 23.4, -2.6), (4.2, 1.1, 5.2), ["p"])
b("arm", (4, 13, -3.1), (5.2, 3.6, 6.2), ["p", plates("front", ("/", [(4, 15.2), (9.2, 15.2)]), mid=None), plates("left", ("k", 2, [(-1.6, 15.8), (1.6, 15.8), (1.6, 14), (-1.6, 14)]))])
b("arm", (4.1, 16.4, -3.3), (5.3, .9, 6.6), ["l"])
b("arm", (9, 13.6, -1), (.8, 2.4, 2), ["s"])
b("hand", (4.1, 11.2, -2.5), (4.6, 2, 5), ["s", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.15 < .22 and y < 12.6 else None))])
b("hand", (4.5, 12, -2.9), (3.8, 1, .9), ["p"])
b("hand", (5.3, 10.8, -1), (2, .5, 2), ["l", on("down", "g")])
# legs
b("leg", (.02, 4.6, -2.4), (4.2, 7.6, 4.8), ["s", bellows])
b("leg", (.1, 7.4, -3), (4.5, 4.5, 6), ["p", plates("front", ("/", [(0, 9), (2.3, 9)]), ("l", 2, [(1, 11), (1.8, 11), (1.8, 10.2), (1, 10.2)]), mid=2.35)])
b("leg", (4.5, 8.2, -1.6), (.8, 3, 3.2), ["s"])
b("leg", (.6, 5.3, -3.2), (3.5, 1.9, 1.2), ["p"])
b("boot", (.05, .8, -2.9), (4.5, 4.4, 5.8), ["p", plates("front", ("/", [(1.4, 5.2), (1.4, .8)]), mid=2.3), plates("left", ("s", 2, [(-2.9, 2), (2.9, 2), (2.9, 1.2), (-2.9, 1.2)]))])
b("boot", (.02, 4.7, -3.1), (4.6, .9, 6.2), ["l"])
b("boot", (1.3, 1.4, -3.2), (2, 2.8, .7), ["s"])
b("boot", (1.2, 1.2, 2.7), (2.2, 3.4, 1.4), ["s", on("down", "g")])
b("boot", (4.4, 1.4, -1.4), (.7, 2.6, 2.8), ["p"])
b("boot", (0, -.3, -3), (4.6, 1.5, 6.1), ["p"])
b("boot", (.9, -.7, -1.4), (2.6, .5, 2.8), ["d", on("down", "g")])
b("leg", (4.5, 6, 1.4), (.7, 2.2, 1), ["l"])
for y in (13.2, 14.8):
    b("chest", (4, y, -2.2), (.9, 1, 4.4), ["p"], pair=True)
S.points.update(hand=(6.4, 10.8, 0), core=(0, 20.6, -5.8), thrust=[("boot", (2.2, -.7, 0)), ("chest", (2.2, 12.4, 4.9))])
