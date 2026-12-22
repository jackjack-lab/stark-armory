from suitkit import Suit, field, on, reactor, rivets

S = Suit("mark_1", 'Mark I "Fornace"', 'Mark I "Furnace"', dict(p="#6f5a4d", s="#a9793a", b="#3f3835", d="#241f1f", g="#ff8a2a"), metal=("p", "s", "b"))


def weld(y0, slope=0, along="x"):
    """Hand-made weld: a bead of short bright steps, never straight."""
    def ink(a, b):
        t, c = (a, b) if along == "x" else (b, a)
        off = c - y0 - t * slope - (.18 if int(t * 1.4 + 40) % 3 == 0 else -.1 if int(t * 1.4 + 40) % 5 == 1 else 0)
        if abs(off) < .2:
            return ("s", 3) if int(t * 3 + 90) % 2 else ("s", 1)
        return -2 if -.5 < off <= -.2 else None
    return field(ink)


def soot(top):
    """Soot that climbs in steps from the bottom."""
    return on("front left right back", field(lambda a, y: ("b", 1) if y < top + (int(a * 1.1 + 30) % 3) * .35 else None))


def bolts(*spots):
    return on("front left", rivets("s", *spots))


b = S.box
S.helmet("p", "s")
# --- chest: a barrel of plates welded by hand
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5.2, 16.2, -3.9), (10.4, 7.2, 7.6), ["p", on("front", weld(17.1, .05)), on("left right", weld(20, -.12)), rivets("s", (0, .05), (.95, .08), (0, .9))])
b("chest", (-4.4, 17.6, -5), (8.8, 5, 1.6), ["p", on("front", weld(3.3, 0, "y")), bolts((0, 0), (.96, 0), (.02, .95), (.94, .9), (.2, .02))])
b("chest", (-4.6, 14, -3.5), (9.2, 3, 7), ["b", on("front", weld(15.4, -.06))])
b("chest", (-3.8, 12, -3.2), (4.2, 2.6, 6.2), ["p", bolts((.05, .1), (.05, .8))])
b("chest", (.2, 11.8, -3), (3.8, 2.5, 5.8), ["s", soot(12.3)])
b("chest", (-2, 18, -5.5), (4, 4, 1), ["b", rivets("s", (0, 0), (1, 0), (0, 1), (1, 1))])
b("reactor", (-1.6, 18.4, -5.8), (3.2, 3.2, .5), ["b", reactor(0, 20, 1.6, 6, "s")])
b("chest", (2.8, 18.2, -5.6), (1.6, 2.2, .8), ["s", bolts((0, 0), (.8, .8))])
b("chest", (-4.7, 21, -5.5), (2.4, 1.6, .9), ["b", bolts((0, .2), (.9, .4))], rot=(0, 0, 7))
b("chest", (-4.6, 11.1, -3.4), (9.2, 1.3, 6.8), ["b", on("front", field(lambda x, y: ("s", 3) if abs(x) < 1.2 and abs(x) > .7 or abs(x) < 1.2 and abs(y - 11.7) > .4 else None))])
b("chest", (-4, 23.2, -3), (8, 1, 5.8), ["b"])
b("leg", (1, 10.2, -3.4), (2.6, 1.9, .8), ["b", bolts((.1, .6), (.8, .6))])
# --- back: boiler, chimney, pressure valve
b("chest", (-3.4, 13, 3.4), (6.8, 9.6, 3.2), ["s", on("back", weld(18, .04)), soot(14.2)])
b("chest", (-2.6, 12.4, 5.4), (5.2, 10.6, 2.2), ["s", on("back", field(lambda x, y: ("d", 0) if 14.4 < y < 17 and abs(x) < 1.7 and (y * 1.6) % 1 < .5 else ("g", 2) if 14.4 < y < 17 and abs(x) < 1.7 else -2 if abs(y - 20) < .2 else None))])
for y in (13.4, 21):
    b("chest", (-3.7, y, 3.2), (7.4, .8, 4.7), ["b", on("back", rivets("s", (.05, .3), (.35, .3), (.65, .3), (.95, .3)))])
b("chest", (1.4, 22.6, 4.9), (1.8, 6.2, 1.8), ["b", field(lambda a, y: 1 if abs(y - 25.6) < .3 else None)], rot=(8, 0, 0))
b("chest", (1.1, 28, 5.6), (2.4, .9, 2.4), ["b", on("up", field(lambda x, z: ("g", 2) if abs(x - 2.3) < .7 and abs(z - 6.8) < .7 else None))], rot=(8, 0, 0), pivot=(2.3, 22.6, 5.8))
b("chest", (-2.6, 22.6, 4.8), (1.6, 1.8, 1.6), ["s"])
b("chest", (-3, 24.2, 5.2), (2.4, .5, .8), ["b"])
b("boosters", (-3.1, 11.4, 4.2), (1.8, 1.6, 1.8), ["b", on("down", "g")], pair="same")
b("chest", (3.8, 14.4, 3.6), (.9, 6.4, .9), ["b"], pair=True)
# --- shoulders: uneven caps, a pipe that runs from the boiler
b("arm", (3.9, 13.6, -2.3), (4.4, 10.6, 4.6), ["d"])
b("arm", (4, 20.6, -3.3), (5.4, 3.9, 6.6), ["p", on("left", weld(22, .1)), bolts((.05, .1), (.85, .15))])
b("arm", (4.5, 24.3, -2.4), (4.2, .8, 4.8), ["b"])
b("arm", (4.4, 19.2, -2.8), (4.6, 1.8, 5.6), ["b", soot(19.6)])
b("arm", (9.2, 21.2, -1.4), (.8, 2.4, 2.8), ["s", bolts((.1, .1), (.8, .8))])
# the right forearm is a flamethrower, the left one a riveted cuff
b("arm", (4, 13.6, -3.2), (5.6, 5, 6.4), ["b", bolts((.05, .05), (.9, .1), (.05, .9))], side="r")
b("arm", (9.2, 13.2, -4), (2, 3, 7.6), ["s", on("left", weld(14.6, .05))], side="r")
b("arm", (9.5, 11.6, -2.6), (1.4, 2, 1.8), ["d", on("down", "g")], side="r")
b("arm", (9.7, 16.4, -2), (.9, 4, .9), ["b"], rot=(0, 0, 14), side="r")
b("arm", (5, 14.2, -3.8), (3.2, 3.6, .8), ["p", bolts((.05, .05), (.9, .9))], side="r")
b("arm", (4, 13.8, -2.8), (4.8, 4.2, 5.6), ["p", bolts((.05, .1), (.9, .1), (.5, .8))], side="l")
b("arm", (3.95, 17, -3), (5, .9, 6), ["s"], side="l")
b("hand", (3.8, 11, -2.6), (4.8, 2.9, 5.2), ["b", on("front left", field(lambda a, y: ("p", 3) if y < 11.6 and int(a * 1.3 + 9) % 2 else None))])
b("hand", (5.2, 10.7, -1), (2, .5, 2), ["d", on("down", "g")])
b("hand", (4.2, 12, -3.1), (4, 1.2, .8), ["p", on("front", rivets("s", (0, .3), (.5, .3), (1, .3)))])
# --- legs: stove pipes
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.1, 7.8, -2.9), (4.6, 4, 5.8), ["p", on("front", weld(9.6, .1)), bolts((.7, .05))])
b("leg", (.5, 5.6, -3.3), (3.6, 2.4, 1.6), ["s", bolts((0, .4), (.9, .4))])
b("leg", (4.5, 8.4, -1.4), (.8, 2.6, 2.8), ["b"])
b("leg", (.3, 5, 1.6), (3.8, 2.6, 1.3), ["b"])
b("boot", (.05, -.3, -2.9), (4.7, 5.5, 5.9), ["p", on("front left", weld(3.6, -.08)), soot(.8)])
b("boot", (.02, 4.6, -3.1), (4.9, .9, 6.3), ["b"])
b("boot", (.3, -.4, -4.8), (4.2, 2, 2.2), ["b", on("up front", rivets("s", (.1, .2), (.8, .2)))])
b("boot", (1, 1.6, 2.6), (2.4, 2.8, .9), ["s", on("back", weld(3, .1))])
b("leg", (1, 8.6, 2.5), (2.6, 2.6, .8), ["b", on("back", weld(9.8, -.1))])
b("boot", (4.6, .6, -1.6), (.8, 3.4, 1.2), ["s"])
b("boot", (.9, -.6, -1.4), (2.4, .4, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.7, 0), core=(0, 20, -5.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 11.4, 5.1))])
