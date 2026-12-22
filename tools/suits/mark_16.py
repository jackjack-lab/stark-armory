import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_16", 'Mark XVI "Gufo"', 'Mark XVI "Owl"', dict(p="#2f3372", b="#17182a", s="#c9d0de", d="#101120", g="#d6e4ff"), metal=("s",))


def moon(x0, y0, r, turn=0, ink="s", tone=3):
    """Crescent: a disc bitten by another disc."""
    cx, cy = math.cos(math.radians(turn)) * r * .5, math.sin(math.radians(turn)) * r * .5

    def draw(a, b):
        if math.hypot(a - x0, b - y0) < r and math.hypot(a - x0 - cx, b - y0 - cy) > r * .86:
            return ink, tone
        return None
    return field(draw)


def down_edge(c):
    """Soft fringe, like the edge of an owl's wing."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "s" if i % 2 else "b", 2)
            if i % 4 == 1:
                c.set(i, c.h - 2, "s", 1)


b = S.box
S.helmet("p", "s", "b")
# tufts and discs are add-ons on the sides and on the crown
b("helmet", (3.2, 32.2, -3.6), (1.6, 3.4, 1.6), ["p", on("front", field(lambda x, y: ("s", 3) if y > 34 else None))], rot=(8, 0, -26), pair=True)
b("helmet", (3, 32, -2.2), (1.6, 2, 2.6), ["b"], rot=(14, 0, -20), pair=True)
b("helmet", (4.9, 27, -3.4), (.6, 4.2, 4.2), ["b", on("left right", field(lambda z, y: ("s", 3) if 1.6 < math.hypot(z + 1.3, y - 29.1) < 2.1 else ("s", 1) if math.hypot(z + 1.3, y - 29.1) < .7 else None))], pair=True)
# --- chest: a feathered bib and a crescent that cradles the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.8, -2.9), (9.8, 6.2, 5.7), ["p", on("left right", moon(0, 20.8, 2, 0))])
b("chest", (.2, 18, -3.8), (4.5, 5.5, 1.3), ["p"], rot=(0, -9, 0), pivot=(.2, 20, -3.8), pair=True)
b("chest", (-2.6, 17.8, -4.5), (5.2, 5.2, .8), ["b", on("front", moon(0, 20.4, 2.5, 90))])
b("reactor", (-1.5, 19.2, -4.8), (3, 3, .6), ["b", reactor(0, 20.7, 1.5, 9, "s")])
for n, (y, w) in enumerate(((15.7, 3.3), (14.2, 2.9), (12.8, 2.5))):
    b("chest", (-w, y, -3.3 + n * .1), (w * 2, 1.9, .9), ["p" if n % 2 == 0 else "b", down_edge])
b("chest", (3.2, 12.6, -2.5), (1.5, 5, 5), ["b", on("left right", moon(0, 15.2, 1.5, 180))], pair=True)
b("chest", (-4.5, 11.2, -2.8), (9, 1.3, 5.6), ["p", on("front", moon(0, 11.9, .7, 90))])
b("chest", (-3.4, 23.6, -2.6), (6.8, 1, 5.4), ["b", down_edge])
# --- back: closed wings
b("chest", (-1.1, 14, 2.4), (2.2, 9.4, 1), ["b"])
for n, (y, x, w) in enumerate(((17.4, 1, 3.8), (13, 1.2, 3.2), (9, 1.4, 2.4))):
    b("chest", (x, y, 3.2 - n * .35), (w, 6, .7), ["p" if n != 1 else "b", down_edge, on("back", moon(2.8, y + 3.4, 1.2, 60)), on("back", moon(-2.8, y + 3.4, 1.2, 120))], rot=(-5, 0, 5), pivot=(x + 1, y + 6, 3), pair=True)
b("boosters", (1.6, 16, 2.4), (1.6, 1.6, 1.3), ["d", on("down back", "g")], pair="same")
# --- arms: round shoulders with a big crescent
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.4, -2.9), (5, 3.8, 5.8), ["p", on("left", moon(0, 22.3, 1.8, 0)), on("front", moon(6.6, 22.4, 1.5, 180)), on("back", moon(6.6, 22.4, 1.5, 0))])
b("arm", (4.5, 24, -2.2), (3.8, .8, 4.4), ["b"])
b("arm", (8.6, 18.4, -2.4), (.6, 4, 4.8), ["p", down_edge], rot=(0, 0, 9), pivot=(8.8, 22, 0))
b("arm", (4.2, 18.4, -2.5), (4.2, 2, 5), ["b", down_edge])
b("arm", (4, 13.7, -2.6), (4.5, 4.4, 5.2), ["p", on("left", moon(0, 15.9, 1.7, 180))])
b("arm", (4.8, 14, -3.1), (2.8, 3.4, .7), ["b", on("front", moon(6.2, 15.7, 1.1, 90))])
b("arm", (4.9, 14, 2.4), (2.6, 3.4, .7), ["b", down_edge])
b("hand", (3.8, 11.3, -2.4), (4.4, 2.5, 4.8), ["b", on("front left back", field(lambda a, y: ("p", 3) if y < 12 else None))])
for x in (4.1, 5.5, 6.9):
    b("hand", (x, 10.6, -2.8), (.8, 1.6, .8), ["s"], rot=(-12, 0, 0))
b("hand", (5.1, 10.9, -1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: feathered trousers, silver talons
b("leg", (.02, 4.6, -2.2), (4.1, 7.6, 4.4), ["d"])
b("leg", (.2, 8.2, -2.8), (4.2, 3.8, 5.6), ["p", down_edge, on("left", moon(0, 10.2, 1.5, 0))])
b("leg", (.3, 6.2, -2.6), (3.9, 2.4, 5.2), ["b", down_edge])
b("leg", (.9, 5.2, -2.9), (2.5, 1.7, 1.1), ["s"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", moon(0, 2.6, 1.6, 180)), on("back", moon(2.1, 2.6, 1.3, 90))])
b("boot", (.05, 4, -2.8), (4.3, 1.2, 5.6), ["b", down_edge])
b("boot", (.9, 1, -3), (2.5, 2.8, .7), ["b", on("front", moon(2.1, 2.4, .9, 90))])
for x in (.3, 1.65, 3):
    b("boot", (x, -.4, -4.8), (1.1, 1.2, 2.4), ["s"])
b("boot", (1.5, -.3, 2.3), (1.2, 1, 1.8), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.7, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 16, 3))])
