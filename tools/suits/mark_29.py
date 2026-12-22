import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_29", 'Mark XXIX "Artigiano"', 'Mark XXIX "Artisan"', dict(p="#6a3127", s="#a7afb6", d="#271c1b", g="#4fe3f0"), metal=("s", "d"))


def gear(x0, y0, r, teeth, ink="s", hub=.35):
    """Gear wheel seen from the front: square teeth, spokes, hub."""
    def draw(a, b):
        x, y = a - x0, b - y0
        d, t = math.hypot(x, y), (math.atan2(y, x) * teeth / math.tau) % 1
        if d > r or d > r * .82 and t > .5:
            return None
        if d < r * hub * .5:
            return "d", 0
        if d < r * hub:
            return ink, 4
        if d < r * .58:
            return (ink, 2) if (math.atan2(y, x) * 4 / math.tau) % 1 < .3 else ("d", 1)
        return ink, 3 if y > x else 1
    return field(draw)


b = S.box
S.helmet("p", "s")
# watchmaker's lens beside the left eye: an extra ring that leaves the mask in sight
b("helmet", (4.9, 27.4, -4.4), (.8, 3, 3), ["d"])
b("helmet", (3.9, 29.8, -6.2), (1.7, .8, 2.4), ["s"])
b("faceplate", (3.7, 27.5, -6.6), (.5, 2.6, 1.6), ["s"])
b("faceplate", (.9, 27.5, -6.6), (.5, 2.6, 1.6), ["s"])
b("faceplate", (.9, 30.1, -6.6), (3.3, .5, 1.6), ["s"])
b("faceplate", (.9, 27, -6.6), (3.3, .5, 1.6), ["s"])
# --- chest: a workbench: gears at work under the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.6, -2.9), (9.6, 6.4, 5.7), ["p"])
b("chest", (-4.6, 17.8, -3.8), (9.2, 5.8, 1.1), ["p", on("front", gear(-3.1, 18.9, 1.6, 9)), on("front", gear(3.4, 22, 1.3, 8))])
b("chest", (-1.9, 18.9, -4.5), (3.8, 3.8, .8), ["s"])
b("reactor", (-1.6, 19.2, -4.8), (3.2, 3.2, .6), ["d", reactor(0, 20.8, 1.6, 12, "s")])
b("chest", (2.4, 18.2, -4.4), (2, 1.6, .8), ["s"], rot=(0, 0, -8))
b("chest", (-3.8, 13, -3.2), (7.6, 4.4, .9), ["d", on("front", gear(-1.7, 15.2, 1.9, 11)), on("front", gear(1.9, 14.4, 1.5, 9, "p")), on("front", gear(1.3, 16.6, .8, 6))])
for y in (12.7, 16.9):
    b("chest", (-4, y, -3.5), (8, .8, 1.2), ["p"])
b("chest", (3.4, 12.6, -2.6), (1.3, 5, 5.2), ["p", on("left", gear(0, 15, 1.5, 9))], pair=True)
b("chest", (-4.6, 11.3, -2.9), (9.2, 1.4, 5.8), ["s", on("front", field(lambda x, y: ("d", 1) if abs(abs(x) - 2.4) < .4 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["s"])
# --- back: hub with two folded mechanical arms
b("chest", (-2.8, 15.6, 2.6), (5.6, 7.4, 2), ["p", on("back", gear(0, 19.2, 2.4, 12))])
b("chest", (-1.2, 18, 4.4), (2.4, 2.4, 1), ["s", on("back", field(lambda x, y: ("g", 3) if math.hypot(x, y - 19.2) < .7 else None))])
b("chest", (2.2, 21.2, 3.4), (2, 2, 2), ["d"], pair=True)
b("chest", (2.8, 22.2, 3.9), (1, 6.4, 1), ["s"], rot=(-8, 0, -34), pivot=(3.2, 22.4, 4.4), pair=True)
b("chest", (6.2, 26.8, 4.3), (1.6, 1.6, 1.6), ["d"], rot=(-8, 0, 0), pair=True)
b("chest", (6.6, 27.4, -.6), (.9, .9, 5.4), ["s"], rot=(10, 0, 0), pivot=(7, 27.8, 5), pair=True)
b("chest", (6.3, 26, -1.2), (.5, 2, .7), ["g"], pair=True)
b("chest", (7.3, 26, -1.2), (.5, 2, .7), ["s"], pair=True)
b("chest", (-2.2, 13, 2.5), (4.4, 2.8, 1.2), ["s"])
b("boosters", (1.4, 11.8, 2.4), (1.9, 1.9, 1.5), ["d", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.6, -2.7), (4.6, 3.4, 5.4), ["p", on("left", gear(0, 22.3, 1.6, 9)), on("front", gear(6.4, 22.4, 1.2, 8))])
b("arm", (4.4, 23.9, -2.1), (3.7, .7, 4.2), ["s"])
b("arm", (4.2, 18.4, -2.4), (4.1, 2.3, 4.8), ["d", on("left front back", field(lambda a, y: ("s", 2) if abs(y - 19.5) < .35 else None))])
b("arm", (4, 13.8, -2.6), (4.4, 4.4, 5.2), ["p", on("left", gear(0, 16, 1.8, 10))])
b("arm", (4.6, 14.2, -3.3), (3, 3.4, .9), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x - 6.1) < .2 or abs(y - 15.9) < .2 else None))])
b("arm", (8.3, 13.6, 1.2), (.7, 4.2, .7), ["s"])
b("arm", (8.3, 13.6, -1.9), (.7, 4.2, .7), ["s"])
b("hand", (3.8, 11.4, -2.4), (4.3, 2.5, 4.8), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.2 else None))])
b("hand", (4.4, 10.2, -2.6), (.6, 1.8, .6), ["s"])
b("hand", (6.8, 10.6, -2.6), (.6, 1.4, .6), ["g"])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs: tool pouches
b("leg", (.02, 4.6, -2.2), (4.1, 7.6, 4.4), ["d"])
b("leg", (.15, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("front", gear(2.1, 9.8, 1.5, 9)), on("back", gear(2.1, 9.8, 1.5, 9))])
b("leg", (4, 7.6, -1.6), (1.2, 3, 3.2), ["s", on("left", field(lambda z, y: ("d", 1) if abs(y - 9.8) < .15 else None))])
b("leg", (4.3, 10.4, -.9), (.5, 1.4, .5), ["d"])
b("leg", (4.3, 10.4, .4), (.5, 1.9, .5), ["g"])
b("leg", (.7, 5.4, -3.1), (2.9, 2.2, 1.4), ["s", on("front", gear(2.1, 6.5, .9, 7, "p"))])
b("boot", (.05, -.3, -2.6), (4.2, 5.2, 5.2), ["p", on("left", gear(0, 2.5, 1.7, 10))])
b("boot", (.02, 4.2, -2.8), (4.35, .9, 5.6), ["s"])
b("boot", (.3, -.4, -4.6), (3.7, 1.8, 2.3), ["s", on("front", field(lambda x, y: ("d", 1) if y > .9 else None))])
b("boot", (1.1, .6, 2.3), (1.9, 3, 1), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 11.8, 3.1))])
