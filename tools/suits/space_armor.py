import math

from suitkit import Suit, field, on, reactor

S = Suit("space_armor", 'Space Armor "Eclissi"', 'Space Armor "Eclipse"', dict(p="#1b1b20", s="#d9c48a", w="#f4f2ea", d="#0d0d11", g="#fff1b0"), metal=("s",))


def corona(x0, y0, r, rays=12, reach=1.6, ink="s"):
    """Solar corona: a black disc, a bright rim, rays of uneven length."""
    def draw(a, b):
        x, y = a - x0, b - y0
        d, t = math.hypot(x, y), math.atan2(y, x) * rays / math.tau
        k = round(t)
        if d < r:
            return "d", 1
        if d < r + .24:
            return "w", 4
        long = reach * (1 if k % 3 == 0 else .55 if k % 2 else .75)
        near = 1 - (d - r) / long
        return (ink, 4 if near > .6 else 2) if near > 0 and abs(t - k) * math.tau / rays * d < .1 + .3 * near else None
    return field(draw)


def ring(bone, x0, y0, z, r, thick, deep, ink, n=12):
    """A ring made of straight pieces, tangent to the circle."""
    long = 2 * r * math.tan(math.pi / n) + thick * .25
    for k in range(n):
        t = k * math.tau / n
        cx, cy = x0 + r * math.cos(t), y0 + r * math.sin(t)
        S.box(bone, (cx - thick / 2, cy - long / 2, z - k % 2 * .06), (thick, long, deep + k % 2 * .12), [ink if k % 3 else "w"], rot=(0, 0, math.degrees(t)))


b = S.box
S.helmet("p", "s")
# --- the eclipse behind the head
b("chest", (-1.2, 22.6, 4.4), (2.4, 5.4, 1), ["d"])
b("chest", (-5.4, 26, 5.9), (10.8, 5.6, .7), ["d"])
b("chest", (-3.9, 23.4, 5.95), (7.8, 10.8, .6), ["d", on("back", field(lambda x, y: ("p", 2) if math.hypot(x, y - 28.8) < 3.4 else None))])
ring("chest", 0, 28.8, 5.7, 5.9, 1, 1, "s")
# --- chest: pressure suit, few plates, much black
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.6, -3), (9.8, 6.4, 5.9), ["p"])
b("chest", (-4.5, 17.8, -3.9), (9, 5.8, 1.1), ["p", on("front", corona(0, 20.7, 2.1, 16, 2.4))])
b("chest", (-1.8, 18.9, -4.5), (3.6, 3.6, .8), ["w"])
b("reactor", (-1.5, 19.2, -4.9), (3, 3, .7), ["s", reactor(0, 20.7, 1.5, 1, "w", heart=.7)])
b("chest", (-3.6, 14.8, -3.4), (7.2, 2.6, 1), ["w", on("front", field(lambda x, y: ("d", 1) if abs(abs(x) - 1.8) < .13 else ("s", 3) if abs(x) > 2.4 and abs(y - 16.1) < .3 else None))])
b("chest", (-3.2, 12.6, -3.2), (6.4, 2, .9), ["p"])
b("chest", (3.4, 12.6, -2.6), (1.5, 4.8, 5.2), ["p", on("left right", field(lambda z, y: ("s", 3) if abs(y - 15) < .14 else None))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["s"])
b("chest", (-3.2, 23.8, -2.7), (6.4, 1, 5.4), ["w"])
b("chest", (2.2, 15.4, -4.4), (.8, 5.4, .8), ["s"], rot=(0, 0, -12), pair=True)
# --- back: ring-shaped life support pack
b("chest", (-3.4, 13.6, 2.8), (6.8, 8.6, 1.3), ["w", on("back", corona(0, 18, 1.9, 12, 1.6))])
for r in (0, 45, 90, 135):
    b("chest", (-4.7, 17, 3.9), (1.5, 2, 1.7), ["p"], rot=(0, 0, r), pivot=(0, 18, 4.8))
    b("chest", (3.2, 17, 3.9), (1.5, 2, 1.7), ["s" if r % 90 else "p"], rot=(0, 0, r), pivot=(0, 18, 4.8))
b("boosters", (1.4, 11.2, 2.8), (2, 2.4, 2), ["s", on("down", "g")], pair="same")
# --- arms: bellows at the joints
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.6, -2.8), (4.8, 3.5, 5.6), ["p", on("left", corona(0, 22.3, .7, 10, 1))])
b("arm", (4.6, 24, -2), (3.4, .7, 4), ["s"])
b("arm", (4.1, 18.2, -2.5), (4.3, .9, 5), ["w"])
b("arm", (4.1, 19.4, -2.5), (4.3, .9, 5), ["w"])
b("arm", (4, 13.8, -2.6), (4.5, 4.1, 5.2), ["p", on("left front back", field(lambda a, y: ("s", 3) if abs(y - 17.2) < .16 else ("w", 3) if abs(y - 16.7) < .13 else None))])
b("arm", (8.4, 14.2, -1.2), (.8, 2.2, 2.4), ["w", on("left", field(lambda z, y: ("g", 3) if abs(y - 15.6) < .2 and abs(z) < .7 else None))])
b("hand", (3.8, 11.4, -2.4), (4.4, 2.5, 4.8), ["w", on("front left back", field(lambda a, y: ("s", 3) if y > 13.2 else ("p", 2) if y < 12 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.2, 4.5, 5.4), ["p", on("left", corona(0, 9.7, .8, 10, 1.1))])
b("leg", (.9, 7.8, -3.3), (2.7, 2.8, .9), ["w", on("front", field(lambda x, y: ("s", 3) if abs(y - 9.6) < .16 else None))])
b("leg", (.1, 6.4, -2.5), (4.2, .8, 5), ["w"])
b("leg", (.1, 5.2, -2.5), (4.2, .8, 5), ["w"])
b("boot", (.05, -.3, -2.6), (4.3, 5, 5.3), ["p"])
b("boot", (.02, 3.7, -2.8), (4.5, .9, 5.7), ["s"])
b("boot", (.02, -.5, -2.8), (4.6, 1.2, 5.8), ["w"])
b("boot", (.2, -.45, -4.8), (4.1, 1.9, 2.4), ["w", on("up", field(lambda x, z: ("s", 3) if z < -4.1 else None))])
b("boot", (1.2, .8, 2.5), (1.9, 2.4, 1), ["s"])
b("boot", (1, -.7, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.7, -5), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.4, 11.2, 3.8))])
