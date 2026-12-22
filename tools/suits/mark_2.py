from suitkit import Suit, field, on, reactor

S = Suit("mark_2", 'Mark II "Brina"', 'Mark II "Frost"', dict(p="#d9e6ee", s="#86bcd8", d="#2f3842", g="#a8f0ff"), metal=("p", "d"))


def lines(*xs, low=-99, high=99):
    """Thin lines that run lengthwise and stop at different heights."""
    def ink(a, y):
        for n, x in enumerate(xs):
            if abs(abs(a) - x) < .13 and low + n * .7 < y < high - n * .5:
                return "s", 1
    return field(ink)


def rime(c):
    """Frost on the upper edge: pale teeth of different length."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            for j in range((2, 1, 1, 3, 1, 2, 1)[i % 7]):
                c.set(i, j, "p", 4)


b = S.box
S.helmet("p", "p", "d")
# --- chest: long tapering plates, waist drawn in
b("chest", (-4.2, 11.6, -2.4), (8.4, 12.6, 4.8), ["d"])
b("chest", (-4.7, 18.6, -2.9), (9.4, 5.4, 5.6), ["p", on("left right", lines(.6, 1.6))])
b("chest", (.2, 18.2, -3.8), (4.4, 5.6, 1.4), ["p", on("front", lines(2.4, 3.3, 4, low=18.6, high=23.4))], rot=(0, -10, 0), pivot=(.2, 20, -3.8), pair=True)
b("chest", (.6, 16.4, -3.4), (3.4, 2.2, 1.2), ["s", on("front", lines(1.4, 2.4))], rot=(0, -8, 8), pivot=(.6, 18, -3.4), pair=True)
b("reactor", (-1.5, 19.2, -4.5), (3, 3, .8), ["p", reactor(0, 20.7, 1.5, 12, "d")])
b("chest", (-.7, 14.4, -3.3), (1.4, 4.2, .9), ["p", on("front", lines(0))])
for n, (y, w) in enumerate(((15.3, 3.1), (14, 2.8), (12.7, 2.6))):
    b("chest", (.75, y, -3), (w - .6, 1.2, .8), ["p" if n % 2 else "s", rime], pair=True)
b("chest", (3.1, 12.4, -2.3), (1.4, 5.6, 4.6), ["p", on("left right front", lines(.7, 1.7, 3.8))], rot=(0, 0, -5), pair=True)
b("chest", (-4.4, 11.2, -2.7), (8.8, 1, 5.4), ["d", on("front", field(lambda x, y: ("s", 3) if abs(x) < .9 else None))])
b("chest", (3.7, 8.6, -1.5), (.9, 3.6, 3), ["p", on("left", lines(.4))], rot=(0, 0, 7), pair="same")
b("chest", (-2.8, 23.8, -2.4), (5.6, .8, 5), ["s"])
# --- back: four airbrakes that open like the flaps of an aircraft
b("chest", (-.8, 12.6, 2.2), (1.6, 11, 1.2), ["d"])
b("chest", (.9, 19, 2.5), (3.6, 4.6, .9), ["p", on("back", lines(1.9, 2.9))], pair=True)
b("chest", (1, 18.4, 3.6), (3.2, 5, .5), ["p", rime, on("back", lines(2.6))], rot=(-24, 0, 6), pivot=(2.4, 23.4, 3.4), pair=True)
b("chest", (1, 12.6, 3.2), (2.8, 5.2, .5), ["s", rime, on("back", lines(2.2))], rot=(-18, 0, 4), pivot=(2.2, 17.8, 3), pair=True)
b("chest", (1.4, 13.4, 2.3), (2, 4, .7), ["d"], pair=True)
b("boosters", (1.5, 16.8, 2.6), (1.8, 1.8, 1.4), ["d", on("down back", "g")], pair="same")
# --- arms: teardrop caps
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.2, -2.8), (4.7, 4, 5.6), ["p", on("left", lines(.5, 1.5, low=20.6)), on("front", lines(6.4))])
b("arm", (4.2, 23.6, -2.3), (3.8, 1.2, 4.6), ["p"], rot=(0, 0, -10))
b("arm", (8.3, 18.8, -1.6), (.7, 4.4, 3.2), ["s", rime], rot=(0, 0, 6))
b("arm", (4.2, 18.4, -2.5), (4.2, 1.6, 5), ["s"])
b("arm", (4, 13.6, -2.6), (4.5, 4.4, 5.2), ["p", on("left", lines(.6, 1.7)), on("front", lines(5.4, 7)), rime])
b("arm", (5, 14, -3.1), (2.6, 3.4, .7), ["p", on("front", lines(6.3))])
b("arm", (8.4, 13.8, -1), (.6, 3.6, 3.2), ["s"], rot=(8, 0, 0))
b("arm", (4.8, 14.6, 2.4), (2.4, 2.8, .8), ["d"])
b("hand", (3.8, 11.4, -2.3), (4.4, 2.5, 4.6), ["d", on("front left", field(lambda a, y: ("p", 2) if y > 12.8 else None))])
b("hand", (4.3, 11.8, -2.8), (3.2, 1.4, .7), ["p"])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["p", on("down", field(lambda x, z: ("g", 4) if (x - 6.2) ** 2 + z * z < .8 else ("d", 1)))])
# --- legs: slender, plates pointed at both ends
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.3, 7.2, -2.7), (3.9, 4.8, 5.2), ["p", on("left", lines(.5, 1.5)), on("front", lines(1.5, 3.1))])
b("leg", (.9, 7.8, -3.2), (2.6, 3.4, .7), ["p", on("front", lines(2.2))])
b("leg", (.9, 7.8, 2.2), (2.6, 3.6, .8), ["s", rime, on("back", lines(2.2))])
b("leg", (4.1, 7, -1.3), (.5, 4.4, 2.6), ["s"])
b("leg", (.9, 5.4, -3), (2.5, 1.9, 1.1), ["s", rime])
b("boot", (.1, -.3, -2.5), (4.1, 5.3, 5), ["p", on("left", lines(.4, 1.4)), on("front", lines(1.3, 2.9))])
b("boot", (.8, 1.2, -3), (2.6, 4.8, .8), ["p", rime])
b("boot", (.4, -.4, -4.5), (3.4, 1.5, 2.2), ["p", on("up", field(lambda x, z: ("s", 1) if abs(x - 2.1) < .15 else None))])
b("boot", (4.1, 1.4, -.8), (.5, 3, 2.8), ["s"], rot=(10, 0, 0))
b("boot", (1.3, 1.6, 2.3), (1.6, 3.6, .9), ["s", rime], rot=(-8, 0, 0))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.7, -4.6), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 16.8, 3.6))])
