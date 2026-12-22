"""Mark XXII "Hot Rod": black lacquer like a War Machine to come, wide low reactor, red gauntlets and boots with painted flames."""
import math

from suitkit import Suit, field, on, plates, reactor

S = Suit("mark_22", 'Mark XXII "Meteora"', 'Mark XXII "Meteor"', dict(p="#231d1f", r="#b3221b", o="#f08a24", y="#f7cf4a", l="#c4c6ca", d="#141113", g="#f6fbff"), metal=("p", "l", "d"))
b = S.box
S.helmet("p", "l")
slab = lambda x, y: max(abs(x) * .62, abs(y) * 1.15)


def flames(base, high):
    """Tongues of fire licking upwards from base, yellow at the root."""
    def lick(a, y):
        t = (y - base) / high
        reach = .55 + .45 * math.sin(a * 3.4) * math.cos(a * 1.3 + 1)
        return None if t > reach else ("o", 3) if t > reach - .22 else ("y", 3) if t > reach - .42 else ("o", 2) if t > reach - .62 else None
    return on("front left back", field(lick))


b("chest", (-4.1, 11.8, -2.4), (8.2, 12.2, 4.8), ["d"])
b("chest", (-4.6, 18.8, -2.9), (9.2, 5, 5.8), ["p", plates("front back", ("/", [(2.6, 23.8), (3.4, 21), (4.6, 20)]))])
b("chest", (.02, 18.4, -4), (4, 4.4, 1.4), ["p", plates("front", ("+", [(1.4, 22.4), (3.8, 22.2)]), ("/", [(.9, 19.2), (2.2, 18.8), (4, 19.8)]))], rot=(0, -10, 0), pivot=(0, 20, -4), pair=True)
b("chest", (-2.4, 19.2, -4.3), (4.8, 2.6, .8), ["l", plates("front", ("p", 2, [(0, 19.7), (1.6, 19.7), (1.2, 19.2), (0, 19.2)]))])
b("reactor", (-1.9, 19.5, -4.65), (3.8, 2, .7), ["l", reactor(0, 20.5, .95, 14, "p", slab, .5)])
b("chest", (2.2, 22.9, -3), (2.2, 1.2, 4.6), ["l", on("front left right", "p")], rot=(0, 0, -9), pair=True)
# belly
b("chest", (-2.4, 15.6, -3.5), (4.8, 2.4, 1), ["p", plates("front", ("/", [(1, 18), (1.4, 15.6)]))])
b("chest", (-2, 13, -3.3), (4, 2.4, .9), ["p", plates("front", ("/", [(1, 15.4), (.7, 13)]), ("/", [(1, 14.2), (2, 14.2)]))])
b("chest", (2.2, 13, -2.8), (2, 5.2, 5.4), ["p", plates("front left right", ("/", [(-3, 15.8), (5, 15.8)]), mid=None)], pair=True)
b("chest", (-4.2, 11.3, -2.7), (8.4, 1.8, 5.4), ["p", plates("front", ("l", 2, [(2.4, 13.1), (4.2, 13.1), (4.2, 11.9)]))])
b("chest", (-1, 10.7, -2.9), (2, 1.5, .9), ["p"])
# back: ammo box of the prototype, exhausts in chrome
b("chest", (-3.8, 18, 2.6), (7.6, 5.4, 1), ["p"])
b("chest", (-2.2, 18.6, 3.5), (4.4, 4.2, 1.4), ["p", plates("back", ("/", [(1.1, 22.8), (1.1, 18.6)]), ("r", 2, [(0, 21.4), (.8, 21.4), (.8, 20), (0, 20)]))])
b("chest", (2.6, 14.6, 2.6), (1.2, 7.4, 1.2), ["l", on("down", "d")], rot=(0, 0, 6), pair=True)
b("boosters", (1.9, 13.4, 2.5), (1.4, 1.4, 1.4), ["l", on("down", "g")], pair="same")
b("chest", (-1.2, 13, 2.4), (2.4, 5, .9), ["p", on("back", field(lambda x, y: -2 if y % 1 < .25 else None))])
# arms: black shoulder, red forearm on fire
b("arm", (4.1, 13.6, -2.1), (4, 10.4, 4.2), ["d"])
b("arm", (4.1, 20.7, -3), (5, 3.1, 6), ["p", plates("left", ("/", [(-3, 22.2), (3, 22.2)]), ("+", [(-2, 23.2), (2, 23.2)]))])
b("arm", (4.7, 23.7, -2.2), (3.6, .8, 4.4), ["p"])
b("arm", (5.1, 19.5, -2.6), (4, 1.4, 5.2), ["p"], rot=(0, 0, 5))
b("arm", (4.2, 17.4, -2.4), (4, 2.3, 4.8), ["p", plates("left front", ("/", [(-3, 18.4), (9, 18.4)]), mid=None)])
b("arm", (4, 13.2, -2.7), (4.6, 4.4, 5.4), ["r", flames(13.2, 4.6)])
b("arm", (4.5, 16.8, -2.95), (3.9, .9, 5.9), ["r"])
b("arm", (8.5, 13.4, -1.4), (.7, 3, 2.8), ["r", flames(13.4, 3.4)])
b("hand", (4.1, 11.4, -2.2), (4.2, 2, 4.4), ["p", on("front back", field(lambda x, y: -2 if (x - 4.1) % 1.05 < .2 and y < 12.8 else None))])
b("hand", (4.6, 12.2, -2.6), (3.2, .9, .9), ["r"])
b("hand", (5.2, 11, -.9), (1.9, .5, 1.9), ["l", on("down", "g")])
# legs: silver hip wedges, red from the thigh down
b("leg", (.02, 4.6, -2.1), (4, 7.6, 4.2), ["d"])
b("leg", (.1, 7.3, -2.6), (4.2, 4.7, 5.2), ["p", plates("front", ("/", [(1.6, 12), (1.2, 7.3)]), mid=2.2), plates("left", ("/", [(-2.6, 9), (2.6, 9)]))])
b("leg", (.5, 9.3, -3), (1.5, 2.5, .8), ["l"], rot=(0, 0, -8))
b("leg", (2.5, 9.3, -3), (1.5, 2.5, .8), ["l"], rot=(0, 0, -8))
b("leg", (1, 7.4, -2.9), (2.4, 1.8, .7), ["r"])
b("leg", (.5, 5.5, -2.9), (3.3, 2, 1.1), ["r", plates("front", ("/", [(1.6, 6.2), (0, 7)]), mid=2.1)])
b("leg", (.3, 4.9, 1.6), (3.5, 2.4, .9), ["p"])
b("boot", (.05, .9, -2.5), (4.1, 4.6, 5), ["r", flames(.9, 5)])
b("boot", (1.3, 1.1, -2.9), (1.6, 4.1, .7), ["r", flames(1.1, 4.4)])
b("boot", (.7, 1.6, 2.2), (2.8, 3.5, .8), ["p"])
b("boot", (3.9, 1, -.9), (.7, 1.4, 2.2), ["l"])
b("boot", (0, -.3, -3.4), (4.2, 1.4, 6), ["r"])
b("boot", (.4, -.3, -4.8), (3.4, 1.1, 1.7), ["r", on("up", field(lambda x, z: ("o", 3) if abs(x - 2.1) < .3 + (z + 4.8) * .5 else None))])
b("boot", (.9, -.7, -1.3), (2.4, .5, 2.6), ["d", on("down", "g")])
b("leg", (4.1, 9, -1.3), (.7, 2.4, 2.6), ["p", on("left", field(lambda z, y: ("l", 2) if .5 < math.hypot(z, y - 10.2) < .9 else None))])
S.points.update(hand=(6.2, 11, 0), core=(0, 20.5, -4.7), thrust=[("boot", (2.1, -.7, 0)), ("chest", (2.6, 13.4, 3.2))])
