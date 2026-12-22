"""Model Prime (model 51): thin hexagonal scales that slide over each other; gold fills the hollows between red muscles."""
from suitkit import Suit, field, on, plates, reactor

S = Suit("model_prime", 'Model Prime "Tangram"', 'Model Prime "Tangram"', dict(p="#b3241f", s="#e0b04a", l="#8d1a18", d="#2a1a18", g="#eefcff"), metal=("p", "s"), nano=True)
b = S.box
S.helmet("p", "s")
frame = lambda x, y: max(abs(y) * .95, abs(x) * 1.25 - y * .35)


def scales(size=1.5, faces="front back left right"):
    """Honeycomb of pointed scales: only the joint is drawn."""
    size *= 1.35

    def draw(a, y):
        w, h = size, size * .866
        near = []
        for row in (int((y + 60) / h), int((y + 60) / h) + 1):
            for col in (int((a + 60) / w) - 1, int((a + 60) / w), int((a + 60) / w) + 1, int((a + 60) / w) + 2):
                cx, cy = (col + (row % 2) * .5) * w - 60, row * h - 60
                near.append((((a - cx) ** 2 + (y - cy) ** 2) ** .5, col, row))
        near.sort()
        return -1 if near[1][0] - near[0][0] < .28 else None
    return on(faces, field(draw))


b("chest", (-4, 11.8, -2.3), (8, 12.2, 4.6), ["d"])
b("chest", (-4.5, 18.8, -2.8), (9, 4.9, 5.6), ["p", scales()])
b("chest", (.02, 18.4, -3.9), (4, 4.5, 1.4), ["p", scales(1.6), plates("front", ("s", 2, [(2.6, 22.9), (4, 22.9), (4, 21.6)]), ("s", 2, [(0, 18.8), (4, 19.6), (4, 18.4), (0, 18.4)]))], rot=(0, -13, 0), pivot=(0, 20, -3.9), pair=True)
b("chest", (-1.4, 18.8, -4.3), (2.8, 3.6, .8), ["s"])
b("reactor", (-1, 19.2, -4.65), (2, 2.7, .7), ["s", reactor(0, 20.6, 1.15, 1, "l", frame, .75)])
b("chest", (2.1, 22.9, -2.8), (2.2, 1.1, 4.5), ["s"], rot=(0, 0, -13), pair=True)
b("chest", (-1.6, 12.8, -3.3), (3.2, 5.2, 1), ["p", scales(1.4)])
b("chest", (1.5, 15.6, -3.1), (2.2, 2.4, 1), ["s", scales(1.2)], rot=(0, 0, 16), pair=True)
b("chest", (1.4, 13, -3), (2, 2.2, 1), ["p", scales(1.2)], rot=(0, 0, 16), pair=True)
b("chest", (2.9, 12.9, -2.5), (1.2, 5.3, 5), ["p", scales(1.4), plates("left right", ("s", 2, [(-2.5, 18.2), (0, 18.2), (-1.4, 12.9), (-2.5, 12.9)]))], pair=True)
b("chest", (-4.1, 11.3, -2.6), (8.2, 1.6, 5.2), ["s", plates("front", ("p", 2, [(0, 12.9), (2.6, 12.9), (1.2, 11.3), (0, 11.3)]))])
b("chest", (-1, 10.7, -2.9), (2, 1.5, .9), ["p"])
b("chest", (-3.7, 17.4, 2.6), (7.4, 6, .9), ["p", scales(1.8)])
b("chest", (-3.3, 13, 2.4), (6.6, 4.2, .9), ["s", scales(1.5)])
b("chest", (-.9, 13.4, 3), (1.8, 9.4, 1), ["p", scales(1.2)])
b("boosters", (1.4, 18.4, 3.3), (1.7, 1.7, .8), ["s", on("back", field(lambda x, y: ("g", 3) if abs(abs(x) - 2.25) + abs(y - 19.25) < .7 else None))], pair="same")
b("arm", (4.1, 13.6, -2), (3.8, 10.4, 4), ["d"])
b("arm", (4, 21, -2.7), (4.6, 2.7, 5.4), ["p", scales(1.7)])
b("arm", (4.5, 23.6, -2), (3.4, .8, 4), ["p"])
b("arm", (4.8, 19.8, -2.4), (3.9, 1.4, 4.8), ["s"], rot=(0, 0, 9))
b("arm", (4.2, 17.2, -2.2), (3.7, 2.8, 4.4), ["s", scales(1.2)])
b("arm", (7.2, 17.4, -1.4), (1.1, 2.6, 2.8), ["p"])
b("arm", (4, 13.3, -2.4), (4.2, 3.9, 4.8), ["p", scales(1.5), plates("front", ("s", 2, [(4, 14.6), (5.4, 13.3), (4, 13.3)]), mid=None)])
b("arm", (8, 13.8, -1.2), (.7, 3, 2.4), ["s"])
b("arm", (4.6, 14.4, -2.9), (2.8, 2.4, .8), ["p", scales(1.2)])
b("hand", (4.1, 11.4, -2), (4, 2.1, 4), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.2, -2.4), (3, .9, .9), ["s"])
b("hand", (5.1, 11, -.9), (1.9, .5, 1.8), ["l", on("down", "g")])
b("leg", (.02, 4.6, -2), (3.9, 7.6, 4), ["d"])
b("leg", (.1, 7.2, -2.4), (4, 4.8, 4.8), ["p", scales(1.6), plates("front", ("s", 2, [(.1, 12), (1.5, 12), (.8, 8), (.1, 8)]), mid=None)])
b("leg", (1.6, 7.8, -2.8), (2, 3.6, .8), ["p", scales(1.3)])
b("leg", (3.9, 8, -1.8), (.7, 3.4, 2.6), ["s"])
b("leg", (.5, 5.4, -2.8), (3.2, 2, 1), ["s", scales(1.1, "front")])
b("leg", (.3, 4.9, 1.5), (3.4, 2.4, .8), ["l"])
b("boot", (.05, .8, -2.4), (4, 4.6, 4.8), ["p", scales(1.6)])
b("boot", (.9, 1.4, -2.8), (2.3, 3.9, .8), ["p", scales(1.3), plates("front", ("s", 2, [(0, 5.3), (1.1, 5.3), (0, 4.2)]), mid=2.05)])
b("boot", (3.8, 1.4, -1), (.7, 3.4, 2.2), ["s"])
b("boot", (.7, 1.3, 2.1), (2.7, 3.8, .8), ["p", scales(1.3)])
b("boot", (0, -.3, -2.65), (4.1, 1.3, 5.2), ["l"])
b("boot", (.9, -.7, -1.3), (2.3, .5, 2.5), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.6, -4.7), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.2, 18.4, 4.1))])
