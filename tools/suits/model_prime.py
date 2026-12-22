from suitkit import Suit, field, on, reactor

S = Suit("model_prime", 'Model Prime "Tangram"', 'Model Prime "Tangram"', dict(p="#d4d7da", r="#e0523f", y="#f0b62f", b="#2f86c9", d="#3a3e44", g="#fff6d8"), nano=True)


def cut(x0, y0, x1, y1, ink):
    """Everything on one side of a straight cut takes another colour: a tile, not a stripe."""
    def draw(a, b):
        k = (a - x0) * (y1 - y0) - (b - y0) * (x1 - x0)
        return ("d", 2) if abs(k) < .13 * abs(complex(x1 - x0, y1 - y0)) else (ink, 3 if b > (y0 + y1) / 2 else 2) if k > 0 else None
    return field(draw)


def notch(c):
    """Tile border: one dark pixel, no bevel."""
    if c.w > 2 and c.h > 2:
        for i in range(c.w):
            c.shade(i, c.h - 1, -1)
        for j in range(c.h):
            c.shade(c.w - 1, j, -1)


b = S.box
S.helmet("p", "p", "d")
# --- chest: the seven pieces of the puzzle, each one its own block at its own height
b("chest", (-4.2, 11.6, -2.3), (8.4, 12.6, 4.6), ["d"])
b("chest", (-4.7, 17.6, -2.8), (9.4, 6.4, 5.6), ["p", notch])
b("chest", (-4.6, 20.6, -4.1), (4.2, 3.2, 1.4), ["p", on("front", cut(-4.6, 20.6, -.4, 23.8, "r"))])
b("chest", (.2, 21.4, -3.8), (4.4, 2.4, 1.1), ["b", notch])
b("chest", (2.2, 18, -4.3), (2.4, 3.2, 1.6), ["p", on("front", cut(4.6, 18, 2.2, 21.2, "y"))])
b("chest", (-4.4, 17.8, -3.7), (2.4, 2.6, 1), ["y", notch])
b("chest", (-1.9, 18.6, -4.4), (3.8, 3.8, .7), ["d"])
b("reactor", (-1.6, 18.9, -4.7), (3.2, 3.2, .6), ["p", reactor(0, 20.5, 1.6, 4, "d", lambda x, y: max(abs(x), abs(y)) * 1.02, heart=.45)])
b("chest", (-1.4, 14, -4), (2.8, 2.8, 1.2), ["r", notch], rot=(0, 0, 45), pivot=(0, 15.4, -3.6))
b("chest", (1.8, 14.4, -3.2), (2, 2.6, .8), ["p", notch])
b("chest", (-3.8, 14.4, -3.2), (2, 2.6, .8), ["p", notch])
b("chest", (-3.4, 12.5, -3), (6.8, 1.7, .7), ["p", on("front", cut(-3.4, 12.5, 0, 14.2, "b"))])
b("chest", (3.4, 12.6, -2.5), (1.2, 4.9, 5), ["p", on("left right", cut(-2.5, 12.6, 2.4, 17.5, "y"))], pair=True)
b("chest", (-4.4, 11.3, -2.7), (8.8, 1.1, 5.4), ["d"])
b("chest", (-2.7, 23.8, -2.4), (5.4, .7, 4.8), ["p"])
# --- back: loose tiles in a square, two of them already sliding out
b("chest", (-4, 18.6, 2.6), (4, 4.6, 1.2), ["p", on("back", cut(-4, 18.6, 0, 23.2, "b"))])
b("chest", (.2, 20.6, 2.6), (4, 2.8, 1.8), ["y", notch])
b("chest", (.2, 17.8, 2.6), (2.2, 2.6, 1), ["p", notch])
b("chest", (2.6, 16.6, 2.6), (1.8, 3.8, 1.5), ["r", notch])
b("chest", (-4, 13.6, 2.6), (3, 4.8, 1.6), ["r", on("back", cut(-4, 18.4, -1, 13.6, "p"))])
b("chest", (-.8, 13.4, 2.6), (3.2, 3, 1.1), ["b", notch])
b("chest", (4.2, 23.4, 3), (2.8, 2.8, 1), ["b"], rot=(0, 0, 45), pivot=(4.2, 23.4, 3.5))
b("chest", (-6.6, 24.2, 3), (2.6, 2.6, 1), ["y"], rot=(0, 0, 20))
b("boosters", (1.4, 11.8, 2.5), (1.8, 1.8, 1.3), ["d", on("down", "g")], pair="same")
# --- arms: left square, right triangular
b("arm", (3.9, 13.6, -2.1), (4.1, 10.6, 4.2), ["d"])
b("arm", (4, 20.8, -2.7), (4.9, 3.3, 5.4), ["y", notch], side="l")
b("arm", (4.4, 24.1, -1.2), (3.4, 1.2, 3.4), ["p"], side="l")
b("arm", (8.8, 21.6, -2.2), (.9, 2.2, 2.2), ["r"], side="l")
b("arm", (4, 20.8, -2.5), (4.3, 3.2, 5), ["p", on("left", cut(2.5, 20.8, -2.5, 24, "b")), on("front back", cut(4, 20.8, 8.3, 24, "b"))], side="r")
b("arm", (6.2, 22.4, -2), (3.4, 3.4, 4), ["b"], rot=(0, 0, 45), side="r")
b("arm", (4.2, 18.4, -2.3), (3.9, 2.2, 4.6), ["p", notch])
b("arm", (4, 13.8, -2.6), (4.4, 4.3, 5.2), ["p", on("left", cut(-2.6, 13.8, 2.6, 18.1, "r")), on("front", cut(4, 13.8, 8.4, 18.1, "r"))], side="l")
b("arm", (4, 13.8, -2.6), (4.4, 4.3, 5.2), ["r", on("left", cut(2.6, 13.8, -2.6, 18.1, "p")), on("back", cut(4, 13.8, 8.4, 18.1, "p"))], side="r")
b("arm", (8.3, 14.2, -.6), (.9, 2.6, 2.6), ["b"], side="l")
b("arm", (8.3, 14.6, -1.9), (.9, 1.8, 3.8), ["y"], side="r")
b("arm", (4.8, 14.6, -3.2), (2.4, 2.4, .8), ["y"], side="r")
b("hand", (3.8, 11.4, -2.2), (4.2, 2.5, 4.4), ["d", on("front left back", field(lambda a, y: ("p", 3) if y < 12.4 else None))])
b("hand", (5, 11, -1.1), (2.2, .6, 2.2), ["p", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.2, 7.4, -2.5), (4, 4.5, 5), ["p", on("front", cut(.2, 7.4, 4.2, 11.9, "b")), on("left", cut(-2.5, 7.4, 2.5, 11.9, "b"))], side="l")
b("leg", (.2, 7.4, -2.5), (4, 4.5, 5), ["p", on("back", cut(-4.2, 7.4, -.2, 11.9, "y"))], side="r")
b("leg", (1, 7.8, -3.1), (2.4, 2.4, .8), ["y"], rot=(0, 0, 45), side="r")
b("leg", (4.1, 8.2, -1.4), (.8, 2.8, 2.8), ["r"], side="r")
b("leg", (.8, 5.3, -2.9), (2.6, 2, 1.1), ["p", notch])
b("boot", (.1, -.3, -2.4), (4.1, 5.2, 4.8), ["p", on("left front", cut(-2.4, -.3, 2.4, 4.9, "y"))], side="l")
b("boot", (.1, -.3, -2.4), (4.1, 5.2, 4.8), ["b", on("left back", cut(-2.4, 4.9, 2.4, -.3, "p"))], side="r")
b("boot", (.05, 4.2, -2.6), (4.3, .9, 5.2), ["d"])
b("boot", (.5, -.4, -4.5), (3.3, 1.6, 2.3), ["r"], side="l")
b("boot", (.5, -.4, -4.5), (3.3, 1.6, 2.3), ["p", notch], side="r")
b("boot", (1.1, .8, 2.2), (2, 2, .9), ["p"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.5, -4.8), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 11.8, 3.1))])
