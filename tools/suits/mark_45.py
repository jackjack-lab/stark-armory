import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_45", 'Mark XLV "Astrolabio"', 'Mark XLV "Astrolabe"', dict(p="#a48cc8", s="#3a3942", m="#7fe0c0", d="#201f27", g="#c6ffe9"), metal=("s", "d"))


def grid(x0, y0, step, turn=0):
    """Coordinates: thin meridians and parallels that bend, with a tick at each crossing."""
    def draw(a, b):
        x, y = a - x0, b - y0
        r, t = math.hypot(x, y), math.atan2(y, x) + turn
        ring = abs(r / step - round(r / step)) * step
        ray = abs(math.sin(t * 3)) * r / 3
        if r > step * .6 and ring < .11 and ray < .3:
            return "m", 4
        if r > step * .6 and ring < .11:
            return "s", 3
        return ("s", 2) if ray < .09 and r > step * .7 else None
    return field(draw)


def scale(c):
    """Graduated edge: long and short ticks."""
    if c.face not in ("up", "down"):
        c.each(lambda a, b: ("m", 3) if (a * 1.6) % 1 < .3 and int(a * 1.6 + 40) % 3 == 0 else ("d", 0) if (a * 1.6) % 1 < .3 else None)


b = S.box
S.helmet("p", "s", "s")
# rings around the helmet: one level, one tilted, with their antennae
for r, z0 in (((0, 0, 0), 0),):
    b("helmet", (-7, 30.4, -6.9), (14, .6, .7), ["s", scale])
    b("helmet", (-7, 30.4, 6.2), (14, .6, .7), ["s", scale])
    b("helmet", (6.4, 30.4, -6.2), (.6, .6, 12.4), ["s", scale], pair=True)
b("helmet", (5.45, 29.9, -.8), (1.2, 1.6, 1.6), ["m"], pair=True)
b("helmet", (-6.4, 33.5, -.3), (12.8, .5, .6), ["p"], rot=(0, 0, 16), pivot=(0, 33.6, 0))
b("helmet", (6.6, 30.8, -.3), (.5, 5, .6), ["p"], side="l")
b("helmet", (6.4, 35.6, -.5), (.9, .9, 1), ["m"], side="l")
b("helmet", (6.6, 30.8, 2), (.5, 3, .5), ["p"], side="r")
b("helmet", (6.4, 33.6, 1.8), (.9, .9, .9), ["m"], side="r")
# --- chest: star chart disc
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 17.6, -2.9), (9.6, 6.4, 5.7), ["p"])
b("chest", (-4.4, 17.8, -3.8), (8.8, 5.8, 1.1), ["p", on("front", grid(0, 20.8, 1.35))])
b("chest", (-2, 18.8, -4.4), (4, 4, .8), ["s"])
b("chest", (-1.42, 19.4, -4.6), (2.8, 2.8, .8), ["m"], rot=(0, 0, 45), pivot=(0, 20.8, -4.5))
b("reactor", (-1.4, 19.4, -5), (2.8, 2.8, .6), ["d", reactor(0, 20.8, 1.4, 12, "m", heart=.38)])
b("chest", (-3.8, 15.2, -3.2), (7.6, 1.9, .9), ["s", on("front", scale)])
b("chest", (-3.4, 12.8, -3.1), (6.8, 2.1, .8), ["p", on("front", grid(-1.4, 11.6, 1.1))])
b("chest", (3.3, 12.6, -2.5), (1.4, 5, 5), ["p", on("left right", grid(0, 14.6, 1))], pair=True)
b("chest", (-4.4, 11.3, -2.7), (8.8, 1.3, 5.4), ["s", on("front", field(lambda x, y: ("m", 3) if abs(x) < .5 else None))])
b("chest", (-2.8, 23.8, -2.3), (5.6, .7, 4.7), ["s"])
# --- back: armillary sphere
b("chest", (-1.5, 17, 2.7), (3, 3, 3), ["m", on("back", grid(0, 18.5, .8))])
b("chest", (-4, 18.2, 2.6), (8, .7, .8), ["s", scale])
b("chest", (-4, 18.2, 6.4), (8, .7, .8), ["s", scale])
b("chest", (3.3, 18.2, 3.3), (.7, .7, 3.2), ["s"], pair=True)
b("chest", (-.35, 14.4, 2.6), (.7, 8.4, .8), ["p"], rot=(0, 0, 24), pivot=(0, 18.5, 3))
b("chest", (-.35, 14.4, 6), (.7, 8.4, .8), ["p"], rot=(0, 0, 24), pivot=(0, 18.5, 6.4))
b("chest", (-.35, 22, 3.3), (.7, .7, 2.8), ["p"], rot=(0, 0, 24), pivot=(0, 18.5, 3))
b("chest", (-2.4, 12.6, 2.4), (4.8, 1.6, 1.8), ["s"])
b("boosters", (1.4, 11.2, 2.5), (1.8, 2, 1.6), ["d", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.8, -2.7), (4.5, 3.2, 5.4), ["p", on("left", grid(0, 24.4, 1.2, .5))])
b("arm", (3.95, 20.2, -2.9), (4.9, .8, 5.8), ["s", scale])
b("arm", (8.7, 21.6, -.8), (.8, 1.6, 1.6), ["m"])
b("arm", (4.2, 18.2, -2.4), (4.1, 2, 4.8), ["d", on("left front back", field(lambda a, y: ("p", 2) if abs(y - 19.1) < .3 else None))])
b("arm", (4, 13.8, -2.5), (4.4, 4.2, 5), ["p", on("left front", grid(1.6, 13.6, 1.2, .5))])
b("arm", (8.3, 13.2, -.3), (.5, 5.4, .6), ["s"], rot=(28, 0, 0), pivot=(8.5, 16, 0))
b("arm", (8.35, 13.2, -.3), (.4, 5.4, .6), ["m"], rot=(-28, 0, 0), pivot=(8.5, 16, 0))
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["s", on("front left back", field(lambda a, y: ("p", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["m", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("front", grid(.4, 7.6, 1.2, .5)), on("left", grid(-1.8, 7.6, 1.2, .5))])
b("leg", (.8, 5.4, -3), (2.7, 2, 1.2), ["s", on("front", field(lambda x, y: ("m", 4) if math.hypot(x - 2.1, y - 6.4) < .55 else None))])
b("leg", (4.1, 8.6, -1), (.6, 2, 2), ["s"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", grid(1.8, .4, 1.2, .5))])
b("boot", (.05, 3.8, -2.7), (4.3, .8, 5.4), ["s", scale])
b("boot", (.4, -.4, -4.5), (3.4, 1.5, 2.2), ["s"])
b("boot", (1.6, 1, 2.4), (1, 2.6, .8), ["m"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -5.1), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 11.2, 3.3))])
