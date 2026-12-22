import math

from suitkit import Suit, field, on, reactor

S = Suit("war_machine_mk1", 'War Machine Mk I "Corazziere"', 'War Machine Mk I "Cuirassier"', dict(p="#5f6a3c", s="#868a8e", w="#d9d6c0", d="#25282a", g="#ff9a4a"), metal=("s", "d"))

FONT = {"C": "111100100100111", "7": "111001010010010", "1": "010110010010111", "0": "111101101101111", "K": "101110100110101", "R": "110101110101101", "4": "101101111001001", "Z": "111001010100111"}


def stencil(text, x0, y0, s=.25):
    """Stencilled marking, chipped: 3 by 5 letters."""
    def draw(a, b):
        i, j = math.floor((a - x0) / s), math.floor((y0 - b) / s)
        k = i // 4
        if not (0 <= j < 5 and 0 <= k < len(text)) or i % 4 == 3:
            return None
        return ("w", 2) if FONT[text[k]][j * 3 + i % 4] == "1" and (i * 7 + j * 5) % 13 else None
    return field(draw)


def belt(c):
    """Ammunition belt: brass-less grey rounds, dark links."""
    def ink(a, b):
        t = (max(a, b, key=abs) if c.face in ("up", "down") else b) * 1.3 % 1
        return ("d", 0) if t < .3 else ("s", 4) if t > .75 else ("s", 2)
    c.each(ink)


b = S.box
S.helmet("p", "s")
# --- chest: broad cuirass
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5.1, 17.2, -3.1), (10.2, 6.8, 6.1), ["p", on("back", stencil("C71", 1.6, 22.8))])
b("chest", (-4.7, 17.4, -4.1), (9.4, 6.1, 1.2), ["p", on("front", stencil("71", 2.4, 19.4, .25)), on("front", field(lambda x, y: ("d", 1) if abs(abs(x) - 2.1) < .12 else None))])
b("chest", (-2, 18.9, -4.8), (4, 4, .9), ["s"])
b("reactor", (-1.6, 19.3, -5.1), (3.2, 3.2, .7), ["d", reactor(0, 20.9, 1.6, 8, "s", lambda x, y: max(abs(x), abs(y)) * .95, heart=.5)])
b("chest", (-3.8, 15, -3.7), (7.6, 2.3, 1.3), ["p"])
b("chest", (-3.4, 12.8, -3.4), (6.8, 2, 1.1), ["p", on("front", stencil("K4", -.9, 14.5))])
b("chest", (3.4, 12.6, -2.7), (1.5, 4.6, 5.4), ["s"], pair=True)
b("chest", (-4.7, 11.3, -2.9), (9.4, 1.4, 5.8), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x) % 1.8 < .22 else None))])
b("chest", (-3, 23.9, -2.5), (6, .8, 5.2), ["s"])
# ammunition belts: from the drum on the back over the shoulder and to the arms
b("chest", (1.6, 23.7, -3.4), (1.5, .8, 7), [belt], side="r", pair=False)
b("chest", (-4.3, 17.4, -4.9), (1.3, 6.4, .8), [belt], rot=(0, 0, -7), pivot=(-3.6, 23.6, -4.5))
# --- back: drum, pack
b("chest", (-3.8, 14, 2.9), (7.6, 8.4, 2), ["p"])
b("chest", (-2.9, 14.4, 4.7), (4.4, 4.4, 2.6), ["s", on("back", field(lambda x, y: ("d", 1) if 1.5 < math.hypot(x + .7, y - 16.6) < 1.8 or math.hypot(x + .7, y - 16.6) < .5 else None))])
b("chest", (1.9, 14.6, 4.7), (1.4, 6.8, 1.2), [belt])
b("chest", (-3.4, 20.2, 4.7), (4.6, 1.8, 1), ["s"])
b("boosters", (1.4, 11.6, 3), (2, 2.4, 2), ["d", on("down", "g")], pair="same")
# --- turret on one shoulder only
b("chest", (4.2, 23.2, 3), (2.6, 1.6, 2.6), ["s"])
b("chest", (4.7, 24.6, 3.4), (1.6, 3, 1.8), ["d"])
b("shoulder_pods", (4.4, 27.2, 1.2), (3.4, 2.8, 5), ["p", on("left", stencil("R", .4, 29.4))])
b("shoulder_pods", (4.1, 28, 2), (4, 1.2, 3), ["s"])
for x, y in ((4.9, 27.5), (6.2, 27.5), (5.55, 28.6)):
    b("shoulder_pods", (x, y, -5.6), (.8, .8, 7), ["d"])
b("shoulder_pods", (4.5, 27.2, -3.6), (3.1, 2.4, .8), ["s"])
b("shoulder_pods", (4.6, 27.3, -6), (2.8, 2.2, .7), ["s", on("front", field(lambda x, y: ("d", 0) if min(math.hypot(x - 5.3, y - 27.9), math.hypot(x - 6.6, y - 27.9), math.hypot(x - 5.95, y - 29)) < .3 else None))])
b("shoulder_pods", (6.4, 25, 3.2), (1.3, 2.6, 1.4), [belt])
# --- arms
b("arm", (3.9, 13.6, -2.3), (4.4, 10.6, 4.6), ["d"])
b("arm", (4, 20.4, -3), (5.2, 3.7, 6), ["p", on("left", stencil("C1", -.9, 23.2, .27))])
b("arm", (4.3, 24, -2.4), (4.2, .7, 4.8), ["s"])
b("arm", (4.2, 18.2, -2.5), (4.3, 2.4, 5), ["s", on("left front back", field(lambda a, y: ("d", 1) if abs(y - 19.3) < .3 else None))])
b("arm", (4, 13.6, -2.8), (4.8, 4.6, 5.6), ["p"])
for x in (4.7, 6.7):
    b("arm", (x, 13.2, -3.9), (1.2, 5, 1.2), ["s", on("down", field(lambda a, z: ("d", 0)))])
b("arm", (4.4, 15.4, -4), (3.8, .9, 1.5), ["d"])
b("arm", (8.7, 14, -1.4), (.9, 5.6, 1.4), [belt])
b("hand", (3.8, 11.3, -2.4), (4.5, 2.5, 4.8), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.1 else None))])
b("hand", (5.1, 10.9, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.1, 7.2, -2.8), (4.4, 4.7, 5.6), ["p", on("left", stencil("70", -.9, 10.9))])
b("leg", (4.4, 7.8, -1.8), (.9, 2.6, 3.6), ["s"])
b("leg", (.6, 5.2, -3.3), (3.2, 2.4, 1.6), ["s", on("front", field(lambda x, y: ("d", 1) if abs(y - 6.3) < .13 else None))])
b("boot", (.05, -.3, -2.7), (4.5, 5.2, 5.5), ["p"])
b("boot", (.02, 4, -2.9), (4.65, 1, 5.9), ["s"])
b("boot", (.7, 1.2, -3.2), (3, 2.6, .8), ["s"])
b("boot", (.2, -.4, -4.8), (4.1, 1.8, 2.4), ["p"])
b("boot", (1.2, .6, 2.6), (2, 2.8, 1), ["d"])
b("boot", (1, -.6, -1.4), (2.3, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.9, -5.2), thrust=[("boot", (2.2, -.6, 0)), ("chest", (2.4, 11.6, 4))])
