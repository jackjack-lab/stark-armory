"""Mark XXXIX "Gemini": the sub-orbital suit. White shells on charcoal fabric plates, gold astronaut visor, thruster yokes on the shoulders, booster pack."""
import math

from suitkit import Suit, field, on, plates, reactor

S = Suit("mark_39", 'Mark XXXIX "Razzo"', 'Mark XXXIX "Rocket"', dict(p="#e4e2dc", s="#4a4a50", y="#c08c3c", d="#222227", g="#e6f4ff"), metal=("y", "s", "d"))
b = S.box
S.helmet("p", "y")
wedge = lambda x, y: max(y * 1.1, abs(x) * .85 - y * .5)
b("chest", (-4.1, 11.8, -2.4), (8.2, 12.2, 4.8), ["d"])
b("chest", (-4.6, 18.6, -2.9), (9.2, 5.1, 5.9), ["s", on("front back left right", field(lambda a, y: -1 if (a + y) % 1 < .25 or (a - y) % 1 < .25 else None))])
# white yoke framing a dark breast
b("chest", (.3, 21.8, -3.8), (3.8, 1.4, 1.3), ["p", plates("front", ("/", [(2, 23.2), (2.4, 21.8)]))], rot=(0, 0, -8), pivot=(.3, 22, -3.6), pair=True)
b("chest", (.02, 18.8, -3.7), (3.4, 3.2, 1.1), ["s", plates("front", ("/", [(0, 19.6), (3.4, 20.8)]))], rot=(0, -10, 0), pivot=(0, 20, -3.7), pair=True)
b("chest", (3.2, 18.2, -3.5), (1.1, 4.4, 1.1), ["p"], rot=(0, 0, 9), pair=True)
b("reactor", (-1.3, 19, -4.2), (2.6, 2.3, .7), ["s", reactor(0, 20.5, 1.1, 3, "p", wedge, .6)])
# belly: dark scales curling round, white hips
for k, y in enumerate((17.2, 15.8, 14.4)):
    b("chest", (.02, y, -3.3 + k * .08), (2.9 - k * .2, 1.3, .8), ["s", plates("front", ("+", [(0, y + 1), (3, y + 1)]))], rot=(0, 0, 13), pivot=(0, y, -3), pair=True)
b("chest", (2.8, 15.2, -2.6), (1.5, 3, 5.2), ["p", plates("front left right", ("/", [(-3, 16.4), (5, 16.4)]), mid=None)], pair=True)
b("chest", (2.4, 13, -2.6), (1.6, 2.2, 5.2), ["s"], pair=True)
b("chest", (-4.2, 11.3, -2.7), (8.4, 1.8, 5.4), ["p", plates("front", ("s", 2, [(0, 13.1), (2, 13.1), (1.1, 11.3), (0, 11.3)]))])
b("chest", (-1.1, 10.7, -2.9), (2.2, 1.5, .9), ["s"])
# back: booster pack, two tanks and two bells
b("chest", (-3.7, 14.8, 2.5), (7.4, 8.6, .9), ["p", plates("back", ("s", 2, [(0, 23.4), (.6, 23.4), (.6, 14.8), (0, 14.8)]))])
b("chest", (.8, 15.6, 3.2), (2.8, 7, 2), ["p", on("back left right", field(lambda a, y: ("s", 2) if abs(y - 17) < .25 or abs(y - 21.4) < .25 else None)), on("back", field(lambda x, y: ("y", 2) if abs(abs(x) - 2.2) < .4 and 18.4 < y < 20 else None))], pair=True)
b("chest", (1.2, 22.6, 3.5), (2, 1, 1.4), ["s"], pair=True)
b("boosters", (1.1, 13.8, 3.3), (2.2, 1.9, 1.8), ["s", on("down", field(lambda x, z: ("g", 4) if math.hypot(abs(x) - 2.2, z - 4.2) < .7 else None))], pair="same")
# shoulders: yoke with two square nozzles
b("arm", (4.1, 13.6, -2.1), (4, 10.4, 4.2), ["d"])
b("arm", (4.1, 20.6, -2.9), (4.9, 2.8, 5.8), ["p", plates("left", ("s", 2, [(-1.8, 22.6), (1.8, 22.6), (1.2, 20.6), (-1.2, 20.6)]))])
b("arm", (4.4, 23.2, -3), (4.6, 1.5, 6), ["p", on("up", field(lambda x, z: ("d", 0) if 5.4 < x < 8 and .8 < abs(z) < 2.2 else ("s", 2) if 5 < x < 8.4 and .4 < abs(z) < 2.6 else None))])
b("arm", (4.8, 19.4, -2.4), (3.8, 1.4, 4.8), ["s"])
b("arm", (4.2, 17.2, -2.3), (3.9, 2.4, 4.6), ["s", on("front left back", field(lambda a, y: -2 if y % .8 < .25 else None))])
b("arm", (4, 13.3, -2.6), (4.5, 4.1, 5.2), ["p", plates("front", ("/", [(1.4, 17.4), (.8, 15.6), (1.4, 13.3)]), mid=6.25), plates("left", ("s", 2, [(-.4, 16.8), (.4, 16.8), (.4, 14.2), (-.4, 14.2)]))])
b("arm", (4.4, 17, -2.85), (3.7, .8, 5.7), ["y"])
b("arm", (8.3, 13.6, .6), (.7, 2.4, 1.4), ["s"])
b("hand", (4.1, 11.4, -2.2), (4.2, 2.1, 4.4), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.05 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.2, -2.6), (3.2, .9, .9), ["y"])
b("hand", (5.2, 11, -.9), (1.9, .5, 1.9), ["s", on("down", "g")])
# legs: dark thighs, white outer shell and long white greaves
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.3, -2.5), (4, 4.7, 5), ["s", on("front back", field(lambda a, y: -1 if (a + y) % 1 < .25 or (a - y) % 1 < .25 else None))])
b("leg", (2.6, 8, -2.8), (1.8, 3.9, 5.2), ["p", plates("left", ("/", [(-2.8, 9.8), (2.4, 9.8)]))])
b("leg", (.3, 10.4, -2.8), (2.2, 1.4, .8), ["p"], rot=(0, 0, 12))
b("leg", (.5, 5.6, -2.9), (3.3, 2, 1.1), ["p", plates("front", ("y", 2, [(0, 7), (.9, 7), (.9, 6.6), (0, 6.6)]), mid=2.15)])
b("leg", (.3, 4.9, 1.6), (3.5, 2.4, .8), ["s"])
b("boot", (.05, .9, -2.5), (4.1, 4.6, 5), ["p", plates("front", ("s", 2, [(0, 4.2), (.8, 4.2), (.8, 3.7), (0, 3.7)]), ("/", [(1.4, 5.5), (1.7, 3), (1.2, .9)]), mid=2.1), plates("left", ("s", 2, [(.8, 5.4), (2.5, 5.4), (2.5, 1.6), (1.4, 1.6)]))])
b("boot", (1.2, 1, -2.85), (1.8, 2.2, .7), ["p"])
b("boot", (3.9, 1.4, -1.4), (.7, 1.6, 2.6), ["s"])
b("boot", (.7, 1.4, 2.2), (2.8, 3.8, 1), ["p", plates("back", ("s", 2, [(0, 4.6), (.7, 4.6), (.7, 2), (0, 2)]), mid=2.1)])
b("boot", (0, -.3, -2.75), (4.2, 1.4, 5.4), ["p"])
b("boot", (.9, -.7, -1.3), (2.4, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.3, -4.3), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.2, 13.8, 4.2))])
