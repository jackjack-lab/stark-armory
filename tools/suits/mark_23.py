from suitkit import Suit, field, on, reactor

S = Suit("mark_23", 'Mark XXIII "Magma"', 'Mark XXIII "Magma"', dict(p="#46424a", s="#2b272e", l="#d9421a", d="#8c1f10", g="#ff9a2e"), glow=("g",))


def crack(*paths):
    """Branching cracks: broken lines with a glowing core and a dull red rim."""
    segs = [(p[k], p[k + 1]) for p in paths for k in range(len(p) - 1)]

    def draw(a, b):
        best = 9
        for (x0, y0), (x1, y1) in segs:
            dx, dy = x1 - x0, y1 - y0
            t = max(0, min(1, ((a - x0) * dx + (b - y0) * dy) / (dx * dx + dy * dy)))
            best = min(best, ((a - x0 - t * dx) ** 2 + (b - y0 - t * dy) ** 2) ** .5)
        return ("g", 3) if best < .14 else ("l", 2) if best < .32 else -1 if best < .55 else None
    return field(draw)


def slab(c):
    """Cooled crust: chipped corners show the older, darker layer."""
    if c.face in ("front", "back", "left", "right") and c.w > 3 and c.h > 3:
        for i, j in ((0, 0), (1, 0), (0, 1), (c.w - 1, c.h - 1), (c.w - 2, c.h - 1), (c.w - 1, 0)):
            c.set(i, j, "s", 1)


b = S.box
S.helmet("p", "s", "s")
# the molten layer lies under everything and shows between the slabs
b("chest", (-4.6, 11.6, -2.8), (9.2, 12.4, 5.6), ["l", on("front back left right", field(lambda a, b: ("g", 2) if (a * 1.3 + b) % 2.3 < .8 else None))])
b("chest", (.35, 20.7, -4), (4.6, 3.2, 1.9), ["p", slab, on("front", crack(((4.8, 22.8), (3.2, 22), (2.6, 21)), ((3.2, 22), (2.2, 23.6))))], rot=(0, -7, 4), pivot=(2, 21, -3), pair=True)
b("chest", (2, 17.5, -4), (3, 2.8, 1.8), ["p", slab], rot=(0, -7, -6), pivot=(3, 19, -3), pair=True)
b("chest", (-1.7, 18.4, -4.6), (3.4, 3.6, 1.8), ["s", slab])
b("reactor", (-1.4, 18.8, -4.9), (2.8, 2.8, .6), ["s", reactor(0, 20.2, 1.4, 5, "p", heart=.6)])
for x, y, w, h, r in ((-3.4, 15, 3, 2, 3), (.1, 14.8, 3.4, 2.2, -4), (-3, 12.8, 2.4, 1.8, -5), (-.2, 12.6, 3.2, 1.8, 3)):
    b("chest", (x, y, -3.7), (w, h, 1.4), ["p" if r > 0 else "s", slab], rot=(0, 0, r))
b("chest", (3.8, 13.2, -2.4), (1.3, 3.9, 4.8), ["p", slab, on("left right", crack(((-2, 14), (0, 15), (.4, 16.4)), ((0, 15), (1.8, 14.4))))], pair=True)
b("chest", (4.1, 18, -2.6), (1.1, 5.2, 5.2), ["p", slab], pair=True)
b("chest", (-4.8, 11.2, -3.1), (9.6, 1.2, 6.2), ["s"])
b("chest", (-3, 23.6, -2.6), (6, .9, 5.2), ["s"])
# --- back: three plates and a ridge of crust like small volcanoes
b("chest", (-4.4, 18.6, 2.5), (4.1, 5, 1.6), ["p", slab, on("back", crack(((-4.2, 20), (-2.6, 21), (-1, 20.4)), ((-2.6, 21), (-2.8, 23.2))))], rot=(0, 0, 3))
b("chest", (.3, 18.2, 2.5), (4.1, 5.3, 1.7), ["p", slab, on("back", crack(((4, 22), (2.4, 20.8), (2.2, 18.6)), ((2.4, 20.8), (.6, 21.4))))], rot=(0, 0, -3))
b("chest", (-3.6, 12.8, 2.5), (7.2, 5, 1.5), ["p", slab, on("back", crack(((-3.4, 16), (-1, 15), (.6, 13), (3, 14)), ((-1, 15), (-.6, 17.4)), ((.6, 13), (.2, 12.8))))])
for x, y, h in ((-2.6, 20.2, 2), (1, 19.4, 2.6), (-.9, 15.4, 1.6)):
    b("chest", (x, y, 3.8), (1.9, 1.9, h), ["s", on("back", field(lambda a, b, x=x, y=y: ("g", 4) if abs(a - x - .95) < .5 and abs(b - y - .95) < .5 else ("l", 2) if abs(a - x - .95) < .7 and abs(b - y - .95) < .7 else None))])
b("boosters", (1.5, 11.6, 2.8), (2, 1.8, 1.6), ["s", on("down", "g")], pair="same")
# --- arms: broken shoulders, a slab that sticks up
b("arm", (4, 13.6, -2.5), (4.4, 10.4, 5), ["l", on("front back left right", field(lambda a, b: ("g", 2) if (a * 1.1 - b) % 2.5 < .8 else None))])
b("arm", (4.1, 21, -3.2), (5.2, 3.3, 3.2), ["p", slab, on("front", crack(((9, 23), (7, 22.4), (6, 21.2)), ((7, 22.4), (6.4, 24))))], rot=(0, 0, 5))
b("arm", (4.1, 21, .3), (5.1, 3.1, 2.9), ["p", slab], rot=(0, 0, -4))
b("arm", (6.6, 23.2, -1.8), (2.6, 3.4, 3.4), ["s", slab], rot=(0, 0, -20))
b("arm", (8.6, 18, -2), (1.1, 3.4, 3.6), ["p", slab, on("left", crack(((-1.8, 20.6), (0, 19.8), (.4, 18.2)), ((0, 19.8), (1.6, 20.4))))], rot=(0, 0, 5))
b("arm", (4.4, 18.2, -3), (3.9, 2.4, 6), ["s", slab])
b("arm", (3.95, 13.4, -3.1), (3, 4.4, 6.2), ["p", slab])
b("arm", (7.2, 13.6, -3), (2.2, 4.2, 6), ["p", slab, on("left", crack(((-2.8, 16.8), (-.6, 15.6), (0, 14)), ((-.6, 15.6), (1.4, 16.4), (2.8, 15.8)))), on("front", crack(((9, 17), (8, 15.6), (8.4, 14))))])
b("hand", (3.8, 10.9, -2.7), (4.9, 2.6, 5.4), ["s", slab, on("front left back", crack(((3.8, 12), (6, 12.4), (9, 11.6)), ((-2.6, 12.4), (0, 11.8), (2.6, 12.6))))])
b("hand", (5.1, 10.5, -1.1), (2.4, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.5), (4.4, 7.4, 5), ["l", on("front back left", field(lambda a, b: ("g", 2) if (a + b * .9) % 2.4 < .8 else None))])
b("leg", (.05, 9.6, -3), (4.7, 2.4, 6), ["p", slab], rot=(0, 0, 0))
b("leg", (.05, 7, -3.1), (2.2, 2.2, 6.1), ["p", slab])
b("leg", (2.6, 6.8, -2.9), (2.2, 2.4, 5.9), ["s", slab, on("left", crack(((-2.6, 7.6), (0, 8.2), (2.4, 7.4))))])
b("leg", (.6, 5, -3.5), (3.4, 1.8, 1.6), ["s", slab])
b("boot", (.05, 2.6, -3), (4.6, 2.7, 6), ["p", slab, on("left front back", crack(((-2.8, 4.6), (-.6, 3.6), (1.2, 4.4), (2.8, 3.4)), ((-.6, 3.6), (-.2, 2.6)), ((3.4, 5), (3.6, 3.6), (4.6, 3))))])
b("boot", (.02, 1.6, -2.7), (4.5, 1.2, 5.4), ["l"])
b("boot", (.05, -.4, -3.1), (4.7, 2, 6.2), ["s", slab])
b("boot", (.2, -.45, -4.9), (4.2, 1.9, 2.1), ["p", slab])
b("boot", (1, -.7, -1.4), (2.4, .4, 2.8), ["s", on("down", "g")])
S.points.update(hand=(6.3, 10.5, 0), core=(0, 20.2, -5), thrust=[("boot", (2.2, -.7, 0)), ("chest", (2.5, 11.6, 3.6))])
