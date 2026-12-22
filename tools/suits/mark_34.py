import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_34", 'Mark XXXIV "Granchio"', 'Mark XXXIV "Crab"', dict(p="#c05a36", s="#d9c08c", d="#3a2018", g="#ffe08a"), metal=("d",))


def dots(seed, crowd=.5, ink="s"):
    """Stippling: grains thick at the top of the shell, rare below. Each has its own place."""
    def draw(c):
        v = seed
        for _ in range(int(c.w * c.h * crowd * .35)):
            v = (v * 137 + 59) % 2003
            u, w = (v % 211) / 211, ((v * 7) % 197) / 197
            i, j = int(u * c.w), int(w * w * c.h)
            c.set(i, j, ink, 3 if v % 3 else 4)
            if v % 5 == 0 and j + 1 < c.h:
                c.set(i, j + 1, "d", 2)
    return on("front back left right up", draw)


def edge(c):
    """Serrated sand border on the lower side."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "s", 3 if i % 3 else 1)


b = S.box
S.helmet("p", "s")
# --- chest: a wide shell that is heavier on the left
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.6, -2.9), (9.6, 6.4, 5.8), ["p", dots(3)])
b("chest", (-1.2, 18, -4.2), (6.2, 5.7, 1.6), ["p", dots(7, .7), edge], rot=(0, 0, 3))
b("chest", (-4.6, 18.6, -3.7), (3.6, 4.6, 1), ["s", on("front", field(lambda x, y: ("p", 2) if abs(y - 20.6) < .18 else None))])
b("chest", (2.8, 21, -4.8), (2.6, 2.6, 1.2), ["p", dots(11, .8)])
b("reactor", (-1.6, 19.1, -4.8), (3.2, 3.2, .8), ["s", reactor(0, 20.7, 1.6, 10, "s")])
for n, (y, w) in enumerate(((15.9, 3.6), (14.3, 3.2), (12.8, 2.7))):
    b("chest", (-w, y, -3.3 + n * .1), (w * 2 + .8, 1.5, .9), ["s", on("front", field(lambda x, y: ("p", 1) if abs(x - .4) < .15 else None))], rot=(0, 0, 2))
b("chest", (3.2, 12.6, -2.7), (1.7, 5, 5.4), ["p", dots(13)])
b("chest", (-4.6, 12.6, -2.4), (1.2, 4.4, 4.8), ["s"])
b("chest", (-4.5, 11.3, -2.8), (9.2, 1.3, 5.6), ["p", edge])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["s"])
# --- back: domed carapace with six folded legs
b("chest", (-4.2, 14.4, 2.6), (8.8, 8.6, 1.5), ["p", dots(17, .7), edge])
b("chest", (-3, 15.8, 3.9), (6.8, 6.4, 1), ["p", dots(19, .9)])
b("chest", (-1.4, 17.4, 4.8), (3.8, 3.6, .7), ["s", on("back", field(lambda x, y: ("p", 1) if abs(math.hypot(x - .5, y - 19.2) - 1.2) < .2 else None))])
for n, y in enumerate((20.4, 18.2, 16)):
    b("chest", (3.2, y, 4), (3.2 - n * .3, .8, .8), ["s"], rot=(0, -52, 24 - n * 20), pivot=(3.8, y + .4, 3.6), pair=True)
b("boosters", (1.4, 12.2, 2.6), (2, 2.4, 1.6), ["d", on("down", "g")], pair="same")
# --- left arm: enormous claw arm
b("arm", (3.9, 13.6, -2.6), (4.8, 10.6, 5.2), ["d"], side="l")
b("arm", (4.2, 20, -4), (7.4, 5.4, 8), ["p", dots(23, .8), edge], side="l")
b("arm", (5.2, 25.2, -3), (5.4, 1.2, 6), ["p", dots(29, .9)], side="l")
b("arm", (11.4, 21, -2.6), (1.2, 3.4, 5.2), ["p", dots(31, .7)], side="l")
for z in (-3, -.6, 1.8):
    b("arm", (9.4, 25, z), (1.2, 1.8, 1.2), ["s"], rot=(0, 0, -26), side="l")
b("arm", (4.6, 17.6, -2.9), (5, 2.8, 5.8), ["s", on("left front back", field(lambda a, y: ("p", 1) if abs(y - 19) < .16 else None))], side="l")
b("arm", (4.2, 11.6, -3.9), (6.6, 6.4, 7.8), ["p", dots(37, .7), edge], side="l")
b("arm", (10.7, 12.6, -2.6), (1, 4.4, 5.2), ["s", on("left", field(lambda z, y: ("p", 1) if abs(abs(z) - 1.3) < .16 else None))], side="l")
b("hand", (4.4, 7.4, -3.7), (2.6, 4.4, 7.2), ["p", dots(41, .5)], side="l")
b("hand", (8, 6.8, -3.7), (2.6, 5, 7.2), ["p", dots(43, .5)], side="l")
for y in (7.8, 9.4):
    b("hand", (6.8, y, -2.6), (1.4, .8, 5), ["s"], side="l")
b("hand", (6.6, 10.6, -1.2), (1.8, .8, 2.4), ["d", on("down", "g")], side="l")
# --- right arm: light, almost bare
b("arm", (3.9, 13.6, -2), (3.9, 10.6, 4), ["d"], side="r")
b("arm", (4, 21.6, -2.4), (4.2, 2.7, 4.8), ["s", on("left front", field(lambda a, y: ("p", 2) if abs(y - 22.2) < .18 else None))], side="r")
b("arm", (4.2, 19.2, -2.2), (3.8, 1.2, 4.4), ["p"], side="r")
b("arm", (4, 14, -2.3), (4.1, 3.4, 4.6), ["p", dots(47, .4)], side="r")
b("arm", (7.9, 14.4, -1.2), (.6, 2.6, 2.4), ["s"], side="r")
b("hand", (3.8, 11.5, -2.1), (4.1, 2.4, 4.2), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.1 else None))], side="r")
b("hand", (5.1, 11.1, -1), (2, .6, 2), ["s", on("down", "g")], side="r")
# --- legs: the left one carries the weight
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.1, 7.2, -3), (4.8, 4.7, 6), ["p", dots(53, .7), edge], side="l")
b("leg", (4.7, 8, -1.8), (.9, 3, 3.6), ["s"], side="l")
b("leg", (.2, 7.6, -2.5), (3.9, 4.2, 5), ["s", on("front left back", field(lambda a, y: ("p", 2) if y > 10.6 else None))], side="r")
b("leg", (.7, 5.4, -3.2), (3, 2.2, 1.5), ["s"], side="l")
b("leg", (.9, 5.6, -2.9), (2.5, 1.9, 1.2), ["p"], side="r")
b("boot", (.05, -.3, -2.9), (4.8, 5.2, 5.8), ["p", dots(59, .6), edge], side="l")
b("boot", (.05, -.3, -2.5), (4.1, 5, 5), ["p", dots(61, .4)], side="r")
b("boot", (.8, 1.4, 2.6), (2.4, 2.6, .9), ["s"])
for x in (.2, 1.7, 3.2):
    b("boot", (x, -.4, -4.8), (1.1, 1.4, 2.3), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.7, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 12.2, 3.4))])
