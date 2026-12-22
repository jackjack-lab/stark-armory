from suitkit import Suit, field, on, reactor

# neutral on purpose: in the game the suit takes the colours of the biome
S = Suit("mark_27", 'Mark XXVII "Camaleonte"', 'Mark XXVII "Chameleon"', dict(p="#9a9c8c", s="#6f7568", l="#c9c6b2", d="#34372f", g="#e8ffcf"))


def mosaic(size, dense=8, seed=0):
    """Mosaic of tiles of different width; grout shows only where tiles are."""
    def draw(a, b):
        row = int((b + 60) / size)
        shift = (row * 37 + seed) % 5 * .3
        x = (a + 60 + shift) / size
        col = int(x)
        n = (col * 23 + row * 41 + seed) % 12
        if n >= dense:
            return None
        if x - col < .16 / size or (b + 60) / size - row < .16 / size:
            return "d", 2
        return (("l", 3), ("s", 2), ("p", 3), ("s", 3), ("l", 2), ("p", 1))[n % 6]
    return field(draw)


b = S.box
S.helmet("p", "l")
# turret eyes on the sides, crest on the back of the helmet
b("helmet", (4.9, 28, -3), (1.2, 3, 3), ["s"], pair=True)
b("helmet", (6, 28.5, -2.6), (.9, 2, 2.1), ["l", on("left", field(lambda z, y: ("d", 0) if abs(z + 1.6) < .45 and abs(y - 29.5) < .45 else ("g", 3) if abs(z + 1.6) < .75 and abs(y - 29.5) < .75 else None))], pair=True)
for n, (y, h) in enumerate(((33, 1.9), (32, 2.4), (29, 2.6))):
    b("helmet", (-.5, y if n < 2 else 28, (-.6, 2.2, 4.4)[n]), (1, h, 2.2), ["s" if n % 2 else "p", on("left right", mosaic(1, 7, n))], rot=(-16 - n * 22, 0, 0))
# --- chest
b("chest", (-4.3, 11.6, -2.4), (8.6, 12.6, 4.8), ["d"])
b("chest", (-4.8, 17.8, -2.9), (9.6, 6.2, 5.6), ["p", on("left right", mosaic(1.2, 7))])
b("chest", (.2, 18.2, -3.8), (4.4, 5.3, 1.2), ["p", on("front", mosaic(1.3, 7, 3))], rot=(0, -9, 0), pivot=(.2, 20, -3.8), pair=True)
b("chest", (-1.8, 18.8, -4.5), (3.6, 3.7, .8), ["l"])
b("reactor", (-1.5, 19.1, -4.8), (3, 3, .6), ["l", reactor(0, 20.6, 1.5, 11, "s", heart=.34)])
for y, w in ((16, 3.5), (14.4, 3.1), (12.9, 2.6)):
    b("chest", (-w, y, -3.2), (w * 2, 1.4, .9), ["l", on("front", field(lambda x, y: ("s", 2) if abs(x) > 2 else None))])
b("chest", (3.1, 12.6, -2.5), (1.5, 5, 5), ["s", on("left right", mosaic(1.1, 6, 5))], pair=True)
b("chest", (-4.5, 11.3, -2.7), (9, 1.3, 5.4), ["s", on("front", mosaic(1, 9, 8))])
b("chest", (-2.9, 23.8, -2.4), (5.8, .7, 5), ["s"])
# --- back: the crest runs down the spine, a curled tail closes it
b("chest", (-3.6, 14, 2.4), (7.2, 9, 1), ["p", on("back", mosaic(1.3, 8, 2))])
for n, (y, h) in enumerate(((20.8, 3), (18, 3.3), (15.2, 3), (12.9, 2.4))):
    b("chest", (-.6, y, 3), (1.2, 2.5, h), ["s" if n % 2 else "l", on("left right", mosaic(.9, 7, n))], rot=(-20, 0, 0), pivot=(0, y, 3))
b("chest", (-.8, 9.6, 3), (1.6, 3.4, 1.4), ["p", on("back left right", mosaic(.9, 8))], rot=(-30, 0, 0), pivot=(0, 12.6, 3))
b("chest", (-.7, 8.8, 5), (1.4, 1.4, 3), ["s"], rot=(-12, 0, 0))
b("chest", (-.65, 10, 7), (1.3, 2.2, 1.2), ["p"])
b("chest", (-.6, 11.2, 5.8), (1.2, 1.1, 1.8), ["l"])
b("boosters", (1.6, 12.2, 2.5), (1.7, 2.6, 1.4), ["s", on("down", "g")], pair="same")
# --- arms
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.6, -2.8), (4.7, 3.4, 5.6), ["p", on("left front back", mosaic(1.2, 8, 4))])
b("arm", (4.4, 23.9, -2.2), (3.6, .8, 4.4), ["l"])
b("arm", (8.4, 21, -.5), (1.6, 2.6, 1), ["s"], rot=(0, 0, -20))
b("arm", (4.2, 18.4, -2.4), (4.1, 2.3, 4.8), ["s"])
b("arm", (4, 13.8, -2.5), (4.4, 4.2, 5), ["p", on("left front back", mosaic(1.1, 7, 6))])
b("arm", (8.2, 14, -.5), (1.4, 3.6, 1), ["l"], rot=(0, 0, -8))
b("arm", (4.8, 14.4, -3), (2.7, 2.6, .8), ["l"])
b("hand", (3.8, 11.4, -2.3), (1.9, 2.5, 4.6), ["s"])
b("hand", (6.1, 11.4, -2.3), (2.2, 2.5, 4.6), ["s"])
b("hand", (4.2, 12, -2), (3.8, 2, 4), ["d"])
b("hand", (5.1, 11.2, -1.1), (2, .6, 2.2), ["l", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.4, -2.6), (4, 4.5, 5.2), ["p", on("left front back", mosaic(1.2, 7, 7))])
b("leg", (.8, 5.5, -3), (2.7, 2, 1.2), ["l"])
b("leg", (4.1, 8.4, -.5), (1, 2.4, 1), ["s"], rot=(0, 0, -12))
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left back", mosaic(1.2, 8, 9))])
b("boot", (.05, 4.2, -2.7), (4.3, .9, 5.4), ["s"])
b("boot", (.8, 1.4, -3), (2.6, 2.6, .8), ["l"])
b("boot", (.2, -.4, -4.8), (1.8, 1.4, 2.5), ["s"])
b("boot", (2.3, -.4, -4.8), (1.8, 1.4, 2.5), ["s"])
b("boot", (1.5, -.3, 2.3), (1.2, 1.2, 2), ["s"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11.2, 0), core=(0, 20.6, -4.9), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 12.2, 3.2))])
