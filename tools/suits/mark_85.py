import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_85", 'Mark LXXXV "Aurora"', 'Mark LXXXV "Aurora"', dict(p="#1f3d38", s="#2fd08c", v="#8a4fd0", d="#0f1d1c", g="#b9ffdc"), metal=("p", "d"), nano=True)


def curtain(y0, amp=.7, freq=.9, wide=1.1, phase=0.):
    """Curtain of light: a crisp lower edge in green that fades upwards into violet."""
    def draw(a, b):
        base = y0 + math.sin(a * freq + phase) * amp + math.sin(a * freq * 2.3 + phase) * amp * .3
        t = (b - base) / wide
        if 0 <= t < .22:
            return "s", 4
        if .22 <= t < .5:
            return "s", 2 if int(a * 4 + 80) % 3 else 1
        if .5 <= t < 1 and int(a * 4 + 80) % 2:
            return "v", 2 if t < .75 else 1
        return None
    return field(draw)


def edge(c):
    """Crest: lit along its whole spine."""
    for i in range(c.w):
        if c.face not in ("up", "down"):
            c.set(i, 0, "s", 3)


b = S.box
S.helmet("p", "s", "v")
# one unbroken crest from the brow to the small of the back
b("helmet", (-.35, 32.6, -3.4), (.7, 1.4, 4.4), ["p", edge], rot=(8, 0, 0))
b("helmet", (-.35, 32.8, .6), (.7, 1.8, 4.6), ["v", edge], rot=(-8, 0, 0))
# --- chest
b("chest", (-4.1, 11.6, -2.3), (8.2, 12.6, 4.6), ["d"])
b("chest", (-4.6, 17.8, -2.8), (9.2, 6.2, 5.4), ["p"])
b("chest", (.4, 18, -3.8), (4.2, 5.7, 1.2), ["p", on("front", curtain(19.4, .6, 1.1, 2.4)), on("front", curtain(22.2, .4, 1.1, 1.3, 1))], rot=(0, -14, 0), pivot=(.4, 20, -3.8), pair=True)
b("chest", (-1.2, 15.6, -4.2), (2.4, 8, 1.2), ["d"])
b("reactor", (-.8, 16.2, -4.7), (1.6, 6.8, .8), ["v", on("front", field(lambda x, y: ("g", 4) if abs(x) < .3 else ("g", 3) if abs(x) < .55 and int(y * 2) % 2 else None))])
b("chest", (1.1, 16, -4), (.6, 6.8, .8), ["s"], rot=(0, 0, -5), pair=True)
b("chest", (.9, 14.8, -3.2), (2.6, 2.6, .9), ["p", on("front", curtain(15.2, .3, 1.4, 1.2))], rot=(0, 0, 9), pair=True)
b("chest", (.6, 12.6, -3), (2.6, 2.1, .8), ["p"], rot=(0, 0, 9), pair=True)
b("chest", (3.2, 12.6, -2.4), (1.2, 5, 4.8), ["p", on("left right", curtain(14, .4, 1.2, 1.8))], pair=True)
b("chest", (-4, 11.3, -2.6), (8, 1.2, 5.2), ["v", on("front", field(lambda x, y: ("s", 3) if abs(y - 12.2 + abs(x) * .12) < .16 else None))])
b("chest", (-2.6, 23.8, -2.3), (5.2, .8, 4.6), ["p"])
# --- back: crest of seven blades, light spills on both sides
for n, (y, d) in enumerate(((22.4, 2), (20.8, 2.6), (19.2, 3), (17.6, 2.8), (16, 2.4), (14.4, 1.9), (12.8, 1.4))):
    b("chest", (-.4, y, 2.6), (.8, 1.7, d), ["p" if n % 2 else "v", edge], rot=(-14, 0, 0))
b("chest", (.9, 13.2, 2.5), (3.4, 10.4, .9), ["p", on("back", curtain(15, .7, .9, 2.6)), on("back", curtain(19.6, .8, .9, 3.2, 1.3))], pair=True)
b("boosters", (1.4, 15.2, 3.2), (1.7, 2.2, .8), ["d", on("down back", "g")], pair="same")
# --- arms: shoulders in four slats
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 21, -2.4), (4, 2.9, 4.8), ["p"])
for n, (y, x, r) in enumerate(((23.6, 5.2, -14), (22.4, 5.7, -20), (21.2, 6, -26), (20, 6.1, -32))):
    b("arm", (x, y, -2.8 + n * .12), (3.8 - n * .3, .7, 5.6 - n * .24), ["v" if n == 1 else "p", edge], rot=(0, 0, r), pivot=(x, y + .3, 0))
b("arm", (4.2, 18, -2.2), (3.7, 2.2, 4.4), ["p"])
b("arm", (4, 13.8, -2.3), (4.1, 4.2, 4.6), ["p", on("front left back", curtain(14.8, .5, 1.1, 2.4))])
b("arm", (8, 14, -.35), (1, 5, .7), ["v"], rot=(0, 0, -8))
b("hand", (3.8, 11.4, -2.1), (4, 2.5, 4.2), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 12.4 else ("s", 2) if y < 12.7 else None))])
b("hand", (5, 11, -1), (2, .6, 2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.2, 7.2, -2.5), (3.9, 4.7, 5), ["p", on("front left back", curtain(8.2, .5, 1.1, 2.6, .8))])
b("leg", (1.7, 7.4, -3.1), (.7, 4.2, .8), ["v"])
b("leg", (.8, 5.2, -2.8), (2.5, 2, 1.1), ["p", on("front", field(lambda x, y: ("s", 3) if abs(y - 6 - abs(x - 2) * .5) < .16 else None))])
b("boot", (.1, -.3, -2.4), (4, 5.2, 4.8), ["p", on("front left back", curtain(1.4, .4, 1.1, 2.2, 2))])
b("boot", (1.6, .8, 2.3), (.7, 4.2, 1.5), ["v", edge], rot=(-10, 0, 0))
b("boot", (4, 1, -.35), (.8, 3.6, .7), ["p", edge], rot=(0, 0, -8))
b("boot", (.5, -.4, -4.6), (3.2, 1.4, 2.4), ["p", on("up", field(lambda x, z: ("s", 3) if abs(x - 2.1) < .2 else None))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6, 11, 0), core=(0, 19.6, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.2, 15.2, 3.6))])
