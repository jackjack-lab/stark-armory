"""Mark XV "Sneaky": chrome and charcoal, belly of crossed tendons, small three-pointed reactor, skeletal left gauntlet lit in blue."""
import math

from suitkit import Suit, field, on, plates, reactor

S = Suit("mark_15", 'Mark XV "Velo"', 'Mark XV "Veil"', dict(p="#9aa0a8", s="#4b4e55", l="#c9cfd6", d="#1f2126", g="#bfe6ff"), metal=("p", "s", "l", "d"))
b = S.box
S.helmet("s", "p", dark="p")
spike = lambda x, y: math.hypot(x, y) * (1.25 + .38 * math.cos(3 * math.atan2(y, x) - math.pi / 2))
b("chest", (-3.9, 11.8, -2.2), (7.8, 12.1, 4.4), ["d"])
b("chest", (-4.4, 19.4, -2.7), (8.8, 4.2, 5.4), ["s", plates("front back", ("p", 2, [(2.6, 23.6), (4.4, 23.6), (4.4, 20.4)]))])
b("chest", (.4, 19.2, -3.6), (3.6, 3.7, 1.2), ["s", plates("front", ("p", 2, [(1.2, 22.8), (4, 22.8), (4, 21), (2, 20.6)]), ("+", [(.8, 19.6), (3.6, 20)]))], rot=(0, -15, 0), pivot=(.4, 20, -3.6), pair=True)
b("reactor", (-1.5, 18.8, -4.1), (3, 3, .8), ["s", reactor(0, 20.1, 1.6, 9, "l", spike, .5)])
b("chest", (-1.3, 21.6, -3.6), (2.6, 1.6, .9), ["p"])
b("chest", (2.2, 22.8, -2.6), (2, .9, 4.2), ["l"], rot=(0, 0, -13), pair=True)
# tendons: an X on the belly with a diamond at its middle
for tilt, y in ((38, 16.2), (-38, 13.6)):
    b("chest", (.7, y, -3.1), (3, 1, .8), ["p", plates("front", ("+", [(.7, y + .7), (3.7, y + .7)]))], rot=(0, 0, tilt), pivot=(1.2, y + .5, -3), pair=True)
b("chest", (-1, 14.6, -3.2), (2, 2, .9), ["l"], rot=(0, 0, 45))
b("chest", (2.6, 13.2, -2.5), (1.4, 5.8, 5), ["s", plates("left right", ("p", 2, [(-2.5, 17.4), (2.5, 16), (2.5, 15), (-2.5, 16.2)]))], pair=True)
b("chest", (-2.6, 13, -2.6), (5.2, 5.4, .5), ["s"])
b("chest", (-4, 11.4, -2.5), (8, 1.7, 5), ["s", plates("front", ("p", 2, [(1, 13.1), (4, 13.1), (4, 12.3)]))])
b("chest", (-.8, 10.9, -2.7), (1.6, 1.3, .8), ["p"])
# back: light absorbing fins
b("chest", (-3.6, 18.8, 2.4), (7.2, 4.6, .8), ["s"])
for x, h in ((.5, 6.6), (1.7, 5.4), (2.9, 4.2)):
    b("chest", (x, 22.6 - h, 2.8), (.6, h, 1.3), ["p"], pair=True)
b("chest", (-.4, 12.8, 2.2), (.8, 10, 1.4), ["d", on("back", field(lambda x, y: ("g", 2) if y % 2.4 < .3 else None))])
b("boosters", (1.2, 13.4, 2.2), (2.2, 2, .8), ["d", on("back", field(lambda x, y: ("g", 3) if abs(y - 14.4) < .25 else None))], pair="same")
# arms: smooth silver right arm; the left forearm is bare structure
b("arm", (4.1, 13.6, -1.9), (3.7, 10.4, 3.8), ["d"])
b("arm", (4, 21, -2.6), (4.5, 2.7, 5.2), ["p", plates("left", ("s", 2, [(-2.6, 22.2), (2.6, 23.2), (2.6, 21), (-2.6, 21)]))])
b("arm", (4.8, 23.4, -1.9), (3.2, .9, 3.8), ["s"])
b("arm", (5.4, 20, -2.4), (3.5, 1.4, 4.8), ["l"], rot=(0, 0, 14))
b("arm", (4.1, 17.2, -2.1), (3.7, 2.8, 4.2), ["s", plates("left", ("p", 2, [(-2, 20), (-.6, 20), (1.4, 17.2), (0, 17.2)]))])
b("arm", (4, 13.4, -2.3), (4.1, 3.8, 4.6), ["p", plates("front", ("s", 2, [(.6, 17.2), (2, 17.2), (2, 15.4)]), mid=6.05), plates("left", ("/", [(-2.3, 16), (2.3, 14.6)]))], side="r")
b("arm", (7.9, 13.8, -1.2), (.7, 3, 2.4), ["s"], side="r")
for z in (-2.3, 1.5):
    b("arm", (4.2, 13.3, z), (.8, 3.9, .8), ["l"], side="l")
    b("arm", (7.2, 13.3, z), (.8, 3.9, .8), ["l"], side="l")
b("arm", (4, 16.4, -2.5), (4.2, .8, 5), ["p"], side="l")
b("arm", (5.2, 13.4, -2.2), (1.7, 2.8, 4.4), ["d", on("front back", field(lambda x, y: ("g", 3) if abs(y - 14.8) < .3 else None))], side="l")
b("arm", (7.6, 14, -1), (.5, 2, 2), ["d", on("left", field(lambda z, y: ("g", 3) if abs(z) < .3 else None))], side="l")
b("hand", (4.1, 11.5, -1.9), (3.9, 2.1, 3.8), ["s", on("front back", field(lambda x, y: -2 if (x - 4.1) % .97 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.4, -2.3), (2.9, .8, .8), ["l"])
b("hand", (5.1, 11.1, -.9), (1.8, .5, 1.8), ["p", on("down", "g")])
# legs
b("leg", (.02, 4.6, -1.8), (3.7, 7.6, 3.6), ["d"])
b("leg", (.1, 7.4, -2.2), (3.7, 4.5, 4.4), ["s", plates("front", ("p", 2, [(-2, 12), (.4, 12), (1.9, 7.4), (.9, 7.4), (-2, 10.4)]), mid=None), plates("left", ("p", 2, [(-2.2, 11), (2.2, 9.4), (2.2, 8.2), (-2.2, 9.8)]))])
b("leg", (1.6, 8.4, -2.6), (2, 3, .7), ["p", plates("front", ("/", [(1.6, 9), (3.6, 10.6)]), mid=None)])
b("leg", (.6, 5.6, -2.5), (2.8, 1.9, .9), ["p"])
b("leg", (1.5, 6.2, -2.9), (1, 1.6, .6), ["l"])
b("leg", (.4, 5, 1.3), (3, 2.3, .7), ["s"])
b("boot", (.05, .8, -2.1), (3.8, 4.7, 4.2), ["s", plates("front", ("p", 2, [(1.2, 5.5), (2, 5.5), (2, .8), (.7, .8)]), mid=1.95), plates("left", ("p", 2, [(-1.4, 5.5), (0, 5.5), (1.4, .8), (0, .8)]))])
b("boot", (1.2, 1.6, -2.5), (1.5, 3.6, .7), ["l", plates("front", ("s", 2, [(0, 4), (.4, 4), (.4, 2.4), (0, 2.4)]), mid=1.95)])
b("boot", (3.6, 2, -.4), (.6, 3, 1.8), ["p"], rot=(0, 0, 5))
b("boot", (.7, 1.4, 1.8), (2.4, 3.4, .7), ["p"])
b("boot", (0, -.3, -3), (3.9, 1.3, 5.2), ["s"])
b("boot", (.5, -.3, -4.3), (2.9, 1, 1.5), ["l"])
b("boot", (.9, -.7, -1.2), (2.1, .5, 2.3), ["d", on("down", "g")])
S.points.update(hand=(6, 11, 0), core=(0, 20.2, -4.2), thrust=[("boot", (1.9, -.7, 0)), ("chest", (2.3, 13.6, 3))])
