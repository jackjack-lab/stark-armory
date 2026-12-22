import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_17", 'Mark XVII "Campana"', 'Mark XVII "Bell"', dict(p="#6d1f3f", s="#efe6d2", d="#2a1420", g="#ff8fb4"), metal=("d",))


def rays(x0, y0, count, r0, r1, first=0, last=360, ink="s"):
    """Rays that leave one centre and widen outwards."""
    def draw(a, b):
        d, t = math.hypot(a - x0, b - y0), math.degrees(math.atan2(b - y0, a - x0)) % 360
        if not (r0 < d < r1 and first <= t <= last):
            return None
        n = t * count / 360
        return (ink, 3) if abs(n - round(n)) < .16 else -1 if abs(n - round(n)) < .24 else None
    return field(draw)


b = S.box
S.helmet("p", "s")
# --- chest: a funnel of three square rings with a lens at the bottom of it
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5.4, 15.6, -3.6), (10.8, 8.4, 7.2), ["p", on("left right", rays(3.6, 19.8, 24, 1, 9))])
FRONT = on("front", rays(0, 19.6, 20, 2, 9))
for n, (r, w, z) in enumerate(((5.2, 1.3, -6.2), (4.1, 1.2, -5.4), (3.1, 1, -4.6))):
    ink = "s" if n == 0 else "p"
    b("chest", (-r, 19.6 + r - w - (.9 if n == 0 else 0), z), (2 * r, w, -3.4 - z), [ink, FRONT])
    b("chest", (-r, 19.6 - r, z), (2 * r, w, -3.4 - z), [ink, FRONT])
    b("chest", (r - w, 19.6 - r + w, z + .03), (w, 2 * r - 2 * w - (.9 if n == 0 else 0), -3.4 - z), [ink, FRONT], pair=True)
b("reactor", (-2.1, 17.5, -4.2), (4.2, 4.2, .8), ["d", reactor(0, 19.6, 2.1, 14, "s", heart=.5)])
b("chest", (-4.6, 13.6, -3.1), (9.2, 1.4, 6.2), ["s"])
b("chest", (-3.5, 12.6, -2.9), (7, 1.4, 5.8), ["p", on("front", rays(0, 19.6, 36, 5, 9))])
b("chest", (-4.4, 11.3, -2.7), (8.8, 1.3, 5.4), ["d", on("front", field(lambda x, y: ("s", 3) if abs(x) < 1 else None))])
b("chest", (4.9, 16.6, -3), (1.2, 6, 5.8), ["p", on("left", rays(0, 19.6, 16, 1, 4))], pair=True)
# --- back: condensers that feed the lens
b("chest", (-3.6, 16, 3.3), (7.2, 7, 1.5), ["p", on("back", rays(0, 19.5, 20, 1.8, 5))])
b("chest", (-1.8, 17.7, 4.6), (3.6, 3.6, .8), ["s", on("back", field(lambda x, y: ("g", 3) if math.hypot(x, y - 19.5) < .9 else ("d", 1) if math.hypot(x, y - 19.5) < 1.2 else None))])
b("chest", (3, 15, 3.5), (1.6, 8.4, 1.7), ["s", on("back", field(lambda x, y: ("d", 1) if y % 1.6 < .3 else None))], pair=True)
b("boosters", (1.2, 12.6, 2.5), (2.2, 3, 2), ["p", on("down", "g")], pair="same")
# --- arms: thin under a wide cap
b("arm", (3.9, 13.6, -2.1), (4, 10.6, 4.2), ["d"])
b("arm", (5.3, 21.6, -2.9), (3.6, 2.8, 5.8), ["p", on("left", rays(0, 21.6, 20, .8, 4, 0, 180))])
b("arm", (5.5, 24.2, -2.2), (3, .7, 4.4), ["s"])
b("arm", (4.2, 18.4, -2.3), (4, 2.4, 4.6), ["s", on("front left back", field(lambda a, y: ("d", 1) if abs(y - 19.6) < .15 else None))])
b("arm", (4, 13.8, -2.5), (4.3, 4, 5), ["p", on("left", rays(0, 13.8, 20, .8, 4, 0, 180)), on("front", rays(6.2, 13.8, 20, .6, 4, 0, 180))])
b("arm", (3.95, 17.4, -2.7), (4.6, .7, 5.4), ["s"])
b("arm", (8.1, 14.4, -1.2), (.6, 2.4, 2.4), ["s"])
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.2 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["p", on("down", "g")])
# --- legs: slender, the weight is all above
b("leg", (.02, 4.6, -2), (3.8, 7.6, 4), ["d"])
b("leg", (.3, 7.8, -2.3), (3.6, 4, 4.6), ["p", on("front", rays(2.1, 11.8, 24, 1, 5, 180, 360))])
b("leg", (.8, 5.6, -2.7), (2.6, 2.2, 1.1), ["s"])
b("leg", (3.7, 8.4, -.9), (.5, 2.8, 1.8), ["s"])
b("leg", (.2, 11, -2.5), (3.9, .8, 5), ["s"])
b("leg", (1.2, 8, 1.9), (1.8, 2.8, .8), ["s"])
b("boot", (.1, -.3, -2.3), (3.8, 5, 4.6), ["p", on("left", rays(0, -.3, 20, 1, 5, 0, 180))])
b("boot", (.05, 4, -2.5), (3.95, .8, 5), ["s"])
b("boot", (.4, -.4, -4.3), (3.2, 1.6, 2.2), ["p", on("up", field(lambda x, z: ("s", 3) if abs(x - 2) < .3 else None))])
b("boot", (.9, 1.4, -2.7), (2.2, 2.4, .7), ["s"])
b("boot", (1.1, .6, 2), (1.8, 3, .8), ["p"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 19.6, -4.5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 12.6, 3.5))])
