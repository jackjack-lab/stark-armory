import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_46", 'Mark XLVI "Duellante"', 'Mark XLVI "Duelist"', dict(p="#f1f0ea", s="#1f2126", e="#0f9a62", d="#17181c", g="#a8ffd2"), metal=("s", "d"))


def mesh(x0=0, y0=0, w=99, h=99, step=.75):
    """Crossed weave of the fencing mask, only inside a lozenge."""
    def draw(a, b):
        if abs(a - x0) / w + abs(b - y0) / h > 1:
            return None
        u, v = (a + b) / step % 1, (a - b) / step % 1
        return ("s", 1) if u < .32 or v < .32 else 1
    return field(draw)


def piping(x0, y0, x1, y1):
    """Emerald seam between two points."""
    n = math.hypot(x1 - x0, y1 - y0)

    def draw(a, b):
        t = ((a - x0) * (x1 - x0) + (b - y0) * (y1 - y0)) / n / n
        d = abs((a - x0) * (y1 - y0) - (b - y0) * (x1 - x0)) / n
        return ("e", 3) if 0 <= t <= 1 and d < .15 else None
    return field(draw)


b = S.box
S.helmet("p", "s", "s")
# bib of the mask, hanging under the chin
b("helmet", (-3.4, 23, -5.8), (6.8, 1.5, 1), ["p", on("front", mesh(0, 23.8, 3.2, 1.6))])
# --- chest: quilted jacket that closes on one side
b("chest", (-4.2, 11.6, -2.3), (8.4, 12.6, 4.6), ["d"])
b("chest", (-4.7, 17.6, -2.8), (9.4, 6.4, 5.5), ["p", on("back", mesh(0, 20.8, 2.6, 2.6))])
b("chest", (-4.4, 17.8, -3.6), (7.2, 5.8, 1), ["p", on("front", piping(2.4, 23.4, 1.2, 18)), on("front", mesh(-3, 20, 1.3, 1.9))])
b("chest", (1.4, 17.8, -3.3), (3, 5.8, .9), ["s"])
b("reactor", (-1.5, 19.4, -4.2), (3, 3, .8), ["s", reactor(0, 20.9, 1.5, 4, "e", lambda x, y: (abs(x) + abs(y)) * .82)])
for y in (22.4, 20.6, 18.8):
    b("chest", (2.4, y, -3.8), (.7, .7, .7), ["e"])
b("chest", (-3.6, 12.6, -3), (6.6, 4.8, .9), ["p", on("front", piping(1.8, 17.2, .4, 12.7))])
b("chest", (2, 12.6, -2.9), (1.6, 4.8, .7), ["s"])
b("chest", (3.3, 12.6, -2.4), (1.2, 5, 4.8), ["s", on("left right", mesh(0, 15, 2, 2.2))], pair=True)
b("chest", (-4.3, 11.3, -2.6), (8.6, 1.2, 5.2), ["e", on("front", field(lambda x, y: ("s", 2) if abs(x + 1.4) < .8 else None))])
b("chest", (-2.7, 23.8, -2.3), (5.4, 1, 4.7), ["p", on("front back left right", field(lambda a, y: ("e", 3) if y > 24.5 else None))])
# sash on the right hip, sword hanger
b("chest", (-5, 7.4, -1.4), (.6, 4.4, 2.8), ["e"], rot=(0, 0, -6))
b("chest", (-5.5, 10.6, -1.8), (1, 1.2, 1.2), ["s"])
# --- back: half cape on the left, crossed blades
b("chest", (.4, 13.4, 2.8), (4.2, 10.2, .6), ["s", on("back", piping(.6, 13.6, 4.2, 14.2))], rot=(-6, 0, 3), pivot=(2, 23.4, 3))
b("chest", (.8, 10.4, 2.8), (3.4, 3.2, .5), ["e"], rot=(-9, 0, 4), pivot=(2, 23.4, 3))
b("chest", (-.4, 12.6, 3.7), (.7, 14.2, .5), ["p"], rot=(0, 0, 36), pivot=(0, 18.6, 3.9))
b("chest", (-.4, 12.6, 4.2), (.7, 14.2, .5), ["p"], rot=(0, 0, -36), pivot=(0, 18.6, 4.4))
b("chest", (-1.2, 13.4, 3.6), (2.4, .7, 1.2), ["e"], rot=(0, 0, 36), pivot=(0, 18.6, 3.9))
b("chest", (-1.2, 13.4, 4.1), (2.4, .7, 1.2), ["e"], rot=(0, 0, -36), pivot=(0, 18.6, 4.4))
b("boosters", (1.3, 14.6, 2.2), (1.7, 2.4, 1), ["d", on("down", "g")], pair="same")
# --- arms: buckler on the left, armoured glove on the right
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 20.9, -2.5), (4.3, 3.1, 5), ["p", on("left", mesh(0, 22.6, 1.8, 1.4))])
b("arm", (4.3, 24, -2), (3.5, .6, 4), ["e"])
b("arm", (4.2, 18.4, -2.2), (3.8, 2.5, 4.4), ["s"])
b("arm", (4, 13.8, -2.4), (4.2, 4.3, 4.8), ["p", on("front", mesh(6, 16, 1.7, 1.8))])
b("arm", (3.95, 17.6, -2.6), (4.5, .6, 5.2), ["e"])
b("arm", (8.3, 13.2, -2.6), (.8, 5.2, 5.2), ["s"], side="l")
b("arm", (8.35, 12.2, -1.8), (.8, 7.2, 3.6), ["s"], side="l")
b("arm", (8.35, 14, -3.6), (.8, 3.6, 7.2), ["s"], side="l")
b("arm", (9, 14, -1.8), (.6, 3.6, 3.6), ["p", on("left", mesh(0, 15.8, 1.7, 1.7))], side="l")
b("arm", (9.5, 15.2, -.6), (.6, 1.2, 1.2), ["e"], side="l")
b("arm", (8.1, 14.2, -1), (.8, 3, 2), ["e"], side="r")
b("arm", (4.4, 14, -3), (3.4, 3.2, .8), ["s"], side="r")
b("hand", (3.8, 11.4, -2.2), (4.1, 2.5, 4.4), ["s", on("front left back", field(lambda a, y: ("p", 2) if y > 13.1 else None))])
b("hand", (3.6, 12.6, -2.6), (4.8, .5, 5.2), ["e"], side="r")
b("hand", (5.1, 11, -1), (2, .6, 2), ["e", on("down", "g")])
# --- legs: breeches and tall boots
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.15, 6.8, -2.5), (4, 5.1, 5), ["p", on("left", piping(.2, 11.8, .2, 6.9)), on("front", mesh(2.1, 9.4, 1.2, 1.6))])
b("leg", (4, 8.6, -1.6), (.7, 2.8, 3.2), ["s"], side="r")
b("leg", (.8, 5.2, -2.8), (2.6, 2, 1.1), ["e"])
b("boot", (.1, -.3, -2.4), (4, 5.2, 4.8), ["s", on("left", piping(-1.6, .4, 1.6, 4.4))])
b("boot", (.05, 4.1, -2.7), (4.3, 1.2, 5.4), ["p"])
b("boot", (.8, .8, -2.9), (2.5, 3, .7), ["p", on("front", mesh(2, 2.2, 1, 1.3))])
b("boot", (.5, -.4, -4.6), (3.1, 1.2, 2.4), ["s"])
b("boot", (1.5, 1.4, 2.3), (1, .8, 1.6), ["e"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.9, -4.3), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 14.6, 2.7))])
