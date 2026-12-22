from suitkit import Suit, field, on, reactor

S = Suit("mark_9", 'Mark IX "Rondine"', 'Mark IX "Swallow"', dict(p="#2350b8", w="#eef2f8", d="#17203a", g="#9fe4ff"), metal=("d",))


def vee(x0, *heights, open=.8, thick=.16):
    """Thin V: two strokes that meet on x0."""
    def ink(a, y):
        for h in heights:
            if abs(y - h - abs(a - x0) * open) < thick:
                return "w", 3
        return None
    return field(ink)


def tip(c):
    """White outer edge of a feather, as wide as two pixels."""
    if c.face in ("front", "back", "up"):
        for j in range(c.h):
            c.set(c.w - 1 if c.face != "back" else 0, j, "w", 3)


b = S.box
S.helmet("p", "w")
# --- chest: a white throat between two blue wings of plate
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 18.2, -2.9), (9.6, 5.8, 5.6), ["p"])
b("chest", (.2, 17.6, -3.9), (4.5, 6, 1.3), ["p", on("front", vee(0, 16.4, open=1.1))], rot=(0, -14, 0), pivot=(.2, 20, -3.9), pair=True)
b("chest", (-1.9, 18.9, -4.5), (3.8, 4, .9), ["w"])
b("chest", (-1.2, 17.2, -4.3), (2.4, 2, .8), ["w"])
b("reactor", (-1.4, 19.4, -4.8), (2.8, 2.8, .6), ["w", reactor(0, 20.8, 1.4, 10, "p")])
b("chest", (-2.8, 12.9, -3.1), (5.6, 4, .8), ["p", vee(0, 13.2, 14.6, open=.7)])
b("chest", (2.9, 12.8, -2.6), (1.7, 5, 5.2), ["w", on("left", field(lambda z, y: ("p", 2) if y > 15.6 + z * .5 else None))], rot=(0, 0, -4), pair=True)
b("chest", (-4.4, 11.3, -2.7), (8.8, 1.2, 5.4), ["p", vee(0, 11.4, open=.35)])
b("chest", (-2.8, 23.8, -2.4), (5.6, .7, 4.8), ["w"])
# --- back: short wings folded at the shoulder blades and a forked tail
b("chest", (-1.1, 13, 2.3), (2.2, 10.6, 1.3), ["p", on("back", vee(0, 14, 16.4, 18.8, 21.2, open=.7))])
b("chest", (1.1, 18, 2.6), (3.4, 5.2, .9), ["p"], pair=True)
for n, (l, y, a) in enumerate(((9.4, 21.4, 26), (8, 20.2, 12), (6.2, 19, -2))):
    b("chest", (1.8, y, 3.5 - n * .1 + .5), (l, 2, .5), ["p" if n != 1 else "w", tip], rot=(0, -24, a), pivot=(1.8, y + 1, 4), pair=True)
b("chest", (1.2, 18.4, 3.3), (1.6, 4.6, 1.3), ["d"], pair=True)
b("chest", (.4, 4, 3.4), (1.7, 9, .5), ["p", on("back", field(lambda x, y: ("w", 3) if y < 6 or abs(x) > 1.75 else None))], rot=(-20, 0, 13), pivot=(.8, 12.8, 3), pair=True)
b("chest", (-1.6, 11.4, 2.5), (3.2, 2.2, 1.2), ["w"])
b("boosters", (1.5, 15, 2.5), (1.8, 2.6, 1.4), ["d", on("down back", "g")], pair="same")
# --- arms: slim, one feather that leaves the forearm
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.8, -2.7), (4.6, 3.3, 5.4), ["p", on("left", vee(0, 21.2, open=.8)), on("front", vee(6.3, 21.4, open=.7))])
b("arm", (4.2, 23.7, -2.3), (4.2, .9, 4.6), ["w"], rot=(0, 0, -9))
b("arm", (8.2, 19.2, -2), (.6, 4.6, 4), ["p", on("left", field(lambda z, y: ("w", 3) if y < 20 else None))], rot=(0, 0, 9))
b("arm", (4.2, 18.6, -2.4), (4.1, 1.7, 4.8), ["w"])
b("arm", (4, 13.8, -2.5), (4.4, 4.2, 5), ["p", on("left back", vee(0, 14.4, 15.8, open=.6)), on("front", vee(6.2, 14.6, open=.7))])
b("arm", (8.2, 14.4, -1.8), (.5, 2.6, 7), ["w", on("left right", field(lambda z, y: ("p", 2) if z < 2.6 else None))], rot=(14, 14, 0), pivot=(8.2, 15.6, 0))
b("hand", (3.8, 11.4, -2.3), (4.4, 2.6, 4.6), ["w", on("front left back", field(lambda a, y: ("d", 1) if y > 13.3 else None))])
b("hand", (5.1, 11, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: white below the knee like a bird in socks
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("front back", vee(2.2, 8.2, 9.8, open=.6)), on("left", vee(0, 8.4, open=.7))])
b("leg", (.8, 5.6, -3), (2.7, 2, 1.2), ["w"])
b("leg", (4.1, 8, -1.2), (.5, 3, 3.4), ["w"], rot=(12, 0, 0))
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["w", on("left front back", field(lambda a, y: ("p", 2) if y > 3.4 + abs(a - 2) * .35 else None))])
b("boot", (.9, 1, -3), (2.4, 3.4, .8), ["p", vee(2.1, 1.4, open=.7)])
b("boot", (.5, -.4, -4.7), (3.2, 1.3, 2.5), ["p"])
b("boot", (3.9, 2, -.4), (.5, 1.6, 4.4), ["p", on("left right", field(lambda z, y: ("w", 3) if z > 3 else None))], rot=(24, 12, 0))
b("boot", (1.4, 1, 2.3), (1.5, 3, .8), ["p"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.8, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 15, 3.3))])
