import math

from suitkit import Suit, field, on, reactor

S = Suit("mark_43", 'Mark XLIII "Magnete"', 'Mark XLIII "Magnet"', dict(p="#b9252b", s="#2554a8", b="#cfd3d8", d="#24272c", g="#f2f6ff"), metal=("d", "b"))


def poles(c):
    """One half red, the other blue: the seam runs down the middle of the body."""
    c.fill("p")
    x0 = c.box.at[0] + c.box.size[0] / 2
    for j in range(c.ph):
        for i in range(c.pw):
            x, _, _ = c.box.point(c.face, (i + .5) / c.pw, (j + .5) / c.ph)
            c.px[j][i] = ("s" if x > 0 else "p", c.px[j][i][1])


def lines(xa, ya, xb, yb, ink="b", step=.9):
    """Field lines between two poles: the angle between the two directions is constant on each arc."""
    def draw(a, b):
        t = math.atan2(b - ya, a - xa) - math.atan2(b - yb, a - xb)
        t = (t + math.pi) % math.tau - math.pi
        k = t / step * 2
        near = math.hypot(a - (xa + xb) / 2, b - (ya + yb) / 2)
        d = abs(k - round(k)) * step / 2 * math.hypot(a - xa, b - ya) * math.hypot(a - xb, b - yb) / max(.6, math.hypot(xa - xb, ya - yb))
        return (ink, 2) if d < .13 and near < math.hypot(xa - xb, ya - yb) * 1.4 else None
    return field(draw)


def shoe(bone, x, y, z, w, h, d, ink, side=None):
    """Horseshoe joint, open below, with steel poles."""
    S.box(bone, (x, y + h - 1.1, z), (w, 1.1, d), [ink], side=side)
    for i in (0, w - 1.1):
        S.box(bone, (x + i, y + .9, z + .02), (1.1, h - 2, d - .04), [ink], side=side)
        S.box(bone, (x + i, y, z + .02), (1.1, .9, d - .04), ["b"], side=side)


b = S.box
S.helmet("d", "b", "d")
# --- chest: a horseshoe magnet wrapped around the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.4, -2.9), (9.8, 6.6, 5.7), [poles])
b("chest", (-4.5, 17.6, -3.7), (9, 6, 1), [poles, on("front", lines(-2.6, 18, 2.6, 18))])
b("chest", (-3, 21.8, -4.7), (6, 1.4, 1.3), [poles])
b("chest", (1.8, 18.8, -4.68), (1.25, 3.1, 1.26), [poles], pair=True)
b("chest", (1.8, 17.8, -4.68), (1.25, 1, 1.26), ["b"], pair=True)
b("reactor", (-1.6, 18.3, -4.4), (3.2, 3.2, .8), ["d", reactor(0, 19.9, 1.6, 2, "b", heart=.5)])
for y, w in ((15.6, 3.7), (14.1, 3.3), (12.7, 2.9)):
    b("chest", (.12, y, -3.3), (w, 1.3, .9), [poles], pair=True)
b("chest", (3.4, 12.6, -2.6), (1.4, 4.8, 5.2), [poles, on("left right", lines(-2, 15, 2, 15))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["d", on("front", field(lambda x, y: ("b", 3) if abs(x) < 1.2 and abs(y - 11.9) < .3 else None))])
b("chest", (-3, 23.8, -2.4), (6, .7, 5), ["d"])
# --- back: a big coil bar between two plates
b("chest", (-4, 14.4, 2.6), (8, 8.6, 1), [poles, on("back", lines(-3, 18.6, 3, 18.6))])
b("chest", (-3.4, 17.6, 3.6), (6.8, 2, 1.6), [on("front back up down left right", field(lambda a, b: ("b", (4, 3, 2, 0)[int((a + 20) * 4) % 4])))])
b("chest", (3.2, 16.8, 3.4), (1.2, 3.6, 2.1), [poles], pair=True)
b("chest", (1.6, 21, 3.4), (1.6, 2.6, 1), ["d"], pair=True)
b("boosters", (1.4, 12, 2.6), (2, 2.6, 1.7), ["d", on("down", "g")], pair="same")
# --- arms: the right one red, the left one blue, horseshoes at the shoulder and at the elbow
for side, ink in (("l", "s"), ("r", "p")):
    b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"], side=side)
    b("arm", (4, 20.8, -2.8), (4.6, 3.2, 5.6), [ink, on("left", lines(-1.8, 21, 1.8, 21))], side=side)
    b("arm", (4.4, 24, -2), (3.6, .7, 4), ["b"], side=side)
    b("arm", (8.5, 22.6, -2.4), (1, 1.3, 4.8), [ink], side=side)
    for z in (-2.4, 1.1):
        b("arm", (8.52, 20.2, z), (.96, 2.4, 1.3), [ink], side=side)
        b("arm", (8.52, 19.3, z), (.96, .9, 1.3), ["b"], side=side)
    b("arm", (4.2, 18.2, -2.4), (4.1, 2.2, 4.8), ["d", on("left front back", field(lambda a, y: ("b", 2) if abs(y - 19.2) < .16 else None))], side=side)
    b("arm", (4, 13.8, -2.5), (4.4, 4.2, 5), [ink, on("left", lines(-1.8, 14.6, 1.8, 14.6))], side=side)
    shoe("arm", 4.6, 13.9, -3.3, 3.4, 3.6, .9, ink, side)
    b("hand", (3.8, 11.4, -2.3), (4.3, 2.4, 4.6), ["d", on("front left back", field(lambda a, y: ("b", 3) if y < 12 else None))], side=side)
    b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), [ink, on("front", lines(.6, 8, 3.8, 8)), on("left", lines(-1.8, 8, 1.8, 8))], side=side)
    b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), [ink, on("left", lines(-1.8, .4, 1.8, .4))], side=side)
    shoe("boot", .5, 1.2, -3.2, 3.2, 3.2, .8, ink, side)
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["b", on("down", "g")])
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.8, 5.4, -3), (2.7, 2, 1.2), ["b"])
b("leg", (1, 8, 2.4), (2.3, 3, .7), ["d"])
b("boot", (.05, 4.3, -2.7), (4.3, .8, 5.4), ["d"])
b("boot", (.4, -.4, -4.5), (3.4, 1.5, 2.2), ["d", on("front up", field(lambda a, b: ("b", 3) if b < -4 or b > .7 else None))])
b("boot", (1.1, .8, 2.3), (2, 2.8, .8), ["d"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 19.9, -4.6), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 12, 3.4))])
