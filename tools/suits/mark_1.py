"""Mark I, cave armour of the first film: welded iron, one pointed breastplate, flamethrower on the right arm, splayed shin slabs."""
from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("mark_1", 'Mark I "Fornace"', 'Mark I "Furnace"', dict(p="#85888b", s="#5d5f63", r="#7b5b45", b="#b9923c", d="#232426", g="#eef6ff"), metal=("p", "s", "b", "d"))
b = S.box
S.helmet("p", "s")


def scrap(c):
    """Hammered sheet: dull patches, rust creeping up from the lower edge."""
    def mark(x, y):
        n = (int(x * 4 + 80) * 7 + int(y * 4 + 80) * 13) % 97
        return ("r", 2) if n == 0 else -1 if n in (3, 4, 17) else 1 if n == 29 else None
    c.each(mark)


four = rivets("p", (0, 0), (1, 0), (0, 1), (1, 1))
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.4, 5), ["d"])
# breastplate: a single forged piece, widest at the armpits, ending in a point on the belly
b("chest", (-5, 18.4, -3.6), (10, 5.4, 7), ["p", scrap, plates("front", ("/", [(0, 23), (3.4, 22.6), (4.8, 21)]), ("/", [(3.2, 18), (4.2, 21.4)])), on("back", four)])
b("chest", (-4, 18.8, -4.5), (8, 3.9, 1.2), ["p", scrap, rivets("p", (0, 0), (1, 0), (0, 1), (1, 1), (.25, 0), (.75, 0))])
b("reactor", (-1.6, 19.2, -5), (3.2, 3.2, .7), ["s", reactor(0, 20.8, 1.55, 8, "p")])
b("chest", (-3.5, 16.7, -4.1), (7, 2.3, 1.6), ["p", scrap, plates("front", ("/", [(0, 18.2), (3.4, 18.2)]))])
b("chest", (-2.3, 15.2, -3.8), (4.6, 1.7, 1.4), ["p", scrap])
b("chest", (-1.1, 14.1, -3.5), (2.2, 1.3, 1.1), ["p", four])
b("chest", (2.4, 14, -3), (2.2, 3.4, 5.8), ["s", on("front left right", field(lambda a, y: -2 if y % 1 < .25 else None))], pair=True)
b("chest", (-4.7, 11.5, -3), (9.4, 1.9, 6), ["s", scrap, rivets("p", (.05, .4), (.3, .4), (.7, .4), (.95, .4))])
b("chest", (-1.5, 9.8, -3.4), (3, 3, .8), ["p", four, plates("front", ("d", 1, [(0, 9.6), (.35, 10.4), (0, 11)]))])
b("chest", (3.7, 9.7, -2), (1.2, 3, 4), ["p", scrap, four], pair=True)
# gorget the head sinks into
b("chest", (-4.6, 23.4, -4.6), (9.2, 1.2, 1.2), ["s", rivets("p", (.1, 0), (.9, 0))])
b("chest", (3.7, 23.4, -3.6), (1.2, 1.2, 7), ["s"], pair=True)
# back: battery box, straps, two exhausts
b("chest", (-3, 14, 2.4), (6, 8, 1.8), ["s", scrap, on("back", four, field(lambda x, y: ("d", 1) if abs(x) < 1.8 and 15.4 < y < 18 and y % .9 < .4 else None))])
b("chest", (-1.1, 18.8, 4), (2.2, 2.2, .7), ["b", on("back", field(lambda x, y: ("d", 1) if abs(x) < .3 or abs(y - 19.9) < .3 else None))])
b("chest", (1.7, 21, 3.2), (1.3, 3.6, 1.3), ["r", on("up", "d")], pair=True)
b("boosters", (1.6, 12.8, 3.2), (1.6, 1.5, 1.4), ["d", on("down", "g")], pair="same")
# shoulders: square boxes with a hinge, bare cables under them
b("arm", (4, 13.2, -2.3), (4.2, 10.8, 4.6), ["d"])
b("arm", (4.2, 20.2, -3.2), (5, 4.2, 6.4), ["p", scrap, on("front left back", four), plates("left", ("/", [(-3.2, 21.6), (3.2, 21.6)]))])
b("arm", (4.8, 24.2, -2.2), (3.8, .7, 4.4), ["s", rivets("p", (0, 0), (1, 0), (0, 1), (1, 1))])
b("arm", (9, 21.2, -1), (.7, 1.6, 2), ["b"])
b("arm", (4.6, 18.4, -2.6), (3.8, 1.6, 5.2), ["s"])
b("arm", (4.9, 17.5, -2.9), (.7, 3, .7), ["r"], side="l")
b("arm", (7.2, 17.5, -2.9), (.7, 3, .7), ["b"], side="l")
b("arm", (4, 13.1, -3), (5, 4.6, 6), ["p", scrap, on("front left back", four), plates("front left back", ("/", [(-9, 15.4), (19, 15.4)]), mid=None)])
# right arm: flamethrower, brass tank and the nozzle over the fist
b("arm", (9, 12.6, -1.9), (1.8, 5.6, 1.8), ["b", on("front left back right", field(lambda a, y: ("d", 1) if abs(y - 14) < .2 or abs(y - 16.8) < .2 else None))], side="r")
b("arm", (9.3, 18.2, -1.5), (1.2, .8, 1.2), ["r"], side="r")
b("arm", (8.8, 10.6, .3), (1.5, 7, 1.5), ["s", on("down", "g")], side="r")
b("arm", (8.7, 10.4, .2), (1.7, 1.2, 1.7), ["d", on("down", "g")], side="r")
b("arm", (5, 17.4, -3.5), (2.6, .8, .8), ["b"], side="r")
# left arm: the slab he hits with
b("arm", (8.8, 12.4, -2.6), (1, 5.6, 5.2), ["p", scrap, on("left", four)], side="l", rot=(0, 0, 5))
b("hand", (4, 11.4, -2.4), (4.4, 2, 4.8), ["s", on("front back", field(lambda x, y: -2 if (x - 4) % 1.1 < .25 else None))])
b("hand", (4.3, 12.4, -2.8), (3.9, 1, 1), ["p", four])
# legs: square cuisses, bolted braces, big flared shin slabs
b("leg", (.02, 4.6, -2.3), (4.1, 7.6, 4.6), ["d"])
b("leg", (.1, 8.2, -2.9), (4.5, 3.4, 5.8), ["s", scrap, on("front left back", four)])
b("leg", (.7, 8.8, -3.4), (3.2, 2.4, .8), ["p", four])
b("leg", (4.3, 5.4, -.6), (.8, 5.4, 1.2), ["p", rivets("s", (0, 0), (0, 1))])
b("leg", (.4, 5.7, -3.1), (3.6, 2, 1.4), ["p", scrap, rivets("s", (0, .5), (1, .5))])
b("leg", (1.2, 6.1, -3.6), (2, 1.2, .8), ["b"])
b("boot", (.05, -.2, -2.6), (4.2, 5.6, 5.2), ["s", scrap])
b("boot", (.1, .8, -3.7), (4.6, 4.4, 1), ["p", scrap, four], rot=(7, 0, 0), pivot=(2, 5, -3))
b("boot", (4.2, .8, -2.8), (.9, 4.4, 5.4), ["p", scrap, on("left", four)], rot=(0, 0, 7), pivot=(4.2, 5, 0))
b("boot", (.4, 1, 2.4), (3.4, 4.2, .9), ["p", four])
b("boot", (.1, -.4, -4.8), (4.2, 1.8, 2.4), ["p", scrap, rivets("s", (0, 0), (1, 0))])
b("boot", (.3, -.6, -3.8), (3.8, .4, 6.4), ["d"])
S.points.update(hand=(9.5, 10.4, 1), core=(0, 20.8, -5.1), thrust=[("chest", (2.4, 12.8, 3.9))])
