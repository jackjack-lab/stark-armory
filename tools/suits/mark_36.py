from suitkit import Suit, field, on, reactor

S = Suit("mark_36", 'Mark XXXVI "Organo"', 'Mark XXXVI "Organ"', dict(p="#23222a", s="#ece3cf", b="#c79a3e", d="#121117", g="#ffe3a0"), metal=("p", "b"))


def bars(*lines, ink="s"):
    """Uneven vertical lines: (x, from, to)."""
    def draw(a, y):
        for x, lo, hi in lines:
            if abs(a - x) < .15 and lo < y < hi:
                return ink, 3
            if abs(a - x - .28) < .13 and lo < y < hi:
                return "d", 1
        return None
    return field(draw)


def pipe(mouth):
    """Organ pipe: rounded light, with the mouth cut at a given height."""
    def draw(c):
        c.fill("b")
        if c.face in ("up", "down"):
            c.each(lambda a, b: ("d", 0))
            for i in range(c.w):
                c.set(i, 0, "b", 3)
            return
        for i in range(c.pw):
            tone = (3, 4, 3, 2, 1, 0)[min(5, i * 6 // c.pw)]
            for j in range(c.ph):
                c.px[j][i] = ("b", tone)
        c.each(lambda a, y: ("d", 0) if mouth < y < mouth + .6 else ("s", 3) if mouth - .3 < y <= mouth else None)
    return draw


b = S.box
S.helmet("p", "s")
# --- chest: keyboard under the reactor, pipes on both sides of it
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5, 17.4, -3), (10, 6.6, 6), ["p"])
b("chest", (-2.2, 18.4, -4.2), (4.4, 5, 1.4), ["p", on("front", bars((-1.9, 18.6, 23), (1.8, 18.6, 23), ink="b"))])
b("reactor", (-1.6, 19.2, -4.7), (3.2, 3.2, .8), ["b", reactor(0, 20.8, 1.6, 14, "b", heart=.36)])
for n, (x, lo, hi) in enumerate(((2.3, 17.2, 23.8), (3.15, 17.8, 23.2), (4, 18.4, 22.4))):
    b("chest", (x, lo, -4 + n * .12), (.8, hi - lo, 1.2), ["b", pipe(lo + 1.2)], pair=True)
b("chest", (-4.2, 15, -4), (8.4, 1.8, 1.8), ["s", on("front up", field(lambda x, y: ("d", 1) if abs((x + 40) % .9 - .45) < .1 else None)), on("up", field(lambda x, z: ("p", 1) if z > -3.3 and int((x + 40) / .9) % 3 else None))])
b("chest", (-3.8, 14.2, -3.6), (7.6, .9, 1.5), ["p"])
b("chest", (-3, 12.6, -3.2), (6, 1.8, 1), ["p", on("front", bars((-2, 12.8, 14), (-.8, 12.8, 13.6), (.9, 12.8, 14), (2.2, 12.8, 13.4)))])
b("chest", (3.3, 12.6, -2.6), (1.5, 4.8, 5.2), ["p", on("left right", bars((-1.6, 13, 17), (-.6, 13, 15.6), (.5, 13, 16.6), (1.7, 13, 14.8)))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["b"])
b("chest", (-3, 23.8, -2.5), (6, .7, 5.2), ["s"])
# --- back: the great case, pipes of different length standing in it
b("chest", (-4.6, 12.6, 2.7), (9.2, 3, 2.2), ["p", on("back", bars((-3.6, 13, 15.2), (-1.8, 13, 14.4), (1.7, 13, 15), (3.5, 13, 14.2), ink="b"))])
for n, (x, h) in enumerate(((-4.3, 11.5), (-3.05, 9.4), (-1.8, 13), (-.55, 14.8), (.7, 12.2), (1.95, 10), (3.2, 12.6))):
    b("chest", (x, 15.2, 3 + (n % 2) * .25), (1.1, h, 1.2), ["b", pipe(16.8 + n % 3 * .8)])
b("chest", (-4.7, 19.6, 2.8), (9.4, .9, 1.9), ["p"])
b("boosters", (1.6, 11, 2.8), (2, 1.8, 1.7), ["d", on("down", "g")], pair="same")
# --- shoulders: four pipes each, tallest outside
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20, -3), (5.2, 2.6, 6), ["p", on("left", bars((-2.2, 20.4, 22.2), (-.9, 20.4, 21.6), (.6, 20.4, 22.2), (2, 20.4, 21.4)))])
for n, (x, z, h) in enumerate(((7.7, -2.5, 4.4), (7.7, -.9, 5.6), (7.7, .7, 3.6), (6.1, -1.7, 3), (6.1, .2, 3.8))):
    b("arm", (x, 22.2, z), (1.3, h, 1.3), ["b", pipe(22.9)])
b("arm", (4.3, 22.5, -2.4), (1.8, 1.7, 4.8), ["p"])
b("arm", (4.2, 18.2, -2.5), (4.2, 2, 5), ["s", on("left front back", field(lambda a, y: ("d", 1) if abs((a + 40) % .9 - .45) < .1 else None))])
b("arm", (4, 13.8, -2.6), (4.5, 4.2, 5.2), ["p", on("left", bars((-1.8, 14.2, 17.6), (-.8, 14.2, 16), (.4, 14.2, 17), (1.6, 14.2, 15.4))), on("front", bars((5, 14.2, 17), (6, 14.2, 15.6), (7.4, 14.2, 17.4)))])
b("arm", (3.95, 17.6, -2.8), (4.8, .7, 5.6), ["b"])
b("hand", (3.8, 11.4, -2.4), (4.4, 2.5, 4.8), ["s", on("front left back", field(lambda a, y: ("p", 1) if y > 12.7 else ("d", 1) if abs((a + 40) % .9 - .45) < .1 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["b", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.2, 4.5, 5.4), ["p", on("front", bars((1, 7.8, 11.4), (2, 7.8, 9.8), (3.2, 7.8, 10.8))), on("left", bars((-1.8, 7.8, 10), (-.6, 7.8, 11.4), (.8, 7.8, 9.4), (1.9, 7.8, 10.8)))])
b("leg", (.7, 5.4, -3.2), (3, 2.2, 1.5), ["b"])
b("leg", (1, 8, 2.4), (2.4, 3, .8), ["s", on("back", field(lambda a, y: ("d", 1) if abs((a + 40) % .9 - .45) < .1 else None))])
b("boot", (.05, -.3, -2.6), (4.3, 5.2, 5.3), ["p", on("left", bars((-1.7, .4, 3), (-.5, .4, 3.8), (.7, .4, 2.4), (1.8, .4, 3.4)))])
b("boot", (.02, 4.3, -2.8), (4.45, .8, 5.7), ["b"])
b("boot", (.8, 1.2, -3.1), (2.8, 2.8, .8), ["p", on("front", bars((1.4, 1.4, 3.6), (2.6, 1.4, 2.8), ink="b"))])
b("boot", (.3, -.4, -4.6), (3.8, 1.5, 2.3), ["s", on("up front", field(lambda a, y: ("d", 1) if abs((a + 40) % .9 - .45) < .1 else None))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.6, 11, 3.6))])
