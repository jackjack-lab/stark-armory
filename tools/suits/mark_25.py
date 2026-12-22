from suitkit import Suit, field, on, reactor

S = Suit("mark_25", 'Mark XXV "Maglio"', 'Mark XXV "Sledge"', dict(p="#a5432c", s="#9d9b95", b="#d6cdbb", d="#2c2826", g="#ffcf87"), metal=("d", "b"))


def band(*spans, ink="s", tone=2):
    """Broad painted bands with a worn lower edge."""
    def draw(a, y):
        for lo, hi in spans:
            if lo < y < hi:
                worn = (int(a * 2 + 60) * 13 % 7 < 2) and y < lo + .5
                return None if worn else (ink, tone + (1 if y > hi - .25 else 0))
        return None
    return on("front back left right", field(draw))


def rod(c):
    """Polished piston rod."""
    c.fill("b")
    if c.face not in ("up", "down"):
        for i in range(c.pw):
            t = (4, 3, 2, 1)[min(3, i * 4 // c.pw)]
            for j in range(c.ph):
                c.px[j][i] = ("b", t)


b = S.box
S.helmet("p", "s")
# --- chest: a machine frame
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5.3, 17.6, -3.3), (10.6, 6.4, 6.7), ["p", band((18.4, 20))])
b("chest", (-4.8, 18, -4.6), (9.6, 5.4, 1.6), ["p", band((18.6, 20.2))])
b("chest", (-2.3, 18.6, -5.2), (4.6, 4.2, .8), ["s"])
b("reactor", (-1.8, 18.9, -5.5), (3.6, 3.6, .6), ["d", reactor(0, 20.7, 1.8, 4, "b", heart=.5)])
b("chest", (2.8, 21.6, -5.1), (1.6, 1.4, .8), ["b"], pair=True)
b("chest", (-3.6, 14.6, -3.8), (7.2, 2.6, 1.5), ["s"])
b("chest", (-2.8, 12.6, -3.5), (5.6, 2, 1.2), ["p", band((12.8, 13.5))])
b("chest", (3.7, 12.8, -2), (1, 5, 1), [rod], pair=True)
b("chest", (3.4, 12.4, -2.4), (1.6, 2.2, 1.8), ["d"], pair=True)
b("chest", (3.4, 13, -.2), (1.4, 4.4, 2.8), ["p"], pair=True)
b("chest", (-4.8, 11.2, -3), (9.6, 1.4, 6), ["s", on("front", field(lambda x, y: ("d", 1) if abs(x) % 2.4 < .3 else None))])
b("chest", (-3.2, 23.6, -2.8), (6.4, 1.2, 5.6), ["s"])
# --- back: counterweight
b("chest", (-4.2, 15, 3), (8.4, 7.6, 2.4), ["s", on("back", field(lambda x, y: ("p", 2) if abs(y - 18.8) < 1 else None))])
b("chest", (-2.4, 13.6, 4.6), (4.8, 10, 1.4), ["p", band((18.2, 19.8), ink="b")])
b("chest", (2.8, 22.2, 3.4), (1.2, 2.2, 1.2), ["d"], pair=True)
b("boosters", (1.4, 12.2, 2.8), (2.2, 2.6, 1.9), ["d", on("down", "g")], pair="same")
# --- arms: hammers
b("arm", (3.9, 13.6, -2.4), (4.5, 10.6, 4.8), ["d"])
b("arm", (4, 20.2, -3.4), (5.8, 4.2, 6.8), ["p", band((20.6, 22.2))])
b("arm", (4.6, 24.3, -2.6), (4.6, .9, 5.2), ["s"])
b("arm", (9.6, 21, -1.8), (.8, 2.4, 3.6), ["s"])
b("arm", (4.4, 17.8, -2.6), (4.2, 2.6, 5.2), ["s"])
# pistons from the elbow to the shoulder, in front of and behind the arm
b("arm", (5.6, 15.4, 3), (1.4, 6.4, 1.2), [rod], rot=(-7, 0, 0))
b("arm", (5.2, 14, 2.8), (2.2, 3.2, 2), ["d"], rot=(-7, 0, 0))
b("arm", (5.1, 20.4, 3.1), (2.4, 2, 1.7), ["d"])
b("arm", (8.7, 15.6, -.7), (1.2, 4.8, 1.4), [rod])
b("arm", (8.5, 14, -1.1), (1.7, 2.8, 2.2), ["d"])
b("arm", (3.95, 14, -3), (4.9, 3.6, 6), ["p", band((14.4, 15.8))])
b("hand", (3.7, 9.8, -4), (5.6, 4.4, 3.2), ["s", on("front", field(lambda x, y: ("p", 2) if 11.3 < y < 12.6 else None))])
b("hand", (4, 10.2, -.9), (5, 3.8, 1.8), ["d"])
b("hand", (3.7, 9.8, .8), (5.6, 4.4, 2.8), ["s", on("back", field(lambda x, y: ("p", 2) if 11.3 < y < 12.6 else None))])
b("hand", (4.3, 10.4, -4.5), (4.4, 3.2, .7), ["b"])
b("hand", (5.5, 9.6, -.9), (2, .7, 1.8), ["d", on("down", "g")])
# --- legs: stanchions
b("leg", (.02, 4.6, -2.4), (4.3, 7.6, 4.8), ["d"])
b("leg", (.1, 7.4, -3), (4.8, 4.4, 6), ["p", band((7.8, 9.2))])
b("leg", (4.8, 6.4, -.6), (1, 5, 1.2), [rod])
b("leg", (4.4, 5.4, -1.1), (1.5, 1.8, 2.2), ["d"])
b("leg", (.6, 5, -3.5), (3.4, 2.6, 1.6), ["s"])
b("leg", (1.1, 8, 2.8), (2.4, 2.8, .8), ["s"])
b("boot", (.05, -.3, -2.9), (4.9, 5.2, 5.8), ["p", band((1.6, 3))])
b("boot", (.02, 4.4, -3.1), (5, .9, 6.2), ["s"])
b("boot", (.1, -.4, -5), (4.7, 2.6, 2.4), ["s", on("front", field(lambda x, y: ("b", 3) if y > 1.7 else None))])
b("boot", (4.8, 0, -2), (.8, 2.6, 4), ["d"])
b("boot", (1, .4, 2.7), (2.6, 3, 1), ["s"])
b("boot", (1.1, -.6, -1.4), (2.4, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.5, 9.6, 0), core=(0, 20.7, -5.6), thrust=[("boot", (2.3, -.6, 0)), ("chest", (2.5, 12.2, 3.7))])
