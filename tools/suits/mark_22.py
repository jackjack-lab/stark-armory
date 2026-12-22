from suitkit import Suit, field, on, reactor

S = Suit("mark_22", 'Mark XXII "Meteora"', 'Mark XXII "Meteor"', dict(p="#e2701e", s="#2b2a2e", w="#f2eee6", d="#1a191d", g="#ffd77a"), metal=("d",))


def burn(top, lean=0, white=True):
    """Re-entry burn: charcoal climbs from below in steps, with a white-hot step on its edge."""
    def draw(a, y):
        step = int((a + 30 + y * lean) * 1.1)
        h = top + ((step * 7) % 5) * .45 - ((step * 3) % 4) * .3
        if y < h:
            return "s", 1 if y < h - 1.2 else 2
        if white and y < h + .32:
            return "w", 3
        return None
    return on("front back left right", field(draw))


def vents(c):
    """Slots of an air intake."""
    c.each(lambda a, b: ("d", 0) if (b * 1.1) % 1 < .55 else ("s", 3))


b = S.box
S.helmet("p", "w")
# --- chest: nose cone, scorched on the lower side
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-4.9, 17.6, -3), (9.8, 6.4, 6), ["p", burn(18.6)])
b("chest", (.2, 17.8, -4), (4.6, 5.8, 1.4), ["p", burn(18.8)], rot=(0, -13, 0), pivot=(.2, 20, -4), pair=True)
b("chest", (-1.9, 18.7, -4.7), (3.8, 3.8, .9), ["w"])
b("reactor", (-1.6, 19, -5), (3.2, 3.2, .6), ["w", reactor(0, 20.6, 1.6, 8, "p")])
b("chest", (-1.1, 16.4, -4.4), (2.2, 2.6, 1), ["s"])
b("chest", (1.3, 15.4, -3.6), (2.8, 2, 1), ["w", burn(15.6, white=False)], rot=(0, 0, 14), pair=True)
b("chest", (1, 13.4, -3.3), (2.8, 1.7, .9), ["s"], rot=(0, 0, 10), pair=True)
b("chest", (-.9, 12.8, -3.4), (1.8, 3.8, .8), ["p", burn(13.6)])
b("chest", (3.4, 12.6, -2.6), (1.4, 5, 5.2), ["s", on("left right", field(lambda z, y: ("p", 2) if y > 16 - abs(z) * .4 else None))], pair=True)
b("chest", (-4.6, 11.3, -2.8), (9.2, 1.3, 5.6), ["w", on("front", field(lambda x, y: ("s", 1) if abs(x) > 1.6 else None))])
b("chest", (-2.9, 23.8, -2.4), (5.8, .7, 5), ["s"])
# --- back: a wedge with one large nozzle
b("chest", (-3.8, 16.6, 2.7), (7.6, 6.6, 1.5), ["p", burn(18.4)])
b("chest", (-2.4, 13.4, 2.8), (4.8, 8.6, 2.6), ["s"])
b("chest", (-1.9, 18.6, 4.8), (3.8, 3, 1.4), ["w", burn(18.9, white=False)])
b("boosters", (-2, 12, 3.1), (4, 2.6, 2.8), ["d", on("down", "g"), on("back", field(lambda x, y: ("p", 2) if abs(y - 13.9) < .3 else None))])
b("chest", (2.6, 14, 2.6), (1.6, 3, 1.2), ["d"], pair=True)
# --- shoulders: forward-facing air intakes
b("arm", (3.9, 13.6, -2.3), (4.3, 10.6, 4.6), ["d"])
b("arm", (4, 20.4, -2.8), (4.7, 3.4, 5.6), ["s"])
b("arm", (4.7, 21, -3.9), (4.9, .8, 7), ["p"])
b("arm", (4.7, 24, -3.9), (4.9, .9, 7), ["p", burn(22, white=False)], rot=(-5, 0, 0), pivot=(7, 24, -3.8))
b("arm", (9, 21, -3.8), (.8, 3.6, 6.6), ["p", burn(21.6)])
b("arm", (4.5, 21, -3.8), (.8, 3.4, 6.4), ["p"])
b("arm", (5.2, 21.7, -3.3), (3.9, 2.4, 5.6), [vents])
b("arm", (5.6, 21.4, 2.4), (3, 2.2, 1.8), ["w", on("back", field(lambda x, y: ("s", 0) if abs(x - 7.1) < .9 and abs(y - 22.5) < .6 else None))])
b("arm", (4.2, 18.4, -2.5), (4.2, 2, 5), ["w", burn(18.6, white=False)])
b("arm", (4, 13.8, -2.6), (4.5, 4.4, 5.2), ["p", burn(14.9)])
b("arm", (4.8, 15.6, -3.1), (2.8, 2, .7), ["w"])
b("arm", (8.4, 14.2, -1.4), (.6, 3.4, 2.6), ["s"], rot=(12, 0, 0))
b("hand", (3.8, 11.3, -2.4), (4.4, 2.6, 4.8), ["s", on("front left back", field(lambda a, y: ("w", 2) if y > 13.3 else None))])
b("hand", (5.1, 10.9, -1.1), (2.2, .6, 2.2), ["d", on("down", "g")])
# --- legs: exhausts on the calves
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.4, -2.7), (4.3, 4.5, 5.4), ["p", burn(8.4)])
b("leg", (.7, 5.4, -3.2), (3, 2.2, 1.5), ["w", burn(5.6, white=False)])
b("leg", (4.3, 8.4, -1.4), (.6, 2.6, 2.8), ["s"])
b("boot", (.05, -.3, -2.6), (4.3, 5.4, 5.3), ["p", burn(1.8)])
b("boot", (.7, 2, -3.2), (3, 2.8, .9), ["w", burn(2.3, white=False)])
b("boot", (.6, 2.4, 2.5), (1.4, 3.6, 1.8), ["s", on("down", "g")], rot=(-9, 0, 0))
b("boot", (2.4, 2.4, 2.5), (1.4, 3.6, 1.8), ["s", on("down", "g")], rot=(-9, 0, 0))
b("boot", (.4, 4.6, 2.4), (3.6, 1, 2), ["p"], rot=(-9, 0, 0), pivot=(1.3, 4.2, 3.4))
b("boot", (4.2, 1.6, -2), (.6, 2.8, 4), ["s"])
b("boot", (.3, -.4, -4.6), (3.8, 1.8, 2.3), ["s", on("up", field(lambda x, z: ("p", 3) if abs(x - 2.2) < .3 else None))])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.6, -5.1), thrust=[("boot", (2.1, -.6, 0)), ("chest", (0, 12, 4.5))])
