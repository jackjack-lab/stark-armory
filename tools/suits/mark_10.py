from suitkit import Suit, field, on, reactor

S = Suit("mark_10", 'Mark X "Libellula"', 'Mark X "Dragonfly"', dict(p="#1799a6", l="#a7dc3a", d="#153338", g="#e6ff7a"), metal=("d",))


def veins(a0, b0, dx, dy, ribs, ink="d", tone=1):
    """Wing veins: one main vein from (a0, b0) towards (dx, dy) and shorter ribs that leave it on alternate sides."""
    size = (dx * dx + dy * dy) ** .5
    ux, uy = dx / size, dy / size

    def draw(a, b):
        along, off = (a - a0) * ux + (b - b0) * uy, -(a - a0) * uy + (b - b0) * ux
        if not 0 <= along <= size:
            return None
        if abs(off) < .14:
            return ink, tone
        for n in range(ribs):
            at = size * (n + .6) / ribs
            side = 1 if n % 2 else -1
            if 0 < off * side < size * .45 and abs(along - at - abs(off) * .8) < .15:
                return ink, tone
        return None
    return field(draw)


def segment(c):
    """Lime ring where two segments of the body meet."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, 0, "l", 3)


b = S.box
S.helmet("p", "l")
# big compound eyes: only on the sides of the helmet, the face stays free
b("helmet", (4.9, 27.4, -4), (1.4, 4, 4.4), ["l", on("left front up", field(lambda a, y: ("l", 4) if (round(a * 2) + round(y * 2)) % 2 else ("l", 2)))], pair=True)
b("helmet", (6.1, 28.2, -3.2), (.7, 2.4, 2.8), ["l", on("left", field(lambda a, y: ("g", 4) if a < -2.2 and y > 29.6 else ("l", 3)))], pair=True)
# --- chest: a deep thorax, then a thin segmented abdomen
b("chest", (-3.9, 11.6, -2.2), (7.8, 12.6, 4.4), ["d"])
b("chest", (-4.7, 18, -3.2), (9.4, 6, 6.6), ["p", on("left right", veins(0, 18.2, 1.5, 5, 4))])
b("chest", (.4, 18.2, -4.2), (4, 5.4, 1.5), ["p", on("front", veins(4, 18.4, -2.6, 4.6, 4)), on("front", veins(-4, 18.4, 2.6, 4.6, 4))], rot=(0, -16, 0), pivot=(.4, 20, -4.2), pair=True)
b("chest", (-1.3, 17.4, -4.7), (2.6, 6, 1), ["l"])
b("reactor", (-1.6, 19.2, -5), (3.2, 3.2, .6), ["l", reactor(0, 20.8, 1.6, 8, "p")])
for n, (y, w) in enumerate(((15.6, 3), (14.1, 2.7), (12.7, 2.5))):
    b("chest", (-w, y, -3.1), (w * 2, 1.5, 6.1), ["p", segment])
b("chest", (-3.6, 11.3, -2.7), (7.2, 1.3, 5.4), ["p", on("front", field(lambda x, y: ("l", 3) if abs(x) < .8 else None))])
b("chest", (-2.6, 23.9, -2.4), (5.2, .7, 5), ["l"])
# --- back: four jointed wings
b("chest", (-1.4, 14, 2.8), (2.8, 9.4, 1.5), ["p", on("back", field(lambda x, y: ("l", 3) if y % 1.9 < .35 else None))])
for y, a, l in ((21.6, 27, 7), (19.6, -4, 6.2)):
    pivot = (1.6, y + 1, 4.6)
    b("chest", (1, y, 3.6), (1.6, 2, 1.8), ["d"], pair=True)
    b("chest", (1.8, y - .3, 4.5), (l * .55, 2.6, .4), ["p", on("front back", veins(1.8, y + 1, l * .55, 0, 3, "l", 3)), on("front back", veins(-1.8, y + 1, -l * .55, 0, 3, "l", 3))], rot=(0, -18, a), pivot=pivot, pair=True)
    b("chest", (1.8 + l * .55, y - .7, 4.4), (.6, 3, .6), ["d"], rot=(0, -18, a), pivot=pivot, pair=True)
    b("chest", (2.4 + l * .55, y - .5, 4.5), (l * .75, 2.8, .4), ["l", on("front back", veins(2.4 + l * .55, y + 1, l * .75, 0, 4, "p", 1)), on("front back", veins(-2.4 - l * .55, y + 1, -l * .75, 0, 4, "p", 1))], rot=(0, -18, a), pivot=pivot, pair=True)
b("chest", (-1, 5.2, 3.2), (2, 7.6, 1.1), ["p", on("back", field(lambda x, y: ("l", 3) if y % 1.5 < .35 else None))], rot=(-16, 0, 0), pivot=(0, 12.6, 3.4))
b("chest", (-.6, 3.4, 3.4), (1.2, 2, .8), ["l"], rot=(-16, 0, 0), pivot=(0, 12.6, 3.4))
b("boosters", (1.4, 14.6, 2.9), (1.7, 2.2, 1.5), ["d", on("down back", "g")], pair="same")
# --- arms: thin, a lime joint at every bend
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 21, -2.6), (4.4, 3.2, 5.2), ["p", on("left", veins(-2, 21.4, 3.6, 1.8, 3, "l", 3))])
b("arm", (4.3, 24, -2), (3.4, .7, 4), ["l"])
b("arm", (4.1, 18.4, -2.3), (3.9, 2.2, 4.6), ["p", segment])
b("arm", (8, 18.8, -.9), (.8, 1.8, 1.8), ["l"])
b("arm", (4, 13.8, -2.4), (4.2, 4, 4.8), ["p", segment, on("left", veins(1.8, 14.2, -3, 2.6, 3))])
b("arm", (4.9, 14.2, -2.9), (2.4, 3, .7), ["l"])
b("arm", (8.1, 14.4, -.4), (.4, 2.2, 5), ["l", on("left right", veins(0, 15.5, 4.2, 0, 3, "p", 1))], rot=(18, 20, 0), pivot=(8.1, 15.4, -.4))
b("hand", (3.8, 11.5, -2.2), (4.2, 2.5, 4.4), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 12.8 else None))])
b("hand", (5.1, 11.1, -1), (2, .6, 2), ["l", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2), (3.8, 7.6, 4), ["d"])
b("leg", (.3, 7.6, -2.5), (3.7, 4.2, 5), ["p", segment, on("left", veins(-1.8, 8, 3, 2.6, 3))])
b("leg", (.9, 5.6, -2.9), (2.4, 2.2, 1.3), ["l"])
b("leg", (1, 8.2, 2.2), (2.2, 2.8, .7), ["l"])
b("leg", (3.9, 8.6, -.9), (.7, 1.8, 1.8), ["l"])
b("boot", (.1, -.3, -2.4), (3.9, 5.2, 4.8), ["p", segment, on("left", veins(1.8, .4, -3, 3, 3)), on("front", veins(2, .2, 0, 3.8, 4))])
b("boot", (.6, -.4, -4.5), (3, 1.3, 2.4), ["l"])
b("boot", (3.8, 1.8, .2), (.4, 1.8, 4), ["l", on("left right", veins(.2, 2.7, 3.8, 0, 3, "p", 1))], rot=(26, 18, 0))
b("boot", (1.3, .6, 2.2), (1.5, 3.2, .8), ["d"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11.1, 0), core=(0, 20.8, -5.1), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 14.6, 3.7))])
