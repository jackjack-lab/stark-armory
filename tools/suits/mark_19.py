from suitkit import Suit, field, on, reactor

S = Suit("mark_19", 'Mark XIX "Lince"', 'Mark XIX "Lynx"', dict(p="#e7ebef", s="#7d848f", o="#c25a22", d="#25282f", g="#ffc07a"), metal=("d",))


def spots(seed, step=1.7, keep=6, ink="s"):
    """Angular spots: broken corners of a rosette, turned differently from one to the next."""
    def draw(a, b):
        col, row = round(a / step), round(b / step)
        n = (col * 17 + row * 29 + seed * 7) % 11
        if n >= keep:
            return None
        x, y = a - col * step + (n - 3) * .06, b - row * step
        if n % 2:
            x = -x
        if n % 3 == 0:
            y = -y
        r = step * .36
        if max(abs(x), abs(y)) > r:
            return None
        if x < -r * .15 or y > r * .25:
            return ink, 1
        return ("o", 3) if n % 4 == 0 else None
    return field(draw)


def fur(c):
    """Pointed lower edge."""
    if c.face not in ("up", "down"):
        for i in range(c.w):
            c.set(i, c.h - 1, "s" if i % 3 else "o", 2)


b = S.box
S.helmet("p", "s")
# ear fins: only on top of the helmet, behind the brow
b("helmet", (2.7, 32.4, -1.4), (1.9, 3.2, 1), ["p", on("front", field(lambda x, y: ("o", 2) if abs(abs(x) - 3.6) < .4 and y < 34.6 else None))], rot=(6, -18, -18), pair=True)
b("helmet", (3.2, 35, -1), (.8, 2, .5), ["d"], rot=(6, -18, -24), pivot=(3.6, 32.4, -.9), pair=True)
# --- chest: a ruff over a lean body
b("chest", (-4.2, 11.6, -2.4), (8.4, 12.6, 4.8), ["d"])
b("chest", (-4.8, 18, -2.9), (9.6, 6, 5.6), ["p", on("left right", spots(1))])
b("chest", (.3, 18.2, -3.9), (4.3, 5.4, 1.4), ["p", on("front", spots(3, 1.6, 5))], rot=(0, -12, 0), pivot=(.3, 20, -3.9), pair=True)
b("reactor", (-1.5, 19.2, -4.6), (3, 3, .8), ["s", reactor(0, 20.7, 1.5, 9, "o", lambda x, y: max(abs(x), abs(y), (abs(x) + abs(y)) * .72))])
for n, x in enumerate((.6, 1.7, 2.8)):
    b("chest", (x, 16.6 - n * -.5, -4 + n * .1), (1.2, 2.4, .7), ["p" if n % 2 else "o"], rot=(9, 0, -10 - n * 6), pivot=(x + .6, 19, -3.8), pair=True)
b("chest", (-.6, 16, -4.1), (1.2, 2.8, .8), ["p"], rot=(9, 0, 0))
for y, w in ((14.4, 2.7), (12.8, 2.4)):
    b("chest", (.15, y, -3), (w, 1.5, .8), ["s"], pair=True)
b("chest", (2.8, 12.6, -2.5), (1.6, 5, 5), ["p", on("left right", spots(5))], rot=(0, 0, -4), pair=True)
b("chest", (-4.4, 11.3, -2.7), (8.8, 1.2, 5.4), ["s", on("front", field(lambda x, y: ("o", 3) if abs(x) < .8 else None))])
b("chest", (-3, 23.7, -2.5), (6, .9, 5), ["s"])
# --- back: spine, haunch plates and a short tail
b("chest", (-1, 13, 2.4), (2, 10.6, 1.2), ["s", on("back", field(lambda x, y: ("o", 3) if y % 2.1 < .4 else None))])
b("chest", (1, 17.8, 2.6), (3.4, 5.4, 1.1), ["p", on("back", spots(7, 1.6, 7))], rot=(0, 10, 0), pair=True)
b("chest", (1.1, 13, 2.4), (2.6, 4, .8), ["p", on("back", spots(9)), fur], pair=True)
b("chest", (-.9, 8.8, 3), (1.8, 4, 1.4), ["p", on("back left right", spots(2, 1.3, 7))], rot=(-40, 0, 0), pivot=(0, 12.4, 3.2))
b("chest", (-1, 6.8, 2.9), (2, 2.2, 1.6), ["d"], rot=(-40, 0, 0), pivot=(0, 12.4, 3.2))
b("boosters", (1.6, 16, 3.3), (1.7, 2, 1.1), ["d", on("down back", "g")], pair="same")
# --- arms: tufted shoulders, three claws on the back of each hand
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 20.6, -2.8), (4.9, 3.6, 5.6), ["p", on("left front back", spots(4)), fur])
b("arm", (4.4, 24, -2.2), (3.6, .7, 4.4), ["s"])
for z in (-1.7, -.1, 1.5):
    b("arm", (8, 22.6, z), (2.4, .8, .8), ["o" if z == -.1 else "s"], rot=(0, 0, 32), pivot=(8, 22.8, 0))
b("arm", (4.2, 18.4, -2.4), (4.1, 2.3, 4.8), ["s"])
b("arm", (4, 13.7, -2.6), (4.5, 4.2, 5.2), ["p", on("left front back", spots(6)), fur])
b("arm", (4.7, 14, -3.2), (2.9, 3, .9), ["s"])
b("hand", (3.8, 11.2, -2.3), (4.4, 2.6, 4.6), ["d", on("front left back", field(lambda a, y: ("s", 2) if y > 12.8 else None))])
b("hand", (4, 12, -3.1), (3.9, 1.8, 1), ["o"])
for x in (4.2, 5.55, 6.9):
    b("hand", (x, 8.8, -3.2), (.7, 3.8, .8), ["p", on("front", field(lambda a, y: ("p", 4) if y < 10.4 else None))], rot=(7, 0, 0), pivot=(x, 12.6, -2.8))
b("hand", (5.1, 10.8, -.9), (2.2, .6, 2), ["s", on("down", "g")])
# --- legs: cat's hocks
b("leg", (.02, 4.6, -2.2), (4, 7.6, 4.4), ["d"])
b("leg", (.2, 7.2, -2.7), (4.1, 4.7, 5.5), ["p", on("left front back", spots(8)), fur])
b("leg", (.8, 5.4, -3), (2.7, 2.2, 1.3), ["o"])
b("leg", (4.1, 8.4, -1), (.6, 2.4, 2), ["s"])
b("boot", (.1, -.3, -2.5), (4.1, 5.2, 5), ["p", on("left back", spots(10)), on("front left back", field(lambda a, y: ("s", 2) if y < 1 else None))])
b("boot", (1.1, 2.4, 2.2), (2, 3.4, 1.4), ["s", fur], rot=(-10, 0, 0))
b("boot", (.8, 1.8, -3), (2.7, 2.8, .8), ["s"])
b("boot", (.2, -.4, -4.4), (3.8, 1.7, 2.1), ["p"])
for x in (.5, 1.75, 3):
    b("boot", (x, -.35, -5.3), (.7, .8, 1.1), ["d"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.8, 0), core=(0, 20.7, -4.7), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 16, 3.9))])
