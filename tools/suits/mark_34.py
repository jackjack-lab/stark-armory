"""Mark XXXIV "Southpaw": disaster-rescue prototype. Open black frame over silver ribs, tall squared shoulder pads, one folding claw on the left hand."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_34", 'Mark XXXIV "Granchio"', 'Mark XXXIV "Crab"', dict(p="#39343a", s="#c3c1bd", r="#7a2322", m="#66616a", d="#1a181b", g="#f6faff"), metal=("p", "s", "d"))
b = S.box
S.helmet("p", "s")
b("chest", (-4, 11.8, -2.3), (8, 12.2, 4.6), ["d"])
b("chest", (-4.5, 19.2, -2.8), (9, 4.5, 5.6), ["p", plates("front back", ("/", [(2.2, 23.7), (4.5, 21.2)]))])
b("chest", (.02, 19, -3.8), (3.7, 3.8, 1.3), ["p", plates("front", ("s", 2, [(2.2, 22.6), (3.7, 22.6), (3.7, 21.8), (2.6, 21.4)]), ("/", [(1.6, 22.8), (1.6, 19)]))], rot=(0, -12, 0), pivot=(0, 20, -3.8), pair=True)
b("reactor", (-1.3, 19.3, -4.4), (2.6, 2.6, .7), ["p", reactor(0, 20.6, 1.25, 8, "s", heart=.55)])
# bare ribs curving to a spine at the front
b("chest", (-.7, 12.9, -3.3), (1.4, 6, .9), ["p", on("front", field(lambda x, y: -2 if y % 1.2 < .25 else None))])
for k, y in enumerate((17.4, 16, 14.6, 13.2)):
    b("chest", (.7, y, -3.1), (3 - k * .15, .9, .8), ["m"], rot=(0, 0, 14), pivot=(.7, y, -3), pair=True)
    b("chest", (3.3 - k * .1, y + .8, -2.6), (.8, .7, 5.2), ["m"], pair=True)
b("chest", (-4.1, 11.3, -2.7), (8.2, 1.6, 5.4), ["p", plates("front", ("s", 2, [(0, 12.9), (1, 12.9), (.6, 11.3), (0, 11.3)]))])
b("chest", (-1, 10.7, -2.9), (2, 1.5, .9), ["p"])
# back: rescue winch and spine
b("chest", (-3.6, 18.6, 2.5), (7.2, 4.8, .9), ["p"])
b("chest", (-2, 15.2, 2.5), (4, 2.6, 2.2), ["s", on("back", field(lambda x, y: ("d", 1) if x % .7 < .3 and abs(x) < 1.6 else None)), on("left right", "p")])
b("chest", (-.6, 12.9, 2.3), (1.2, 9.8, 1.2), ["p"])
b("chest", (2.4, 13.4, 2.3), (.9, 8.6, .9), ["s"], pair=True)
b("boosters", (1.3, 19.2, 3.2), (1.8, 2.2, .9), ["d", on("down back", field(lambda x, y: ("g", 3) if abs(abs(x) - 2.2) < .35 else None))], pair="same")
# shoulders: a frame with a window
b("arm", (4.1, 13.6, -2), (3.8, 10.4, 4), ["d"])
b("arm", (4.2, 21, -2.6), (4, 2.4, 5.2), ["d"])
b("arm", (4.2, 23.2, -3.2), (5.4, 1, 6.4), ["p", plates("up", ("s", 2, [(6, -1.8), (8.4, -1.8), (8.4, 1.8), (6, 1.8)]), mid=None)])
b("arm", (8.6, 20.6, -3.2), (1, 2.8, 1.6), ["p"])
b("arm", (8.6, 20.6, 1.6), (1, 2.8, 1.6), ["p"])
b("arm", (8.3, 21.4, -1.5), (.9, 1.2, 3), ["r"])
b("arm", (4.4, 20, -2.7), (4.8, 1.1, 5.4), ["p"])
b("arm", (4.4, 17, -1), (2, 3.2, 2), ["s", on("front left back", field(lambda a, y: -2 if y % .8 < .25 else None))])
b("arm", (6.8, 17, -1.6), (1, 3.2, 3.2), ["p"])
b("arm", (4, 13.4, -2.4), (4.2, 3.9, 4.8), ["p", plates("front", ("s", 2, [(.8, 17.2), (1.6, 17.2), (1.6, 14)]), mid=6.1), plates("left", ("/", [(-2.4, 15.4), (2.4, 15.4)]))])
b("arm", (8, 13.6, -1.2), (.7, 3, 2.4), ["s", rivets("d", (0, 0), (1, 1))])
b("hand", (4.1, 11.5, -2), (4, 2.1, 4), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1 < .2 and y < 12.8 else None))])
b("hand", (5.2, 11, -.9), (1.9, .5, 1.8), ["s", on("down", "g")])
# claw: three prongs folded round the left fist
for z, tilt in ((-2.7, 8), (-.45, 0), (1.8, -8)):
    b("claws", (7.9, 9.9, z), (.8, 3.4, .9), ["s", on("left front", field(lambda a, y: ("r", 2) if y > 12.4 else None))], rot=(0, 0, -10), pivot=(8, 13, z), side="l")
b("claws", (3.9, 10, -.45), (.8, 2.6, .9), ["s"], side="l")
b("claws", (4, 12.6, -2.4), (4.4, .8, 4.8), ["s"], side="l")
# legs
b("leg", (.02, 4.6, -2), (3.9, 7.6, 4), ["d"])
b("leg", (.1, 7.4, -2.4), (4, 4.6, 4.8), ["p", plates("front", ("s", 2, [(0, 11.8), (.6, 11.8), (1.2, 10.6), (.4, 10.6)]), ("/", [(1.8, 12), (1.2, 7.4)]), mid=2.1), plates("left", ("s", 2, [(-1, 11.4), (1, 11.4), (1, 10.6), (-1, 10.6)]))])
b("leg", (1.2, 7.8, -2.8), (1.8, 2.8, .7), ["p"])
b("leg", (.6, 5.6, -2.7), (3, 1.8, .9), ["s", plates("front", ("p", 2, [(0, 7), (.8, 7), (.8, 6), (0, 6)]), mid=2.1)])
b("leg", (4, 5.4, -.6), (.6, 5.2, 1.2), ["s"])
b("leg", (.3, 5, 1.5), (3.4, 2.4, .8), ["p"])
b("boot", (.05, .9, -2.4), (4, 4.5, 4.8), ["p", plates("front", ("/", [(1.2, 5.4), (1.2, .9)]), mid=2.05), plates("left", ("/", [(-2.4, 4), (2.4, 2.4)]))])
b("boot", (1.3, 1, -2.8), (1.5, 1.8, .7), ["s"])
b("boot", (1.1, 3, -2.8), (1.9, 2.2, .7), ["p"])
b("boot", (.7, 1.6, 2), (2.7, 3.4, .8), ["p"])
b("boot", (0, -.3, -2.65), (4.1, 1.4, 5.2), ["p"])
b("boot", (.9, -.7, -1.3), (2.3, .5, 2.5), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.6, -4.5), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.2, 19.2, 3.8))])
