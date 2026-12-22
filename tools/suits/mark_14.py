from suitkit import Suit, field, on, reactor

S = Suit("mark_14", 'Mark XIV "Corallo"', 'Mark XIV "Coral"', dict(p="#e2685a", o="#e8dcc6", s="#1d5560", d="#173038", g="#8ff5e6"))


def pores(seed, thick=9):
    """Pores of different width, crowded in some places and missing in others."""
    spots = []
    v = seed
    for _ in range(26):
        v = (v * 73 + 41) % 997
        spots.append((v % 97 / 97, (v * 31) % 89 / 89, .16 + (v % 5) * .09))

    def paint(c):
        if c.face == "down":
            return
        for u, w, r in spots[:max(1, c.w * c.h // thick)]:
            x, y = u * (c.w - 1), w * (c.h - 1)
            c.set(round(x), round(y), "p" if r > .3 else "s", 0 if r > .3 else 1)
            if r > .4 and round(y) + 1 < c.h:
                c.set(round(x), round(y) + 1, "o", 3)
    return paint


def grown(seed, ink="o", deep=2):
    """Irregular edge that grows upwards from the bottom of the plate."""
    def paint(c):
        if c.face in ("up", "down"):
            return
        for i in range(c.w):
            n = 1 + (i * 7 + seed * 5 + (i // 3) * seed) % 5 * deep // 4
            for j in range(min(n, c.h)):
                c.set(i, c.h - 1 - j, ink, 3 if j < n - 1 else 4)
    return paint


b = S.box
S.helmet("p", "o")
# --- chest: left side whole, right side still growing back
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.8, 17.4, -2.9), (9.6, 6.6, 5.7), ["s", on("back", pores(5))])
b("chest", (.2, 17.8, -4), (4.7, 5.9, 1.5), ["p", pores(3), grown(2)], rot=(0, -9, 0))
b("chest", (2.4, 16.4, -4.2), (2.3, 2.6, 1.2), ["p", grown(4)])
b("chest", (-4.7, 20.6, -3.9), (4.2, 3.2, 1.2), ["p", pores(11), grown(3)], rot=(0, 8, 0))
b("chest", (-4.5, 18.7, -3.7), (2.6, 2.4, .9), ["o", pores(23)], rot=(0, 0, 9))
b("chest", (-2.3, 17.4, -3.6), (1.2, 1.7, .8), ["o"], rot=(0, 0, -14))
b("reactor", (-1.8, 18.8, -4.7), (3.5, 3.5, .8), ["o", reactor(0, 20.5, 1.7, 7, "p")])
b("chest", (-1.9, 22, -5), (2.2, .8, .8), ["p"], rot=(0, 0, 12))
b("chest", (1, 18, -5), (1.6, 1, .8), ["p"], rot=(0, 0, 30))
b("chest", (-.4, 14.8, -3.4), (3.8, 2.2, 1), ["p", grown(7)])
b("chest", (-3.4, 15.4, -3.3), (2.8, 1.8, .9), ["o", pores(8)])
b("chest", (-3.2, 13, -3.2), (3.9, 2.2, .9), ["p", grown(5)])
b("chest", (.9, 12.9, -3.1), (2.4, 1.7, .8), ["s"])
b("chest", (3.3, 12.6, -2.5), (1.5, 4.4, 5.1), ["p", pores(14), grown(6)])
b("chest", (-4.7, 12.6, -2.5), (1.3, 3, 5), ["s", grown(9, "p")])
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["s", on("front left right", grown(3, "p", 1))])
b("chest", (-2.8, 23.8, -2.4), (5.6, .7, 4.8), ["o"])
# --- back: a reef that branches out to the left
b("chest", (-3, 14, 2.6), (6.2, 8.8, 1.3), ["p", pores(17, 7), grown(4)])
b("chest", (.4, 17.4, 3.6), (3, 4.6, 1.3), ["p", pores(29)], rot=(0, 0, -12))
for at, size, rot, ink in (((1.4, 20.4, 4), (1.4, 5.8, 1.3), (12, 0, -20), "p"), ((3.6, 24.2, 4.8), (1.1, 3.8, 1.1), (16, 0, 8), "p"), ((3.7, 23.4, 4.9), (.9, 3, .9), (10, 0, -58), "o"),
                          ((-1.6, 19.6, 3.8), (1.2, 4.4, 1.2), (14, 0, 16), "p"), ((-3.1, 22.8, 4.6), (.9, 2.6, .9), (14, 0, -8), "o"), ((-2.6, 15, 3.6), (1.8, 2.6, 1), (0, 0, 20), "o")):
    b("chest", at, size, [ink, pores(int(at[1] * 3), 8)], rot=rot, pivot=(at[0] + size[0] / 2, at[1], at[2] + size[2] / 2))
b("boosters", (1.4, 12.2, 2.4), (1.9, 2.2, 1.6), ["s", on("down", "g")], pair="same")
# --- arms: a tall growth on the left shoulder, a thin young plate on the right
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.2, -3.1), (5.6, 4, 6.2), ["p", pores(31), grown(3)], side="l")
b("arm", (5, 23.8, -2.4), (4, 1.8, 4.4), ["p", pores(37, 7)], side="l")
b("arm", (7.2, 25, -1.6), (1.3, 3, 1.3), ["p"], rot=(0, 0, -16), side="l")
b("arm", (6.6, 25.2, .8), (1, 2, 1), ["o"], rot=(-14, 0, 6), side="l")
b("arm", (9.3, 20.6, -1.4), (.8, 2.2, 2.4), ["o", pores(41)], side="l")
b("arm", (4, 21.6, -2.6), (4.6, 2.6, 5.2), ["o", pores(43), grown(5, "p")], side="r")
b("arm", (8.4, 20.2, -1.8), (.7, 3, 2.6), ["p"], rot=(12, 0, 0), side="r")
b("arm", (4.2, 18.4, -2.5), (4.2, 1.8, 5), ["s", grown(2, "p", 1)])
b("arm", (4, 13.7, -2.8), (4.9, 4.4, 5.6), ["p", pores(47), grown(6)], side="l")
b("arm", (8.7, 14.2, -.8), (.8, 2.6, 2.4), ["o"], rot=(-14, 0, 0), side="l")
b("arm", (4, 13.8, -2.5), (4.4, 3.4, 5), ["s", grown(8, "p", 3)], side="r")
b("arm", (4.8, 14.2, -3), (2.4, 2, .8), ["o", pores(53)], rot=(0, 0, 10), side="r")
b("hand", (3.8, 11.3, -2.4), (4.4, 2.5, 4.8), ["s", on("front left back", grown(4, "p", 1))])
b("hand", (5.1, 10.9, -1.1), (2.2, .6, 2.2), ["o", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.3, 4.5, 5.4), ["p", pores(59), grown(5)], side="l")
b("leg", (.15, 8.4, -2.6), (4.2, 3.5, 5.2), ["o", pores(61), grown(3, "p")], side="r")
b("leg", (4.2, 8, -1.8), (.7, 3, 2.4), ["o"], rot=(12, 0, 0), side="l")
b("leg", (.7, 5.4, -3.1), (3, 2.2, 1.4), ["o", pores(67)], side="l")
b("leg", (.9, 5.6, -3), (2.6, 1.8, 1.2), ["p"], side="r")
b("boot", (.05, -.3, -2.6), (4.3, 5.3, 5.3), ["p", pores(71), grown(4)], side="r")
b("boot", (.05, -.3, -2.6), (4.3, 3.8, 5.3), ["p", pores(73), grown(7)], side="l")
b("boot", (.3, 3.2, -2.3), (3.8, 2, 4.6), ["s"], side="l")
b("boot", (.3, -.4, -4.5), (3.8, 1.7, 2.2), ["o", on("up", pores(79))])
b("boot", (1, 1.4, 2.4), (2.2, 2.2, .9), ["o"], rot=(0, 0, 10))
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.5, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 12.2, 3.2))])
