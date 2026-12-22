import math

from suitkit import Suit, field, on

S = Suit("mark_24", 'Mark XXIV "Menhir"', 'Mark XXIV "Menhir"', dict(p="#8d8f88", s="#5c605c", m="#66803f", d="#2c302e", g="#c9f27a"))


def arc(x, y):
    """Round arc reactor in a square stone frame."""
    d = math.hypot(x, y - 20.4)
    if d < .8:
        return "g", 4
    if d < 1.05:
        return "d", 1
    if d < 1.55:
        return ("d", 1) if (math.atan2(y - 20.4, x) * 6 / math.tau + .5) % 1 < .22 else ("g", 3)
    return ("d", 0) if d < 1.8 else ("s", 1)


def glyph(*strokes):
    """Carved L: strokes in pixels, dark cut with a lit lower lip. Each block has its own."""
    def paint(c):
        if c.face not in ("front", "left", "back", "right"):
            return
        for i0, j0, i1, j1 in strokes:
            i0, i1 = (v if v >= 0 else c.w + v for v in (i0, i1))
            j0, j1 = (v if v >= 0 else c.h + v for v in (j0, j1))
            c.line(i0 + 1, j0 + 1, i1 + 1, j1 + 1, "p", 3)
        for i0, j0, i1, j1 in strokes:
            i0, i1 = (v if v >= 0 else c.w + v for v in (i0, i1))
            j0, j1 = (v if v >= 0 else c.h + v for v in (j0, j1))
            c.line(i0, j0, i1, j1, "s", 0)
    return paint


def moss(depth, wave=1.7):
    """Moss lies on top and hangs over the edge in steps."""
    def paint(c):
        for i in range(c.w):
            hang = depth + (1 if int(i / wave) % 3 == 0 else 0) - (1 if int(i / wave) % 4 == 2 else 0)
            for j in range(c.h):
                if c.face == "up" and (i * 3 + j * 5) % 11 < 8:
                    c.set(i, j, "m", 3 if (i + j) % 5 else 4)
                elif c.face not in ("up", "down") and j < hang:
                    c.set(i, j, "m", 2 if j < hang - 1 else 1)
    return paint


def chipped(c):
    """Broken corners, larger at the bottom."""
    if c.face in ("front", "left", "right") and c.w > 4 and c.h > 4:
        for i, j in ((c.w - 1, c.h - 1), (c.w - 2, c.h - 1), (c.w - 1, c.h - 2), (0, 0)):
            c.set(i, j, "s", 1)
        c.set(c.w - 3, c.h - 1, "p", 4)
        c.set(c.w - 2, c.h - 2, "p", 4)


b = S.box
S.helmet("s", "p")
# --- chest
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.4, 5), ["d"])
b("chest", (-5.2, 18.8, -4.2), (4.9, 5.2, 3), ["p", glyph((2, 2, 2, 7), (2, 7, 5, 7)), chipped])
b("chest", (.1, 19.4, -4.4), (5.1, 4.6, 3.2), ["p", glyph((-3, 1, -3, 4), (-3, 4, -6, 4)), chipped])
b("chest", (-4.8, 17.2, -3), (9.6, 6.6, 6), ["s"])
b("chest", (-2.2, 18.2, -4.8), (4.4, 4.4, 1), ["s"])
b("reactor", (-1.8, 18.6, -4.95), (3.6, 3.6, .4), ["s", on("front", field(arc))])
b("chest", (-2.4, 22.3, -5.2), (4.8, 1.1, 1.4), ["p", chipped])
b("chest", (-2.4, 17.6, -5.2), (4.8, 1.1, 1.4), ["p", chipped])
b("chest", (1.7, 18.6, -5.2), (.9, 3.8, 1.3), ["p"], pair=True)
b("chest", (-2.7, 15.9, -3.9), (2.6, 1.6, 1.6), ["p", chipped])
b("chest", (.1, 16, -4), (2.6, 1.5, 1.6), ["s"])
b("chest", (-2.6, 14.1, -3.7), (3.4, 1.7, 1.4), ["s"])
b("chest", (1, 14, -3.8), (1.6, 1.8, 1.4), ["p"])
b("chest", (2.8, 14, -3.4), (2.3, 3, 6.6), ["p", glyph((1, 1, 1, 3))], pair=True)
b("chest", (-4.8, 11.4, -3.2), (4, 2.5, 6.3), ["p", glyph((2, 1, 5, 1), (5, 1, 5, 3))])
b("chest", (-.7, 11.4, -3.4), (5.5, 2.4, 6.6), ["p", glyph((2, 1, 2, 3)), chipped])
# collar and shoulder blocks, wide enough for the head to turn
b("chest", (-4.4, 23.7, 2.9), (8.8, 3.4, 1.8), ["p", moss(1)])
b("chest", (5.8, 23.4, -3.4), (5, 6.4, 6.8), ["p", moss(3), glyph((3, 5, 3, 9), (3, 9, 8, 9)), chipped], pair="same")
b("chest", (5, 22.6, -3.2), (4.6, 2.6, 6.4), ["s"], pair="same")
b("chest", (10.7, 24.4, -2.2), (.9, 3.6, 4.4), ["p", glyph((2, 1, 2, 4), (2, 4, 6, 4))], pair="same")
b("chest", (6.6, 29.4, -1.8), (3, 1.3, 3.4), ["s", moss(1)], pair="same")
# --- back: a leaning slab
b("chest", (-3, 14.6, 2.9), (6, 20, 2.2), ["p", moss(3), glyph((3, 9, 3, 24), (3, 24, 8, 24), (-4, 6, -4, 14), (-4, 14, -7, 14)), chipped], rot=(7, 0, 0), pivot=(0, 15, 3.6))
b("chest", (-4, 12.8, 2.9), (8, 2.6, 2.8), ["s", chipped])
b("boosters", (3, 14.8, 2.8), (2.2, 5, 2.2), ["s"], pair="same")
b("boosters", (3.3, 12, 3.2), (1.6, 3, 1.6), ["d", on("down", "g")], pair="same")
# --- arms: columns ending in cubes
b("arm", (3.9, 13.6, -2.4), (4.5, 10.4, 4.8), ["d"])
b("arm", (4.2, 18.6, -2.9), (5, 4.6, 5.8), ["p", glyph((2, 2, 6, 2), (6, 2, 6, 6))])
b("arm", (8.2, 15.4, -1.6), (1.4, 4.6, 3.2), ["s", chipped])
b("arm", (3.9, 13.4, -3.1), (5.6, 4, 6.2), ["p", moss(1), glyph((3, 3, 3, 6), (3, 6, 8, 6)), chipped])
b("hand", (3.8, 10.2, -2.8), (5.2, 3.4, 5.6), ["p", chipped, on("front left", field(lambda a, y: ("s", 0) if abs(y - 11.9) < .3 else None))])
b("hand", (4.4, 10.4, -3.5), (4, 1.9, .9), ["s", chipped])
b("hand", (8.8, 11, -1.6), (.9, 2, 3.2), ["s"])
b("hand", (5.6, 9.9, -.9), (1.8, .5, 1.8), ["d", on("down", "g")])
# --- legs: plinths
b("leg", (.02, 4.6, -2.3), (4.3, 7.6, 4.6), ["d"])
b("leg", (.1, 7.6, -3.1), (5, 4.2, 6.2), ["p", glyph((-3, 2, -3, 5), (-3, 5, -6, 5)), chipped])
b("leg", (.6, 5.2, -3.7), (3.8, 2.8, 2), ["s", chipped])
b("leg", (4.8, 8.4, -1.6), (.8, 2.6, 3.2), ["s"])
b("leg", (.8, 5.2, 1.9), (3.4, 2.6, 1.1), ["s"])
b("boot", (.05, -.3, -3), (5.2, 5.3, 6.2), ["p", moss(1), glyph((3, 3, 3, 7), (3, 7, 7, 7)), chipped])
b("boot", (.2, -.4, -5.2), (4.8, 2.7, 2.6), ["p", chipped])
b("boot", (4.9, .4, -2), (.9, 2.6, 4), ["s"])
b("boot", (1.2, -.6, -1.4), (2.6, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.5, 9.9, 0), core=(0, 20.4, -5), thrust=[("boot", (2.5, -.6, 0)), ("chest", (4.1, 12, 4))])
