from suitkit import Suit, field, on, reactor

S = Suit("mark_41", 'Mark XLI "Gabbia"', 'Mark XLI "Cage"', dict(p="#e0d6bd", s="#212025", b="#4aa8e8", d="#17161a", g="#9fe2ff"), metal=("s", "d"))


def bone(c):
    """A bone is lit on top, dark underneath, with worn ends."""
    long = c.w > c.h
    for i in range(c.w):
        for j in range(c.h):
            t = (j / max(1, c.h - 1)) if long else (i / max(1, c.w - 1))
            c.shade(i, j, 1 if t < .3 else -1 if t > .7 else 0)
    if c.w > 5 and long:
        c.set(1, 0, "p", 1)
        c.set(c.w - 2, c.h - 1, "p", 0)


def joint(c):
    """Magnetic joint: black shell, blue ring."""
    c.each(lambda a, b: None)
    n = min(c.w, c.h)
    if n >= 3:
        c.rect(c.w // 2 - 1, c.h // 2 - 1, 2, 2, "b", 4)


b = S.box
S.helmet("p", "s", "s")
# --- chest: a real cage. A thin black core, then ribs that stand away from it
b("chest", (-3.9, 11.7, -2.1), (7.8, 12.3, 4.2), ["s"])
b("chest", (-.7, 13.2, -4.4), (1.4, 5.6, .8), ["p", bone])
b("chest", (-2, 18.7, -4.9), (4, 4, .9), ["s"])
b("reactor", (-1.7, 19, -5.2), (3.4, 3.4, .7), ["s", reactor(0, 20.7, 1.7, 9, "p", heart=.45)])
for n, (y, w, a) in enumerate(((22.4, 4.5, -9), (20.3, 4.6, -3), (18.2, 4.6, 4), (16.1, 4.3, 9), (14, 3.8, 14))):
    b("chest", (1.7 if n < 3 else .6, y, -4.5), (w - (1.7 if n < 3 else .6), .8, .8), ["p", bone], rot=(0, 0, a), pivot=(w, y, -4), pair=True)
    b("chest", (w - .3, y - .1, -4.4), (.8, 1, 8.2), ["p", bone], pair=True)
    b("chest", (-w, y - .05, 3.4), (w * 2, .8, .7), ["p", bone])
b("chest", (4.2, 13.4, -.5), (.6, 9.6, 1), ["s"], pair=True)
b("chest", (-4.2, 11.2, -2.6), (8.4, 1.3, 5.2), ["p", bone, on("front", field(lambda x, y: ("s", 1) if abs(x) < .7 else None))])
b("chest", (3.7, 8.8, -1.4), (.7, 3, 2.8), ["p", bone], rot=(0, 0, 9), pair="same")
# --- back: vertebrae
for n, y in enumerate((13, 15.6, 18.2, 20.8)):
    b("chest", (-.9, y, 3.2), (1.8, 1.8, 1.9 - n % 2 * .3), ["p" if n % 2 == 0 else "s", joint if n % 2 else bone])
b("boosters", (1.4, 15.6, 2.4), (1.8, 2.8, 1.3), ["s", on("down back", "g")], pair="same")
# --- arms: two thin bones per segment and open space between them
b("arm", (4.1, 13.6, -1.8), (3.7, 10.2, 3.6), ["s"])
b("arm", (4.4, 21, -2.3), (4, 3.2, 4.6), ["s", joint])
b("arm", (4, 23.6, -2.9), (4.8, .8, 5.8), ["p", bone])
b("arm", (8.4, 20.6, -2.9), (.8, 3.6, .8), ["p", bone])
b("arm", (8.4, 20.6, 2.1), (.8, 3.6, .8), ["p", bone])
b("arm", (8.4, 21.8, -2.1), (.7, .8, 4.2), ["p", bone])
for y in (17, 14.2):
    b("arm", (4, y, -2.9), (4.5, .8, .7), ["p", bone])
    b("arm", (8, y, -2.4), (.7, .8, 4.8), ["p", bone])
    b("arm", (4, y, 2.2), (4.5, .8, .7), ["p", bone])
b("arm", (8.6, 13.7, -.5), (.6, 4.6, 1), ["s"])
b("hand", (3.9, 11.4, -2.1), (4.1, 2.3, 4.2), ["s", on("front left back", field(lambda a, y: ("p", 2) if y < 11.9 else None))])
for x in (4.3, 6.4):
    b("hand", (x, 11.2, -2.7), (.9, 2, .7), ["p", bone])
b("hand", (5.1, 11, -1), (2.1, .6, 2), ["b", on("down", "g")])
# --- legs
b("leg", (.02, 4.8, -1.9), (3.9, 7.4, 3.8), ["s"])
for y in (10.6, 7.8):
    b("leg", (.1, y, -2.9), (4.3, .8, .7), ["p", bone])
    b("leg", (3.9, y, -2.3), (.7, .8, 4.6), ["p", bone])
    b("leg", (.1, y, 2.2), (4.3, .8, .7), ["p", bone])
b("leg", (.8, 5.2, -2.9), (2.7, 1.9, 1.4), ["s", joint])
b("boot", (.1, -.3, -2.1), (3.9, 5.2, 4.2), ["s"])
for y in (3,):
    b("boot", (.1, y, -2.8), (4.2, .8, .7), ["p", bone])
    b("boot", (3.9, y, -2.2), (.6, .8, 4.4), ["p", bone])
    b("boot", (.1, y, 2), (4.2, .8, .7), ["p", bone])
b("boot", (.05, -.35, -2.6), (4.3, 1, 5.2), ["p", bone])
for x in (.6, 2.6):
    b("boot", (x, -.35, -4.7), (1, 1, 2.4), ["p", bone])
b("boot", (1, -.6, -1.2), (2.2, .4, 2.4), ["b", on("down", "g")])
S.points.update(hand=(6.1, 11, 0), core=(0, 20.7, -5.3), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.3, 15.6, 3.4))])
