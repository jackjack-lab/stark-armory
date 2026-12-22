"""Mark II, the bare silver flight prototype: unpainted plates, smooth breast, flaps with their hinges in sight."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_2", 'Mark II "Brina"', 'Mark II "Frost"', dict(p="#a9b1bc", s="#7f8894", l="#d3dae2", d="#2b2f37", g="#bfeaff"), metal=("p", "s", "l", "d"))
b = S.box
S.helmet("p", "l")


def chrome(c):
    """Polished metal: the sky above, a dark horizon, the floor thrown back from below."""
    if c.face in ("up", "down"):
        return
    n = c.ph
    for j in range(n):
        t = j / n
        for i in range(c.pw):
            c.dim(i, j, 1 if (t + i / c.pw * .35) % 1.3 < .24 else 0)


b("chest", (-4.2, 11.8, -2.4), (8.4, 12.2, 4.8), ["d"])
b("chest", (-4.6, 18.8, -2.9), (9.2, 5, 5.9), ["p", chrome, plates("front", ("/", [(4.2, 18.6), (3.4, 21), (4.6, 22.8)]))])
b("chest", (.02, 18.3, -3.8), (4.1, 4.6, 1.4), ["p", chrome, plates("front", ("/", [(1.9, 22.6), (2.3, 20.8), (4, 20.2)]), ("+", [(2.2, 19.2), (3.8, 19.6)]), mid=0)], rot=(0, -9, 0), pivot=(0, 20, -3.8), pair=True)
b("chest", (-2, 18.7, -4.1), (4, 4, .9), ["l", plates("front", ("/", [(1.9, 22.6), (1.5, 18.6)]))])
b("reactor", (-1.5, 19.1, -4.45), (3, 3, .6), ["p", reactor(0, 20.6, 1.45, 10, "l")])
b("chest", (-1.7, 22.6, -3.6), (3.4, .9, 1.2), ["s"])
b("chest", (2.4, 22.8, -3.2), (2, 1, 4.8), ["l"], rot=(0, 0, -10), pair=True)
# belly: horizontal plates that slide on each other
for y, w, z in ((16.7, 3.9, -3.3), (15.1, 3.6, -3.1), (13.5, 3.4, -3)):
    b("chest", (-w + .6, y, z), (2 * w - 1.2, 1.5, 1), ["p", chrome, plates("front", ("/", [(1.5, y), (1.8, y + 1.5)]))])
b("chest", (2.6, 13.4, -2.7), (1.7, 5, 5.4), ["s", plates("front left right", ("/", [(-3, 15), (5, 15)]), ("/", [(-3, 16.6), (5, 16.6)]), mid=None)], pair=True)
b("chest", (-4.3, 11.5, -2.8), (8.6, 1.8, 5.6), ["p", plates("front", ("d", 1, [(0, 11.4), (1.4, 13.4), (2, 13.4), (.6, 11.4)]))])
b("chest", (-1.1, 10.2, -3), (2.2, 2, 1), ["l"])
b("chest", (3.7, 10, -1.6), (1, 2.8, 3.2), ["p", on("left right", field(lambda z, y: ("d", 1) if (z * z + (y - 11.3) ** 2) < .5 else None))], pair=True)
# back: shoulder blades with open air flaps
b("chest", (.4, 18.6, 2.7), (3.7, 4.8, 1.1), ["p", chrome, plates("back", ("/", [(1, 18.6), (3.8, 21)]))], pair=True)
b("chest", (-.6, 13.2, 2.4), (1.2, 10, 1.3), ["s", on("back", field(lambda x, y: -2 if y % 1.4 < .25 else None))])
b("chest", (1, 16.8, 3.2), (2.8, 2, .4), ["l"], rot=(28, 0, 0), pivot=(2, 18.8, 3.4), pair=True)
b("chest", (.9, 14, 2.4), (3, 2.7, .8), ["p", chrome], pair=True)
b("boosters", (1.5, 19.4, 3.7), (1.7, 1.7, .5), ["d", on("back", field(lambda x, y: ("g", 3) if abs(x) < 2.8 and abs(y - 20.2) < .3 else None))], pair="same")
# shoulders: two rounded shells
b("arm", (4.1, 13.6, -2.1), (4, 10.4, 4.2), ["d"])
b("arm", (4.1, 21, -2.9), (4.9, 2.8, 5.8), ["p", chrome, plates("left", ("/", [(-1.2, 24), (-1.6, 21)]), ("/", [(1.2, 24), (1.6, 21)]))])
b("arm", (4.6, 23.8, -2.2), (3.8, .8, 4.4), ["l"])
b("arm", (5.2, 19.7, -2.6), (4, 1.6, 5.2), ["s", chrome], rot=(0, 0, 7))
b("arm", (4.2, 17.4, -2.4), (4.1, 2.4, 4.8), ["p", chrome, plates("front back left", ("/", [(-3, 18.4), (9, 18.4)]), mid=None)])
b("arm", (4, 13.5, -2.6), (4.6, 3.6, 5.2), ["p", chrome, plates("left", ("s", 2, [(-1.6, 13.6), (-1, 16.6), (1, 16.6), (1.6, 13.6)])), plates("front", ("/", [(1.2, 13), (.7, 17)]), mid=6.3)])
b("arm", (4.4, 16.6, -2.9), (3.9, .8, 5.8), ["l"])
b("arm", (8.4, 14.2, -1), (.7, 2.6, 2), ["s", rivets("l", (0, 0), (1, 1))])
b("arm", (8.9, 16, -1.4), (.4, 1.6, 2.8), ["l"], rot=(0, 0, -20), pivot=(8.9, 16, 0))
b("hand", (4.1, 11.5, -2.2), (4.2, 2.2, 4.4), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.05 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.6, -2.6), (3.2, .9, .9), ["l"])
b("hand", (5.2, 11.1, -.9), (1.9, .5, 1.9), ["s", on("down", "g")])
# legs: long polished cuisses, calf flaps
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.6, -2.6), (4.2, 4.2, 5.2), ["p", chrome, plates("front", ("/", [(1.5, 12), (1.1, 7.5)]), mid=2.1), plates("left", ("s", 2, [(-1.4, 11), (1.6, 11), (1, 8.2), (-.8, 8.2)]))])
b("leg", (.9, 8.4, -3), (2.5, 2.8, .7), ["l", chrome])
b("leg", (.5, 5.6, -2.9), (3.3, 2.3, 1.1), ["s"])
b("leg", (1.1, 6.1, -3.3), (2.1, 1.4, .7), ["l"])
b("leg", (4, 6, -.9), (.6, 1.8, 1.8), ["s", on("left", field(lambda z, y: ("d", 1) if z * z + (y - 6.9) ** 2 < .3 else None))])
b("boot", (.05, .9, -2.5), (4.1, 4.6, 5), ["p", chrome, plates("front", ("/", [(.9, 5.5), (1.2, 1)]), mid=2.1), plates("left", ("/", [(-2.4, 2.6), (2.4, 3.6)]))])
b("boot", (1, 1.6, -2.9), (2.2, 3.6, .7), ["l", chrome])
b("boot", (3.9, 2.4, .3), (.7, 2.8, 2), ["s"], rot=(0, 0, 8), pivot=(3.9, 5.2, 0))
b("boot", (.7, 2.2, 2.2), (2.8, 2.8, .7), ["s"], rot=(12, 0, 0), pivot=(2, 5, 2.2))
b("boot", (0, -.3, -3.4), (4.2, 1.4, 6), ["p"])
b("boot", (.4, -.3, -4.7), (3.4, 1.1, 1.6), ["l"])
b("boot", (.9, -.7, -1.3), (2.4, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.6, -4.5), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.3, 19.4, 4.2))])
