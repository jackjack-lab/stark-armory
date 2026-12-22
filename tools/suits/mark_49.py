import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_49", 'Mark XLIX "Ninfea"', 'Mark XLIX "Water Lily"', dict(p="#f0b8c4", s="#6fc7b2", w="#fbf6f2", d="#2c4a48", g="#fff2b8"))


def veins(x0, y0, x1, y1, ribs=4, ink="s", deep=2):
    """Leaf veins: a midrib and paired ribs that leave it at an angle."""
    n = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / n, (y1 - y0) / n

    def draw(a, b):
        t = (a - x0) * ux + (b - y0) * uy
        s = abs((a - x0) * uy - (b - y0) * ux)
        if not 0 <= t <= n:
            return None
        if s < .13:
            return ink, deep
        k = (t - s * .9) * ribs / n
        return (ink, deep + 1) if s < (n - t) * .75 + .3 and k > 0 and abs(k - round(k)) * n / ribs < .12 else None
    return field(draw)


def tip(c):
    """Petal: blush at the base, almost white at the point."""
    for j in range(c.ph):
        t = j / max(1, c.ph - 1)
        for i in range(c.pw):
            ink, tone = c.px[j][i][0], c.px[j][i][1]
            if ink == "p" and t < .3:
                c.px[j][i] = ("w", max(2, tone))


b = S.box
S.helmet("p", "w", "s")
# --- chest: petals that overlap around the flower
b("chest", (-4.1, 11.6, -2.3), (8.2, 12.6, 4.6), ["d"])
b("chest", (-4.6, 17.8, -2.8), (9.2, 6.2, 5.4), ["w"])
b("chest", (.2, 19.4, -3.9), (4.4, 4.4, .8), ["p", tip, on("front", veins(1, 19.6, 4, 23.4)), on("front", veins(-1, 19.6, -4, 23.4))], rot=(0, -9, 0), pivot=(.2, 20, -3.9), pair=True)
b("chest", (.8, 17, -4), (3.4, 3.2, .7), ["p", tip], rot=(0, -9, -22), pivot=(1.4, 19, -4), pair=True)
b("chest", (-1.4, 16.4, -4.3), (2.8, 3.4, .7), ["w", on("front", veins(0, 19, 0, 16.6, 3, "p"))])
b("chest", (-1.6, 19, -4.5), (3.2, 3.2, .7), ["s"], rot=(0, 0, 45), pivot=(0, 20.6, -4.2))
b("reactor", (-1.4, 19.2, -4.9), (2.8, 2.8, .7), ["w", reactor(0, 20.6, 1.4, 8, "p", heart=.5)])
for n, (y, w) in enumerate(((14.9, 3.1), (13.4, 2.8), (12.4, 2.7))):
    b("chest", (-w, y, -3 + n * .08), (w * 2, 1.6 if n < 2 else 1, 5.7), ["s" if n % 2 else "w"])
b("chest", (-4, 11.3, -2.6), (8, 1.2, 5.2), ["s"])
b("chest", (-2.6, 23.8, -2.3), (5.2, .8, 4.6), ["s"])
# --- back: four petal drones around a pod
b("chest", (-1.4, 17.2, 2.6), (2.8, 2.8, 1.6), ["s", on("back", field(lambda x, y: ("g", 3) if math.hypot(x, y - 18.6) < .8 else None))])
b("chest", (1, 19.4, 3), (3.4, 7, .7), ["p", tip, on("back", veins(2.7, 19.6, 2.7, 26, 5)), on("back", veins(-2.7, 19.6, -2.7, 26, 5))], rot=(-14, 0, -34), pivot=(1, 19, 3.2), pair=True)
b("chest", (1.6, 26, 3.05), (2.2, 1.2, .6), ["w"], rot=(-14, 0, -34), pivot=(1, 19, 3.2), pair=True)
b("chest", (1, 11, 3), (3, 6.8, .7), ["p", on("back", veins(2.5, 17.6, 2.5, 11.4, 5)), on("back", veins(-2.5, 17.6, -2.5, 11.4, 5))], rot=(12, 0, 18), pivot=(1, 18, 3.2), pair=True)
b("chest", (1.5, 9.9, 3.05), (2, 1.2, .6), ["w"], rot=(12, 0, 18), pivot=(1, 18, 3.2), pair=True)
for y, r in ((21.8, -34), (14.6, 18)):
    b("chest", (1.7 if y > 20 else 1.8, y + (1 if y > 20 else 0), 3.6), (1.4, 1.4, .8), ["s", on("back", "g")], rot=(-14 if y > 20 else 12, 0, r), pivot=(1, 19 if y > 20 else 18, 3.2), pair=True)
b("boosters", (.3, 14.8, 2.2), (1.4, 2, 1), ["d", on("down", "g")], pair="same")
# --- arms: petal pauldrons
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 21.4, -2.5), (4.2, 2.6, 5), ["w"])
b("arm", (5.4, 22.2, -2.6), (4.6, .8, 5.2), ["p", on("up", veins(5.6, 0, 9.8, 0, 4))], rot=(0, 0, -24), pivot=(5.6, 23, 0))
b("arm", (5.2, 20.2, -2.3), (3.9, .7, 4.6), ["s"], rot=(0, 0, -42), pivot=(5.6, 21.6, 0))
b("arm", (4.2, 18.4, -2.2), (3.8, 2, 4.4), ["w"])
b("arm", (4, 13.8, -2.3), (4.1, 4.2, 4.6), ["p", on("left", veins(0, 13.9, 0, 17.8)), on("front", veins(6, 13.9, 6, 17.8))])
b("arm", (7.9, 15.2, -1.8), (.6, 3.8, 3.6), ["w"], rot=(0, 0, -12))
b("hand", (3.8, 11.4, -2.1), (4, 2.5, 4.2), ["s", on("front left back", field(lambda a, y: ("w", 3) if y < 12 else None))])
b("hand", (5, 11, -1), (2, .6, 2), ["w", on("down", "g")])
# --- skirt of petals, tied to the legs so that it follows the step
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.2, 7.4, -2.4), (3.8, 4.4, 4.8), ["w"])
b("leg", (.3, 7.2, -3.2), (3.4, 4.8, .7), ["p", on("front", veins(2, 11.8, 2, 7.4, 4))], rot=(10, 0, 0), pivot=(2, 12, -3))
b("leg", (3.9, 7, -1.9), (.7, 5, 3.8), ["p", on("left", veins(0, 11.8, 0, 7.2, 4))], rot=(0, 0, 12), pivot=(4, 12, 0))
b("leg", (.3, 7.2, 2.5), (3.4, 4.8, .7), ["p", on("back", veins(2, 11.8, 2, 7.4, 4))], rot=(-10, 0, 0), pivot=(2, 12, 3))
b("leg", (.8, 5.2, -2.7), (2.5, 1.9, 1), ["s"])
b("boot", (.1, -.3, -2.3), (3.9, 5, 4.6), ["w", on("left", veins(0, .2, 0, 4.4, 4))])
b("boot", (.4, 2.6, -2.9), (3.2, 2.8, .7), ["p", on("front", veins(2, 2.7, 2, 5.2, 3))], rot=(-10, 0, 0))
b("boot", (3.8, 2.6, -1.5), (.6, 2.8, 3), ["p"], rot=(0, 0, -10))
b("boot", (.5, -.4, -4.5), (3.1, 1.3, 2.4), ["p", on("up", veins(2, -2.4, 2, -4.4, 3))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["s", on("down", "g")])
S.points.update(hand=(6, 11, 0), core=(0, 20.6, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (1, 14.8, 2.7))])
