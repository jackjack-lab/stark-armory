"""Mark XVII "Heartbreaker": artillery reactor as wide as the breast, held by four bars in an X; gold sternum and belly, red wings on the shoulders."""
from suitkit import Suit, field, on, plates, reactor

S = Suit("mark_17", 'Mark XVII "Campana"', 'Mark XVII "Bell"', dict(p="#a8231d", s="#c9a24e", k="#35333a", l="#a9adb4", d="#1c1b1f", g="#eefaff"), metal=("s", "k", "l", "d"))
b = S.box
S.helmet("p", "s")
b("chest", (-4.4, 11.8, -2.5), (8.8, 12.2, 5), ["d"])
b("chest", (-4.9, 18, -3.1), (9.8, 5.8, 6.2), ["k", plates("front", ("p", 2, [(3.4, 23.8), (4.9, 23.8), (4.9, 18), (4, 18)])), on("back", "p")])
b("chest", (-3, 17.4, -4.1), (6, 6, 1.4), ["s", plates("front", ("/", [(1.8, 23.4), (3, 21.6)]), ("/", [(1.8, 17.4), (3, 19)]))])
# the four titanium bars, vents beside them
for tilt, y in ((40, 22.1), (-40, 18.3)):
    b("chest", (1.5, y - .5, -4.4), (3.3, 1.1, 1), ["k", on("front", field(lambda x, z: ("l", 3) if abs(x) % .8 < .25 else None))], rot=(0, 0, tilt), pivot=(2.2, y, -4), pair=True)
b("chest", (-2.1, 18.2, -4.8), (4.2, 4.2, .9), ["k"])
b("reactor", (-1.9, 18.4, -5.2), (3.8, 3.8, .7), ["k", reactor(0, 20.3, 1.85, 12, "l", heart=.5)])
b("chest", (3.4, 19, -3.7), (1.4, 2.6, 1), ["p"], rot=(0, -20, 0), pair=True)
# gold belly in three folds
for y, w in ((16.1, 2.7), (14.6, 2.4), (13.2, 2.2)):
    b("chest", (-w, y, -3.6), (2 * w, 1.4, 1.1), ["s", plates("front", ("/", [(1.2, y), (1.5, y + 1.4)]))])
b("chest", (2.4, 13.1, -3), (2.1, 4.6, 5.8), ["p", plates("front left right", ("k", 2, [(-3, 15.8), (5, 15.8), (5, 15.2), (-3, 15.2)]), mid=None)], pair=True)
b("chest", (-4.4, 11.3, -2.9), (8.8, 1.9, 5.8), ["p", plates("front", ("s", 2, [(0, 13.2), (1.6, 13.2), (.7, 11.3), (0, 11.3)]))])
b("chest", (-1.1, 10.7, -3.1), (2.2, 1.4, .9), ["p"])
b("chest", (2.4, 22.9, -3.2), (2.2, 1.2, 5), ["k"], rot=(0, 0, -8), pair=True)
# back: two capacitors feeding the reactor
b("chest", (-3.8, 18, 2.8), (7.6, 5.2, .9), ["p", plates("back", ("/", [(0, 20.6), (3.8, 20.6)]))])
b("chest", (1.2, 14, 2.8), (2.4, 8, 1.6), ["k", on("back", field(lambda x, y: ("l", 2) if y % 2 < .35 else None))], pair=True)
b("chest", (1.6, 19.6, 4.2), (1.6, 1.6, .6), ["s"], pair=True)
b("chest", (-.8, 13, 2.5), (1.6, 10, 1.3), ["s", on("back", field(lambda x, y: -2 if y % 1.4 < .25 else None))])
b("boosters", (1.4, 12.9, 2.9), (2, 1.3, 1.4), ["d", on("down", "g")], pair="same")
# arms: red wings jutting out over the shoulders, cables at the elbow
b("arm", (4.1, 13.6, -2.2), (4.1, 10.4, 4.4), ["d"])
b("arm", (4.1, 20.4, -2.9), (4.3, 3.1, 5.8), ["k", plates("left front", ("s", 2, [(-3, 21.2), (9, 21.2), (9, 20.4), (-3, 20.4)]), mid=None)])
b("arm", (4.6, 22.6, -3.2), (5.6, 1.2, 6.4), ["p", plates("up", ("/", [(4.6, 0), (10, 0)]), mid=None)], rot=(0, 0, -7), pivot=(5, 23, 0))
b("arm", (8.4, 20.8, -2.8), (1, 2.4, 5.6), ["p"], rot=(0, 0, 16))
b("arm", (4.2, 17.3, -2.4), (4.1, 2.8, 4.8), ["s", plates("left", ("k", 2, [(-.8, 20), (.8, 20), (.8, 17.3), (-.8, 17.3)])), plates("front", ("/", [(1, 20), (1, 17.3)]), mid=6.2)])
b("arm", (4, 13.3, -2.8), (4.9, 4, 5.6), ["p", plates("front", ("s", 2, [(0, 17.2), (1, 17.2), (.6, 14.4), (0, 14.4)]), ("/", [(1.6, 17.2), (1.6, 13.3)]), mid=6.4), plates("left", ("s", 2, [(-1.8, 16.4), (1.8, 16.4), (1.8, 15.6), (-1.8, 15.6)]))])
b("arm", (4.4, 16.8, -3), (4.2, .8, 6), ["k"])
b("arm", (8.8, 13.6, -1.2), (.7, 2.4, 2.4), ["l"])
b("hand", (4.1, 11.4, -2.3), (4.3, 2.1, 4.6), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.07 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.3, -2.7), (3.3, .9, .9), ["s"])
b("hand", (5.2, 11, -1), (2, .5, 2), ["k", on("down", "g")])
# legs
b("leg", (.02, 4.6, -2.2), (4.1, 7.6, 4.4), ["d"])
b("leg", (.1, 7.3, -2.7), (4.3, 4.6, 5.4), ["p", plates("front", ("/", [(1.4, 12), (1.8, 9.6), (.8, 7.3)]), mid=2.2)])
b("leg", (4.1, 8.4, -1.8), (.8, 3.4, 3.6), ["l", on("left", field(lambda z, y: ("p", 2) if abs(z) < 1.2 and 9 < y < 11.2 else None))])
b("leg", (1.1, 7.7, -3.1), (2.2, 3.2, .8), ["p"])
b("leg", (.5, 5.4, -3), (3.4, 2.1, 1.2), ["s", plates("front", ("/", [(0, 6), (1.7, 7)]), mid=2.2)])
b("leg", (.3, 4.9, 1.7), (3.6, 2.4, .9), ["k"])
b("boot", (.05, .9, -2.6), (4.2, 4.5, 5.2), ["p", plates("left", ("s", 2, [(-2.6, 5.4), (0, 5.4), (0, .9), (-1.4, .9)]), ("k", 2, [(.6, 5), (2, 5), (2, 3), (.6, 3)]))])
b("boot", (.6, 2.8, -3.1), (3.1, 2.7, .9), ["s", plates("front", ("k", 2, [(0, 5), (.7, 5), (.4, 3), (0, 3)]), mid=2.15)])
b("boot", (1.2, 1, -3), (1.9, 1.9, .8), ["p"])
b("boot", (4, 3, -1.4), (.8, 2.5, 3), ["k"], rot=(0, 0, 6), pivot=(4, 5.5, 0))
b("boot", (.6, 1.4, 2.3), (3, 3.8, 1), ["p"])
b("boot", (0, -.3, -3.5), (4.3, 1.5, 6.2), ["p"])
b("boot", (.4, -.3, -4.9), (3.5, 1.2, 1.7), ["s"])
b("boot", (.9, -.7, -1.3), (2.5, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.3, 11, 0), core=(0, 20.3, -5.3), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.4, 12.9, 3.6))])
