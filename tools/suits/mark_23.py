"""Mark XXIII "Shades": extreme heat suit. Desert camouflage from collar to boots, bare metal hands, vents and heat sinks."""
from suitkit import Suit, field, on, plates, reactor

S = Suit("mark_23", 'Mark XXIII "Magma"', 'Mark XXIII "Magma"', dict(p="#b7a777", s="#7d6b43", k="#5a5038", l="#a7a59a", d="#28241c", g="#f8f6df"), metal=("l", "d"))
b = S.box
S.helmet("p", "l", dark="k")
slab = lambda x, y: max(abs(x) * 1.6, abs(y))


def camo(c):
    """Soft edged blotches in two browns."""
    def blot(a, y):
        n = ((a * 1.1 + 20) % 3.1 - 1.5) * ((y * .9 + a * .4 + 20) % 2.7 - 1.3)
        m = ((a * .8 - y * .7 + 40) % 3.7 - 1.8) * ((y * 1.2 + 9) % 3.3 - 1.6)
        return ("s", 2) if n > .85 else ("k", 2) if m > 1.15 else ("l", 2) if m < -1.8 else None
    c.each(blot)


b("chest", (-4.1, 11.8, -2.4), (8.2, 12.2, 4.8), ["d"])
b("chest", (-4.7, 18.8, -2.9), (9.4, 5, 5.9), ["p", camo, plates("front back", ("/", [(3, 23.8), (3.4, 18.8)]))])
b("chest", (.02, 18.2, -4), (4.1, 4.6, 1.5), ["p", camo, plates("front", ("/", [(1.6, 22.8), (1.6, 18.2)]), ("/", [(1.6, 20.2), (4.1, 20.8)]))], rot=(0, -9, 0), pivot=(0, 20, -4), pair=True)
b("chest", (-1.3, 18.4, -4.4), (2.6, 4, .8), ["l", plates("front", ("k", 2, [(0, 18.9), (.8, 18.9), (.8, 18.4), (0, 18.4)]))])
b("reactor", (-1.05, 19, -4.75), (2.1, 3, .7), ["l", reactor(0, 20.5, 1.4, 10, "k", slab, .55)])
b("chest", (2.2, 22.9, -3), (2.2, 1.2, 4.6), ["s", camo], rot=(0, 0, -9), pair=True)
# belly: a stretched hide with folds
b("chest", (-2.6, 15.4, -3.5), (5.2, 3, 1), ["p", camo])
b("chest", (-2.2, 13, -3.3), (4.4, 2.5, 1), ["p", camo, plates("front", ("/", [(0, 13.8), (2.2, 14.6)]))])
b("chest", (2.4, 13, -2.8), (1.9, 5.2, 5.5), ["s", camo, on("left right", field(lambda z, y: ("d", 1) if abs(z) < 1.4 and 14 < y < 17 and y % .8 < .35 else None))], pair=True)
b("chest", (-4.3, 11.3, -2.8), (8.6, 1.8, 5.6), ["p", camo])
b("chest", (-1, 10.7, -3), (2, 1.5, .9), ["l"])
# back: radiator, five sinks between two rails
b("chest", (-3.7, 18.6, 2.6), (7.4, 4.8, .9), ["p", camo])
b("chest", (-2.6, 14, 2.7), (5.2, 8.4, .8), ["k"])
for y in (14.6, 16.2, 17.8, 19.4, 21):
    b("chest", (-2.3, y, 3.3), (4.6, .8, 1.3), ["l", on("back", field(lambda x, z: ("k", 1) if abs(x) < .2 else None))])
b("chest", (2.5, 14.2, 2.8), (.8, 8, 1.6), ["s", camo], pair=True)
b("boosters", (1.2, 12.9, 2.6), (1.8, 1.2, 1.3), ["d", on("down", "g")], pair="same")
# arms: square shoulder, sleeve in camouflage, metal hand
b("arm", (4.1, 13.6, -2.1), (4, 10.4, 4.2), ["d"])
b("arm", (4.1, 20.5, -3), (4.9, 3.2, 6), ["p", camo, plates("left", ("/", [(-3, 21.4), (3, 21.4)]))])
b("arm", (4.6, 23.6, -2.3), (3.8, .9, 4.6), ["p", camo])
b("arm", (4.2, 17, -2.4), (4.1, 3.4, 4.8), ["s", camo, plates("front left back", ("/", [(-3, 18.6), (9, 18.6)]), mid=None)])
b("arm", (4, 13.2, -2.7), (4.7, 4.1, 5.4), ["p", camo, plates("front", ("/", [(1.2, 17.2), (1.2, 13.2)]), mid=6.35), on("left", field(lambda z, y: ("d", 1) if abs(z) < 1.2 and 14 < y < 16 and y % .8 < .35 else None))])
b("arm", (4.3, 16.8, -2.95), (4.1, .8, 5.9), ["k"])
b("arm", (8.6, 13.4, -2.2), (.6, 3.4, 1), ["l"])
b("arm", (8.6, 13.4, 1.2), (.6, 3.4, 1), ["l"])
b("hand", (4.1, 11.4, -2.2), (4.3, 2, 4.4), ["l", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.07 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.2, -2.6), (3.3, .9, .9), ["k"])
b("hand", (5.2, 11, -.9), (1.9, .5, 1.9), ["k", on("down", "g")])
# legs: camouflage broken only by the knee
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.2, -2.7), (4.3, 4.8, 5.4), ["p", camo, plates("front", ("/", [(1.4, 12), (1, 7.2)]), mid=2.2)])
b("leg", (4.1, 7.8, -1.6), (.8, 3.4, 3.2), ["s", camo])
b("leg", (.9, 8, -3.1), (2.5, 3, .8), ["p", camo])
b("leg", (.5, 5.4, -3), (3.4, 2.1, 1.2), ["l", plates("front", ("k", 2, [(0, 6.9), (1, 6.9), (1, 6.1), (0, 6.1)]), mid=2.2)])
b("leg", (.3, 4.9, 1.7), (3.6, 2.4, .8), ["s"])
b("boot", (.05, .9, -2.6), (4.2, 4.6, 5.2), ["p", camo, plates("front", ("/", [(1.3, 5.5), (1.6, .9)]), mid=2.15), plates("left", ("/", [(-2.6, 3.2), (2.6, 3.2)]))])
b("boot", (1.1, 1.3, -3), (2.1, 3.6, .8), ["p", camo])
b("boot", (.6, 1.6, 2.3), (3, 3.4, .9), ["k", on("back", field(lambda x, y: ("d", 0) if y % 1 < .35 and abs(x - 2.1) < 1.1 else None))])
b("boot", (4, 1.2, -1.2), (.7, 2.4, 2.8), ["l"])
b("boot", (0, -.3, -3.5), (4.3, 1.5, 6.2), ["s", camo])
b("boot", (.4, -.3, -4.9), (3.5, 1.2, 1.7), ["p", camo])
b("boot", (.9, -.7, -1.3), (2.4, .5, 2.6), ["d", on("down", "g")])
b("arm", (5.4, 24.3, -1), (2, .5, 2), ["l"])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.5, -4.8), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.1, 12.9, 3.2))])
