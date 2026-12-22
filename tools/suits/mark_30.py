from suitkit import Suit, field, on, reactor

S = Suit("mark_30", 'Mark XXX "Vela"', 'Mark XXX "Sail"', dict(p="#7f9bb5", s="#1c2129", r="#b3202f", d="#141820", g="#bfeaff"), metal=("p", "s", "d"))


def sash(x0, y0, slope, wide, ink="s", trim="r"):
    """Diagonal band with a thin cherry border on one side."""
    def draw(a, b):
        off = (b - y0) - (a - x0) * slope
        if 0 < off < wide:
            return ink, 3 if off > wide - .3 else 2
        return (trim, 3) if -.35 < off <= 0 else None
    return field(draw)


b = S.box
S.helmet("p", "s", "s")
# --- chest: everything leans the same way, from the right hip to the left shoulder
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 17.8, -2.9), (9.6, 6.2, 5.6), ["p", on("back", sash(0, 19.6, -.8, 1.6))])
b("chest", (-4.6, 17.9, -3.9), (9.2, 5.7, 1.2), ["p", on("front", sash(0, 17.6, .8, 1.5))])
b("chest", (.6, 21.4, -4.3), (4, 2.3, .8), ["p"], rot=(0, 0, 14))
b("chest", (-4.7, 17.4, -4.2), (3.2, 2, .8), ["s"], rot=(0, 0, 14))
b("reactor", (-1.6, 19.4, -4.6), (3.2, 3.2, .9), ["s", reactor(0, 21, 1.6, 7, "r")])
b("chest", (-3.5, 15.4, -3.3), (6.6, 1.5, .9), ["p"], rot=(0, 0, 9))
b("chest", (-3.2, 13.6, -3.2), (6.2, 1.5, .9), ["s"], rot=(0, 0, 9))
b("chest", (-2.9, 12.5, -3), (5.6, 1, .7), ["p"], rot=(0, 0, 5))
b("chest", (3.7, 9, -1.6), (.9, 3.2, 3.2), ["p", on("left", sash(0, 10, .7, .9))], rot=(0, 0, 8), pair="same")
b("chest", (1, 18.4, 2.6), (3.2, 4.4, .8), ["s"])
b("chest", (3.2, 12.6, -2.5), (1.4, 5, 5), ["p", on("left right", sash(0, 14, .7, 1.2))], pair=True)
b("chest", (-4.4, 11.3, -2.7), (8.8, 1.2, 5.4), ["s", on("front", field(lambda x, y: ("r", 3) if abs(x - y + 11.9) < .5 else None))])
b("chest", (-2.8, 23.8, -2.4), (5.6, .7, 4.8), ["s"])
# --- back: a mast and a folded triangular sail
b("chest", (-1, 12.8, 2.4), (2, 10.6, 1.2), ["s"])
b("chest", (1.4, 13, 3.4), (.7, 13.6, .7), ["s"], rot=(-6, 0, 14), pivot=(1.7, 13, 3.6))
for n, (x, y, h) in enumerate(((-.6, 14, 9.6), (-2, 13.8, 7), (-3.4, 13.6, 4.4))):
    b("chest", (x, y, 3.5 - n * .12), (1.6, h, .4), ["p" if n != 1 else "r", on("back", field(lambda a, y: -1 if abs((y * .9) % 2 - 1) < .15 else None))], rot=(-6, 0, 14), pivot=(1.7, 13, 3.6))
b("boosters", (1.6, 14.6, 2.4), (1.8, 2.4, 1.2), ["d", on("down back", "g")], pair="same")
# --- arms: one tall pauldron on the left, a bare right shoulder with a blade fin on the forearm
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.4, -3), (5, 3.8, 6), ["p", on("left", sash(0, 21, .7, 1.1)), on("front", sash(6.5, 21, .7, 1.1))], side="l")
b("arm", (6.4, 22.8, -2.9), (1.2, 5.6, 5.6), ["p", on("left right", sash(0, 25, .7, 1.2))], rot=(0, 0, -12), side="l")
b("arm", (6.8, 28, -1.6), (.8, 1.2, 3.6), ["r"], rot=(0, 0, -12), pivot=(7, 22.8, 0), side="l")
b("arm", (9, 19.4, -2), (.7, 3.4, 4), ["s"], rot=(0, 0, 8), side="l")
b("arm", (4, 21.4, -2.4), (4.3, 2.7, 4.8), ["s", on("left", field(lambda z, y: ("r", 3) if abs(y - 22) < .16 else None))], side="r")
b("arm", (4.2, 18.4, -2.4), (4.1, 2.3, 4.8), ["p", on("left front back", field(lambda a, y: ("s", 2) if y < 19.2 else None))])
b("arm", (4, 13.8, -2.5), (4.4, 4.2, 5), ["p", on("left", sash(0, 15.4, .7, 1.1)), on("front", sash(6.2, 15.4, .7, 1.1))], side="l")
b("arm", (4, 13.8, -2.7), (4.7, 4.4, 5.4), ["s", on("left front back", field(lambda a, y: ("r", 3) if abs(y - 17.4) < .16 else None))], side="r")
b("arm", (8.6, 14, -2.2), (.6, 3.6, 6), ["p"], side="r")
b("arm", (8.7, 14.4, 3), (.45, 5.2, 3.6), ["p", on("left right", field(lambda z, y: ("r", 3) if z > 6 else None))], rot=(-24, 0, 0), pivot=(8.8, 15.4, 3), side="r")
b("arm", (8.72, 17.6, 4.4), (.4, 4.2, 2.2), ["p"], rot=(-24, 0, 0), pivot=(8.8, 15.4, 3), side="r")
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["s", on("front left back", field(lambda a, y: ("p", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.2, -2.6), (4, 4.7, 5.2), ["p", on("front", sash(2.1, 8.6, .8, 1.2)), on("left", sash(0, 8.6, .8, 1.2)), on("back", sash(2.1, 8.6, -.8, 1.2))])
b("leg", (.8, 5.5, -3), (2.7, 2, 1.2), ["s"], rot=(0, 0, 7))
b("leg", (4.1, 7.4, -.4), (.5, 3.6, 2.8), ["p"], rot=(-14, 0, 0))
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", sash(0, 1.4, .8, 1.2)), on("back", sash(2.1, 1.4, -.8, 1.2))])
b("boot", (.8, 1.2, -3), (2.6, 3.6, .8), ["s", on("front", field(lambda x, y: ("r", 3) if abs(y - 3 - (x - 2) * .8) < .2 else None))])
b("boot", (.4, -.4, -4.6), (3.4, 1.5, 2.4), ["s"])
b("boot", (1.8, .8, 2.3), (.5, 4, 2.4), ["p", on("left right", field(lambda z, y: ("r", 3) if z > 4.1 else None))], rot=(-16, 0, 0))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 21, -4.7), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.5, 14.6, 3))])
