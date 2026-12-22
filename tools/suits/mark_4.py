import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_4", 'Mark IV "Meridiana"', 'Mark IV "Sundial"', dict(p="#27335f", s="#c19a45", i="#ece4cc", d="#161a2c", g="#ffe28a"), metal=("s", "d"))


def dial(x0, y0, r, step=15, inner=.7, first=0, last=360, long=3):
    """Hour marks on a circle: every third one is longer and ivory."""
    def ink(a, b):
        d, t = math.hypot(a - x0, b - y0), math.degrees(math.atan2(b - y0, a - x0)) % 360
        if not first <= t <= last:
            return None
        n, off = round(t / step), abs(t - round(t / step) * step) * math.pi / 180 * d
        big = n % long == 0
        if (r * (inner - .12) if big else r * inner) < d < r and off < (.2 if big else .13):
            return ("i", 3) if big else ("s", 3)
        return ("s", 2) if abs(d - r) < .15 else None
    return field(ink)


def rim(c):
    """Brass lip on the upper edge."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, 0, "s", 3)


b = S.box
S.helmet("p", "s")
# --- chest: a dial centred on the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.2, -3), (9.8, 6.8, 5.9), ["p"])
b("chest", (-4.6, 17, -3.9), (9.2, 6.6, 1.2), ["p", on("front", dial(0, 20.2, 3.2))])
b("chest", (-2, 18.2, -4.4), (4, 4, .8), ["s"])
b("reactor", (-1.7, 18.5, -4.7), (3.4, 3.4, .6), ["s", reactor(0, 20.2, 1.7, 12, "i")])
b("chest", (-.25, 16.4, -4.9), (.5, 2.2, .9), ["i"], rot=(14, 0, 0), pivot=(0, 18.6, -4.4))
for y, w, ink in ((15.4, 3.6, "p"), (13.9, 3.2, "p"), (12.5, 2.8, "s")):
    b("chest", (-w, y, -3.2), (w * 2, 1.3, 1), [ink, rim, on("front", field(lambda x, y: ("d", 1) if abs(x) < .15 else None))])
b("chest", (3.3, 12.8, -2.7), (1.4, 4.4, 5.4), ["p", on("left right", dial(0, 17, 3.2, 20, .6, 180, 360))], pair=True)
b("chest", (-4.7, 11.2, -2.9), (9.4, 1.3, 5.8), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x) % 1.4 < .2 else None))])
b("chest", (-1, 11.1, -3.3), (2, 1.6, .9), ["p", on("front", field(lambda x, y: ("i", 3) if abs(x) < .2 else None))])
b("chest", (3.8, 9, -1.6), (1.1, 3.2, 3.2), ["p", rim], pair="same")
# ring collar: eight blocks around the neck, low enough for the head to turn
for x, z, w, l in ((-4.2, -4.7, 8.4, 1.1), (-4.2, 3.6, 8.4, 1.1)):
    b("chest", (x, 22.6, z), (w, 1.4, l), ["s", on("up", field(lambda x, z: ("d", 1) if abs(x) % 1.4 < .2 else None))])
b("chest", (4.6, 22.7, -3.4), (1.1, 1.3, 6.8), ["s", on("up left", field(lambda a, z: None))], pair=True)
b("chest", (3.5, 22.65, -4.4), (1.8, 1.32, 1.8), ["s"], rot=(0, -45, 0), pair=True)
b("chest", (3.5, 22.65, 2.6), (1.8, 1.32, 1.8), ["s"], rot=(0, 45, 0), pair=True)
# --- back: a full sundial with its gnomon
b("chest", (-3.8, 15.2, 2.7), (7.6, 7.6, .9), ["p", on("back", dial(0, 19, 3.6, 15, .72))])
b("chest", (-2.8, 14.4, 2.75), (5.6, 9.2, .8), ["p", on("back", dial(0, 19, 3.6, 15, .72))])
b("chest", (-1.2, 17.8, 3.4), (2.4, 2.4, .7), ["s"])
b("chest", (-.3, 18.6, 3.6), (.6, 3.4, 1.6), ["i"], rot=(20, 0, 0), pivot=(0, 18.6, 3.8))
b("boosters", (1.5, 12.2, 2.4), (2, 2.6, 1.6), ["s", on("down", "g")], pair="same")
# --- shoulders: a quarter circle made of four steps
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
for n, (w, y) in enumerate(((5.7, 20.2), (5.1, 21.6), (4, 23), (2.4, 24.3))):
    b("arm", (3.9, y, -3.3 + n * .12), (w, 1.5, 6.6 - n * .24), ["p", on("front back", dial(3.9, 20.2, 5, 15, .74, 0, 90)), on("left", field(lambda z, y: ("s", 3) if abs(z) % 1.5 < .2 else None)), on("up", "s")])
b("arm", (4.1, 19.4, -2.9), (4.9, 1, 5.8), ["s"])
b("arm", (4, 13.8, -2.7), (4.6, 4.2, 5.4), ["p", rim, on("left", dial(0, 13.8, 2.4, 20, .6, 0, 180))])
b("arm", (4.8, 14.4, -3.2), (3, 3, .8), ["p", on("front", dial(6.3, 14.4, 1.4, 30, .5, 0, 180))])
b("arm", (8.5, 14.6, -1.3), (.6, 2.2, 2.6), ["s"])
b("hand", (3.8, 11.3, -2.4), (4.5, 2.6, 4.8), ["d", on("front left", field(lambda a, y: ("p", 3) if y > 12.7 else None))])
b("hand", (4.4, 11.8, -2.9), (3.2, 1.3, .7), ["s"])
b("hand", (5.1, 10.9, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.8, -2.7), (4.3, 4.2, 5.4), ["p", rim, on("left", dial(0, 7.8, 2.5, 20, .65, 0, 180))])
b("leg", (.7, 8.4, -3.2), (3, 2.8, .8), ["p", on("front", dial(2.2, 8.4, 1.3, 30, .4, 0, 180))])
b("leg", (.6, 5.6, -3.3), (3.2, 2, 1.4), ["s", on("front", field(lambda x, y: ("d", 0) if (x - 2.2) ** 2 + (y - 6.6) ** 2 < .3 else None))])
b("leg", (4.3, 8.6, -1.2), (.6, 2.4, 2.4), ["s"])
b("boot", (.05, -.3, -2.6), (4.3, 5.4, 5.3), ["p", on("left", dial(0, -.3, 2.4, 20, .6, 0, 180))])
b("boot", (.02, 4.4, -2.8), (4.4, .9, 5.7), ["s"])
b("boot", (.8, 1.4, -3.2), (2.8, 3, .9), ["p", on("front", dial(2.2, 1.4, 1.3, 30, .4, 0, 180))])
b("leg", (.8, 8.4, 2.4), (2.8, 3, .8), ["p", on("back", dial(2.2, 8.4, 1.3, 30, .4, 0, 180))])
b("boot", (.9, 1, 2.4), (2.6, 3.2, .8), ["s"])
b("arm", (4.9, 14.4, 2.4), (2.8, 3, .8), ["s"])
b("boot", (.3, -.4, -4.6), (3.8, 1.6, 2.2), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.2, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.5, 12.2, 3.4))])
