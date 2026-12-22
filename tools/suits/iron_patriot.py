"""Iron Patriot: War Machine repainted as a flag. Silver star round the light, blue breast and gauntlets, red limbs, white-striped waist, a turret on the right shoulder."""
import math

from suitkit import Suit, field, on, plates, reactor, rivets

S = Suit("iron_patriot", 'Iron Patriot "Araldo"', 'Iron Patriot "Herald"', dict(p="#27407c", r="#a22a2c", s="#c5c9cf", d="#1b1d25", g="#f4fbff"), metal=("p", "r", "s", "d"))
b = S.box
S.helmet("p", "s")


def star(cx, cy, r, ink="s"):
    """Five-pointed star, lit above and shaded below."""
    def draw(x, y):
        a, q = math.atan2(x - cx, y - cy), math.hypot(x - cx, y - cy)
        k = abs((a / (2 * math.pi / 5) + .5) % 1 - .5) * 2 * math.pi / 5
        edge = r * math.sin(math.radians(18)) / math.sin(math.radians(162) - k)
        return (ink, 3 if y > cy else 2) if q < edge else None
    return field(draw)


b("chest", (-4.3, 11.8, -2.5), (8.6, 12.2, 5), ["d"])
b("chest", (-4.8, 18.4, -3), (9.6, 5.3, 6.1), ["p", plates("back", ("s", 2, [(0, 19.2), (4.8, 19.2), (4.8, 18.8), (0, 18.8)]))])
b("chest", (.05, 18.2, -4.3), (4.2, 4.7, 1.5), ["p", plates("front", ("/", [(2.8, 22.9), (3, 20.6), (4.2, 20)])), on("front", star(0, 20.4, 3.9))], pair=True)
b("reactor", (-1.05, 19.4, -4.75), (2.1, 2.1, .8), ["s", reactor(0, 20.45, 1, 8, "s", heart=.6)])
b("chest", (2.4, 22.9, -3), (2.3, 1.2, 4.8), ["s"], rot=(0, 0, -10), pair=True)
# waist in vertical red and white bars
b("chest", (-3, 13, -3.4), (6, 4.9, 1), ["r", on("front", field(lambda x, y: ("s", 3 if y > 17.4 else 2) if .5 < abs(x) < 1.2 or 1.9 < abs(x) < 2.6 else None))])
b("chest", (3, 13, -2.8), (1.4, 4.9, 5.6), ["r", plates("left right", ("s", 2, [(-2.8, 15.8), (2.8, 15.8), (2.8, 15.1), (-2.8, 15.1)]))], pair=True)
b("chest", (-2, 16.6, -3.7), (4, 1.4, 1), ["p"])
b("chest", (-4.4, 11.2, -2.9), (8.8, 1.8, 5.8), ["p", plates("front", ("s", 2, [(0, 12.7), (1.2, 12.7), (1.2, 11.6), (0, 11.6)]))])
b("chest", (-1.1, 10.7, -3.1), (2.2, 1.5, .9), ["r"])
# back
b("chest", (-3.9, 17.8, 2.8), (7.8, 5.6, 1), ["p", on("back", star(0, 20.8, 1.9))])
b("chest", (-3.4, 13, 2.5), (6.8, 4.8, 1.2), ["r", on("back", field(lambda x, y: ("s", 2) if .9 < abs(x) < 1.7 or 2.6 < abs(x) < 3.4 else None))])
b("chest", (-5.2, 20, 3.8), (1.5, 6, 1.4), ["s"])
b("boosters", (1.9, 18, 3.6), (1.6, 1.8, .9), ["s", on("back down", field(lambda x, y: ("g", 3) if abs(abs(x) - 2.7) < .5 else None))], pair="same")
# turret
b("shoulder_pods", (-8.2, 25.8, 1), (2.8, 2.8, 4.4), ["p", plates("right left", ("s", 2, [(1, 27.5), (5.4, 27.5), (5.4, 26.9), (1, 26.9)]), mid=None)])
b("shoulder_pods", (-7.8, 26.2, -2), (2, 2, 3.2), ["s"])
for x in (-7.7, -6.7):
    b("shoulder_pods", (x, 26.9, -8.8), (.8, .8, 7), ["d"])
b("shoulder_pods", (-7.9, 28.5, 1.6), (2.2, .8, 2.8), ["r"])
# arms: blue cap with a star, red sleeve, blue gauntlet
b("arm", (4.1, 13.6, -2.2), (4.1, 10.4, 4.4), ["d"])
b("arm", (4.1, 20.7, -3), (4.8, 3.1, 6), ["p", on("left", star(0, 22.2, 1.5)), plates("front back", ("s", 2, [(4, 21.2), (9, 21.2), (9, 20.7), (4, 20.7)]), mid=None)])
b("arm", (4.6, 23.7, -2.1), (3.6, .8, 4.2), ["r"])
b("arm", (5, 19.6, -2.6), (4, 1.3, 5.2), ["s"], rot=(0, 0, 8))
b("arm", (4.2, 17.2, -2.4), (4, 2.6, 4.8), ["r", plates("left", ("/", [(-1, 19.8), (-1, 17.2)]), ("/", [(1, 19.8), (1, 17.2)]))])
b("arm", (4, 13.3, -2.7), (4.6, 3.9, 5.4), ["p", plates("front left back", ("s", 2, [(-3, 17.2), (9, 17.2), (9, 16.5), (-3, 16.5)]), mid=None), plates("front", ("/", [(5.8, 16.5), (6.4, 13.3)]), mid=None)])
b("arm", (8.4, 13.8, -3.4), (1.2, 1.5, 5.6), ["r", on("front", "d")])
b("hand", (4.1, 11.4, -2.2), (4.2, 2, 4.4), ["r", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.05 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.1, -2.6), (3.2, .9, .9), ["s"])
b("hand", (5.2, 11, -.9), (1.9, .5, 1.9), ["s", on("down", "g")])
# legs: blue cuisse, silver knee, red boots
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.2, -2.6), (4.2, 4.8, 5.2), ["p", plates("front", ("r", 2, [(.1, 12), (1, 12), (.6, 8.4), (.1, 8.4)]), ("s", 2, [(3.4, 12), (4.3, 12), (4.3, 9.6)]), mid=None), plates("left", ("r", 2, [(-.6, 12), (.6, 12), (.6, 7.2), (-.6, 7.2)]))])
b("leg", (1.3, 8, -3), (2.1, 3.2, .8), ["p", plates("front", ("/", [(1.3, 9.4), (3.4, 9.9)]), mid=None)])
b("leg", (4.1, 8.4, -1.6), (.8, 2.8, 3.2), ["s"])
b("leg", (.5, 5.4, -3), (3.4, 2, 1.1), ["s", plates("front", ("p", 2, [(0, 7), (.8, 7), (.8, 5.9), (0, 5.9)]), mid=2.2)])
b("leg", (.3, 4.9, 1.6), (3.5, 2.4, .9), ["r"])
b("boot", (.05, .9, -2.5), (4.2, 4.5, 5), ["r", plates("front left back", ("s", 2, [(-3, 5.4), (5, 5.4), (5, 4.7), (-3, 4.7)]), mid=None), plates("left", ("/", [(-2.5, 2.6), (2.5, 2.6)]))])
b("boot", (1.1, 1.4, -2.9), (2.1, 3, .8), ["r", plates("front", ("s", 2, [(0, 3.8), (.5, 3.8), (.5, 2), (0, 2)]), mid=2.15)])
b("boot", (4, 1.2, -1.2), (.7, 3.2, 2.6), ["p"])
b("boot", (.7, 1.4, 2.2), (2.9, 3.2, .9), ["r"])
b("boot", (0, -.3, -2.8), (4.3, 1.4, 5.5), ["p"])
b("boot", (.9, -.7, -1.3), (2.4, .5, 2.6), ["d", on("down", "g")])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.4, -4.9), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.7, 18, 4.3))])
