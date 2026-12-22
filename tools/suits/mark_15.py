from suitkit import Suit, field, on, reactor

S = Suit("mark_15", 'Mark XV "Velo"', 'Mark XV "Veil"', dict(p="#5d6070", s="#b9a9dc", d="#23252f", g="#e0ccff"))


def seam(a0, b0, slope, half=None):
    """One long seam that crosses a bare plate: everything else stays smooth."""
    def ink(a, b):
        off = b - b0 - (a - a0) * slope
        if half and abs(a - a0) > half:
            return None
        return ("d", 1) if abs(off) < .14 else 1 if -.45 < off < 0 else None
    return field(ink)


def slope_light(c):
    """A smooth face split by one diagonal: upper half in light."""
    if c.face in ("front", "back", "left", "right"):
        c.each(lambda a, b: None)
        for j in range(c.h):
            for i in range(c.w):
                if i * c.h + j * c.w < c.w * c.h * .8:
                    c.shade(i, j, 1)


def hem(c):
    """Lavender edge at the bottom of a slat."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "s", 3)


b = S.box
S.helmet("p", "p", "d")
# --- chest: two big slanted planes that hide everything
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 18.4, -2.8), (9.6, 5.6, 5.4), ["p"])
b("chest", (.05, 16.4, -4.2), (5, 7.2, 1.2), ["p", slope_light], rot=(8, -17, 0), pivot=(0, 20, -4), pair=True)
b("chest", (.4, 12.8, -3.2), (3.8, 4.4, .8), ["p", on("front", seam(2, 15, -.7)), on("front", seam(-2, 15, .7))], rot=(-6, -12, 0), pivot=(.2, 17, -3), pair=True)
b("chest", (-1.5, 19, -4.8), (3, 3, .9), ["p"], rot=(0, 0, 45), pivot=(0, 20.5, -4.4))
b("reactor", (-1.2, 19.3, -5.05), (2.4, 2.4, .5), ["d", reactor(0, 20.5, 1.2, 4, "s", lambda x, y: abs(x) + abs(y), heart=.3)], rot=(0, 0, 0))
b("chest", (-.3, 13, -3.7), (.6, 5, .6), ["s"])
b("chest", (3.4, 12.4, -2.4), (1.3, 5.6, 4.8), ["p", on("left right", seam(0, 15, .8))], rot=(0, 0, -6), pair=True)
b("chest", (-4.4, 11.2, -2.7), (8.8, 1.1, 5.4), ["p", on("front", field(lambda x, y: ("s", 3) if abs(y - 11.5) < .15 else None))])
# --- a short cape of slats on the back, open in the middle
b("chest", (-4.6, 22.4, 2.5), (9.2, 1.8, 1.7), ["p", on("back", field(lambda x, y: ("s", 3) if abs(y - 22.8) < .15 else None))])
for row, (y, l, z, tilt) in enumerate(((17.4, 5.4, 3.6, -9), (12.8, 5.2, 3.1, -13), (8.4, 5, 2.5, -17))):
    for n, x in enumerate((.25, 2.6)):
        b("chest", (x, y, z), (2.2, l, .5), ["p", hem], rot=(tilt, 0, n * 3 + 1), pivot=(x + 1.1, 23, 3.4 if row == 0 else 3.3), pair=True)
b("boosters", (1.6, 15.4, 2.3), (1.6, 2, .9), ["d", on("down back", "g")], pair="same")
# --- arms: one tilted plane per shoulder, longer than the arm is wide
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.6, -2.6), (4.4, 3.4, 5.2), ["p"])
b("arm", (4.2, 23, -3.2), (6, .7, 6.4), ["p", on("up", seam(7, 0, .5))], rot=(0, 0, -34), pivot=(5, 23.6, 0))
b("arm", (8.2, 17.6, -2.5), (.6, 5, 5), ["p", on("left", seam(0, 20, .9)), hem], rot=(0, 0, 8), pivot=(8.4, 22.4, 0))
b("arm", (4.2, 18.4, -2.3), (4, 2, 4.6), ["d"])
b("arm", (4, 13.7, -2.5), (4.3, 4.5, 5), ["p", on("front", seam(6.2, 16, .9)), on("back", seam(6.2, 16, -.9))])
b("arm", (8, 13.4, -2.2), (.6, 5, 4.4), ["p", slope_light], rot=(0, 0, 6))
b("arm", (4.7, 13.9, -3), (2.8, 3.8, .7), ["p", hem], rot=(-5, 0, 0))
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["d", on("front left", field(lambda a, y: ("s", 1) if y < 11.8 else None))])
b("hand", (4.4, 11.9, -2.7), (3, 1.4, .6), ["p"])
b("hand", (5.1, 11, -1), (2.2, .5, 2), ["p", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7, -2.6), (4, 4.9, 5.2), ["p", on("left", seam(0, 9.4, -.8)), on("back", seam(2, 9.4, .6))])
b("leg", (.5, 7, -3.2), (3.2, 4.6, .8), ["p", slope_light, hem], rot=(-6, 0, 0), pivot=(2, 11.6, -3))
b("leg", (4, 6.8, -1.8), (.6, 4.6, 3.6), ["p", hem], rot=(0, 0, 7), pivot=(4.2, 11.4, 0))
b("leg", (1, 5.4, -3), (2.2, 1.6, 1), ["s"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left", seam(0, 2.4, .8))])
b("boot", (.6, .8, -3.2), (3, 4.2, .9), ["p", slope_light, hem], rot=(-7, 0, 0))
b("boot", (.4, -.4, -4.6), (3.4, 1.1, 2.4), ["p", on("up", field(lambda x, z: ("s", 3) if abs(x - 2.1) < .15 else None))])
b("boot", (1, .6, 2.2), (2.2, 4, .7), ["p", hem], rot=(7, 0, 0))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.5, -5.1), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 15.4, 2.8))])
