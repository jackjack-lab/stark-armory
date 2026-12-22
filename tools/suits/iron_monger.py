"""Iron Monger: Stane's prototype. Rough dark steel, exposed hydraulics on every limb, ribbed belly, stolen reactor, gatling on the right arm and rocket stacks behind."""
import math

from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("iron_monger", 'Iron Monger "Locomotiva"', 'Iron Monger "Locomotive"', dict(p="#5c6066", s="#8f9297", k="#3a3c41", y="#8f6f42", d="#1a1b1e", g="#e6f6ff"), metal=("p", "s", "k", "y", "d"), mech=True)
b = S.box
S.helmet("k", "p")
ribs = lambda step=1.1: on("front left right back", field(lambda a, y: -2 if y % step < .3 else 1 if y % step > step - .25 else None))
bolts = on("front left back", rivets("s", (0, 0), (1, 0), (0, 1), (1, 1)))
b("chest", (-5.2, 11.4, -3.4), (10.4, 12.4, 6.8), ["d"])
b("chest", (-5.9, 17, -4.8), (11.8, 6.6, 10), ["p", plates("left right back", ("/", [(-5.9, 19.6), (5.9, 19.6)]))])
# chest: flat thick doors, a deep round socket
b("chest", (1.8, 17.2, -6.2), (3.9, 6, 1.8), ["p", plates("front", ("/", [(1.8, 20.2), (5.7, 20.2)]), ("k", 2, [(2.6, 22.6), (5, 22.6), (5, 21.2), (2.6, 21.2)])), on("front", rivets("s", (0, 0), (1, 0), (1, 1)))], rot=(0, -5, 0), pivot=(1.8, 20, -5.4), pair=True)
b("chest", (-2.4, 17.4, -5.9), (4.8, 5.4, 1.4), ["k", on("front", field(lambda x, y: ("s", 2) if 2 < math.hypot(x, y - 20) < 2.4 else None))])
b("reactor", (-1.8, 18.2, -6.4), (3.6, 3.6, .8), ["s", reactor(0, 20, 1.75, 10, "y", heart=.5)])
b("chest", (-4.8, 23, -5.6), (9.6, 1.1, 3), ["k", on("front", rivets("s", (0, .5), (.5, .5), (1, .5)))])
b("chest", (5.4, 22.8, -4), (1.4, 3.2, 9), ["p", bolts], pair=True)
# belly: ribbed hose bundle between hydraulic rams
b("chest", (-2.4, 11.8, -4.6), (4.8, 5.4, 1.6), ["k", ribs()])
b("chest", (2.7, 12, -4.7), (1.1, 5.2, 1.1), ["s", on("front", field(lambda x, y: ("k", 1) if y < 14.2 else None))], pair=True)
b("chest", (4, 11.8, -3.9), (1.7, 5.4, 7.8), ["p", plates("front left right", ("/", [(-4, 14.4), (6, 14.4)]), mid=None)], pair=True)
b("chest", (-5.3, 10.8, -4.1), (10.6, 1.8, 8.2), ["p", on("front", rivets("s", (0, .5), (1, .5)))])
b("chest", (-1.5, 10.5, -4.6), (3, 1.9, 1.2), ["k"])
# back: boiler, rocket stacks
b("chest", (-4.6, 13.4, 5), (9.2, 9.8, 2), ["p", bolts, plates("back", ("/", [(0, 18), (4.6, 18)]))])
b("chest", (-2, 14.4, 6.8), (4, 7.8, 1.6), ["k", ribs(1.3)])
b("chest", (2.8, 17, 6.6), (1.9, 9.4, 2), ["s", on("up", "d"), on("back", field(lambda x, y: ("k", 1) if abs(y - 24.6) < .4 or abs(y - 19) < .3 else None))], pair=True)
b("chest", (2.8, 13.6, 6.8), (1.7, 2.8, 1.4), ["y"], pair=True)
b("boosters", (1.6, 11, 4.9), (2.8, 2.6, 2.6), ["k", on("down", field(lambda x, z: ("g", 4) if math.hypot(abs(x) - 3, z - 6.2) < 1 else None))], pair="same")
# arms
b("arm", (6, 9, -2.6), (5, 14, 5.2), ["d"])
b("arm", (6.1, 19, -4.4), (7, 4.8, 8.8), ["p", bolts, plates("left", ("/", [(0, 23.8), (0, 19)]))])
b("arm", (6.8, 23.7, -3.4), (5.4, 1.2, 6.8), ["k"])
b("arm", (13, 19.8, -2.2), (.9, 3, 4.4), ["y"])
b("arm", (7, 14.8, -1.8), (3.6, 4.4, 3.6), ["k", ribs()])
for x, z in ((6.2, -3.2), (10.4, -3.2), (6.2, 2), (10.4, 2)):
    b("arm", (x, 14.4, z), (1.2, 4.8, 1.2), ["s", on("front left back right", field(lambda a, y: ("k", 1) if y < 16.4 else None))])
b("arm", (6, 7, -4.3), (7.4, 7.6, 8.6), ["p", plates("front left back", ("/", [(-5, 11), (14, 11)]), mid=None), bolts])
b("arm", (5.9, 13.6, -4.6), (7.7, 1.2, 9.2), ["k"])
b("arm", (7.4, 7.8, 4.1), (4.4, 5.6, 1.2), ["k", ribs(1.4)])
# left: grille and shield; right: gatling
b("arm", (13.2, 7.6, -3), (1, 6, 6), ["k", on("left", field(lambda z, y: ("s", 2) if z % 1.2 < .4 else None))], side="l")
b("arm", (7.6, 8, -4.9), (4, 4.6, 1), ["k", on("front", rivets("y", (0, 0), (1, 1)))], side="l")
b("arm", (13.1, 8, -1.4), (2.6, 4, 5), ["k"], side="r")
for y, x in ((8.5, 13.4), (10.4, 13.4), (8.5, 14.6), (10.4, 14.6)):
    b("arm", (x, y, -7.4), (.9, .9, 6.2), ["s", on("front", "d")], side="r")
b("arm", (13.2, 8.2, -6.6), (2.5, 3.4, .8), ["y"], side="r")
b("hand", (6.2, 3.2, -3.7), (6.6, 4, 7.4), ["k", on("front back", rivets("s", (0, 1), (1, 1)))])
for z in (-3.5, -1.15, 1.2):
    b("hand", (10.7, .6, z), (2.2, 3.4, 2), ["p", plates("left front", ("/", [(-4, 2.2), (14, 2.2)]), mid=None)])
b("hand", (6.3, .8, -2.3), (2, 3, 3.8), ["p"])
b("hand", (8.3, 2.8, -1.4), (2.6, .7, 2.8), ["y", on("down", "g")])
# legs: rams beside the thigh, spats over the feet
b("leg", (.02, 4.6, -3), (4.8, 7.4, 6), ["d"])
b("leg", (.05, 7.4, -3.8), (5, 4.3, 7.6), ["p", plates("front", ("/", [(0, 9.4), (2.5, 9.4)]), mid=2.55), bolts])
b("leg", (5, 5.6, -2.4), (1, 5.4, 1.2), ["s"])
b("leg", (5, 5.6, 1.2), (1, 5.4, 1.2), ["s"])
b("leg", (1, 9.4, -4.3), (3, 2, .9), ["k"])
b("leg", (.8, 4.8, -4.2), (3.4, 2.4, 1.6), ["k", on("front", field(lambda x, y: ("s", 2) if .5 < math.hypot(abs(x) - 2.5, y - 6) < .9 else None))])
b("leg", (1, 4.9, 2.6), (3, 2.4, 1.3), ["k", ribs()])
b("boot", (.05, 1.2, -3.8), (5.1, 4, 7.6), ["p", bolts, plates("left", ("k", 2, [(-1.8, 4.6), (1.8, 4.6), (1.8, 2.6), (-1.8, 2.6)]))])
b("boot", (1, 1.4, -4.3), (3.2, 3, 1), ["k", on("front", field(lambda x, y: ("s", 2) if y % 1 < .35 else None))])
b("boot", (5, 1, -1.8), (1, 2.6, 3.6), ["y"])
b("boot", (1.1, 1.4, 3.5), (3, 3.2, 1.2), ["k"])
b("boot", (0, -.5, -4.2), (5.4, 2, 8.4), ["k", on("front left back", rivets("s", (0, .5), (1, .5)))])
b("boot", (1.3, -.9, -1.6), (2.6, .5, 3.2), ["d", on("down", "g")])
# extra plumbing: knuckle guards, hoses, tread plates, gauges
for z in (-3.3, -.95, 1.4):
    b("hand", (12.6, 3.4, z), (.9, 1.6, 1.6), ["s"])
for y in (19.6, 21.6):
    b("arm", (12.9, y, -4), (.8, 1.2, 1.4), ["s"])
for z in (-3, 1.8):
    b("arm", (7.4, 24.8, z), (3.8, .8, 1.2), ["p"])
for y in (13, 15.4):
    b("chest", (5.5, y, -2.4), (.6, 1.4, 4.4), ["s"], pair=True)
for x in (.8, 3.4):
    b("boot", (x, 4.6, -4.2), (1, 1, .8), ["s"])
b("chest", (2.4, 14.6, 6.8), (.8, 7, .9), ["y"], pair=True)
b("leg", (1.6, 7.8, 3.6), (2, 3.2, .9), ["k"])
b("chest", (-1.2, 23.6, -6), (2.4, .8, 1), ["y"])
S.points.update(hand=(9.4, 2.8, 0), core=(0, 20, -6.5), thrust=[("boot", (2.6, -.9, 0)), ("chest", (3, 11, 6.2))])
