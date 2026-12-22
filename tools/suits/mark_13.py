import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_13", 'Mark XIII "Tamburo"', 'Mark XIII "Drum"', dict(p="#4d5663", s="#7c1f33", b="#aab4bf", d="#1d2026", g="#ffd0a0"), metal=("p", "b", "d"))


def notches(a0, b0, r0, r1, count, ink="b"):
    """Radial notches, like the loading gate of a revolver."""
    def draw(a, b):
        d, t = math.hypot(a - a0, b - b0), math.atan2(b - b0, a - a0) * count / math.tau
        if r0 < d < r1 and abs(t - round(t)) * math.tau * d / count < .16:
            return ink, 3
        return ("d", 1) if abs(d - r1) < .13 else None
    return field(draw)


def chambers(a0, b0, r, n=6, hole=.55):
    """End of the drum: n chambers in a circle, some still loaded."""
    def draw(a, b):
        if math.hypot(a - a0, b - b0) < .45:
            return "b", 4
        for k in range(n):
            x, y = a0 + r * math.cos(k * math.tau / n), b0 + r * math.sin(k * math.tau / n)
            d = math.hypot(a - x, b - y)
            if d < hole:
                return ("s", 4) if d < hole * .55 and k % 3 else ("d", 0)
        return None
    return field(draw)


def flutes(c):
    """Grooves along the drum."""
    if c.face in ("left", "right", "up", "down", "back"):
        c.each(lambda a, b: -2 if ((a if c.face in ("up", "down") else b) * 1.0) % 1.3 < .3 else None)


b = S.box
S.helmet("s", "b")
# --- chest
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5, 17.6, -3), (10, 6.4, 6), ["p"])
b("chest", (.3, 18.2, -4.1), (4.6, 5.3, 1.5), ["s", on("front", notches(0, 20.6, 2.6, 4.2, 28))], rot=(0, -10, 0), pivot=(.3, 20, -4.1), pair=True)
b("chest", (-2.2, 18.4, -4.6), (4.4, 4.4, .8), ["p", on("front", notches(0, 20.6, 1.8, 2.1, 12))])
b("reactor", (-1.7, 18.9, -4.9), (3.4, 3.4, .6), ["b", reactor(0, 20.6, 1.7, 6, "b", heart=.36)])
b("chest", (-3.8, 15.6, -3.4), (7.6, 1.8, 1.2), ["p"])
for x in (-3.4, -1.95, -.5, .95, 2.4):
    b("chest", (x, 13, -3.3), (1, 2.8, 1), ["b", on("front", field(lambda a, y: ("s", 3) if y > 14.9 else ("d", 1) if y < 13.4 else None))])
b("chest", (-4, 12.8, -3), (8, 1.4, .9), ["s"])
b("chest", (3.5, 12.6, -2.6), (1.3, 4.6, 5.2), ["p", flutes], pair=True)
b("chest", (-4.7, 11.2, -2.9), (9.4, 1.4, 5.8), ["s", on("front", field(lambda x, y: ("b", 3) if abs(x) < .9 else None))])
b("chest", (-3.1, 23.8, -2.5), (6.2, .8, 5.2), ["p"])
# --- back: magazine rack that feeds the arms
b("chest", (-3.6, 14, 2.7), (7.2, 9, 1.4), ["p"])
b("chest", (-2.4, 14.6, 3.8), (4.8, 7.8, 1.2), ["s", on("back", field(lambda x, y: ("b", 3) if (y * .9) % 1.3 < .5 and abs(x) < 1.7 else -2 if (y * .9 + .15) % 1.3 < .15 else None))])
b("chest", (2.8, 20.2, 3.4), (2, 2.2, 1.6), ["b"], rot=(0, 0, -18), pair=True)
b("boosters", (1.4, 12, 2.6), (2, 2.2, 1.8), ["p", on("down", "g")], pair="same")
# --- arms: ammunition drums around the forearms
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.6, -3), (5, 3.6, 6), ["p", on("left", notches(0, 22.3, .7, 1.6, 10))])
b("arm", (4.6, 24, -2.4), (4, .8, 4.8), ["s"])
b("arm", (8.9, 21.5, -.8), (.7, 1.6, 1.6), ["b"])
b("arm", (4.2, 18.6, -2.6), (4.3, 1.9, 5.2), ["s"])
b("arm", (4.1, 13.2, -3.2), (5, 5, 6.2), ["p", flutes])
b("arm", (4.6, 12.7, -3.1), (4, 6, 6), ["b", flutes])
b("arm", (3.9, 13.7, -3), (5.6, 4, 5.8), ["p", flutes])
b("arm", (4.4, 13.4, -4), (4.4, 4.6, 1), ["b", on("front", chambers(6.6, 15.7, 1.45, 6, .55))])
b("arm", (4, 13.8, -3.9), (5.2, 3.8, .8), ["p"])
b("arm", (4.8, 14, 2.8), (3.6, 3.4, .9), ["s", on("back", notches(6.6, 15.7, .6, 1.4, 8))])
b("hand", (3.8, 11, -2.4), (4.5, 2.4, 4.8), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 11.8 else None))])
b("hand", (5.1, 10.6, -1.1), (2.2, .6, 2.2), ["b", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.3, 4.5, 5.4), ["p", on("left", notches(0, 9.6, .6, 1.7, 10))])
b("leg", (.7, 8, -3.2), (3, 3.2, .8), ["s"])
b("leg", (4.4, 8.9, -.7), (.5, 1.4, 1.4), ["b"])
b("leg", (.9, 8, 2.4), (2.6, 3, .7), ["s"])
b("leg", (.6, 5.3, -3.2), (3.2, 2.2, 1.5), ["b", on("front", notches(2.2, 6.4, .4, .9, 8, "d"))])
b("boot", (.05, -.3, -2.6), (4.4, 5.4, 5.3), ["p"])
b("boot", (.02, 4.3, -2.9), (4.5, 1, 5.8), ["s"])
b("boot", (.7, 1.2, -3.2), (3, 3, .9), ["p", on("front", notches(2.2, 2.7, .5, 1.2, 8))])
b("boot", (.3, -.4, -4.7), (3.9, 1.7, 2.3), ["s", on("up", field(lambda x, z: ("b", 3) if z < -4.2 else None))])
b("boot", (1, .8, 2.5), (2.4, 2.8, 1), ["b", on("back", notches(2.2, 2.2, .4, 1.1, 8, "d"))])
b("boot", (4.3, 1.4, -1), (.6, 2, 2), ["b"])
b("boot", (1, -.6, -1.4), (2.3, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.6, 0), core=(0, 20.6, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 12, 3.5))])
