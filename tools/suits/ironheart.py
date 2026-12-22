import math

from suitkit import Suit, field, on, reactor

S = Suit("ironheart", 'Ironheart "Officina"', 'Ironheart "Workshop"', dict(p="#3f618f", s="#a9adaf", y="#f2be2a", d="#262a31", g="#ffd7ea"), metal=("s", "d"))


def denim(c):
    """Diagonal twill, a little faded in the middle."""
    for j in range(c.ph):
        for i in range(c.pw):
            if (i + j) % 3 == 0 and (i * 5 + j * 3) % 7 < 4:
                c.px[j][i] = ("p", max(0, c.px[j][i][1] - 1)) if c.px[j][i][0] == "p" else c.px[j][i]


def patch(x0, y0, w, h, ink="s"):
    """Riveted or sewn patch, slightly crooked, with its stitches outside."""
    def draw(a, b):
        x, y = a - x0 + (b - y0) * .12, b - y0 - (a - x0) * .12
        dx, dy = abs(x) - w / 2, abs(y) - h / 2
        if dx < 0 and dy < 0:
            return ("d", 1) if max(dx, dy) > -.13 and (x + y) % .8 < .3 else (ink, 3 if y > 0 else 2)
        return ("y", 3) if max(dx, dy) < .3 and ((x + y) * 1.4) % 1 < .45 and max(dx, dy) > .1 else None
    return field(draw)


def tape(x0, y0, x1, y1, ink="y", wide=.38):
    """Strip of tape with torn ends."""
    n = math.hypot(x1 - x0, y1 - y0)

    def draw(a, b):
        t = ((a - x0) * (x1 - x0) + (b - y0) * (y1 - y0)) / n
        s = ((a - x0) * (y1 - y0) - (b - y0) * (x1 - x0)) / n
        if abs(s) > wide or not (.2 * ((s * 5) % 1) < t < n - .2 * ((s * 7) % 1)):
            return None
        return (ink, 1 if s > wide - .15 else 3)
    return field(draw)


b = S.box
S.helmet("p", "s")
# welding visor pushed up on the head
b("helmet", (-4.6, 32.6, -5), (9.2, 1.6, 4.2), ["y"], rot=(-9, 0, 0))
b("helmet", (-3.2, 33.6, -4.6), (6.4, .8, 2), ["d"], rot=(-9, 0, 0), pivot=(0, 33.4, -2.9))
b("helmet", (5.4, 31, -2.4), (.6, 2.4, 1.6), ["s"], pair=True)
# --- chest: no two plates from the same machine
b("chest", (-4.2, 11.6, -2.4), (8.4, 12.6, 4.8), ["d"])
b("chest", (-4.7, 17.6, -2.8), (9.4, 6.4, 5.6), ["p", denim])
b("chest", (-4.6, 18.2, -3.9), (4.2, 5.4, 1.2), ["p", denim, on("front", patch(-3, 22, 1.7, 1.5)), on("front", tape(-4.4, 19.6, -2.4, 18.6))])
b("chest", (.6, 18.8, -3.7), (4.1, 4.8, 1), ["s", on("front", field(lambda x, y: ("d", 1) if min(math.hypot(x - 1.3, y - 23), math.hypot(x - 4.1, y - 23), math.hypot(x - 4.1, y - 19.4)) < .22 else None)), on("front", tape(2.4, 19, 4.4, 21))])
b("chest", (-2, 18.8, -4.5), (4, 4, .9), ["s"])
b("reactor", (-1.6, 19.2, -4.9), (3.2, 3.2, .7), ["d", reactor(0, 20.8, 1.6, 5, "y", lambda x, y: math.hypot(x, y) if y < 0 else max(math.hypot(x, y), abs(x) * .6 + y * .9), heart=.55)])
b("chest", (-3.4, 14.8, -3.3), (6.4, 2.4, .9), ["y", on("front", field(lambda x, y: ("d", 1) if abs(x - 1.6) < .12 else None))])
b("chest", (-3, 12.7, -3.1), (6.2, 1.9, .8), ["p", denim, on("front", patch(1.4, 13.7, 1.4, 1.1, "y"))])
b("chest", (3.3, 12.6, -2.6), (1.4, 4.9, 5.2), ["p", denim, on("left right", patch(.4, 15, 2, 1.8))], pair=True)
# tool belt
b("chest", (-4.7, 11.2, -3), (9.4, 1.5, 6), ["y", on("front back", field(lambda x, y: ("d", 1) if abs(abs(x) - 3) < .14 else None))])
b("chest", (-1, 11, -3.4), (2, 1.9, .8), ["s"])
b("chest", (2.4, 9.6, -3.7), (1.9, 2.2, 1), ["p", denim])
b("chest", (2.7, 11.2, -3.6), (.5, 2.4, .5), ["s"])
b("chest", (3.5, 11.2, -3.6), (.5, 1.8, .5), ["y"])
b("chest", (4.6, 7.6, -.8), (.6, 4.4, .8), ["s"])
b("chest", (4.45, 6.6, -1.2), (.9, 1.4, 1.6), ["s"])
b("chest", (-5.2, 8.4, -.6), (.6, 3.4, .7), ["d"])
b("chest", (-5.4, 7.2, -1.4), (1, 1.4, 2.4), ["s"])
b("chest", (-2.8, 23.8, -2.4), (5.6, .7, 4.8), ["s"])
# --- back: a turbine, a canister, a coil of cable: whatever was in the garage
b("chest", (-3.8, 14, 2.6), (7.6, 9, 1), ["p", denim, on("back", tape(-3.4, 22.4, -.8, 21)), on("back", patch(-2.4, 15.6, 1.8, 1.6, "y"))])
b("chest", (.6, 17.4, 3.4), (3.6, 5, 2.6), ["s", on("back", field(lambda x, y: ("d", 1) if math.hypot(x - 2.4, y - 19.9) < 1.3 and (math.atan2(y - 19.9, x - 2.4) * 6 / math.tau) % 1 < .5 else ("y", 3) if abs(math.hypot(x - 2.4, y - 19.9) - 1.5) < .16 else None))])
b("chest", (-3.6, 16.8, 3.4), (2.6, 5.8, 2.2), ["y", on("back", field(lambda x, y: ("d", 1) if abs(y - 18) < .3 or abs(y - 21.4) < .2 else None))])
b("chest", (-2.8, 22.5, 3.9), (1, 1.2, 1), ["d"])
b("chest", (-1, 20.6, 3.8), (1.8, .8, .8), ["d"])
b("chest", (2.6, 22.2, 4), (.6, 4.6, .6), ["d"], rot=(0, 0, -14))
b("chest", (2.2, 26.6, 3.8), (1, 1, 1), ["y"], rot=(0, 0, -14), pivot=(2.9, 24.5, 4.3))
b("boosters", (1.4, 11.8, 2.6), (2, 2.3, 1.7), ["s", on("down", "g")], pair="same")
# --- arms: left big and grey, right denim with a yellow cap
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.2, -3), (5.2, 3.9, 6), ["s", on("left", tape(-2.6, 23.4, 1.2, 20.8)), on("left", field(lambda z, y: ("d", 1) if min(math.hypot(abs(z) - 2.4, y - 20.8), math.hypot(abs(z) - 2.4, y - 23.5)) < .24 else None))], side="l")
b("arm", (4.4, 24, -2), (3.8, .9, 4), ["y"], side="l")
b("arm", (4, 20.9, -2.5), (4.4, 3.1, 5), ["p", denim, on("left", patch(0, 22.4, 2.2, 1.6, "y"))], side="r")
b("arm", (5, 23.9, -1.6), (2.8, 1.6, 3.2), ["y"], side="r")
b("arm", (4.2, 18.2, -2.4), (4.1, 2.3, 4.8), ["p", denim])
b("arm", (4, 13.8, -2.5), (4.4, 4.2, 5), ["p", denim, on("left front", patch(1.2, 16, 1.8, 1.8))], side="l")
b("arm", (4, 13.8, -2.8), (4.7, 4.4, 5.6), ["s", on("left", tape(-2.4, 14.4, 2.4, 17.4))], side="r")
b("arm", (8.3, 14.4, -2.8), (.9, 1, 5), ["y"], side="l")
b("arm", (8.6, 14, .4), (.8, 3.8, 1), ["d"], side="r")
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["y", on("front left back", field(lambda a, y: ("d", 1) if y > 13.1 else None))], side="r")
b("hand", (3.8, 11.4, -2.3), (4.3, 2.5, 4.6), ["d", on("front left back", field(lambda a, y: ("s", 2) if y < 12.3 else None))], side="l")
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.2, -2.6), (4, 4.7, 5.2), ["p", denim, on("front", patch(2.2, 9.2, 1.9, 1.7))], side="l")
b("leg", (.2, 7.2, -2.6), (4, 4.7, 5.2), ["p", denim, on("front", tape(-3.8, 8, -.8, 10.4)), on("left", patch(0, 9.6, 1.8, 1.6, "y"))], side="r")
b("leg", (.7, 5.2, -3.1), (2.9, 2.2, 1.3), ["y"], side="l")
b("leg", (.9, 5.4, -2.9), (2.5, 1.9, 1.1), ["s"], side="r")
b("leg", (4, 7.4, -1.2), (.9, 3, 2.4), ["s"], side="r")
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["s", on("left", tape(-1.6, 1, 1.8, 3.4))], side="l")
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", denim, on("left", patch(0, 2.2, 1.8, 1.8))], side="r")
b("boot", (.05, 4.2, -2.7), (4.3, .8, 5.4), ["d"])
b("boot", (.4, -.4, -4.6), (3.5, 1.7, 2.3), ["y"])
b("boot", (1.1, .6, 2.3), (2, 2.6, .9), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -5), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 11.8, 3.4))])
