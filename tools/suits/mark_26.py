import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_26", 'Mark XXVI "Diapason"', 'Mark XXVI "Tuning Fork"', dict(p="#383c40", s="#9ed12a", b="#7f878c", d="#1a1c1f", g="#e4ff6a"), metal=("b", "d"))


def wave(y0, high, long, phase=0, fade=0, ink="s", x0=0):
    """Sound wave: a sine line that dies away from the middle when fade > 0."""
    def draw(a, y):
        size = high * math.exp(-abs(a - x0) * fade)
        v = y0 + size * math.sin((a - x0) * math.tau / long + phase)
        slope = abs(size * math.cos((a - x0) * math.tau / long + phase) * math.tau / long)
        off = abs(y - v) / math.sqrt(1 + slope * slope)
        return (ink, 3) if off < .15 else -1 if off < .3 else None
    return field(draw)


b = S.box
S.helmet("p", "b")
# --- chest: a resonance box with sound holes
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.4, -2.9), (9.6, 6.6, 5.7), ["p", on("left right", wave(20.6, 1.2, 2.6))])
b("chest", (-4.5, 17.8, -3.9), (9, 5.8, 1.3), ["p", on("front", wave(20.7, 1.7, 2.2, fade=.22))])
b("chest", (-1.8, 18.9, -4.4), (3.6, 3.6, .7), ["b"])
b("reactor", (-1.5, 19.2, -4.7), (3, 3, .6), ["d", reactor(0, 20.7, 1.5, 2, "s", heart=.5)])
b("chest", (2.6, 22.6, -4.3), (2, .8, .7), ["s"], pair=True)
for n, (x, h) in enumerate(((.2, 4.2), (1.3, 3.4), (2.4, 2.4), (3.4, 1.6))):
    b("chest", (x, 16.8 - h, -3.3), (.8, h, .9), ["b" if n % 2 else "s"], pair=True)
b("chest", (3.3, 12.4, -2.5), (1.3, 2.4, 5), ["p"], pair=True)
b("chest", (-4.5, 11.3, -2.7), (9, 1.2, 5.4), ["p", on("front", wave(11.9, .3, 1.2))])
b("chest", (-2.9, 23.8, -2.4), (5.8, .7, 5), ["s"])
# --- back: a big fork whose prongs rise beside the head
b("chest", (-1, 11.8, 2.8), (2, 6.4, 1.6), ["b"])
b("chest", (-3.7, 17.6, 2.9), (7.4, 2, 1.7), ["b"])
b("chest", (2.4, 19.4, 3), (1.4, 8.6, 1.5), ["b", on("back front left right", field(lambda a, y: ("s", 3) if y > 26.6 else ("d", 1) if abs(y - 26.4) < .2 else None))], rot=(-7, 0, -6), pair=True)
b("chest", (-1.4, 19.8, 2.6), (2.8, 3.2, 1.2), ["p", on("back", wave(21.4, .8, 1.4))])
b("chest", (3.7, 13.4, 2.4), (.8, 4.4, 1), ["p"], pair=True)
b("boosters", (1.4, 13.4, 2.6), (2, 3, 1.5), ["p", on("down", "g")], pair="same")
# --- arms: each forearm splits in two prongs beyond the hand
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.8, -2.7), (4.6, 3.2, 5.4), ["p", on("left", wave(22.4, .9, 1.9)), on("front", wave(22.4, .9, 1.9, x0=6.3))])
b("arm", (4.4, 23.9, -2.1), (3.6, .8, 4.2), ["b"])
b("arm", (8.4, 21.4, -1.5), (.8, 2, 3), ["s"])
b("arm", (4.2, 18.4, -2.4), (4.1, 2.3, 4.8), ["p", on("front left back", field(lambda a, y: ("s", 3) if abs(y - 19.5) < .15 else None))])
b("arm", (4, 14.6, -2.6), (4.5, 3.4, 5.2), ["p", on("front back", wave(16.2, .8, 1.7, x0=6.2))])
b("arm", (8.4, 14.8, -2.5), (.9, 2.6, 5), ["b"])
for z in (-2.7, 1.3):
    b("arm", (8.5, 6.8, z), (1.2, 9.6, 1.4), ["b", on("front back left right", field(lambda a, y: ("s", 3) if y < 8.6 else ("d", 1) if abs(y - 8.8) < .2 else None))])
b("hand", (3.8, 11.4, -2.3), (4.3, 2.6, 4.6), ["d", on("front left back", field(lambda a, y: ("p", 3) if y > 12.6 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("front back", wave(9.6, 1, 1.9, x0=2.2)), on("left", wave(9.6, 1, 2.4))])
b("leg", (4.1, 7.8, -2), (.6, 3.6, 1), ["b"])
b("leg", (4.1, 7.8, 1), (.6, 3.6, 1), ["b"])
b("leg", (.8, 5.5, -3), (2.7, 2, 1.2), ["s"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", wave(2.6, .9, 2))])
b("boot", (.05, 4.2, -2.7), (4.3, .9, 5.4), ["b"])
b("boot", (.6, -.4, -5), (1, 1.4, 2.8), ["b", on("front up", field(lambda a, b: ("s", 3) if b < -4.4 else None))])
b("boot", (2.6, -.4, -5), (1, 1.4, 2.8), ["b", on("front up", field(lambda a, b: ("s", 3) if b < -4.4 else None))])
b("boot", (.4, -.35, -3.6), (3.4, 1.7, 1.4), ["p"])
b("boot", (1.3, .8, 2.3), (1.6, 3, .8), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.7, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 13.4, 3.3))])
