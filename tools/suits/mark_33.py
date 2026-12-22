from suitkit import Suit, field, on, reactor

S = Suit("mark_33", 'Mark XXXIII "Mantide"', 'Mark XXXIII "Mantis"', dict(p="#1f8f68", s="#c3ccd2", d="#16302a", g="#c8ffb0"), metal=("s",))


def saw(x0, step=.8, deep=.6, ink="s"):
    """Saw teeth along one vertical edge at |a| = x0."""
    def draw(a, b):
        off = x0 - abs(a)
        t = (b + 50) % step / step
        edge = deep * (1 - t)
        return (ink, 4 if t < .3 else 3) if 0 <= off < edge else ("d", 1) if edge <= off < edge + .16 else None
    return field(draw)


def blade(c):
    """Cutting edge on the front rim of the blade."""
    if c.face in ("left", "right"):
        for j in range(c.h):
            x = 0 if c.face == "right" else c.w - 1
            x = c.w - 1 - x
            c.set(x, j, "s", 4)
            if j % 3 == 0:
                c.set(x - 1 if x else 1, j, "s", 2)


b = S.box
S.helmet("p", "s")
# two short feelers, laid back
b("helmet", (1.4, 33, -4.2), (.6, .5, 5), ["d"], rot=(18, -16, 0), pivot=(1.7, 33.2, -4), pair=True)
b("helmet", (1.3, 32.9, -4.4), (.8, .8, 1.2), ["s"], pair=True)
# --- chest: long prothorax, very thin waist
b("chest", (-3.9, 11.6, -2.2), (7.8, 12.6, 4.4), ["d"])
b("chest", (-4.6, 18.8, -2.8), (9.2, 5.2, 5.4), ["p", on("back", saw(3.6))])
b("chest", (.2, 17.6, -3.9), (4.3, 6, 1.4), ["p", on("front", saw(4.1, 1))], rot=(0, -16, -6), pivot=(.2, 20, -3.9), pair=True)
b("chest", (-1.5, 19, -4.6), (3, 4.4, .9), ["s"])
b("reactor", (-1.3, 19.9, -4.9), (2.6, 2.6, .6), ["d", reactor(0, 21.2, 1.3, 6, "s", lambda x, y: max(abs(x) * .87 - y * .5, y) * 1.25)])
b("chest", (-.7, 16.4, -4.2), (1.4, 3, .9), ["p"])
for n, (y, w) in enumerate(((16.2, 2.5), (14.8, 2.1), (13.4, 2), (12.4, 2.3))):
    b("chest", (-w, y, -2.9 + n * .1), (w * 2, 1.4 if n < 3 else 1, 5.6), ["p" if n % 2 == 0 else "s"])
b("chest", (-3.9, 11.3, -2.6), (7.8, 1.1, 5.2), ["p", on("front", field(lambda x, y: ("s", 3) if abs(x) < .7 else None))])
b("chest", (3, 8.4, -1.6), (1, 3.6, 3.2), ["p", on("left", field(lambda z, y: ("s", 3) if y < 9 + abs(z) * .4 else None))], rot=(0, 0, 11), pair="same")
b("chest", (-2.6, 23.8, -2.3), (5.2, .8, 4.8), ["s"])
# --- back: long folded wing cases
b("chest", (-.8, 13, 2.3), (1.6, 10.4, 1.3), ["s"])
b("chest", (.7, 9.4, 3.1), (2.4, 13.8, .7), ["p", on("back", saw(3.1, 1.1, .5))], rot=(-13, 0, 5), pivot=(1.4, 23, 3.2), pair=True)
b("chest", (1, 7.6, 2.7), (1.6, 3, .5), ["s"], rot=(-20, 0, 5), pivot=(1.4, 23, 3.2), pair=True)
b("boosters", (1.4, 15, 2.2), (1.7, 2.2, 1), ["d", on("down", "g")], pair="same")
# --- arms: a spiked shoulder and a scythe folded along the forearm
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 20.8, -2.6), (4.3, 3.2, 5.2), ["p", on("left", field(lambda z, y: ("s", 3) if abs(y - 21.6 - abs(z) * .5) < .18 else None))])
b("arm", (6.4, 22.6, -1), (3.6, 1.1, 2), ["p"], rot=(0, 0, 38), pivot=(6.6, 23, 0))
b("arm", (9.8, 22.8, -.6), (1.6, .7, 1.2), ["s"], rot=(0, 0, 38), pivot=(6.6, 23, 0))
b("arm", (4.2, 18.4, -2.2), (3.8, 2.4, 4.4), ["s"])
b("arm", (4, 13.8, -2.4), (4.2, 4.2, 4.8), ["p", on("front", saw(8.1, .8, .5))])
b("arm", (8.1, 15.2, -2.2), (1, 2.6, 2.6), ["d"])
b("arm", (8.4, 15, -1.4), (.6, 9.4, 1.8), ["p", blade], rot=(16, 0, 0), pivot=(8.7, 15.6, -.6))
b("arm", (8.45, 13, -6), (.5, 1.6, 6.4), ["s", on("left right", field(lambda z, y: ("p", 1) if (z * 1.2) % 1 < .3 and y < 13.8 else None))], rot=(16, 0, 0), pivot=(8.7, 15.6, -.6))
b("arm", (8.45, 11.8, -7), (.5, 2.2, 1.4), ["s"], rot=(16, 0, 0), pivot=(8.7, 15.6, -.6))
b("hand", (3.8, 11.4, -2.2), (4.1, 2.5, 4.4), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 12.4 else None))])
b("hand", (5.1, 11, -1), (2, .6, 2), ["s", on("down", "g")])
# --- legs: thin, spines behind the calf
b("leg", (.02, 4.6, -2), (3.8, 7.6, 4), ["d"])
b("leg", (.3, 7.4, -2.5), (3.6, 4.4, 5), ["p", on("front", field(lambda x, y: ("s", 3) if abs(y - 11 + abs(x - 2.1) * 1.4) < .2 else None)), on("left", field(lambda z, y: -2 if abs(y - 9.5 - z * .6) < .15 else None))])
b("leg", (.9, 5.4, -2.9), (2.4, 2.2, 1.2), ["s"])
b("leg", (3.8, 8, -1), (.9, 2.8, 2), ["p"], rot=(0, 0, -9))
b("boot", (.1, -.3, -2.3), (3.8, 5.2, 4.6), ["p", on("front", field(lambda x, y: ("s", 3) if abs(y - 4 + abs(x - 2) * 1.2) < .2 else None))])
for y in (1, 2.4, 3.8):
    b("boot", (1.7, y, 2.2), (.6, .7, 2.2 - y * .2), ["s"], rot=(-22, 0, 0))
b("boot", (.7, 1.8, -2.8), (2.6, 2.4, .8), ["s"])
b("boot", (.4, -.4, -4.8), (1.5, 1.2, 2.8), ["p"])
b("boot", (2.1, -.4, -4.8), (1.5, 1.2, 2.8), ["p"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 21.2, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 15, 2.7))])
