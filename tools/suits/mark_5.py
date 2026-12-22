from suitkit import Suit, field, on, reactor

S = Suit("mark_5", 'Mark V "Origami"', 'Mark V "Origami"', dict(p="#dcdad6", o="#f2691f", s="#a3a4ab", d="#33353c", g="#ffd9b0"))


def fold(*creases):
    """Folded sheet: each crease (a0, b0, slope) is lit on one side and shaded on the other."""
    def ink(a, y):
        shift = 0
        for a0, b0, m in creases:
            off = y - b0 - (a - a0) * m
            if abs(off) < .17:
                return "s", 1
            shift += 0 if off > 0 else -1
        return max(shift, -2) or None
    return field(ink)


def flap(side):
    """A turned corner shows the orange back of the sheet."""
    def paint(c):
        n = min(c.w, c.h, 5)
        for i in range(n):
            for j in range(n - i):
                x = i if side < 0 else c.w - 1 - i
                c.set(x, c.h - 1 - j, "o", 3 if i + j < n - 1 else 1)
    return on("front", paint)


b = S.box
S.helmet("p", "o")
# --- chest: a suitcase that unfolded: thin triangles over a dark frame
b("chest", (-4.1, 11.6, -2.3), (8.2, 12.6, 4.6), ["d"])
b("chest", (-4.5, 19.2, -2.7), (9, 4.8, 5.2), ["p", on("left right", fold((0, 21.5, .8)))])
b("chest", (.2, 18, -3.5), (4.2, 5.6, 1), ["p", on("front", fold((2.3, 20.8, 1.1), (3.6, 20, -.9)))], rot=(0, -12, 0), pivot=(.2, 20, -3.5), pair=True)
b("chest", (.9, 15.6, -3.2), (3.4, 3.4, .5), ["o", on("front", field(lambda x, y: -1 if y - 17 > abs(x) - 2.6 else None))], rot=(0, 0, 45), pivot=(2.6, 17.3, -3), pair=True)
b("chest", (1, 15, -3), (3, 2.6, .7), ["p", on("front", fold((2.5, 16.3, .9)))], rot=(0, 0, 24), pair=True)
b("chest", (-1.7, 18.8, -4), (3.4, 3.4, .5), ["s"], rot=(0, 0, 45), pivot=(0, 20.5, -4))
b("reactor", (-1.5, 19, -4.4), (3, 3, .6), ["p", reactor(0, 20.5, 1.5, 3, "o")])
b("chest", (-1.1, 12.9, -2.9), (2.2, 2.2, .6), ["p", on("front", fold((0, 13.3, 1)))], rot=(0, 0, 45), pivot=(0, 14, -2.9))
b("chest", (1.4, 12.7, -2.7), (2.2, 2, .6), ["s", on("front", fold((2.5, 13.2, -1)))], pair=True)
b("chest", (3.5, 12.4, -2.1), (.9, 5.4, 4.2), ["p", on("left right", fold((0, 15, 1.2), (0, 13, -.8)))], rot=(0, 0, -4), pair=True)
b("chest", (-4.3, 11.2, -2.5), (8.6, .9, 5), ["o"])
b("leg", (1.8, 9.2, -3), (2, 2.8, .4), ["p", on("front", fold((2.8, 10.4, 1.1)))], rot=(14, 0, 12), pivot=(2.6, 11.8, -2.8))
b("chest", (4.1, 8.6, -1.4), (.4, 3.2, 2.8), ["p", on("left", fold((0, 10, 1.2)))], rot=(0, 0, 14), pivot=(4.2, 11.6, 0), pair="same")
b("chest", (-2.6, 23.8, -2.2), (5.2, .6, 4.6), ["o"])
# --- back: the case handle and two folded wings
b("chest", (.3, 14, 2.3), (3.9, 8.6, .7), ["p", on("back", fold((2.2, 19, 1.3), (2.2, 16, -1.1)))], rot=(0, 9, 0), pair=True)
b("chest", (.8, 15.8, 3.2), (3.4, 3.4, .4), ["o"], rot=(0, 12, 45), pivot=(2.6, 18, 3.2), pair=True)
b("chest", (.9, 17.6, 3.5), (3.6, 4.4, .4), ["p", on("back", fold((2.7, 19.8, .9)))], rot=(-10, 14, 14), pivot=(1, 21, 3.4), pair=True)
b("chest", (1.4, 21.6, 3), (.6, 2, 1.4), ["s"], pair=True)
b("chest", (-2, 22.9, 3.9), (4, .7, .7), ["o"])
b("boosters", (1.6, 12.6, 2.4), (1.6, 1.6, 1.2), ["d", on("down back", "g")], pair="same")
# --- arms: a folded triangle stands on each shoulder
b("arm", (3.9, 13.6, -2.1), (4, 10.6, 4.2), ["d"])
b("arm", (4, 20.4, -2.6), (4.3, 3.7, 5.2), ["p", on("left front", fold((0, 22, .9)))])
b("arm", (6, 20.8, -2.9), (3.6, 3.6, .4), ["p", on("front", fold((7.8, 22.6, 1)))], rot=(0, 0, 45), pivot=(7.8, 22.4, -2.9))
b("arm", (6, 20.8, 2.5), (3.6, 3.6, .4), ["o"], rot=(0, 0, 45), pivot=(7.8, 22.4, 2.6))
b("arm", (7.8, 21.6, -2.4), (3, .4, 4.8), ["p", on("up", fold((9, 0, 1.3)))], rot=(0, 0, 32), pivot=(7.8, 21.8, 0))
b("arm", (8.1, 18.8, -1.7), (.4, 3.4, 3.4), ["o"], rot=(45, 0, 0))
b("arm", (4, 13.8, -2.4), (4.2, 4.2, 4.8), ["p", on("left front", fold((0, 15.8, 1.1), (6, 15, -1)))])
b("arm", (8, 14, -1.5), (.6, 3, 3), ["s", on("left", fold((0, 15.5, -1)))], rot=(45, 0, 0))
b("arm", (4.4, 17.6, -2.7), (3.4, .5, 5.4), ["o"])
b("hand", (3.8, 11.5, -2.2), (4.3, 2.4, 4.4), ["d", on("front left", field(lambda a, y: ("p", 2) if y > 13 - abs(a - 6) * .4 else None))])
b("hand", (4.4, 11.9, -2.7), (3, 1.7, .6), ["p", flap(1)])
b("hand", (5.2, 11.1, -1), (2, .5, 2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.3, 7.4, -2.5), (3.8, 4.4, 5), ["p", on("front left", fold((2, 9.6, 1.2)))])
b("leg", (.8, 8, -2.9), (2.7, 2.7, .5), ["p", on("front", fold((2.1, 9.3, 1)))], rot=(0, 0, 45))
b("leg", (1.1, 5.2, -2.9), (2, 2, .9), ["o"], rot=(0, 0, 45))
b("leg", (4, 7.8, -1.4), (.4, 2.8, 2.8), ["s"], rot=(45, 0, 0))
b("boot", (.1, -.3, -2.4), (4, 5.3, 4.8), ["p", on("front left", fold((2, 2.6, -1.1), (0, 1.6, .9)))])
b("boot", (1, 2.6, -2.8), (2.2, 2.2, .7), ["o"], rot=(0, 0, 45))
b("boot", (.4, -.4, -4.4), (3.4, 1.3, 2.2), ["p", on("up", fold((2.1, -3.4, 1)))])
b("boot", (.9, .8, -3.6), (2.4, 1, 1.4), ["s"], rot=(28, 0, 0))
b("boot", (3.9, 1.2, -1.2), (.5, 2.5, 2.5), ["o"], rot=(45, 0, 0))
b("leg", (.9, 8.2, 2.1), (2.5, 2.5, .6), ["p", on("back", fold((2.1, 9.4, 1)))], rot=(0, 0, 45))
b("arm", (5, 14.4, 2.1), (2.4, 2.4, .6), ["s", on("back", fold((6.2, 15.6, 1)))], rot=(0, 0, 45))
b("boot", (1.6, 1, 2.2), (1, 3.4, .9), ["s"], rot=(-12, 0, 0))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11.1, 0), core=(0, 20.5, -4.5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 12.6, 3))])
