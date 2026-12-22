import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_35", 'Mark XXXV "Polpo"', 'Mark XXXV "Octopus"', dict(p="#5a2a55", s="#f0a884", d="#241526", g="#ffd9b8"), metal=("d",))


def suckers(*row):
    """Suckers in a row that get smaller: (a, b, radius)."""
    def draw(a, b):
        for x, y, r in row:
            d = math.hypot(a - x, b - y)
            if d < r:
                return ("d", 1) if d < r * .38 else ("s", 4) if b - y > r * .3 else ("s", 2)
            if d < r + .16:
                return "p", 0
        return None
    return field(draw)


def cable(c):
    """Cable wound on a drum."""
    if c.face in ("left", "right"):
        def ink(z, y):
            d = math.hypot(z - ZC, y - YC)
            return ("s", 3) if d < .8 else ("d", 0) if d * 1.5 % 1 < .3 else ("p", 4) if d * 1.5 % 1 > .75 else ("p", 2)
        c.each(ink)
    else:
        c.each(lambda a, b: ("d", 0) if (a * 1.5) % 1 < .3 else ("p", 4) if (a * 1.5) % 1 > .75 else ("p", 2))


ZC, YC = 0, 23
b = S.box
S.helmet("p", "s")
# --- chest: a soft mantle over the plates
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.7, 17.4, -2.9), (9.4, 6.6, 5.6), ["p"])
b("chest", (.2, 18.2, -3.9), (4.4, 5.3, 1.3), ["p", on("front", suckers((3.7, 22.4, .5), (3.3, 21, .42), (3.2, 19.8, .32), (-3.7, 22.4, .5), (-3.3, 21, .42), (-3.2, 19.8, .32)))], rot=(0, -11, 0), pivot=(.2, 20, -3.9), pair=True)
b("chest", (-1.8, 18.9, -4.5), (3.6, 3.8, .8), ["s"])
b("reactor", (-1.5, 19.3, -4.8), (3, 3, .6), ["p", reactor(0, 20.8, 1.5, 8, "s")])
for n, x in enumerate((-3.2, -1.6, 0, 1.6)):
    b("chest", (x, 12.7 + abs(x + .8) * .2, -3.3), (1.5, 4.4 - abs(x + .8) * .2, 1), ["p" if n % 2 else "s", on("front", suckers((x + .75, 16, .42), (x + .75, 14.8, .34), (x + .75, 13.8, .26), ) if n % 2 else field(lambda a, b: None))])
b("chest", (3.2, 12.6, -2.6), (1.5, 5, 5.2), ["p", on("left right", suckers((-1.2, 16, .5), (0, 14.8, .42), (1.2, 13.8, .32)))], pair=True)
b("chest", (-4.5, 11.3, -2.7), (9, 1.3, 5.4), ["s", on("front", field(lambda x, y: ("p", 1) if abs(x) % 1.5 < .25 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 4.9), ["p"])
# --- back: cable guides that lead from the drums to the hips
b("chest", (-3.4, 14, 2.5), (6.8, 8.8, 1.2), ["p"])
b("chest", (-1.2, 14.6, 3.6), (2.4, 7.4, 1), ["s", on("back", field(lambda x, y: ("p", 1) if y % 1.5 < .3 else None))])
for y, x, a in ((20.4, 1.4, 34), (17.6, 1.6, 12), (15, 1.6, -14)):
    b("chest", (x, y, 3.5), (3.6, 1, 1), ["p", on("back", suckers((x + .8, y + .5, .36), (x + 2, y + .5, .3), (-x - .8, y + .5, .36), (-x - 2, y + .5, .3)))], rot=(0, -14, a), pivot=(x, y + .5, 4), pair=True)
b("boosters", (1.6, 12, 2.6), (1.8, 2.2, 1.5), ["d", on("down", "g")], pair="same")
# --- shoulders: two drums of cable
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4.8, 20.4, -2), (3.6, 5.2, 4), ["p", cable])
b("arm", (4.8, 21.2, -2.8), (3.6, 3.6, 5.6), ["p", cable])
b("arm", (8.4, 20.8, -2.2), (.7, 4.4, 4.4), ["s", on("left", suckers((0, 23, 1.2)))])
b("arm", (4.2, 20.8, -2.2), (.7, 4.4, 4.4), ["s"])
b("arm", (4.2, 18.4, -2.4), (4.1, 2, 4.8), ["p"])
b("arm", (4, 13.8, -2.6), (4.4, 4.4, 5.2), ["p", on("left", suckers((-1.4, 17, .6), (-.2, 15.9, .5), (.9, 15, .4), (1.8, 14.3, .3)))])
b("arm", (7.8, 13.6, 2), (1, 7.4, 1), ["s"], rot=(-6, 0, 0))
b("arm", (4.9, 14.4, -3.1), (2.6, 3, .7), ["s"])
# pincer fingers
b("hand", (3.8, 11.8, -2.3), (4.3, 2.2, 4.6), ["d"])
for x, z, r in ((4, -2.6, (12, 0, 8)), (6.9, -2.6, (12, 0, -8)), (5.4, 1.4, (-12, 0, 0))):
    b("hand", (x, 9.2, z), (1.2, 3.2, 1.3), ["p", on("front left back", field(lambda a, y: ("s", 3) if y < 10.2 else None))], rot=r, pivot=(x + .6, 12, z + .6))
b("hand", (5.2, 11.2, -1), (1.9, .7, 2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("front", suckers((1.2, 11, .5), (2.1, 9.9, .42), (2.9, 8.9, .32))), on("left", suckers((-1.4, 11, .5), (-.4, 9.9, .42), (.5, 8.9, .32)))])
b("leg", (.8, 5.4, -3), (2.7, 2.1, 1.3), ["s"])
b("leg", (4, 7.6, 1), (.9, 4, .9), ["s"])
b("leg", (1, 8, 2.3), (2.3, 3, .8), ["p", on("back", suckers((2.1, 10.2, .5), (2.1, 9, .36)))])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", suckers((1.4, 3.6, .5), (.3, 2.6, .42), (-.7, 1.7, .32)))])
b("boot", (.05, 4.2, -2.7), (4.3, .9, 5.4), ["s"])
for n, x in enumerate((.1, 1.5, 2.9)):
    b("boot", (x, -.4, -4.9 + abs(n - 1) * .5), (1.2, 1.3, 2.6), ["p", on("up", suckers((x + .6, -4.2 + abs(n - 1) * .5, .4)))])
b("boot", (1, .6, 2.3), (2.2, 2.6, .8), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11.2, 0), core=(0, 20.8, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.5, 12, 3.4))])
