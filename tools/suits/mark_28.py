import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_28", 'Mark XXVIII "Alambicco"', 'Mark XXVIII "Alembic"', dict(p="#1e5a63", s="#b8923f", v="#6fc98a", d="#16282c", g="#d2ff9e"), metal=("s", "d"))


def bubbles(*spots, ink="v"):
    """Bubbles of different size, each with its own glint."""
    def draw(a, b):
        for x, y, r in spots:
            d = math.hypot(a - x, b - y)
            if d < r:
                return (ink, 4) if a - x < -r * .2 and b - y > r * .2 else (ink, 1) if d > r * .7 else (ink, 2)
        return None
    return field(draw)


def flask(level):
    """Glass: green liquid up to a level, bubbles that rise, a vertical glint."""
    def draw(c):
        def ink(a, y):
            if y > level:
                return ("v", 1)
            if y > level - .3:
                return ("g", 4)
            n = (int(a * 3 + 60) * 7 + int(y * 3) * 5) % 11
            return ("g", 3) if n == 0 else ("v", 3)
        c.each(ink)
        for j in range(c.h):
            c.set(0, j, "v", 4)
    return on("front back left right", draw)


def tube(c):
    for i in range(c.w):
        for j in range(c.h):
            c.set(i, j, "s", 4 if min(i, j) == 0 else 1 if i == c.w - 1 and c.w > 1 else 2)


b = S.box
S.helmet("p", "s")
# filters under the jaw, on both sides: the mask keeps its face
b("helmet", (3.6, 22.8, -5.9), (2, 2, 2.2), ["s", on("front", field(lambda x, y: ("d", 0) if math.hypot(abs(x) - 4.6, y - 23.8) < .75 and int(y * 3) % 2 else None))], rot=(0, -24, 0), pair=True)
# --- chest: three flasks and the pipes that join them
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.4, -3), (9.8, 6.6, 5.9), ["p"])
b("chest", (-4.6, 17.6, -3.7), (9.2, 6, .9), ["p", on("front", bubbles((-3.9, 22.6, .5), (3.6, 18.3, .4), (4.1, 19.2, .25)))])
b("reactor", (-1.6, 19.2, -4.6), (3.2, 3.2, 1), ["s", reactor(0, 20.8, 1.6, 10, "s", heart=.55)])
b("chest", (2.4, 18.6, -5), (1.9, 2.9, 1.7), ["v", flask(20.6)], pair=True)
b("chest", (2.7, 21.5, -4.7), (1.3, 1.1, 1.1), ["s"], pair=True)
b("chest", (1.4, 22.4, -4.5), (2, .6, .6), [tube], pair=True)
b("chest", (2.6, 17.9, -4.8), (1.5, .8, 1.3), ["s"], pair=True)
b("chest", (-1.4, 13.2, -4.4), (2.8, 3.6, 1.8), ["v", flask(15.6)])
b("chest", (-1.7, 16.7, -4.5), (3.4, .7, 1.9), ["s"])
b("chest", (-1.7, 12.7, -4.3), (3.4, .7, 1.8), ["s"])
for x in (1.9, 2.8):
    b("chest", (x, 13.4, -3.6), (.6, 4.4, .7), [tube], pair=True)
b("chest", (3.4, 12.6, -2.6), (1.4, 4.8, 5.2), ["p", on("left right", bubbles((0, 14, .8), (1.2, 15.6, .5), (-1, 16.3, .3)))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.4, 5.6), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x) % 2.2 < .25 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["s"])
# --- back: the still, a copper-coloured dome with its swan neck
b("chest", (-3.2, 13.4, 2.6), (6.4, 6.4, 3.4), ["s", on("back", field(lambda x, y: ("d", 1) if abs(y - 14.6) < .15 else None))])
b("chest", (-2.4, 14.8, 5.6), (4.8, 3.8, .9), ["v", flask(17.2)])
b("chest", (-2.4, 19.8, 2.8), (4.8, 1.6, 2.8), ["s"])
b("chest", (-1.4, 21.4, 3.2), (2.8, 2, 2), ["s"])
b("chest", (-.6, 23.2, 3.6), (1.2, 3.2, 1.2), [tube])
b("chest", (-.6, 25.8, 3.7), (4.6, 1, 1), [tube])
b("chest", (3.6, 16.4, 3.6), (1, 10, 1), [tube])
b("chest", (2.8, 15.2, 3.4), (1.6, 1.4, 1.4), ["s"])
b("boosters", (1.2, 11.6, 3), (2, 1.9, 2), ["p", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.8, -2.8), (4.7, 3.2, 5.6), ["p", on("left", bubbles((-.8, 22.2, 1), (1.2, 23, .5), (1, 21.4, .3)))])
b("arm", (5, 23.9, -1.9), (3, 1.4, 3.8), ["v", flask(24.6)])
b("arm", (4.6, 23.8, -2.3), (3.8, .5, 4.6), ["s"])
b("arm", (4.2, 18.4, -2.5), (4.2, 2.4, 5), ["s", on("left front back", field(lambda a, y: ("d", 1) if (y * 1.2) % 1 < .25 else None))])
b("arm", (4, 13.8, -2.6), (4.4, 4.4, 5.2), ["p", on("front back", bubbles((5.2, 17, .5), (7.4, 14.8, .6), (6.6, 16.2, .3)))])
b("arm", (8.2, 14.2, -1.5), (1.3, 3.2, 3), ["v", flask(16.2)])
b("arm", (8, 17.3, -1.7), (1.6, .6, 3.4), ["s"])
b("arm", (8, 13.7, -1.7), (1.6, .6, 3.4), ["s"])
b("hand", (3.8, 11.4, -2.4), (4.4, 2.5, 4.8), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.6), (4.1, 4.5, 5.2), ["p", on("front", bubbles((1.2, 10.6, .7), (3.2, 8.6, .5), (2.4, 9.6, .3))), on("left", bubbles((.8, 10.2, .7), (-1.2, 8.8, .5)))])
b("leg", (4.1, 7.8, -1.7), (.7, 3.8, .7), [tube])
b("leg", (4.1, 7.8, 1), (.7, 3.8, .7), [tube])
b("leg", (.7, 5.4, -3.2), (3, 2.2, 1.5), ["s", on("front", field(lambda x, y: ("v", 3) if math.hypot(x - 2.2, y - 6.5) < .6 else None))])
b("boot", (.05, -.3, -2.6), (4.3, 5.2, 5.3), ["p", on("left", bubbles((-.8, 3, .8), (1, 1.8, .5), (.8, 3.8, .3)))])
b("boot", (.02, 4.2, -2.8), (4.45, .9, 5.7), ["s"])
b("boot", (1.3, .8, 2.4), (1.7, 3, 1.2), ["v", flask(2.8)])
b("boot", (.3, -.4, -4.6), (3.8, 1.8, 2.3), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -4.7), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 11.6, 4))])
