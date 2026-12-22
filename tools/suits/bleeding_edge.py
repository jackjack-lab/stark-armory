"""Bleeding Edge: the armour Stark carried in his bones. Red skin over black, a dozen round lights, gold only at the mask, knuckles and seams."""
import math

from suitkit import Suit, field, on, plates, reactor

S = Suit("bleeding_edge", 'Bleeding Edge "Linfa"', 'Bleeding Edge "Sap"', dict(p="#b01c21", s="#dcae4c", k="#2b2024", d="#19151a", g="#ecfbff"), metal=("s",), nano=True)
b = S.box
S.helmet("p", "s")
wedge = lambda x, y: max(y * 1.1, abs(x) * .85 - y * .5)


def lights(*spots, faces="front"):
    """Round lights at (a, y), mirrored on the front; r .45 with a black rim."""
    def draw(a, y):
        q = min(math.hypot((abs(a) if faces == "front" else a) - u, y - v) for u, v in spots)
        return ("g", 4) if q < .48 else ("k", 1) if q < .8 else None
    return on(faces, field(draw))


b("chest", (-3.9, 11.8, -2.2), (7.8, 12.2, 4.4), ["k"])
b("chest", (-4.4, 19, -2.7), (8.8, 4.6, 5.4), ["p", plates("back", ("k", 2, [(0, 23.6), (.6, 23.6), (.6, 19), (0, 19)]))])
b("chest", (.02, 18.2, -3.8), (3.9, 4.7, 1.4), ["p", plates("front", ("k", 2, [(1.5, 18.2), (3.9, 20.2), (3.9, 18.2)]), ("/", [(1.5, 22.9), (1.5, 20.8)])), lights((3, 21.4))], rot=(0, -15, 0), pivot=(0, 20, -3.8), pair=True)
b("reactor", (-1.3, 19, -4.4), (2.6, 2.4, .7), ["k", reactor(0, 20.6, 1.15, 1, "s", wedge, .75)])
b("chest", (2, 22.8, -2.7), (2.2, 1.1, 4.3), ["p"], rot=(0, 0, -16), pair=True)
# abdomen: red leaves on black
for y, w in ((16.4, 2.3), (14.8, 2.1), (13.2, 1.8)):
    b("chest", (.3, y, -3.1), (w, 1.2, .8), ["p"], rot=(0, 0, 22), pivot=(.3, y, -3), pair=True)
b("chest", (2.6, 13, -2.4), (1.4, 5.2, 4.8), ["p", plates("left right", ("k", 2, [(-2.4, 14.6), (2.4, 16.6), (2.4, 15.4), (-2.4, 13.4)])), lights((0, 17), faces="left right")], pair=True)
b("chest", (-4, 11.3, -2.5), (8, 1.6, 5), ["p", plates("front", ("k", 2, [(0, 12.9), (1.8, 12.9), (.8, 11.3), (0, 11.3)])), lights((2.9, 12.1))])
b("chest", (-1, 10.7, -2.8), (2, 1.5, .9), ["k"])
b("chest", (.7, 18, 2.5), (3, 5.2, .9), ["p", plates("back", ("s", 2, [(.7, 19), (3.7, 20.4), (3.7, 20.1), (.7, 18.7)]))], rot=(0, 8, -8), pivot=(0, 20, 2.5), pair=True)
b("chest", (.4, 13, 2.2), (2.8, 4.6, .8), ["p", plates("back", ("k", 2, [(.4, 15.6), (3.2, 17), (3.2, 16.2), (.4, 14.8)]))], pair=True)
b("chest", (-.4, 12.8, 2), (.8, 10.8, 1.4), ["k", on("back", field(lambda x, y: ("g", 3) if y % 2.6 < .5 else None))])
b("boosters", (1.5, 17.2, 3.1), (1.5, 1.5, .8), ["k", on("back", field(lambda x, y: ("g", 4) if math.hypot(abs(x) - 2.25, y - 17.95) < .5 else None))], pair="same")
b("arm", (4.1, 13.6, -2), (3.8, 10.4, 4), ["k"])
b("arm", (4, 20.8, -2.7), (4.5, 2.9, 5.4), ["p", lights((0, 22.2), faces="left"), plates("front", ("/", [(5.8, 23.7), (6.6, 20.8)]), mid=None)])
b("arm", (4.4, 23.5, -2), (3.5, .9, 4), ["p"])
b("arm", (4.6, 19.8, -2.4), (3.8, 1.3, 4.8), ["p"], rot=(0, 0, 12))
b("arm", (4.6, 17.2, -2.3), (3.6, 2.4, 3.2), ["p"])
b("arm", (6.6, 17, 0), (1.6, 2.6, 2.4), ["p"])
b("arm", (4, 13.3, -2.4), (4.2, 3.8, 4.8), ["p", plates("front", ("k", 2, [(4, 17.1), (5, 17.1), (6.6, 13.3), (5.6, 13.3)]), mid=None), lights((.4, 15.4), faces="left")])
b("arm", (4.3, 16.8, -2.6), (3.7, .6, 5.2), ["s"])
b("arm", (8, 13.4, -2), (.6, 3.2, 1.2), ["p"])
b("hand", (4.1, 11.4, -2), (4, 2.1, 4), ["k", on("front back", field(lambda x, y: ("s", 2) if (x - 4.1) % 1 > .3 and y < 12.2 else None))])
b("hand", (4.5, 12.1, -2.4), (3.2, 1, 4.6), ["p"])
b("hand", (5.1, 11, -.9), (1.9, .5, 1.8), ["s", on("down", "g")])
b("leg", (.02, 4.6, -2), (3.9, 7.6, 4), ["k"])
b("leg", (.4, 7.4, -2.4), (3.6, 4.5, 4.8), ["p", plates("front", ("k", 2, [(.4, 9.6), (4, 11.4), (4, 10.6), (.4, 8.8)]), mid=None), lights((-.4, 9.4), faces="left")])
b("leg", (1, 9.4, -2.8), (2.2, 2.4, .7), ["p"], rot=(0, 0, 10))
b("leg", (.5, 5.5, -2.7), (3.1, 1.9, .9), ["p", lights((2.05, 6.4))])
b("leg", (.4, 5, 1.5), (3.2, 2.2, .7), ["p"])
b("boot", (.05, .8, -2.3), (4, 4.5, 4.6), ["p", plates("front", ("k", 2, [(1.5, 5.3), (2.1, 5.3), (2.1, 3), (1, .8), (.5, .8)]), mid=2.05), plates("left", ("k", 2, [(-.4, 5.3), (.4, 5.3), (1.2, .8), (.4, .8)]))])
b("boot", (1.3, 2.6, -2.7), (1.5, 2.6, .7), ["p", plates("front", ("s", 2, [(0, 2.9), (.8, 2.9), (.8, 2.6), (0, 2.6)]), mid=2.05)])
b("boot", (3.8, 2.6, .3), (.6, 2.6, 1.6), ["p"])
b("boot", (.8, 1.3, 2), (2.5, 3.6, .7), ["p"])
b("boot", (0, -.3, -2.55), (4.1, 1.3, 5), ["k", on("front left back", field(lambda a, y: ("p", 2) if y > .4 else None))])
b("boot", (.9, -.7, -1.3), (2.3, .5, 2.4), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.5, -4.5), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.2, 17.2, 3.7))])
