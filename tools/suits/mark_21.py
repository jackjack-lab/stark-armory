from suitkit import Suit, field, on, reactor

S = Suit("mark_21", 'Mark XXI "Reliquia"', 'Mark XXI "Relic"', dict(p="#b8892f", s="#1e1b22", e="#1f9a63", d="#15131a", g="#8effc0"), metal=("p",))


def fret(x0, y0, w, h, step=.8, ink="s"):
    """Carved staircase: three nested steps that climb towards the middle line."""
    def draw(a, b):
        x, y = abs(a - x0), b - y0
        if x > w or not 0 <= y <= h:
            return None
        stair = h - int(x / step) * (h / (w / step))
        off = stair - y
        if off < 0:
            return None
        k = off / (step * .9)
        return (ink, 1) if k % 1.7 < .42 else ("p", 4) if k % 1.7 < .7 else None
    return field(draw)


def gem(x0, y0, r):
    def draw(a, b):
        x, y = a - x0, b - y0
        d = max(abs(x), abs(y))
        if d > r:
            return None
        return ("s", 0) if d > r - .22 else ("e", 4 if x < 0 < y else 3 if y > 0 else 1 if x > 0 else 2)
    return field(draw)


b = S.box
S.helmet("s", "p")
# stepped crown: sits on the helmet, the mask stays whole
b("helmet", (-4.2, 33, -3.2), (8.4, 1, 6.4), ["p", on("front back left right", field(lambda a, y: ("s", 1) if int(a * 1.2 + 40) % 2 and y < 33.5 else None))])
b("helmet", (-3, 34, -2.6), (6, 1.2, 4.8), ["p", on("front", gem(0, 34.6, .5))])
b("helmet", (-1.7, 35.2, -2), (3.4, 1.3, 3.4), ["p"])
b("helmet", (-.7, 36.5, -1.4), (1.4, 1, 2), ["e"])
# --- chest: temple front
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5, 17.4, -3), (10, 6.6, 6), ["p", on("left right", fret(0, 17.8, 2.6, 4.6))])
b("chest", (-4.2, 17.8, -3.9), (8.4, 5.7, 1.1), ["p", on("front", fret(0, 18, 4.2, 5.2))])
b("chest", (-2.4, 18.4, -4.5), (4.8, 4.4, .8), ["s"])
b("chest", (-2, 18.8, -4.8), (4, 3.6, .6), ["p"])
b("reactor", (-1.5, 19.1, -5.05), (3, 3, .5), ["s", reactor(0, 20.6, 1.5, 8, "p", lambda x, y: max(abs(x), abs(y)))])
b("chest", (3.1, 21.6, -4.3), (1.2, 1.2, .7), ["s", on("front", gem(3.7, 22.2, .5)), on("front", gem(-3.7, 22.2, .5))], pair=True)
for n, (y, w) in enumerate(((16, 3.9), (14.5, 3.2), (13, 2.5))):
    b("chest", (-w, y, -3.5 + n * .12), (w * 2, 1.5, 1.2), ["p" if n % 2 == 0 else "s", on("front", field(lambda x, y: ("s", 1) if int(abs(x) * 1.3) % 2 and y % 1.5 < .5 else None))])
b("chest", (3.2, 12.6, -2.6), (1.5, 4.8, 5.2), ["s", on("left right", field(lambda z, y: ("p", 3) if abs(abs(z) - 1.6) < .16 else None))], pair=True)
b("chest", (-4.7, 11.3, -2.9), (9.4, 1.4, 5.8), ["p", on("front", gem(0, 12, .6)), on("front", gem(2.6, 12, .4)), on("front", gem(-2.6, 12, .4))])
b("chest", (-3.4, 23.6, -2.7), (6.8, 1, 5.5), ["s"])
# --- back: a stepped pyramid lying on its base
for n, r in enumerate((4.3, 3.3, 2.3, 1.3)):
    b("chest", (-r, 18.4 - r, 2.7 + n * .8), (2 * r, 2 * r, 1), ["p" if n % 2 == 0 else "s", on("back", field(lambda x, y, r=r: ("s" if r in (4.3, 2.3) else "p", 1 if r in (4.3, 2.3) else 3) if max(abs(x), abs(y - 18.4)) > r - .7 and int((x if abs(x) < abs(y - 18.4) else y) * 1.4 + 40) % 2 else None))])
b("chest", (-.7, 17.7, 5.7), (1.4, 1.4, .8), ["s", on("back", gem(0, 18.4, .6))])
b("boosters", (1.3, 11.8, 2.6), (2, 2.1, 1.7), ["p", on("down", "g")], pair="same")
# --- arms: ziggurat shoulders
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
for n, (w, y) in enumerate(((5.6, 20.4), (4.8, 21.9), (3.7, 23.4))):
    b("arm", (3.95, y, -3.2 + n * .35), (w, 1.55, 6.4 - n * .7), ["p" if n != 1 else "s", on("left front back", field(lambda a, y, n=n: ("s" if n != 1 else "p", 1 if n != 1 else 3) if int(a * 1.2 + 40) % 2 and y % 1.5 < .55 else None))])
b("arm", (8.7, 21, -.9), (1.1, 1.8, 1.8), ["s", on("left", gem(0, 21.9, .8))])
b("arm", (4.2, 18.4, -2.5), (4.2, 2, 5), ["s", on("left front back", field(lambda a, y: ("p", 3) if abs(y - 19.4) < .16 else None))])
b("arm", (4, 13.7, -2.7), (4.6, 4.4, 5.4), ["p", on("left", fret(0, 14, 2.5, 3.6)), on("front", fret(6.3, 14, 2.1, 3.6)), on("back", fret(6.3, 14, 2.1, 3.6))])
b("arm", (3.95, 13.3, -2.9), (4.9, .9, 5.8), ["s"])
b("hand", (3.8, 11.1, -2.4), (4.5, 2.4, 4.8), ["s", on("front left back", field(lambda a, y: ("p", 3) if y < 11.7 else None))])
b("hand", (5.1, 10.7, -1.1), (2.2, .6, 2.2), ["p", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.3, 4.6, 5.4), ["p", on("front back", fret(2.2, 7.8, 2, 3.6)), on("left", fret(0, 7.8, 2.6, 3.6))])
b("leg", (1.4, 8, -3.1), (1.6, 1.6, .6), ["s", on("front", gem(2.2, 8.8, .7))])
b("leg", (.6, 5.3, -3.2), (3.2, 2.1, 1.4), ["s", on("front", field(lambda x, y: ("p", 3) if abs(y - 6.8) < .2 else None))])
b("boot", (.05, -.3, -2.6), (4.4, 5.2, 5.3), ["p", on("left", fret(0, .2, 2.5, 3.6)), on("back", fret(2.2, .2, 2, 3.6))])
b("boot", (.02, 4.2, -2.9), (4.5, 1, 5.8), ["s"])
b("boot", (.7, 1.3, -3.2), (3, 2.8, .9), ["p", on("front", fret(2.2, 1.4, 1.4, 2.4, .5))])
b("boot", (.3, -.4, -4.2), (3.9, 2, 1.8), ["p"])
b("boot", (.6, -.35, -5), (3.3, 1.1, 1.4), ["s"])
b("boot", (1, -.6, -1.4), (2.3, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.7, 0), core=(0, 20.6, -5.1), thrust=[("boot", (2.2, -.6, 0)), ("chest", (2.3, 11.8, 3.4))])
