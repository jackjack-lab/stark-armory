"""Mark V, the suitcase suit of Monaco: silver bands on chest and belly between red flanks, everything thin and folded."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_5", 'Mark V "Origami"', 'Mark V "Origami"', dict(p="#b3161b", s="#b4b9bf", k="#6c0f12", d="#28292e", g="#e4f7ff"), metal=("s", "d"))
b = S.box
S.helmet("s", "p")


def ribs(step, faces="front back left right"):
    """The thin leaves the case unfolds into."""
    return on(faces, field(lambda a, y: -2 if y % step < .25 else 1 if y % step < .5 else None))


b("chest", (-4, 11.8, -2.2), (8, 12.1, 4.4), ["d"])
b("chest", (-4.4, 19, -2.6), (8.8, 4.6, 5.2), ["p"])
# silver yoke with vertical slots, red breasts beside it
b("chest", (-3.4, 21.4, -3.2), (6.8, 2, 1), ["s", on("front", field(lambda x, y: -2 if abs(x) > 1.7 and abs(x) % .6 < .25 and y < 23 else None))])
b("chest", (-1.8, 18.8, -3.7), (3.6, 3.6, .9), ["s", plates("front", ("d", 1, [(1.4, 22.6), (2, 22.6), (2, 21.4)]), ("/", [(1.7, 20.4), (1, 18.8)]))])
b("reactor", (-1.35, 19.3, -4), (2.7, 2.7, .6), ["s", reactor(0, 20.65, 1.3, 10, "s")])
b("chest", (1.9, 18.2, -3.3), (2.3, 3.1, .9), ["p", plates("front", ("k", 2, [(1.9, 18.2), (3, 18.2), (1.9, 19.6)]))], rot=(0, -10, 0), pivot=(1.9, 20, -3.3), pair=True)
b("chest", (2.2, 23, -2.5), (1.9, .7, 4), ["s"], rot=(0, 0, -12), pair=True)
for k, (y, w) in enumerate(((17.2, 2.3), (15.9, 2.2), (14.6, 2.1), (13.3, 2.0))):
    b("chest", (-w, y, -3.1 + k * .08), (2 * w, 1.15, .9), ["s", plates("front", ("/", [(.7, y), (.7, y + 1.2)]), ("+", [(0, y + .5), (.6, y + .5)]))])
    b("chest", (w - .1, y + .1, -2.8 + k * .05), (4.1 - w, 1, 5.2), ["s", on("front", field(lambda x, y: -1 if abs(x) > 3 else None))], pair=True)
b("chest", (-4.1, 11.5, -2.6), (8.2, 1.7, 5.2), ["p", plates("front", ("s", 2, [(0, 13.2), (1.5, 13.2), (.7, 11.5), (0, 11.5)]))])
b("chest", (-.8, 10.9, -2.7), (1.6, 1.3, .8), ["s"])
# back: the case lid, folded flat, with its handle
b("chest", (-3.3, 17.6, 2.4), (6.6, 5.8, 1), ["p", plates("back", ("s", 2, [(0, 23), (1.8, 23), (1.8, 18), (0, 18)]), ("/", [(3.3, 20.6), (0, 20.6)]))])
b("chest", (-1.2, 21.2, 3.3), (2.4, .6, .8), ["d"])
b("chest", (-2.6, 13.2, 2.1), (5.2, 4.2, .9), ["s", ribs(1)])
b("boosters", (1.2, 18.3, 3.3), (1.4, 1.2, .5), ["d", on("back", field(lambda x, y: ("g", 3) if abs(y - 18.9) < .3 else None))], pair="same")
# arms: silver leaves on the upper arm, red outside
b("arm", (4.1, 13.6, -2), (3.8, 10.4, 4), ["d"])
b("arm", (4, 21.2, -2.6), (4.4, 2.5, 5.2), ["p", plates("left", ("/", [(-2.6, 22.6), (2.6, 22.6)]))])
b("arm", (4.4, 23.7, -1.9), (3.4, .6, 3.8), ["p"])
b("arm", (4.8, 20.4, -2.3), (3.8, 1.1, 4.6), ["k"], rot=(0, 0, 8))
for y in (19.3, 18.2, 17.1):
    b("arm", (4.1, y, -2.2), (3.9, .95, 4.4), ["s"])
b("arm", (4, 13.5, -2.3), (4.1, 3.5, 4.6), ["s", ribs(1.15), plates("front", ("p", 2, [(.9, 17), (2.2, 17), (2.2, 13.4), (1.2, 13.4)]), mid=6.05)])
b("arm", (7.8, 13.6, -1.7), (.8, 3.6, 3.4), ["p", plates("left", ("s", 2, [(-.5, 17), (.5, 17), (.5, 15.6), (-.5, 15.6)]))])
b("arm", (8.3, 14, -.7), (.6, 2, 1.4), ["s", rivets("d", (0, 0), (1, 1))])
b("hand", (4.1, 11.5, -2), (4, 2, 4), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1 < .2 and y < 12.8 else None))])
b("hand", (4.5, 12.4, -2.4), (3.1, .8, .8), ["s"])
b("hand", (5.1, 11.1, -.9), (1.9, .5, 1.8), ["s", on("down", "g")])
# legs: silver front, red outside, a thin red greave
b("leg", (.02, 4.6, -1.9), (3.8, 7.6, 3.8), ["d"])
b("leg", (.1, 7.6, -2.3), (3.8, 4.2, 4.6), ["s", ribs(1.4, "left back"), plates("front", ("/", [(.9, 11.8), (.6, 7.6)]), ("/", [(0, 9.6), (.8, 9.6)]), mid=2)])
b("leg", (2.9, 7.9, -2.6), (1.3, 3.8, 4.2), ["p", plates("left", ("/", [(-2.6, 9.8), (1.6, 9)]))])
b("leg", (.7, 5.7, -2.6), (2.7, 1.9, .9), ["p"])
b("leg", (1.3, 6, -2.95), (1.5, 1.2, .6), ["s"])
b("leg", (.3, 5, 1.4), (3.2, 2.3, .7), ["s", ribs(.8)])
b("boot", (.05, .8, -2.2), (3.9, 4.6, 4.4), ["p", plates("front", ("k", 2, [(0, 2.4), (.8, 1), (0, 1)]), ("/", [(1.3, 5.4), (.9, .8)]), mid=2), plates("left", ("s", 2, [(-.4, 5.2), (.7, 5.2), (.7, 1.6), (-.4, 1.6)]))])
b("boot", (1.2, 1.8, -2.6), (1.6, 3.3, .7), ["p"])
b("boot", (.7, 1.6, 1.9), (2.5, 3, .6), ["s", ribs(1)])
b("boot", (0, -.3, -3.1), (4, 1.3, 5.4), ["p"])
b("boot", (.5, -.3, -4.3), (3, 1, 1.4), ["s"])
b("boot", (.9, -.7, -1.2), (2.2, .5, 2.3), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.6, -4.1), thrust=[("boot", (2, -.7, 0)), ("chest", (1.9, 18.3, 3.7))])
