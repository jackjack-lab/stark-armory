from suitkit import Suit, field, on, reactor

S = Suit("mark_31", 'Mark XXXI "Grillo"', 'Mark XXXI "Cricket"', dict(p="#4c9a2e", s="#9a6b3c", d="#20291a", g="#f3ff8f"), metal=("d",))


def segments(step, first=0, ink="s"):
    """Body segments: each one starts light and ends with a hazel seam, a bit lower on the sides."""
    def draw(a, y):
        t = (y - first + abs(a) * .12) % step
        return (ink, 1) if t < .22 else (ink, 3) if t < .42 else 1 if t > step - .3 else None
    return on("front back left right", field(draw))


def spring(c):
    """Coil spring: bright turns, dark gaps."""
    if c.face in ("up", "down"):
        c.fill("s")
    else:
        c.each(lambda a, y: ("d", 0) if (y * 1.1 + a * .25) % 1 < .42 else ("s", 4) if (y * 1.1 + a * .25) % 1 > .8 else ("s", 2))


b = S.box
S.helmet("p", "s")
b("helmet", (1.6, 33, -3.8), (.5, .5, 4.6), ["d"], rot=(24, -10, 0), pivot=(1.8, 33, -3.6), pair=True)
b("helmet", (1.6, 33, .8), (.5, .5, 4), ["s"], rot=(6, -10, 0), pivot=(1.8, 33.2, -1), pair=True)
# --- chest: narrow, a saddle plate behind the neck
b("chest", (-4, 11.6, -2.3), (8, 12.6, 4.6), ["d"])
b("chest", (-4.6, 18.4, -2.8), (9.2, 5.6, 5.5), ["p", segments(2, 18.6)])
b("chest", (.3, 18.6, -3.7), (4, 5, 1.2), ["p"], rot=(0, -14, 0), pivot=(.3, 20, -3.7), pair=True)
b("chest", (-1.6, 18.8, -4.3), (3.2, 4.6, .8), ["s"])
b("reactor", (-1.4, 19.6, -4.6), (2.8, 2.8, .6), ["d", reactor(0, 21, 1.4, 6, "s")])
for n, (y, w) in enumerate(((16.6, 3.3), (15, 3.1), (13.4, 3), (12.6, 2.7))):
    b("chest", (-w, y, -3.1 + n * .08), (w * 2, 1.5 if n < 3 else .8, 5.9 - n * .16), ["p" if n % 2 == 0 else "s"])
b("chest", (-4.2, 11.3, -2.6), (8.4, 1.2, 5.2), ["s", on("front", field(lambda x, y: ("p", 3) if abs(x) < 1 else None))])
b("chest", (-2.7, 23.8, -2.4), (5.4, .7, 4.8), ["s"])
# --- back: hard wing cases, slightly open at the bottom
b("chest", (-.6, 13, 2.4), (1.2, 10.4, 1), ["d"])
b("chest", (.5, 12, 3), (3.4, 11.4, .8), ["p", on("back", field(lambda x, y: ("s", 2) if abs(abs(x) - 1 - (23.4 - y) * .14) < .15 else -1 if abs(abs(x) - 2.2 - (23.4 - y) * .1) < .13 else None))], rot=(-7, 0, 6), pivot=(1, 23.2, 3), pair=True)
b("chest", (.7, 9.6, 2.7), (2.6, 3.4, .5), ["s"], rot=(-11, 0, 8), pivot=(1, 23.2, 3), pair=True)
b("chest", (-3.8, 22.2, 2.6), (7.6, 1.5, 1.6), ["s"])
b("boosters", (1.3, 14.4, 2.1), (1.7, 2, .9), ["d", on("down", "g")], pair="same")
# --- arms: thin
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 21, -2.5), (4.4, 3.1, 5), ["p", segments(1.5, 21.4)])
b("arm", (4.4, 23.9, -1.9), (3.2, .7, 3.8), ["s"])
b("arm", (4.2, 18.4, -2.1), (3.8, 2.5, 4.2), [spring])
b("arm", (4, 13.8, -2.3), (4.1, 4.2, 4.6), ["p", segments(1.4, 14)])
b("arm", (8, 14.4, -.4), (.7, 2.6, .8), ["s"], rot=(0, 0, -18))
b("arm", (4.8, 14.2, -2.8), (2.5, 3.2, .7), ["s"])
b("hand", (3.8, 11.5, -2.1), (4.1, 2.4, 4.2), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.2 else None))])
b("hand", (5.1, 11.1, -1.1), (2, .6, 2.2), ["p", on("down", "g")])
# --- legs: the whole suit is here: huge thighs, springs under the knee
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.02, 8, -3.6), (5, 4, 7), ["p", segments(1.4, 8.2)])
b("leg", (.4, 6.6, -4), (4.2, 3, 6), ["p", segments(1.4, 7)])
b("leg", (4.7, 8, -2.6), (1.2, 3.6, 5), ["p", on("left", field(lambda z, y: ("s", 3) if abs(y - 9.8 + z * .4) < .2 else None))])
b("leg", (.9, 9, 3.2), (3, 2.8, 1.4), ["s"])
b("leg", (.9, 5, -3.4), (2.8, 2, 1.8), ["s"])
b("boot", (.4, 1.4, -1.6), (3.3, 3.9, 3.4), ["d"])
b("boot", (.7, 1.2, 1.7), (1.1, 4.2, 1.7), [spring], rot=(-9, 0, 0))
b("boot", (2.5, 1.2, 1.7), (1.1, 4.2, 1.7), [spring], rot=(-9, 0, 0))
b("boot", (.4, 4.6, 1.2), (3.5, .9, 2.8), ["s"], rot=(-9, 0, 0), pivot=(2, 3, 2.4))
b("boot", (.2, 1.8, -2.6), (3.9, 3.6, 2.4), ["p", segments(1.2, 2)])
b("boot", (.05, -.3, -2.7), (4.2, 1.9, 6.4), ["p", on("left", field(lambda z, y: ("s", 3) if abs(y - .9) < .16 else None))])
b("boot", (.4, -.4, -4.8), (3.5, 1.3, 2.4), ["s"])
b("boot", (1.6, -.35, 3.4), (1.2, 1.1, 1.8), ["s"])
for y in (1.6, 3.2):
    b("boot", (4, y, -1.4), (.9, .5, .6), ["s"], rot=(0, 0, -24))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11.1, 0), core=(0, 21, -4.7), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 14.4, 2.6))])
