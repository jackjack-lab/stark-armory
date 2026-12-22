from suitkit import Suit, field, on, reactor

S = Suit("mark_6", 'Mark VI "Prisma"', 'Mark VI "Prism"', dict(p="#3d2a5c", s="#b9bdca", m="#d23f9a", d="#1b1626", g="#ff8ad8"), metal=("s", "d"))


def hexagon(x, y):
    return max(abs(x) * .866 + abs(y) * .5, abs(y))


def gem(x0, y0, w, h, ink="p"):
    """One cut rhombus: four facets, each with its own light."""
    def draw(a, b):
        x, y = (a - x0) / w, (b - y0) / h
        d = abs(x) + abs(y)
        if d > 1:
            return None
        if d > .86:
            return "s", 3
        if d < .36:
            return ink, 4 if y > 0 else 3
        return ink, (4 if x < 0 else 3) if y > 0 else (2 if x < 0 else 0)
    return field(draw)


def mirror_gem(x0, y0, w, h, ink="p"):
    """The same stone on both sides of the chest, lit from the same side."""
    def draw(c):
        gem(x0, y0, w, h, ink)(c)
        gem(-x0, y0, w, h, ink)(c)
    return draw


b = S.box
S.helmet("p", "s")
# --- chest: bevelled like a stone, hexagonal heart
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.6, -2.9), (9.6, 6.4, 5.7), ["p", on("back", gem(0, 21, 3.6, 2.6))])
b("chest", (-3.4, 17.2, -4.1), (6.8, 6.4, 1.6), ["p", on("front", mirror_gem(2.6, 21.8, .7, 1.5))])
b("chest", (3, 17.6, -3.9), (2.2, 5.6, 1), ["p", on("front", gem(4.2, 20.4, .9, 2)), on("front", gem(-4.2, 20.4, .9, 2))], rot=(0, -32, 0), pivot=(3.2, 20, -3.9), pair=True)
b("chest", (-1.8, 19, -4.5), (3.6, 3, .7), ["s"])
b("chest", (-1.2, 18.4, -4.52), (2.4, 4.2, .7), ["s"])
b("reactor", (-1.7, 18.9, -4.8), (3.4, 3.2, .5), ["s", reactor(0, 20.5, 1.55, 6, "s", hexagon)])
b("chest", (-2.2, 15.4, -3.6), (4.4, 1.9, 1.2), ["s", on("front", gem(0, 16.3, 1.8, .8, "m"))])
for y, w in ((14, 1.9), (12.7, 1.6)):
    b("chest", (.12, y, -3.1), (w, 1.2, .8), ["p"], pair=True)
b("chest", (2, 12.4, -2.9), (2.6, 4.8, 5.6), ["p", on("front", gem(3.3, 14.8, .9, 1.6)), on("front", gem(-3.3, 14.8, .9, 1.6)), on("left right", gem(0, 14.8, 1.8, 2))], pair=True)
b("chest", (-4.6, 11.2, -2.8), (9.2, 1.2, 5.6), ["s", on("front", field(lambda x, y: ("m", 3) if abs(x) + abs(y - 11.8) * 2 < 1 else None))])
b("chest", (3.7, 8.8, -1.6), (1.2, 3.4, 3.2), ["p", on("left", gem(0, 10.4, 1.2, 1.4, "m"))], pair="same")
b("chest", (-3, 23.8, -2.5), (6, .8, 5.2), ["s"])
# --- back: a faceted keel
b("chest", (-1.8, 13, 2.4), (3.6, 10, 1.6), ["s"], rot=(0, 0, 0))
b("chest", (-1.2, 13.6, 2.7), (2.4, 9, 2.4), ["p", on("back", gem(0, 18, .1, .1))], rot=(0, 45, 0), pivot=(0, 18, 3.6))
b("chest", (1.8, 17.4, 2.6), (2.8, 5, 1.2), ["p", on("back", gem(3.2, 20, 1.2, 2, "m")), on("back", gem(-3.2, 20, 1.2, 2, "m"))], rot=(0, 16, 0), pair=True)
b("boosters", (1.9, 13, 2.6), (2.2, 3.4, 1.6), ["p"], pair="same")
b("boosters", (2.2, 12.2, 2.8), (1.6, 1, 1.2), ["d", on("down", "g")], pair="same")
# --- shoulders: a cut stone set in silver
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.6, -2.1), (4.4, 3.6, 4.2), ["s"])
b("arm", (3.95, 19.9, -2.6), (5.6, .7, 5.2), ["s"])
b("arm", (4.8, 20.2, -2.3), (4.6, 4.6, 4.6), ["p", on("left", gem(0, 22.5, 2, 2)), on("front", gem(7.1, 22.5, 1.9, 1.9)), on("back", gem(7.1, 22.5, 1.9, 1.9)), on("up", gem(7.1, 0, 2, 2))])
b("arm", (5.4, 24.4, -1.6), (3.2, .8, 3.2), ["p", on("up", gem(7, 0, 1.4, 1.4, "m"))])
b("arm", (4.3, 18.8, -2.5), (4.1, 1.6, 5), ["p"])
# big octagonal wrists: a square and the same square turned by 45 degrees
b("arm", (3.95, 13.5, -3.1), (5.1, 4.4, 6.2), ["p", on("left", gem(0, 15.7, 2.6, 1.8)), on("front", gem(6.4, 15.7, 2, 1.8))])
b("arm", (4.3, 13.8, -2.2), (4.4, 3.8, 4.4), ["s"], rot=(0, 45, 0), pivot=(6.5, 15, 0))
b("arm", (3.9, 17.4, -3.3), (5.35, .7, 6.6), ["s"])
b("arm", (3.9, 13.2, -3.3), (5.35, .7, 6.6), ["s"])
b("arm", (8.9, 14.6, -1.1), (.7, 2.2, 2.2), ["m"], rot=(45, 0, 0))
b("hand", (3.8, 11, -2.3), (4.4, 2.6, 4.6), ["d", on("front left", field(lambda a, y: ("s", 2) if y < 11.7 else None))])
b("hand", (4.4, 11.5, -2.8), (3.2, 1.4, .7), ["p"])
b("hand", (5.1, 10.6, -1.1), (2.2, .6, 2.2), ["s", on("down", field(lambda x, z: ("g", 4) if hexagon(x - 6.2, z) < .85 else None))])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.3, 4.5, 5.4), ["p", on("front", gem(2.3, 9.7, 1.7, 1.9)), on("left", gem(0, 9.7, 2.2, 1.9))])
b("leg", (.6, 5.4, -3.2), (3.2, 2.2, 1.5), ["s", on("front", gem(2.2, 6.5, 1, .8, "m"))])
b("leg", (4.3, 8.8, -.9), (.6, 1.8, 1.8), ["s"], rot=(45, 0, 0))
b("boot", (.05, -.3, -2.6), (4.3, 5.4, 5.3), ["p", on("left", gem(0, 2.6, 2.2, 2))])
b("boot", (.7, 1.4, -3.3), (2.9, 3.6, 1.1), ["p", on("front", gem(2.1, 3.2, 1.2, 1.6))])
b("boot", (.02, 4.5, -2.9), (4.5, .8, 5.8), ["s"])
b("boot", (.3, -.4, -4.6), (3.7, 1.7, 2.3), ["s"])
b("boot", (1.2, 1.2, 2.3), (1.9, 3, 1.1), ["s", on("back", gem(2.1, 2.7, .8, 1.2, "m"))])
b("leg", (.9, 8.2, 2.2), (2.5, 3, .9), ["p", on("back", gem(2.2, 9.7, 1.1, 1.4))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.6, 0), core=(0, 20.5, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (3, 12.2, 3.4))])
