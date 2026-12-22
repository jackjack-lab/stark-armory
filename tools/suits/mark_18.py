from suitkit import Suit, field, on, reactor

S = Suit("mark_18", 'Mark XVIII "Cappotto"', 'Mark XVIII "Greatcoat"', dict(p="#5f4430", s="#1f1c1d", b="#c9a04a", d="#141213", g="#ffd98a"), metal=("b",))


def pinstripe(step=1.25, skip=0):
    """Vertical pinstripe; every third one is brass, some areas stay plain."""
    def ink(a, y):
        n = round(a / step)
        if abs(a - n * step) > .13 or skip and n % skip == 0:
            return None
        return ("b", 2) if n % 3 == 0 else ("p", 4)
    return on("front back left right", field(ink))


def lining(c):
    """Black hem and brass thread at the bottom of the coat."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "s", 1)
            c.set(i, c.h - 2, "b", 2)


def button(*spots):
    def ink(x, y):
        for bx, by in spots:
            d = (abs(x) - bx) ** 2 + (y - by) ** 2
            if d < .2:
                return "b", 4 if d < .06 else 3
            if d < .36:
                return "d", 0
        return None
    return on("front", field(ink))


b = S.box
S.helmet("p", "b")
# --- chest: a double-breasted coat open on the armour
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17, -2.9), (9.6, 7, 5.7), ["s"])
b("chest", (1.7, 11.8, -3.6), (3.2, 12, 1.5), ["p", pinstripe(), button((2.3, 18), (2.3, 15.8), (2.3, 13.6))], rot=(0, -8, 0), pivot=(3, 18, -3), pair=True)
b("chest", (1.2, 18.6, -4.2), (1.7, 5.2, .8), ["s", on("front", field(lambda x, y: ("b", 2) if abs(x) < 1.45 else None))], rot=(0, -6, -14), pivot=(1.6, 21, -4), pair=True)
b("reactor", (-1.5, 19, -3.8), (3, 3, .8), ["s", reactor(0, 20.5, 1.5, 8, "b")])
for y in (16.9, 15.3, 13.7):
    b("chest", (-1.8, y, -3.3), (3.6, 1.3, .8), ["s", on("front", field(lambda x, y: ("b", 2) if abs(x) < .18 else None))])
b("chest", (-4.8, 11.9, -3.95), (9.6, 1.1, 1), ["s", on("front", field(lambda x, y: ("b", 3) if .5 < abs(x) < 1.1 or abs(x) < 1.1 and abs(y - 12.45) > .35 else None))])
# high collar, open in front and lower than the shoulders of the head
b("chest", (-5.2, 22.6, 3.2), (10.4, 5, 1.4), ["p", pinstripe(1.6, 2)], rot=(-6, 0, 0))
b("chest", (4.95, 22.4, -2.6), (1, 2.3, 6.4), ["p", on("left", field(lambda z, y: ("b", 2) if y > 24.3 else None))], pair=True)
b("chest", (-4.9, 22.4, 2.9), (9.8, 1.2, 1.4), ["s"])
# --- long skirts that hide the weapons; split in two, each half follows its leg
b("chest", (-4.9, 12, 2.7), (9.8, 11, 1), ["p", pinstripe(1.6), on("back", field(lambda x, y: ("s", 1) if abs(x) < .16 and y < 19 else None))])
b("chest", (-2.6, 17.6, 3.6), (5.2, 1.2, .6), ["s", on("back", field(lambda x, y: ("b", 4) if (abs(x) - 2) ** 2 + (y - 18.2) ** 2 < .12 else None))])
b("leg", (.15, 6.8, 3), (4.3, 5.6, .7), ["p", pinstripe(), lining], rot=(-9, 0, 2), pivot=(2.2, 12.4, 3.2))
b("leg", (.3, 1.6, 2.9), (4.5, 5.4, .6), ["p", pinstripe(), lining], rot=(-13, 0, 3), pivot=(2.2, 12.4, 3.2))
b("leg", (4.3, 4.4, .2), (.6, 6.4, 3.2), ["p", pinstripe(), lining], rot=(0, 0, 9), pivot=(4.5, 11, 0))
b("chest", (4.3, 6.6, -1.8), (.7, 5.8, 4.2), ["p", pinstripe(), lining], rot=(0, 0, 13), pivot=(4.5, 12.2, 0), pair="same")
b("boosters", (1.7, 13.2, 3.5), (1.6, 2.2, 1.1), ["s", on("down", "g")], pair="same")
# --- arms: epaulettes and wide cuffs
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 17.6, -2.6), (4.5, 6.5, 5.2), ["p", pinstripe(1.25, 2)])
b("arm", (4.2, 23.9, -2.3), (4.9, .8, 4.6), ["s", on("up left", field(lambda a, b: ("b", 3) if abs(b) > 1.9 and a > 4 else None))])
b("arm", (8.4, 22.2, -2.4), (1, 2, 4.8), ["b", on("left front back", field(lambda a, y: ("s", 1) if y < 23.5 and int(a * 4 + 40) % 2 else None))])
b("arm", (4.8, 18.4, -3), (2.8, 1.2, .8), ["s"])
b("arm", (4, 14, -2.5), (4.3, 3.8, 5), ["s"])
b("arm", (3.9, 13.4, -3), (5, 3, 6), ["p", on("left front back", field(lambda a, y: ("b", 2) if abs(y - 16) < .14 else None)), on("left", field(lambda z, y: ("b", 4) if (abs(z) - 1.2) ** 2 + (y - 14.8) ** 2 < .14 else None))])
b("hand", (3.8, 11.2, -2.3), (4.3, 2.5, 4.6), ["s", on("front left", field(lambda a, y: ("b", 2) if y > 13.2 else -2 if (a + 9) % 1.2 < .2 else None))])
b("hand", (5.1, 10.8, -1.1), (2.2, .6, 2.2), ["b", on("down", "g")])
# --- legs: black, tall boots with brass buckles
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.2, -2.5), (3.8, 4.4, 4.9), ["s", on("left", field(lambda z, y: ("b", 2) if abs(z) < .15 else None))])
b("leg", (.4, 8.6, -3), (3.3, 2.6, .8), ["s"])
b("leg", (.8, 5.4, -2.9), (2.6, 2, 1.2), ["b", on("front", field(lambda x, y: ("s", 1) if abs(x - 2.1) < .4 and abs(y - 6.4) < .4 else None))])
b("boot", (.1, -.3, -2.5), (4.1, 5.6, 5), ["s"])
b("boot", (.05, 4.4, -2.8), (4.3, 1.1, 5.6), ["p", on("front left back", field(lambda a, y: ("b", 2) if y < 4.7 else None))])
for y in (1.2, 2.8):
    b("boot", (.02, y, -2.75), (4.35, .7, 5.4), ["p", on("left", field(lambda z, y: ("b", 4) if abs(z + .6) < .6 else None))])
b("boot", (.4, -.4, -4.5), (3.4, 1.6, 2.3), ["s", on("front", field(lambda x, y: ("b", 3) if y > .7 else None))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.8, 0), core=(0, 20.5, -3.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.5, 13.2, 4))])
