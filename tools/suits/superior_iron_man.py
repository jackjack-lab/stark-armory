import math

from suitkit import Suit, field, on, reactor

S = Suit("superior_iron_man", 'Superior Iron Man "Marmo"', 'Superior Iron Man "Marble"', dict(p="#f2f1ee", s="#8fa58c", r="#cf9384", d="#4b524c", g="#f4fff0"), metal=("r",))


def marble(seed, veins=2):
    """Marble: a few wandering grey-green veins, each with a soft shadow on one side, large white rests."""
    def draw(a, b):
        for k in range(veins):
            n = seed * 1.9 + k * 2.7
            slope = math.sin(n) * .8
            w = b * .8 + a * slope + math.sin(a * .7 + n) * .8 + math.sin(b * 1.9 + a * 1.1 + n) * .22 + n * 1.3
            d = (w + 60) % 5.4
            if d < .15:
                return "s", 2
            if d < .32:
                return "s", 4
            if d < .6:
                return "p", 2
        return None
    return on("front back left right up", field(draw))


def fold(c):
    """Drapery: long vertical folds, lit on one side, dark in the valley."""
    if c.face in ("up", "down"):
        return
    for i in range(c.pw):
        t = (i + (2 if c.face in ("left", "right") else 0)) % 6
        for j in range(c.ph):
            ink, tone = c.px[j][i][0], c.px[j][i][1]
            c.px[j][i] = (ink, max(0, min(4, tone + (1, 1, 0, -1, -2, 0)[t])))


b = S.box
S.helmet("p", "p", "s")
# laurel of rose gold: leaves at the sides, the brow stays free
for z, r in ((-3.4, 24), (-1.4, 14), (.6, 4), (2.6, -8)):
    b("helmet", (5.2, 30.6, z), (.6, 1.1, 2.2), ["r"], rot=(r, 0, -12), pair=True)
# --- chest: carved torso
b("chest", (-4.1, 11.6, -2.3), (8.2, 12.6, 4.6), ["d"])
b("chest", (-4.7, 17.8, -2.8), (9.4, 6.2, 5.6), ["p", marble(1)])
b("chest", (.15, 18.4, -4), (4.3, 5.1, 1.4), ["p", marble(2)], rot=(0, -8, 0), pivot=(.15, 20, -4), pair=True)
b("chest", (.6, 17.6, -3.6), (3.4, 1.2, 1), ["p"], rot=(0, -8, 6), pair=True)
b("reactor", (-1.4, 19.8, -4.7), (2.8, 2.8, .8), ["r", reactor(0, 21.2, 1.4, 12, "r", heart=.5)])
for y, w in ((15.8, 1.7), (14.2, 1.6), (12.6, 1.4)):
    b("chest", (.12, y, -3.2), (w * 1.5, 1.45, .9), ["p", marble(y)], pair=True)
b("chest", (2.9, 12.6, -2.6), (1.5, 5, 5.2), ["p", marble(4)], pair=True)
b("chest", (-4.4, 11.2, -2.8), (8.8, 1.4, 5.6), ["r", on("front", field(lambda x, y: ("r", 4) if abs(x) < .8 else None))])
# toga: from the left shoulder across the chest to the right hip
for n, (x, z) in enumerate(((3.1, -5), (1.9, -5.15), (.7, -5))):
    b("chest", (x, 13, z), (1.3, 11.6, .8), ["p", fold], rot=(0, 0, -36), pivot=(3.6, 23.6, -4.6))
b("chest", (2, 23.7, -4.6), (2.8, 1, 8.6), ["p", fold])
b("chest", (2.4, 22.3, -5.7), (1.7, 1.7, .8), ["r"])
b("chest", (-2.6, 23.8, -2.3), (4.4, .7, 4.6), ["p"])
# --- back: mantle in deep folds, ending at the thighs
b("chest", (-4.4, 17, 3), (8.8, 6.8, 1), ["p", fold], rot=(-4, 0, 0), pivot=(0, 23.6, 3))
b("chest", (-4.2, 11.4, 3), (8.4, 6.2, .8), ["p", fold], rot=(-5, 0, 0), pivot=(0, 23.6, 3))
b("chest", (-4.1, 8, 3), (8.2, 3.6, .6), ["p", fold, on("back", field(lambda x, y: ("r", 3) if y < 8.7 else None))], rot=(-6, 0, 0), pivot=(0, 23.6, 3))
b("chest", (-4.6, 22.6, 2.7), (9.2, 1.2, 1.3), ["r"])
b("boosters", (1.4, 12.6, 2.1), (1.6, 1.8, .8), ["d", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 20.8, -2.5), (4.3, 3.2, 5), ["p", marble(6)])
b("arm", (4.2, 19.2, -2.9), (4.7, 4.8, 5.8), ["p", fold], side="l")
b("arm", (4.6, 17.6, -2.7), (4, 1.8, 5.4), ["p", fold, on("front left back", field(lambda a, y: ("r", 3) if y < 18.1 else None))], side="l")
b("arm", (4.5, 24, -1.8), (3.2, .6, 3.6), ["r"], side="r")
b("arm", (8.2, 21.2, -1.6), (.7, 2.4, 3.2), ["p", marble(7)], side="r")
b("arm", (4.2, 18.4, -2.2), (3.8, 2.4, 4.4), ["p", marble(8)], side="r")
b("arm", (4, 13.8, -2.4), (4.2, 4.2, 4.8), ["p", marble(9)])
b("arm", (3.95, 17.3, -2.6), (4.5, .7, 5.2), ["r"])
b("arm", (3.95, 13.7, -2.6), (4.5, .6, 5.2), ["r"])
b("hand", (3.8, 11.4, -2.1), (4, 2.3, 4.2), ["p", marble(3)])
b("hand", (5, 11, -1), (2, .6, 2), ["s", on("down", "g")])
# --- legs: pleated skirt of strips, sandals over greaves
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.15, 6.8, -2.5), (3.9, 5, 5), ["p", marble(5)])
for x in (.1, 1.5, 2.9):
    b("leg", (x, 8, -3.3), (1.2, 4, .7), ["p", on("front", field(lambda a, y: ("r", 3) if y < 8.7 else None))], rot=(4, 0, 0), pivot=(x, 12, -3))
b("leg", (4.1, 8, -1.9), (.7, 4, 3.8), ["p", fold, on("left", field(lambda z, y: ("r", 3) if y < 8.7 else None))])
b("leg", (.8, 5.2, -2.8), (2.5, 2, 1.1), ["r"])
b("boot", (.1, -.3, -2.3), (3.9, 5.2, 4.6), ["p", marble(10)])
for y in (1.2, 2.6, 4):
    b("boot", (.05, y, -2.5), (4.05, .5, 5), ["r"])
b("boot", (.7, 1, -2.9), (2.6, 3.6, .7), ["p", marble(11)])
b("boot", (.4, -.4, -4.5), (3.3, 1.3, 2.4), ["p", on("up", field(lambda x, z: ("r", 3) if abs(z + 3.4) < .25 else None))])
b("boot", (3.8, 3, -.2), (.9, 1.6, 1.8), ["r"], rot=(24, 0, 0))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6, 11, 0), core=(0, 21.2, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 12.6, 2.5))])
