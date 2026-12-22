"""Mark XXXV "Red Snapper": lifeboat red over bare machinery. Tall white-lit slot, cylinder forearms, a gripper on both hands."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_35", 'Mark XXXV "Polpo"', 'Mark XXXV "Octopus"', dict(p="#a8242a", s="#57585d", y="#cda257", w="#d7d9da", k="#64151b", d="#212125", g="#eef8ff"), metal=("s", "y", "w", "d"))
b = S.box
S.helmet("p", "y")
slab = lambda x, y: max(abs(x) * 1.7, abs(y))
b("chest", (-4.1, 11.8, -2.4), (8.2, 12.2, 4.8), ["d"])
b("chest", (-4.7, 19, -2.9), (9.4, 4.8, 5.8), ["p", plates("front back", ("/", [(2.6, 23.8), (3.4, 21.4), (4.7, 21)]))])
b("chest", (.4, 18.2, -4.2), (3.9, 4.8, 1.6), ["p", plates("front", ("/", [(1.6, 23), (1.6, 19.4), (.4, 18.2)]), ("+", [(2, 22.4), (4.2, 22)]), ("k", 2, [(2.6, 18.2), (4.3, 18.2), (4.3, 19.8)]))], rot=(0, -14, 0), pivot=(.4, 20, -4.2), pair=True)
b("chest", (-1.4, 17.8, -4.4), (2.8, 5, .9), ["p", plates("front", ("w", 2, [(0, 22.6), (1.2, 22.6), (1.2, 18.4), (0, 18.4)]))])
b("reactor", (-.95, 18.8, -4.75), (1.9, 3.4, .7), ["w", reactor(0, 20.5, 1.65, 10, "s", slab, .65)])
b("chest", (2.4, 22.9, -3), (2.2, 1.2, 4.8), ["p"], rot=(0, 0, -9), pair=True)
# waist: open cage of pistons round a red buckle
b("chest", (-1.5, 13.6, -3.3), (3, 4.4, 1), ["p", plates("front", ("/", [(0, 16.4), (1.5, 16.8)]), ("s", 2, [(0, 15.4), (.8, 15.4), (.5, 14), (0, 14)]))])
b("chest", (1.8, 13, -3), (.7, 5.4, .8), ["s"], rot=(0, 0, -7), pair=True)
b("chest", (2.8, 13, -2.7), (.7, 5.4, .8), ["w"], rot=(0, 0, -7), pair=True)
b("chest", (3.3, 13, -1.6), (.9, 5.8, 3.4), ["s", on("left right", field(lambda z, y: -2 if (z + 9) % .9 < .25 else None))], pair=True)
b("chest", (-4.3, 11.3, -2.8), (8.6, 1.8, 5.6), ["p", plates("front", ("s", 2, [(0, 12.6), (1.4, 12.6), (1.4, 11.9), (0, 11.9)]))])
b("chest", (-1.1, 10.7, -3), (2.2, 1.5, .9), ["k"])
# back: generator for the grippers
b("chest", (-3.8, 18.4, 2.7), (7.6, 5, .9), ["p"])
b("chest", (-2.4, 14.2, 2.6), (4.8, 6.6, 1.9), ["s", on("back", rivets("w", (0, 0), (1, 0), (0, 1), (1, 1))), plates("back", ("d", 1, [(0, 19.6), (1.4, 19.6), (1.4, 17.4), (0, 17.4)]))])
b("chest", (2.6, 14, 2.7), (.9, 7.4, 1), ["d"], rot=(0, 0, 5), pair=True)
b("boosters", (1.2, 12.8, 2.7), (1.8, 1.4, 1.5), ["d", on("down", "g")], pair="same")
# arms: gold hatch in the shoulder, perforated cylinder, red cuff
b("arm", (4.1, 13.6, -2.1), (4, 10.4, 4.2), ["d"])
b("arm", (4.1, 20.6, -3), (5, 3.1, 6), ["p", plates("left", ("y", 2, [(-1.6, 23.2), (1.6, 23.2), (1.6, 21.6), (-1.6, 21.6)])), plates("front", ("/", [(5.6, 23.7), (5.6, 20.6)]), mid=None)])
b("arm", (4.7, 23.6, -2.2), (3.6, .9, 4.4), ["p"])
b("arm", (4.4, 17.6, -1.3), (1.2, 3.2, 2.6), ["s"])
b("arm", (6.6, 17.6, -1.3), (1.2, 3.2, 2.6), ["w"])
b("arm", (4, 15.2, -2.8), (5, 3, 5.6), ["s", on("front left back", field(lambda a, y: ("d", 0) if (a + 9) % .75 < .3 and (y + .2) % .75 < .3 and y > 16 else None)), plates("front left back", ("w", 2, [(-4, 15.9), (10, 15.9), (10, 15.4), (-4, 15.4)]), mid=None)])
b("arm", (3.95, 13.2, -3), (5.2, 2.1, 6), ["p", plates("front left back", ("/", [(-4, 14.2), (10, 14.2)]), mid=None)])
b("arm", (8.8, 15.6, -1), (.8, 2, 2), ["p"])
b("hand", (4.3, 11.4, -2.4), (4.4, 2, 4.8), ["p", on("front left back", field(lambda a, y: ("k", 1) if abs(y - 12.4) < .25 else None))])
b("hand", (5.4, 10.8, -1), (2.1, .7, 2), ["s", on("down", "g")])
# grippers: three jointed white fingers hanging over each fist
for x, z in ((4.1, -2.9), (8.1, -2.9), (6.1, 2.2)):
    b("hand", (x, 10.7, z), (.8, 2.2, .8), ["w"])
    b("hand", (x + (.5 if x < 5 else -.5 if x > 8 else 0), 9.3, z + (.5 if z < 0 else -.5)), (.8, 1.6, .8), ["w", on("front left back", field(lambda a, y: ("s", 2) if y > 10.4 else None))])
# legs: wide, boxy, with hip pistons
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.3, -2.7), (4.3, 4.6, 5.4), ["p", plates("front", ("/", [(0, 9), (1.4, 9), (2.2, 9.8)]), mid=2.25), plates("left", ("s", 2, [(-1.4, 11), (1.4, 11), (1.4, 9), (-1.4, 9)]))])
b("leg", (.7, 8.8, -3.1), (3, 2.8, .8), ["p", rivets("k", (0, 0), (1, 0))])
b("leg", (.5, 5.4, -3), (3.4, 2.1, 1.2), ["s", plates("front", ("p", 2, [(0, 7.2), (1, 7.2), (1, 6), (0, 6)]), mid=2.2)])
b("leg", (4.1, 5.2, -.9), (.8, 4, 1.8), ["s"])
b("leg", (.3, 4.9, 1.7), (3.6, 2.4, .9), ["s"])
b("boot", (.05, .9, -2.6), (4.3, 4.5, 5.2), ["p", plates("front", ("k", 2, [(1.5, 5.4), (2.2, 5.4), (2.2, 2.6)]), mid=2.2), plates("left", ("/", [(-2.6, 2.4), (2.6, 2.4)]), ("s", 2, [(.2, 5), (1.8, 5), (1.8, 3.4), (.2, 3.4)]))])
b("boot", (1.1, 2.2, -3), (2.2, 3.1, .8), ["p", plates("front", ("y", 2, [(0, 4.8), (.5, 4.8), (.5, 4), (0, 4)]), mid=2.2)])
b("boot", (4.1, .8, -1.6), (.7, 1.7, 3.2), ["s"])
b("boot", (.6, 1.4, 2.3), (3.1, 3.8, .9), ["p"])
b("boot", (0, -.3, -2.85), (4.4, 1.5, 5.6), ["p"])
b("boot", (.9, -.7, -1.3), (2.5, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.4, 9.6, 0), core=(0, 20.5, -4.9), thrust=[("boot", (2.2, -.7, 0)), ("chest", (2.1, 12.8, 3.4))])
