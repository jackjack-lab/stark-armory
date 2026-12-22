from suitkit import Suit, field, on, reactor

S = Suit("mark_8", 'Mark VIII "Dinamo"', 'Mark VIII "Dynamo"', dict(p="#1f5a3c", c="#c46a35", d="#17231d", g="#b6ff9a"), metal=("c", "d"))


def rings(step, wide=.3, low=-9, high=99):
    """Horizontal rings around the whole piece."""
    return on("front back left right", field(lambda a, y: ("c", 3) if low < y < high and y % step < wide else -1 if low < y < high and (y + .25) % step < .25 else None))


def coil(c):
    """Copper wire, turn on turn."""
    if c.face in ("up", "down"):
        c.fill("c")
    else:
        c.each(lambda a, y: ("c", (4, 3, 2, 0)[int(y * 4) % 4]))


b = S.box
S.helmet("p", "c")
# --- chest: a round casing, an exposed winding under the reactor
b("chest", (-4.4, 11.6, -2.5), (8.8, 12.6, 5), ["d"])
b("chest", (-5, 18, -3.1), (10, 5.8, 6.1), ["p", rings(2.6, .3, 18, 24)])
b("chest", (-4.2, 18.4, -4), (8.4, 5, 1.4), ["p"])
b("chest", (-2.6, 18.1, -4.7), (5.2, 5, 1), ["p", on("front", field(lambda x, y: ("c", 2) if abs(y - 18.6) < .25 or abs(y - 22.7) < .25 else None))])
b("reactor", (-1.9, 18.8, -5), (3.8, 3.8, .6), ["c", reactor(0, 20.7, 1.9, 16, "c", heart=.3)])
b("chest", (2.9, 19.4, -4.5), (1.4, 3, .8), ["d", on("front", field(lambda x, y: ("g", 2) if abs(y * 1.2 % 1 - .5) < .2 else None))], pair=True)
for n, y in enumerate((16.6, 15.3, 14, 12.7)):
    w = 3.9 - n * .25
    b("chest", (-w, y, -3.4 + n * .1), (w * 2, .9, 1.4), [coil])
b("chest", (-1, 12.6, -3.7), (2, 5.2, .8), ["p", rings(1.3, .3)])
b("chest", (-4.7, 11.2, -2.9), (9.4, 1.2, 5.8), ["p", on("front", field(lambda x, y: ("c", 3) if abs(x) < 1.4 and abs(x) > .9 else None))])
# hip coils
b("chest", (3.9, 9.4, -1.9), (1.6, 3.8, 3.8), [coil], pair="same")
b("chest", (3.7, 13, -2.2), (2, .7, 4.4), ["p"], pair="same")
b("chest", (3.7, 9, -2.2), (2, .7, 4.4), ["p"], pair="same")
b("chest", (-3.1, 23.6, -2.6), (6.2, 1, 5.2), ["c"])
# --- back: the generator, a lying rotor between two end plates
b("chest", (-3.4, 16.8, 2.8), (6.8, 4.4, 3.4), [on("front back left right up down", field(lambda a, z: ("c", (4, 3, 2, 0)[int((a + 20) * 4) % 4])))])
b("chest", (3.2, 15.8, 2.7), (1, 6.4, 4.4), ["p", on("left right", field(lambda z, y: ("c", 3) if .9 < ((z - 4.9) ** 2 + (y - 19) ** 2) ** .5 < 1.3 else None))], pair=True)
b("chest", (4, 18.8, 5), (.6, 1.4, 1.4), ["c"], pair=True)
b("chest", (-2.6, 13, 2.4), (5.2, 3.2, 1.4), ["p", rings(1.3, .3)])
b("chest", (-1.6, 21.4, 2.8), (3.2, 1.6, 1.8), ["p"])
b("boosters", (1.6, 11.8, 2.6), (2, 1.8, 1.6), ["c", on("down", "g")], pair="same")
# --- arms: the biceps is a bobbin
b("arm", (3.9, 13.6, -2.2), (4.2, 10.6, 4.4), ["d"])
b("arm", (4, 22, -3), (5, 2.4, 6), ["p", on("left", field(lambda z, y: ("c", 3) if abs(y - 22.8) < .2 else None))])
b("arm", (4.6, 24.3, -2.2), (3.6, .7, 4.4), ["p"])
b("arm", (4.15, 18.7, -2.8), (4.7, 3.3, 5.6), [coil])
b("arm", (3.95, 21.7, -3.15), (5.3, .6, 6.3), ["c"])
b("arm", (3.95, 18.2, -3.15), (5.3, .6, 6.3), ["p"])
b("arm", (9, 19.4, -1), (.7, 2, 2), ["p", on("left", field(lambda z, y: ("g", 3) if abs(z) < .5 and abs(y - 20.4) < .5 else None))])
b("arm", (4, 13.8, -2.6), (4.5, 4, 5.2), ["p", rings(1.4, .3)])
b("arm", (5, 14.4, -3.1), (2.6, 2.8, .7), ["p", on("front", field(lambda x, y: ("d", 0) if abs(x - 6.3) > .7 and y % .9 < .4 else None))])
b("hand", (3.8, 11.3, -2.4), (4.5, 2.6, 4.8), ["d", on("front left back", field(lambda a, y: ("c", 2) if 12.9 < y < 13.4 else ("p", 2) if y < 12.4 else None))])
b("hand", (5.1, 10.9, -1.1), (2.2, .6, 2.2), ["c", on("down", "g")])
# --- legs: ringed pipes
b("leg", (.02, 4.6, -2.3), (4.2, 7.6, 4.6), ["d"])
b("leg", (.15, 7.6, -2.6), (4.2, 4.4, 5.2), ["p", rings(1.5, .3, 7.8)])
b("leg", (.02, 6.9, -2.8), (4.45, .7, 5.6), ["c"])
b("leg", (.7, 5, -3.1), (3, 2.2, 1.4), ["p", on("front", field(lambda x, y: ("c", 3) if .5 < ((x - 2.2) ** 2 + (y - 6.1) ** 2) ** .5 < .9 else None))])
b("leg", (1, 8.2, 2.3), (2.4, 3.2, .9), [coil])
b("boot", (.05, -.3, -2.6), (4.3, 5, 5.3), ["p", rings(1.5, .3, 1)])
b("boot", (.02, 4.1, -2.85), (4.5, 1, 5.8), ["c"])
b("boot", (.3, -.4, -4.6), (3.8, 1.7, 2.2), ["p", on("up front", field(lambda x, z: ("c", 3) if abs(x - 2.2) < .25 else None))])
b("boot", (1.1, .7, 2.4), (2, 2.8, 1.2), [coil])
b("boot", (4.3, 1.4, -1), (.6, 2, 2), ["c"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6.2, 10.9, 0), core=(0, 20.7, -5.1), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.6, 11.8, 3.4))])
