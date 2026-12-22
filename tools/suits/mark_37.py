import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_37", 'Mark XXXVII "Palombaro"', 'Mark XXXVII "Diver"', dict(p="#3f8f7a", s="#c29a45", d="#1d3530", g="#c9fff0"), metal=("s", "d"))


def boltring(x0, y0, r, n, turn=0):
    """Bolts in a circle around something round."""
    def draw(a, b):
        for k in range(n):
            t = (k + turn) * math.tau / n
            d = math.hypot(a - x0 - r * math.cos(t), b - y0 - r * math.sin(t))
            if d < .26:
                return "s", 4 if b - y0 - r * math.sin(t) > 0 else 2
            if d < .4:
                return "d", 1
        return None
    return field(draw)


def verdigris(c):
    """Runs of old copper below the joints."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            n = (i * 11 + c.w * 3) % 7
            if n < 3:
                for j in range(1, min(c.h, 2 + n * 2)):
                    c.shade(i, j, 1 if n else -1)


b = S.box
S.helmet("p", "s")
# diving helmet: collar, two side portholes and a valve; the mask stays in the middle of the third one
b("helmet", (5.45, 26, -2.6), (.9, 4.2, 4.2), ["s", on("left", field(lambda z, y: ("g", 3) if math.hypot(z + .5, y - 28.1) < .9 else ("d", 1) if math.hypot(z + .5, y - 28.1) < 1.3 else None)), on("left", boltring(-.5, 28.1, 1.7, 8))], pair=True)
b("helmet", (-1, 33.4, -1.6), (2, 1.2, 2.6), ["s"])
b("helmet", (-2.4, 34.2, -.8), (4.8, .5, .8), ["d"])
b("helmet", (-4.6, 32.6, -5.9), (9.2, .8, 1), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x) % 1.6 < .3 else None))])
# --- chest: a bolted corselet with lead weights
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5.2, 17.6, -3.4), (10.4, 5.4, 6.8), ["p", verdigris])
b("chest", (-4.8, 21, -4.5), (9.6, 1.9, 9), ["s", on("front back", field(lambda x, y: ("d", 1) if abs(abs(x) % 1.9 - .95) < .22 and abs(y - 22) < .25 else None))])
b("chest", (-4.3, 17.4, -4.3), (8.6, 3.8, 1.2), ["p", on("front", boltring(0, 19.4, 2.7, 10))])
b("reactor", (-1.9, 17.5, -4.9), (3.8, 3.8, .9), ["s", reactor(0, 19.4, 1.9, 6, "s", heart=.52)])
for x in (-4, -1.25, 1.5):
    b("chest", (x, 13.2, -3.9), (2.5, 3.2, 1.6), ["d", on("front", field(lambda a, y: ("s", 2) if abs(y - 14.8) < .3 else None))])
b("chest", (-4.4, 12.7, -3.3), (8.8, 1, 1.2), ["s"])
b("chest", (3.5, 12.6, -2.7), (1.4, 5, 5.4), ["p", verdigris], pair=True)
b("chest", (-4.7, 11.3, -2.9), (9.4, 1.4, 5.8), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x) < .9 and abs(y - 12) < .4 else None))])
# --- back: air bottles and two propellers
b("chest", (-1.7, 13.4, 3.2), (3.4, 9.4, 3), ["p", on("back", field(lambda x, y: ("s", 3) if abs(y - 15) < .35 or abs(y - 20.8) < .35 else None))])
b("chest", (-1, 22.7, 3.8), (2, 1.6, 1.8), ["s"])
b("chest", (-4.4, 15, 3.2), (8.8, 1.2, 1.4), ["s"])
b("boosters", (2, 15.6, 3.4), (3.4, 3.4, 1.6), ["s", on("back", field(lambda x, y: ("d", 0) if math.hypot(abs(x) - 3.7, y - 17.3) < 1.4 else None))], pair="same")
for a in (0, 90):
    b("boosters", (2.35, 16.95, 5), (2.7, .7, .4), ["p"], rot=(0, 24, a + 20), pivot=(3.7, 17.3, 5.2), pair="same")
b("boosters", (3.35, 16.95, 5), (.7, .7, .7), ["g"], pair="same")
b("chest", (3.6, 19.2, 3.4), (.9, 3.4, .9), ["d"], pair=True)
# --- arms: round joints with bolted flanges
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.4, -2.6), (5, 3.6, 5.2), ["p", verdigris, on("left", boltring(0, 22.2, 1.4, 8))])
b("arm", (4.5, 23.6, -2), (4, 1, 4), ["p"])
b("arm", (8.6, 21.2, -1.1), (.8, 2, 2.2), ["s"])
b("arm", (3.95, 19.4, -3), (5, 1.1, 6), ["s", on("left front back", field(lambda a, y: ("d", 1) if abs((a + 40) % 1.5 - .75) < .2 else None))])
b("arm", (4.2, 17.8, -2.4), (4.2, 1.8, 4.8), ["d", on("left front back", field(lambda a, y: ("p", 2) if (y * 1.4) % 1 < .5 else None))])
b("arm", (4, 13.8, -2.7), (4.6, 3.6, 5.4), ["p", verdigris, on("left", boltring(0, 15.4, 1.1, 6))])
b("arm", (3.95, 17.2, -2.9), (4.8, .8, 5.8), ["s"])
b("hand", (3.8, 11.2, -2.5), (4.6, 2.7, 5), ["s", on("front left back", field(lambda a, y: ("d", 1) if y > 13.4 or abs((a + 40) % 1.3 - .65) < .12 and y < 12.6 else None))])
b("hand", (5.1, 10.8, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: lead soles
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.6, -2.7), (4.3, 4.2, 5.4), ["p", verdigris, on("front", boltring(2.2, 9.6, 1.2, 7))])
b("leg", (.02, 6.9, -2.9), (4.6, .9, 5.8), ["s"])
b("leg", (.7, 4.9, -3), (3, 2, 1.2), ["p", on("front", field(lambda x, y: ("s", 3) if (y * 1.4) % 1 < .3 else None))])
b("leg", (4.3, 8.4, -1.3), (.9, 2.6, 2.6), ["d", on("left", field(lambda z, y: ("s", 2) if abs(y - 9.7) < .3 else None))])
b("boot", (.05, 1, -2.7), (4.4, 4.2, 5.4), ["p", verdigris])
b("boot", (.02, 4.2, -2.9), (4.6, .9, 5.8), ["s"])
b("boot", (.02, -.5, -3), (4.9, 1.9, 6.2), ["d", on("front left back", field(lambda a, y: ("s", 2) if abs(y - .9) < .2 else None))])
b("boot", (.2, -.45, -5), (4.4, 2.3, 2.4), ["s", on("up", boltring(2.4, -4, .8, 5))])
b("boot", (.7, 1.8, -3.1), (3, 2, .8), ["s"])
b("boot", (1.2, -.7, -1.4), (2.4, .4, 2.8), ["s", on("down", "g")])
S.points.update(hand=(6.2, 10.8, 0), core=(0, 19.4, -5), thrust=[("boot", (2.3, -.7, 0)), ("chest", (3.7, 17.3, 5.6))])
