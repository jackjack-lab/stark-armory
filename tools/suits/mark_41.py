"""Mark XLI "Bones": skeleton suit. Thin black plates on a black frame, seen through the gaps; gold lining, gold ring round the reactor, gold knees."""
from suitkit import Suit, field, on, plates, reactor

S = Suit("mark_41", 'Mark XLI "Gabbia"', 'Mark XLI "Cage"', dict(p="#33322f", s="#c1954a", m="#6f7274", d="#141414", g="#f1faff"), metal=("p", "s", "m", "d"))
b = S.box
S.helmet("p", "s")
b("chest", (-2.8, 11.8, -1.7), (5.6, 12, 3.4), ["d", on("front back left right", field(lambda a, y: ("m", 1) if y % 1.3 < .3 else None))])
# collar bones, sternum and separate small breast plates
b("chest", (.4, 22.4, -2.8), (4, .9, 1), ["m"], rot=(0, 0, -5), pair=True)
b("chest", (1.4, 19, -3.3), (2.9, 3.1, 1), ["p", plates("front", ("s", 2, [(1.4, 19.4), (4.3, 19.4), (4.3, 19), (1.4, 19)]), ("/", [(2.6, 22), (2.2, 19.4)]))], rot=(0, -14, 0), pivot=(1.4, 20, -3.3), pair=True)
b("chest", (-1.8, 18.8, -3.4), (3.6, 3.6, .8), ["s"])
b("reactor", (-1.5, 19.1, -3.9), (3, 3, .8), ["s", reactor(0, 20.6, 1.45, 10, "s", heart=.6)])
b("chest", (3.4, 18.6, -2.2), (1, 4, 4.4), ["p", plates("left right", ("s", 2, [(-2.2, 22), (2.2, 22), (2.2, 21.6), (-2.2, 21.6)]))], pair=True)
b("chest", (-4.2, 22.8, -2.2), (8.4, .9, 4.4), ["p"])
# floating ribs
for k, y in enumerate((17.3, 16, 14.7, 13.4)):
    w = 3.4 - k * .2
    b("chest", (.5, y, -2.7), (w, .75, .8), ["p" if k % 2 else "m"], rot=(0, 0, 11), pivot=(.5, y, -3), pair=True)
    b("chest", (w, y + .5, -2.3), (.8, .75, 4.6), ["p"], pair=True)
b("chest", (-.6, 12.6, -2.8), (1.2, 6, .8), ["p", on("front", field(lambda x, y: ("s", 2) if y % 1.3 < .3 else None))])
b("chest", (-3.8, 11.3, -2.3), (7.6, 1.5, 4.6), ["p", plates("front", ("s", 2, [(1.4, 12.8), (3.8, 12.8), (3.8, 12.4), (1.6, 12.4)]))])
b("chest", (-.8, 10.8, -2.6), (1.6, 1.4, .8), ["m"])
# back: spine and shoulder blades
for y in (12.8, 14.6, 16.4, 18.2, 20, 21.8):
    b("chest", (-.7, y, 1.7), (1.4, 1.2, 1.4), ["m", on("back", field(lambda x, z: ("s", 2) if abs(x) < .25 else None))])
b("chest", (1.2, 18.6, 2), (2.6, 4, .8), ["p", plates("back", ("s", 2, [(1.2, 19), (3.8, 19.8), (3.8, 19.4), (1.2, 18.6)]))], rot=(0, 0, -10), pair=True)
b("boosters", (1.5, 16, 1.8), (1.8, 1.6, 1.1), ["p", on("down", "g")], pair="same")
# arms: two rods and thin shells
b("arm", (4.3, 13.6, -1.2), (3, 10, 2.4), ["d", on("front left back", field(lambda a, y: ("m", 1) if y % 1.5 < .3 else None))])
b("arm", (4, 21.6, -2.3), (4.2, 1.9, 4.6), ["p", plates("left front", ("s", 2, [(-3, 22), (9, 22), (9, 21.6), (-3, 21.6)]), mid=None)])
b("arm", (4.6, 23.3, -1.6), (3, .8, 3.2), ["m"])
b("arm", (7, 17.4, -1.6), (.9, 3.6, 3.2), ["p", plates("left", ("s", 2, [(-.2, 20.6), (.2, 20.6), (.2, 17.8), (-.2, 17.8)]))])
b("arm", (4.6, 17.6, -2), (2, 2.6, .8), ["p"])
b("arm", (4.4, 16.4, -1.6), (3.2, 1.2, 3.2), ["s"])
b("arm", (4, 13.4, -2.2), (3.9, 2.8, 1.1), ["p", plates("front", ("/", [(5, 16.2), (5, 13.4)]), mid=None)])
b("arm", (4, 13.4, 1.1), (3.9, 2.8, 1.1), ["p"])
b("arm", (7.2, 13.4, -1.5), (.9, 3.2, 3), ["p", plates("left", ("s", 2, [(-1.5, 14.2), (1.5, 14.2), (1.5, 13.8), (-1.5, 13.8)]))])
b("hand", (4.2, 11.6, -1.8), (3.6, 1.9, 3.6), ["d", on("front back", field(lambda x, y: ("m", 1) if (x - 4.2) % .9 > .3 and y < 12.8 else None))])
b("hand", (4.4, 12.4, -2.1), (3.2, .9, 4.2), ["p"])
b("hand", (5.1, 11.2, -.9), (1.8, .5, 1.8), ["s", on("down", "g")])
# legs: thigh bone behind narrow plates, gold knees
b("leg", (.5, 4.6, -1.3), (2.9, 7.4, 2.6), ["d", on("front left back", field(lambda a, y: ("m", 1) if y % 1.5 < .3 else None))])
b("leg", (.2, 8.2, -2.2), (1.4, 3.5, 1), ["p"], rot=(0, 0, 3))
b("leg", (2.1, 8.2, -2.2), (1.5, 3.5, 1), ["p", plates("front", ("s", 2, [(2.1, 8.8), (3.6, 8.8), (3.6, 8.4), (2.1, 8.4)]), mid=None)], rot=(0, 0, -3))
b("leg", (3.2, 8, -1.7), (.8, 3.8, 3.4), ["p", plates("left", ("/", [(-1.7, 10), (1.7, 10)]))])
b("leg", (.3, 8.4, 1.2), (3, 3.2, .9), ["p"])
b("leg", (.7, 5.8, -2.4), (2.5, 2, 1), ["s", plates("front", ("p", 2, [(0, 6.6), (.6, 6.6), (.6, 5.8), (0, 5.8)]), mid=1.95)])
b("leg", (.5, 5.4, 1), (2.9, 1.8, .8), ["m"])
b("boot", (.5, .9, -1.5), (2.9, 4.6, 3), ["d", on("front left back", field(lambda a, y: ("m", 1) if y % 1.5 < .3 else None))])
b("boot", (.6, 1.4, -2.2), (2.7, 3.8, .9), ["p", plates("front", ("/", [(0, 3), (1.3, 4)]), ("s", 2, [(0, 1.8), (1.3, 1.8), (1.3, 1.4), (0, 1.4)]), mid=1.95)])
b("boot", (3, 1.2, -1.6), (.8, 4, 3.2), ["p"])
b("boot", (.6, 1.2, 1.3), (2.7, 3.8, .9), ["p"])
b("boot", (.05, -.3, -2.3), (3.8, 1.4, 4.6), ["p", on("front left back", field(lambda a, y: ("s", 2) if y > .8 else None))])
b("boot", (.9, -.7, -1.2), (2.1, .5, 2.3), ["d", on("down", "g")])
S.points.update(hand=(6, 11.1, 0), core=(0, 20.6, -4), thrust=[("boot", (1.9, -.7, 0)), ("chest", (2.4, 16, 2.4))])
