"""Mark XXXVII "Hammerhead": deep-sea suit. Thick sea-green shells, sealed rings at every joint, tan pressure plates, side lamps."""
import math

from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_37", 'Mark XXXVII "Palombaro"', 'Mark XXXVII "Diver"', dict(p="#3b7461", s="#c0a574", k="#234a40", d="#16241f", g="#f0fff6"), metal=("d",))
b = S.box
S.helmet("p", "s")
b("chest", (-4.6, 11.8, -2.8), (9.2, 12.2, 5.6), ["d"])
b("chest", (-5, 18, -3.4), (10, 5.7, 6.8), ["p", plates("front back", ("/", [(3.4, 23.7), (4.2, 21), (3.6, 18)]))])
b("chest", (.02, 17.6, -4.6), (4.4, 5.3, 1.6), ["p", plates("front", ("/", [(1.3, 22.8), (2.1, 20.4), (1.3, 17.6)]), ("+", [(2.4, 22.2), (4.2, 22.2)]), ("k", 2, [(3, 17.6), (4.4, 17.6), (4.4, 18.8)]))], rot=(0, -8, 0), pivot=(0, 20, -4.6), pair=True)
b("reactor", (-1.5, 18.8, -5.1), (3, 3, .7), ["p", reactor(0, 20.3, 1.45, 8, "s", heart=.6)])
b("chest", (-2.6, 22.8, -3.9), (5.2, 1.1, 1.3), ["s"])
b("chest", (2.6, 22.9, -3.4), (2.2, 1.4, 5.8), ["p"], rot=(0, 0, -8), pair=True)
# round belly: hoops
for y, w in ((15.7, 4.4), (14.2, 4.6), (12.7, 4.5)):
    b("chest", (-w, y, -3.6), (2 * w, 1.7, 7.1), ["p" if y != 14.2 else "k", plates("front left right back", ("+", [(-5, y + 1.3), (5, y + 1.3)]), mid=None)])
b("chest", (1.9, 15.2, -4), (2, 1.7, .9), ["s", on("front", field(lambda x, y: ("d", 1) if abs(y - 16) < .25 else None))], rot=(0, 0, 20), pair=True)
b("chest", (-4.5, 11.1, -3.1), (9, 1.8, 6.2), ["p", plates("front", ("k", 2, [(0, 12.9), (2, 12.9), (1.2, 11.1), (0, 11.1)]))])
b("chest", (-1.1, 10.6, -3.3), (2.2, 1.4, .9), ["p"])
# back: two ballast tanks, a propeller shroud between them
b("chest", (-4, 18, 3.2), (8, 5.2, .8), ["p"])
b("chest", (2, 14.6, 3.5), (2.2, 8, 1.9), ["s", on("back", field(lambda x, y: ("k", 2) if abs(y - 16.6) < .3 or abs(y - 20.6) < .3 else None))], pair=True)
b("chest", (-1.7, 16.6, 3.5), (3.4, 3.4, 1.4), ["k", on("back", field(lambda x, y: ("d", 0) if abs(math.hypot(x, y - 18.3) - 1.35) < .2 or math.hypot(x, y - 18.3) < 1.2 and math.cos(3 * math.atan2(y - 18.3, x)) < -.2 else ("s", 2) if math.hypot(x, y - 18.3) < 1.2 else None))])
b("boosters", (.6, 13.6, 3.1), (1.3, 1.3, 1.4), ["d", on("down", "g")], pair="same")
# arms: globes and rings
b("arm", (4.1, 13.6, -2.4), (4.4, 10.4, 4.8), ["d"])
b("arm", (4.2, 20.3, -3.2), (5.2, 3.5, 6.4), ["p", plates("left", ("/", [(-3.2, 21.4), (3.2, 21.4)]))])
b("arm", (4.8, 23.6, -2.4), (4, .9, 4.8), ["p"])
b("arm", (4.8, 19.8, -2.9), (4.2, 1, 5.8), ["s"])
b("arm", (4.2, 17.8, -2.7), (4.4, 2.2, 5.4), ["p"])
b("arm", (4.1, 17, -3), (4.8, 1, 6), ["s", on("front left back", field(lambda a, y: ("d", 1) if (a + 9) % 1.4 < .3 else None))])
b("arm", (4, 13.1, -3), (5, 4, 6), ["p", plates("front", ("k", 2, [(0, 16.6), (1.4, 16.6), (1.4, 14.2), (0, 14.2)]), mid=6.5), plates("left", ("/", [(-3, 14.6), (3, 14.6)]))])
b("arm", (8.9, 14.8, -1), (.9, 2, 2), ["s", on("left", field(lambda z, y: ("g", 3) if math.hypot(z, y - 15.8) < .55 else ("d", 0) if math.hypot(z, y - 15.8) < .8 else None))])
b("hand", (4.1, 11.3, -2.5), (4.6, 2, 5), ["k", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.15 < .22 and y < 12.6 else None))])
b("hand", (4.5, 12, -2.9), (3.8, 1, .9), ["p"])
b("hand", (5.3, 10.9, -1), (2, .5, 2), ["s", on("down", "g")])
# legs: tan plate over the knee, fins behind the shin
b("leg", (.02, 4.6, -2.4), (4.2, 7.6, 4.8), ["d"])
b("leg", (.1, 7.8, -3), (4.5, 4.1, 6), ["p", plates("left", ("/", [(-3, 10), (3, 10)]))])
b("leg", (.4, 6.4, -3.3), (3.7, 2.9, .9), ["s", plates("front", ("/", [(0, 7.4), (1.8, 8.4)]), mid=2.25)])
b("leg", (.2, 5.6, -2.8), (4.2, 1.6, 5.6), ["s"])
b("leg", (.3, 4.9, 1.9), (3.8, 1.6, .8), ["k"])
b("boot", (.05, .8, -2.9), (4.5, 4.6, 5.8), ["p", plates("front", ("k", 2, [(0, 4.8), (1.1, 4.8), (1.1, 1.8), (0, 1.8)]), mid=2.3), plates("left", ("k", 2, [(-1.2, 4.6), (1.2, 4.6), (1.2, 2), (-1.2, 2)]))])
b("boot", (.02, 4.6, -3.1), (4.6, .9, 6.2), ["k", rivets("s", (0, .5), (1, .5))])
b("boot", (1.6, 1.2, 2.7), (1.2, 4, 1.6), ["k"], rot=(-8, 0, 0))
b("boot", (4.4, 1.6, .4), (.6, 3, 2), ["s"], rot=(0, 0, -8))
b("boot", (0, -.3, -3), (4.6, 1.5, 6.1), ["p"])
b("boot", (.9, -.7, -1.4), (2.6, .5, 2.8), ["d", on("down", "g")])
for x in (5.2, 7.4):
    b("arm", (x, 24.3, -1.2), (.9, .5, 2.4), ["s"])
S.points.update(hand=(6.4, 10.9, 0), core=(0, 20.3, -5.2), thrust=[("boot", (2.2, -.7, 0)), ("chest", (1.2, 13.6, 3.8))])
