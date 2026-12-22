"""Superior Iron Man, the Endo-Sym armour: liquid white metal without a bolt, oval lights where other suits have joints."""
import math

from suitkit import Suit, field, on, plates, reactor

S = Suit("superior_iron_man", 'Superior Iron Man "Marmo"', 'Superior Iron Man "Marble"', dict(p="#dfe5ea", s="#a9b6c4", c="#6fc9ea", d="#56616e", g="#d8f8ff"), metal=("p", "s", "d"))
b = S.box
S.helmet("s", "p")


def oval(faces, *spots, w=.55, h=.95):
    """Light behind a skin: bright heart, blue halo, cool rim."""
    def draw(a, y):
        q = min(math.hypot((a - u) / w, (y - v) / h) for u, v in spots)
        return ("g", 4) if q < .75 else ("c", 3) if q < 1.15 else ("s", 1) if q < 1.5 else None
    return on(faces, field(draw))


def flow(faces, *lines):
    """Soft ripples instead of panel joints."""
    return plates(faces, *[("s", 2, [*l, *[(x + .02, y - .3) for x, y in reversed(l)]]) for l in lines])


b("chest", (-3.9, 11.8, -2.3), (7.8, 12.2, 4.6), ["s"])
b("chest", (-4.4, 18.6, -2.8), (8.8, 5.1, 5.6), ["p", flow("back", [(0, 20), (2, 21), (4.4, 20.4)])])
b("chest", (.02, 18.2, -3.9), (4, 4.7, 1.4), ["p", flow("front", [(0, 19), (1.8, 18.8), (4, 20.2)]), oval("front", (3, 21), (-3, 21))], rot=(0, -17, 0), pivot=(0, 20, -3.9), pair=True)
b("reactor", (-1.2, 18.9, -4.4), (2.4, 3.2, .7), ["p", reactor(0, 20.5, 1.4, 1, "s", lambda x, y: math.hypot(x * 1.4, y), .7)])
b("chest", (2, 22.8, -2.8), (2.4, 1.2, 4.5), ["p"], rot=(0, 0, -20), pair=True)
b("chest", (-1.7, 15, -3.3), (3.4, 3, .9), ["p", flow("front", [(0, 16), (1, 16.2), (1.7, 17)])])
b("chest", (-1.5, 12.6, -3.2), (3, 2.7, .9), ["p", flow("front", [(0, 13.6), (.9, 13.8), (1.5, 14.6)])])
b("chest", (1.6, 13, -2.8), (1.6, 4.8, 1), ["p"], rot=(0, -10, -7), pair=True)
b("chest", (2.5, 12.9, -2.4), (1.4, 5.4, 4.8), ["p", oval("left right", (.2, 15.8), w=.6, h=1.2)], pair=True)
b("chest", (-4, 11.3, -2.6), (8, 1.7, 5.2), ["p", flow("front", [(0, 12), (2, 12.2), (4, 13)])])
b("chest", (-1, 10.7, -2.8), (2, 1.5, .9), ["p"])
b("chest", (.02, 17.8, 2.6), (3.8, 5.6, 1), ["p", flow("back", [(0, 18.8), (2, 20.2), (3.8, 22.6)])], rot=(0, 13, 0), pivot=(0, 20, 2.6), pair=True)
b("chest", (.02, 13, 2.4), (3.2, 5, .8), ["p", flow("back", [(0, 14.4), (1.6, 15.2), (3.2, 17)])], rot=(0, 9, 0), pivot=(0, 15, 2.4), pair=True)
b("chest", (-.5, 13.4, 2.7), (1, 9, .9), ["s"])
b("boosters", (1.4, 18.6, 3.3), (1.7, 2.4, .7), ["s", oval("back", (2.25, 19.8), (-2.25, 19.8), w=.5, h=.8)], pair="same")
b("arm", (4.1, 13.6, -2), (3.8, 10.4, 4), ["s"])
b("arm", (4, 20.4, -2.7), (4.6, 3, 5.4), ["p", oval("left", (0, 22), w=1, h=.6)])
b("arm", (4.3, 23.2, -2.2), (3.8, 1, 4.4), ["p"])
b("arm", (5, 24, -1.3), (2.4, .6, 2.6), ["p"])
b("arm", (4.6, 19.5, -2.3), (3.7, 1.2, 4.6), ["p"], rot=(0, 0, 11))
b("arm", (4.2, 17, -2.2), (3.7, 2.8, 4.4), ["p", flow("left", [(-2.2, 18.8), (0, 18), (2.2, 18.6)])])
b("arm", (4, 13.2, -2.4), (4.2, 3.9, 4.8), ["p", flow("front", [(4, 14), (6, 14.6), (8.2, 14)]), oval("left", (0, 15.2), w=.5, h=1.1)])
b("arm", (7.9, 13.4, 1), (.6, 3, 1), ["p"])
b("arm", (4.8, 14.4, -2.8), (2.4, 2.4, .7), ["p", oval("front", (6, 15.6), (-6, 15.6), w=.4, h=.8)])
b("hand", (4.1, 11.4, -2), (4, 2, 4), ["p", on("front back", field(lambda x, y: -1 if (x - 4.1) % 1 < .2 and y < 12.6 else None))])
b("hand", (4.6, 12.2, -2.3), (3, .8, .8), ["p"])
b("hand", (5.1, 11, -.9), (1.9, .5, 1.8), ["s", on("down", "g")])
b("leg", (.02, 4.6, -2), (3.9, 7.6, 4), ["s"])
b("leg", (.1, 7, -2.4), (3.9, 5, 4.8), ["p", oval("left", (0, 9.8), w=.55, h=1.3)])
b("leg", (.8, 7.6, -2.8), (2.4, 3.8, .7), ["p", flow("front", [(.8, 9), (2, 9.6), (3.2, 9)])], rot=(0, 0, 4))
b("leg", (.6, 5.3, -2.7), (3, 2, 1), ["p", oval("front", (2.1, 6.3), (-2.1, 6.3), w=.7, h=.55)])
b("leg", (.4, 4.9, 1.4), (3.2, 2.2, .7), ["p"])
b("boot", (.05, .8, -2.3), (4, 4.6, 4.6), ["p", flow("left", [(-2.3, 3.4), (0, 2.4), (2.3, 3)])])
b("boot", (1, 1.4, -2.7), (2.1, 3.7, .7), ["p", flow("front", [(1, 3.6), (2, 3), (3.1, 3.6)])])
b("boot", (3.8, 1.6, -.8), (.6, 3, 2.2), ["p"], rot=(8, 0, 0))
b("boot", (.7, 1.2, 1.9), (2.7, 3.9, .8), ["p"])
b("boot", (0, -.3, -2.55), (4.1, 1.3, 5), ["p"])
b("boot", (.9, -.7, -1.3), (2.3, .5, 2.4), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.5, -4.5), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.2, 18.6, 3.7))])
