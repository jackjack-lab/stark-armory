import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_11", 'Mark XI "Testuggine"', 'Mark XI "Tortoise"', dict(p="#66723a", s="#cbb27c", d="#2a2c1f", g="#ffe9a6"), metal=("d",))


def scute(x0, y0, w, h, rings=2):
    """One polygonal shield with growth rings, cut at the corners."""
    def ink(a, b):
        dx, dy = abs(a - x0) / w, abs(b - y0) / h
        d = max(dx, dy, (dx + dy) * .72)
        if d > 1:
            return None
        if d > .86:
            return "d", 1
        step = int(d / .86 * (rings + 1))
        return ("s", 3) if step == 0 else ("p", 3 if step % 2 else 1)
    return field(ink)


def notch(c):
    """Sand rim broken by notches."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "s", 1 if i % 4 == 3 else 3)


b = S.box
S.helmet("p", "s")
# --- chest: the plastron, six wide shields
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5, 17.2, -3), (10, 6.8, 6), ["p"])
b("chest", (.1, 18.4, -4), (4.7, 5.2, 1.3), ["s", on("front", field(lambda x, y: ("d", 1) if abs(y - 19.6 - abs(x) * .25) < .15 else None))], pair=True)
b("chest", (-2.1, 18.4, -4.6), (4.2, 4, .9), ["p"])
b("reactor", (-1.7, 18.7, -4.9), (3.4, 3.4, .6), ["p", reactor(0, 20.4, 1.7, 5, "s")])
for y, w in ((15.7, 4), (14.1, 3.6), (12.7, 3.1)):
    b("chest", (.1, y, -3.4), (w, 1.5, 1.1), ["s", on("front", field(lambda x, y: ("d", 1) if abs(abs(x) - 2.6) < .13 else None))], pair=True)
b("chest", (3.6, 12.6, -2.7), (1.4, 5, 5.5), ["p", on("left right", scute(0, 15, 2.4, 2.2))], pair=True)
b("chest", (-4.6, 11.2, -2.9), (9.2, 1.4, 5.8), ["p", notch])
# collar that protects the neck, lower than the chin
b("chest", (-4.7, 22.9, -4.6), (9.4, 1.2, 1.7), ["p", notch])
b("chest", (4.4, 22.8, -3.6), (1.2, 1.6, 7.4), ["p"], pair=True)
b("chest", (-5, 22.6, 3.4), (10, 3.8, 1.6), ["p", on("back", scute(0, 24.5, 1.6, 1.6)), on("back", scute(3.4, 24.5, 1.5, 1.6)), on("back", scute(-3.4, 24.5, 1.5, 1.6))])
# --- back: the shell, four layers one on the other
b("chest", (-5.4, 11, 2.8), (10.8, 12.4, 1.4), ["p", notch])
b("chest", (-4.9, 11.6, 4), (9.8, 11.6, 1.2), ["p", on("back", scute(-3.4, 20.8, 1.4, 1.9)), on("back", scute(3.4, 20.8, 1.4, 1.9)), on("back", scute(-3.4, 14, 1.4, 1.9)), on("back", scute(3.4, 14, 1.4, 1.9))])
b("chest", (-3.9, 12.8, 5), (7.8, 9.4, 1.2), ["p", on("back", scute(2.4, 17.6, 1.4, 1.9)), on("back", scute(-2.4, 17.6, 1.4, 1.9))])
b("chest", (-1.8, 13.4, 6), (3.6, 8.4, 1), ["p", on("back", scute(0, 19.6, 1.5, 1.8)), on("back", scute(0, 15.6, 1.5, 1.8))])
b("chest", (4.4, 14, 4.1), (.8, 7, 1), ["s"], pair=True)
b("boosters", (1.6, 10.6, 3.6), (2.2, 1.2, 1.8), ["d", on("down", "g")], pair="same")
# --- shoulders: a low dome of three plates
b("arm", (3.9, 13.6, -2.3), (4.4, 10.6, 4.6), ["d"])
b("arm", (4, 20.2, -3.2), (5.4, 3, 6.4), ["p", notch, on("left", scute(0, 21.8, 2.4, 1.4))])
b("arm", (4, 22.8, -2.8), (4.9, 1.6, 5.6), ["p"])
b("arm", (4.4, 24, -2.1), (3.9, 1, 4.2), ["s", on("up", scute(6.3, 0, 1.8, 1.9))])
b("arm", (4.3, 18.4, -2.7), (4.7, 2, 5.4), ["s"])
b("arm", (4, 13.6, -2.8), (4.8, 4.4, 5.6), ["p", on("front", scute(6.4, 15.8, 2, 1.9)), on("back", scute(6.4, 15.8, 2, 1.9)), on("left", scute(0, 15.8, 2.4, 1.9))])
# the left forearm carries a small shield
b("arm", (8.7, 13.4, -2.6), (1, 5.4, 5.2), ["p", on("left", scute(0, 16.1, 2.4, 2.5, 3))], side="l")
b("arm", (8.7, 14.4, -1.6), (.8, 3, 3.2), ["s"], side="r")
b("hand", (3.8, 11.1, -2.5), (4.6, 2.6, 5), ["s", on("front left", field(lambda a, y: ("d", 1) if y > 13 else -2 if (a + 9) % 1.3 < .2 else None))])
b("hand", (5.1, 10.7, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: short and wide
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.1, 7.4, -2.8), (4.6, 4.5, 5.7), ["p", on("front", scute(2.4, 9.7, 1.9, 2)), on("back", scute(2.4, 9.7, 1.9, 2)), on("left", scute(0, 9.7, 2.4, 2))])
b("leg", (.5, 5.2, -3.4), (3.6, 2.4, 1.7), ["s", on("front", field(lambda x, y: ("d", 1) if abs(y - 6.4) < .15 else None))])
b("leg", (4.5, 8, -1.8), (.9, 3.2, 3.6), ["s"])
b("boot", (.05, -.3, -2.8), (4.7, 5.4, 5.7), ["p", notch, on("left", scute(0, 2.8, 2.2, 1.8)), on("back", scute(2.4, 2.8, 1.8, 1.8))])
b("boot", (.6, 1.6, -3.4), (3.4, 3, 1), ["s"])
for x in (.2, 1.75, 3.3):
    b("boot", (x, -.4, -4.8), (1.3, 1.7, 2.2), ["s"])
b("boot", (1, -.6, -1.4), (2.4, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.7, 0), core=(0, 20.4, -5), thrust=[("boot", (2.2, -.6, 0)), ("chest", (2.7, 10.6, 4.4))])
