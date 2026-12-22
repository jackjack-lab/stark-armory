import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_32", 'Mark XXXII "Gong"', 'Mark XXXII "Gong"', dict(p="#9a6a2c", s="#a51f22", d="#2a1b16", g="#ffcf7a"), metal=("p",))


def circles(x0, y0, *radii, ink="s"):
    """Concentric circles, thick and thin in turn, with a hammered light on the upper left."""
    def draw(a, b):
        d = math.hypot(a - x0, b - y0)
        for n, r in enumerate(radii):
            if abs(d - r) < (.24 if n % 2 == 0 else .12):
                return (ink, 3 if b - y0 > a - x0 else 1) if n % 2 == 0 else ("d", 1)
        return 1 if d < max(radii) and b - y0 > abs(a - x0) + .3 else None
    return field(draw)


def disc(bone, x, y, z, r, thick, ink, *layers, **kw):
    """A round plate made of three crossed bars."""
    for w, h, k in ((r, r * .42, 0), (r * .78, r * .78, .04), (r * .42, r, .08)):
        S.box(bone, (x - w, y - h, z + k * (1 if thick > 0 else -1)), (2 * w, 2 * h, abs(thick)), [ink, *layers], **kw)


b = S.box
S.helmet("s", "p")
# --- chest
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.4, -3), (9.8, 6.6, 5.9), ["s"])
disc("chest", 0, 19.4, -4.1, 4.3, 1.2, "p", on("front", circles(0, 19.4, 3.9, 3.2, 2.5)))
b("chest", (-1.9, 17.5, -4.8), (3.8, 3.8, .9), ["s"])
b("reactor", (-1.6, 17.8, -5.1), (3.2, 3.2, .6), ["s", reactor(0, 19.4, 1.6, 8, "p", heart=.5)])
b("chest", (3.4, 22.6, -3.9), (1.4, 1.4, 1), ["s"], pair=True)
b("chest", (-3, 12.8, -3.2), (6, 2.6, .9), ["s", on("front", circles(0, 14.1, 2.6, 1.8, 1))])
b("chest", (3.1, 12.6, -2.6), (1.6, 4.4, 5.2), ["p", on("left right", circles(0, 14.8, 1.8, 1.2, .6))], pair=True)
b("chest", (-4.6, 11.3, -2.9), (9.2, 1.4, 5.8), ["p", on("front", circles(0, 12, .5))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["p"])
# --- back: the gong itself, hung from a frame
disc("chest", 0, 18.4, 3.4, 5, .8, "p", on("back", circles(0, 18.4, 4.6, 3.8, 3, 2.2, 1.3)))
b("chest", (-1.2, 17.2, 3.9), (2.4, 2.4, 1.3), ["s", on("back", circles(0, 18.4, .9, .4, ink="p"))])
b("chest", (4.4, 13.8, 2.8), (.8, 11.4, .9), ["s"], pair=True)
b("chest", (-5.6, 25, 2.7), (11.2, .9, 1.1), ["s"])
b("chest", (2.4, 22.6, 3.5), (.4, 2.8, .4), ["d"], pair=True)
b("chest", (-3.4, 12.4, 2.4), (6.8, 2, 1), ["s"])
b("boosters", (1.4, 11.4, 2.4), (1.9, 1.8, 1.5), ["d", on("down", "g")], pair="same")
# --- arms: a disc on the outside of each shoulder
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.8, -2.7), (4.4, 3.4, 5.4), ["s"])
b("arm", (8.3, 20.4, -3.2), (1, 3.8, 6.4), ["p", on("left", circles(0, 22.3, 2.9, 2.2, 1.5))])
b("arm", (8.35, 19.5, -2.4), (1, 5.6, 4.8), ["p", on("left", circles(0, 22.3, 2.9, 2.2, 1.5))])
b("arm", (9.2, 21.4, -.9), (.8, 1.8, 1.8), ["s"])
b("arm", (4.4, 24.1, -2), (3.6, .7, 4), ["p"])
b("arm", (4.2, 18.4, -2.4), (4, 2.4, 4.8), ["p", on("left front back", field(lambda a, y: ("s", 2) if abs(y - 19.5) < .3 else None))])
b("arm", (4, 13.8, -2.6), (4.4, 4.3, 5.2), ["s", on("front back", circles(6.2, 15.9, 1.7, 1.1, .5, ink="p"))])
b("arm", (8.2, 14.1, -1.8), (.8, 3.6, 3.6), ["p", on("left", circles(0, 15.9, 1.5, .8))])
b("arm", (3.95, 17.8, -2.8), (4.7, .6, 5.6), ["p"])
b("hand", (3.8, 11.4, -2.4), (4.4, 2.5, 4.8), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 12.1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.2, 4.5, 5.4), ["s", on("back", circles(2.2, 9.6, 1.7, 1.1, .5, ink="p"))])
b("leg", (.6, 8, -3.3), (3.3, 3.3, .8), ["p", on("front", circles(2.2, 9.65, 1.4, .8))])
b("leg", (4.2, 8.2, -1.5), (.7, 3, 3), ["p", on("left", circles(0, 9.7, 1.2, .6))])
b("leg", (.8, 5.4, -3.1), (2.8, 2.1, 1.4), ["p"])
b("boot", (.05, -.3, -2.6), (4.3, 5.2, 5.3), ["s", on("left", circles(0, 2.4, 1.9, 1.2, .5, ink="p")), on("back", circles(2.2, 2.4, 1.6, .9, ink="p"))])
b("boot", (.02, 4.2, -2.8), (4.45, .9, 5.7), ["p"])
b("boot", (.7, 1.2, -3.1), (3, 2.8, .8), ["p", on("front", circles(2.2, 2.6, 1.1, .5))])
b("boot", (.3, -.4, -4.6), (3.8, 1.5, 2.3), ["p"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 19.4, -5.2), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 11.4, 3.1))])
