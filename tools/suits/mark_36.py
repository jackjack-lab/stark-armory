"""Mark XXXVI "Peacemaker": riot control on the frame of the Red Snapper, amber over black, sonic pipes in the shoulders, no grippers."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_36", 'Mark XXXVI "Organo"', 'Mark XXXVI "Organ"', dict(p="#d08a33", s="#cfd0cc", k="#383440", d="#1b1a1f", g="#eef8ff"), metal=("s", "k", "d"))
b = S.box
S.helmet("k", "s")
slab = lambda x, y: max(abs(x) * 1.7, abs(y))
b("chest", (-4.1, 11.8, -2.3), (8.2, 12.2, 4.6), ["d"])
b("chest", (-4.6, 19.2, -2.8), (9.2, 4.5, 5.6), ["k", plates("front back", ("p", 2, [(1.6, 23.7), (3.8, 23.7), (4.6, 21.8), (4.6, 20.6), (3, 21.6)]))])
b("chest", (1, 18.6, -4), (3.4, 4.2, 1.5), ["p", plates("front", ("/", [(2.4, 22.8), (2, 20.4), (3, 18.6)]), ("k", 2, [(3.4, 18.6), (4.4, 18.6), (4.4, 20)]))], rot=(0, -16, 0), pivot=(1, 20, -4), pair=True)
b("chest", (-1.5, 18, -4.3), (3, 4.8, 1), ["p", plates("front", ("/", [(1.4, 21.8), (0, 22.2)]))])
b("reactor", (-.9, 18.6, -4.7), (1.8, 3.4, .7), ["p", reactor(0, 20.3, 1.65, 10, "k", slab, .7)])
b("chest", (2.2, 22.9, -2.9), (2.2, 1.1, 4.6), ["k"], rot=(0, 0, -11), pair=True)
# trunk: black braided flanks, a slim orange sternum
b("chest", (-.9, 13, -3.2), (1.8, 5, .9), ["k", plates("front", ("p", 2, [(0, 17.6), (.6, 17.6), (.3, 15.6), (0, 15.6)]), ("p", 2, [(0, 14.8), (.5, 14.8), (0, 13.4)]))])
for y in (16.8, 15.5, 14.2, 13):
    b("chest", (1, y, -2.9), (3, .9, .8), ["k", plates("front", ("+", [(1, y + .7), (4, y + .7)]))], rot=(0, 0, -13), pair=True)
b("chest", (3, 13, -2.4), (1.1, 5.4, 4.8), ["k", on("left right", field(lambda z, y: -2 if (y - z * .4) % 1.1 < .25 else None))], pair=True)
b("chest", (-4.2, 11.3, -2.7), (8.4, 1.8, 5.4), ["p", plates("front", ("k", 2, [(0, 13.1), (1.8, 13.1), (1.1, 11.3), (0, 11.3)]))])
b("chest", (-1, 10.7, -2.9), (2, 1.5, .9), ["k"])
# back: sound cannon, a fan of pipes
b("chest", (-3.7, 18.2, 2.6), (7.4, 5.2, .9), ["p", plates("back", ("k", 2, [(0, 23.4), (1.8, 23.4), (1.8, 18.2), (0, 18.2)]))])
for x, h in ((.2, 8), (1.3, 7), (2.4, 5.8)):
    b("chest", (x, 14.2, 2.9), (.9, h, 1.5), ["s", on("up down", "d"), on("back", field(lambda a, y, t=14.2 + h: ("d", 0) if t - 1.4 < y < t - .8 else None))], pair=True)
b("boosters", (1.4, 12.9, 2.5), (1.9, 1.3, 1.3), ["d", on("down", "g")], pair="same")
# arms: three horns set in each shoulder
b("arm", (4.1, 13.6, -2.1), (4, 10.4, 4.2), ["d"])
b("arm", (4.1, 20.7, -2.9), (4.8, 3, 5.8), ["k", plates("left", ("p", 2, [(-2.9, 23.7), (2.9, 23.7), (2.9, 22.6), (-2.9, 22.6)]))])
for z in (-2.2, -.6, 1):
    b("arm", (8.6, 21, z), (.9, 1.3, 1.3), ["s", on("left", field(lambda a, y, m=z + .65: ("d", 0) if (a - m) ** 2 + (y - 21.65) ** 2 < .2 else None))])
b("arm", (4.5, 23.6, -2.2), (3.8, .9, 4.4), ["p"])
b("arm", (4.2, 17.4, -2.3), (3.9, 3, 4.6), ["k", on("front left back", field(lambda a, y: -2 if (y + a * .3) % 1 < .25 else None))])
b("arm", (4, 13.2, -2.8), (4.8, 4.2, 5.6), ["p", plates("front", ("k", 2, [(0, 17.4), (1.4, 17.4), (.9, 15.4), (0, 15.4)]), ("/", [(0, 14.4), (2.4, 14.4)]), mid=6.4), plates("left", ("k", 2, [(-2.8, 14.6), (2.8, 14.6), (2.8, 13.2), (-2.8, 13.2)]))])
b("arm", (8.6, 14.8, -1.4), (.7, 2.2, 2.8), ["s"])
b("hand", (4.1, 11.4, -2.2), (4.2, 2, 4.4), ["k", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.05 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.1, -2.6), (3.2, .9, .9), ["s"])
b("hand", (5.2, 11, -.9), (1.9, .5, 1.9), ["s", on("down", "g")])
# legs
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.3, -2.6), (4.2, 4.6, 5.2), ["p", plates("front", ("s", 2, [(.1, 12), (1.4, 12), (.7, 9.8), (.1, 9.8)]), ("/", [(1.6, 9.4), (4.2, 9.4)]), mid=None), plates("left", ("k", 2, [(-1, 12), (1, 12), (1, 7.3), (-1, 7.3)]))])
b("leg", (1.6, 7.6, -3), (2.2, 3, .8), ["p", plates("front", ("/", [(2.7, 10.6), (2.7, 7.6)]), mid=None)])
b("leg", (.5, 5.4, -3), (3.4, 2, 1.1), ["k", plates("front", ("s", 2, [(0, 6.8), (1.2, 6.8), (1.2, 6.4), (0, 6.4)]), mid=2.2)])
b("leg", (.3, 4.9, 1.6), (3.5, 2.4, .9), ["k"])
b("boot", (.05, .9, -2.5), (4.2, 4.5, 5), ["k", plates("left", ("p", 2, [(-2.5, 5.4), (.4, 5.4), (-.6, 2), (-2.5, 2)]))])
b("boot", (.6, 2, -2.95), (3.2, 3.3, .9), ["p", plates("front", ("k", 2, [(0, 3.4), (1.6, 4.2), (1.6, 3.2), (0, 2.4)]), mid=2.2)])
b("boot", (4, 1, -1.6), (.7, 4, 1), ["p"])
b("boot", (.7, 1.4, 2.2), (2.9, 3.8, .8), ["p"])
b("boot", (0, -.3, -2.75), (4.3, 1.4, 5.4), ["p", on("front left back", field(lambda a, y: ("k", 2) if y < .3 else None))])
b("boot", (.9, -.7, -1.3), (2.4, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.3, -4.8), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.3, 12.9, 3.1))])
