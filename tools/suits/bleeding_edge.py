import math

from suitkit import Suit, field, on, reactor

S = Suit("bleeding_edge", 'Bleeding Edge "Linfa"', 'Bleeding Edge "Sap"', dict(p="#232a4d", s="#7ccf3f", v="#35406e", d="#12152a", g="#d6ff7a"), nano=True)


def vein(*pts, forks=(), wide=.2):
    """Sap vein: thick at the root, thin at the end; forks leave from inner points."""
    def seg(a, b, p, q):
        dx, dy = q[0] - p[0], q[1] - p[1]
        t = max(0, min(1, ((a - p[0]) * dx + (b - p[1]) * dy) / (dx * dx + dy * dy)))
        return math.hypot(a - p[0] - t * dx, b - p[1] - t * dy)

    def draw(a, b):
        for n in range(len(pts) - 1):
            d = seg(a, b, pts[n], pts[n + 1])
            if d < wide * (1 - n / len(pts) * .5):
                return "s", 4 if d < .08 else 3
        for i, end in forks:
            if seg(a, b, pts[i], end) < .12:
                return "s", 2
        return None
    return field(draw)


def bark(c):
    """Soft swellings, darker towards the lower edge."""
    c.each(lambda a, b: 1 if math.sin(a * 1.1 + b * .7) + math.sin(b * 1.3 - a * .5) > 1.35 else -1 if math.sin(a * 1.1 + b * .7) + math.sin(b * 1.3 - a * .5) < -1.45 else None)


def slit(c):
    """Opening in the skin: dark lips and the light of the sap inside."""
    c.fill("d")
    if c.w > 2 and c.h > 2:
        c.rect(1, 1, c.w - 2, c.h - 2, "g", 3)
    elif c.h > 1:
        c.rect(0, c.h // 2, c.w, 1, "g", 3)


b = S.box
S.helmet("p", "v", "s")
# --- chest: muscles, not plates; two long slits where the weapons grow
b("chest", (-4, 11.6, -2.3), (8, 12.6, 4.6), ["d"])
b("chest", (-4.7, 18.6, -2.8), (9.4, 5.4, 5.5), ["p", bark])
b("chest", (.3, 18.8, -4), (4.2, 4.9, 1.6), ["p", bark, on("front", vein((.8, 19.6), (2, 20), (3, 21.4), (4.2, 23), forks=((1, (3, 19.2)), (2, (4.2, 21.2))))), on("front", vein((-.8, 19.6), (-2, 20.4), (-2.8, 22), (-2.6, 23.6), forks=((1, (-3.8, 20)), (2, (-4.2, 22.8)))))], rot=(0, -17, 6), pivot=(.3, 21, -4), pair=True)
b("chest", (-1.2, 18.2, -4.7), (2.4, 5.2, 1), ["v", bark])
b("reactor", (-1.2, 19.2, -5), (2.4, 3.2, .6), ["s", reactor(0, 20.8, 1.35, 1, "s", lambda x, y: math.hypot(x * 1.25, y * .86), heart=.6)])
b("chest", (1.5, 17.4, -4), (3, .9, .9), [slit], rot=(0, -12, 24), pair=True)
b("chest", (.2, 14.9, -3.4), (2.9, 2.9, 1.1), ["v", bark], rot=(0, -8, 7), pair=True)
b("chest", (.2, 12.4, -3.2), (2.5, 2.7, 1), ["p", bark, on("front", vein((.2, 14.8), (1.2, 13.8), (2.4, 12.6))), on("front", vein((-.2, 14.8), (-.9, 13.6), (-2.2, 13)))], rot=(0, -8, 5), pair=True)
b("chest", (2.9, 12.8, -2.4), (1.6, 5.4, 4.8), ["p", bark, on("left right", vein((-1.8, 17.6), (-.2, 16), (.2, 14), (1.6, 13), forks=((1, (1.6, 16.6)),)))], pair=True)
b("chest", (-3.8, 11.3, -2.6), (7.6, 1.6, 5.2), ["v", bark])
b("chest", (-2.8, 23.8, -2.4), (5.6, .9, 4.8), ["p", bark])
# --- back: a spine with roots, two half-open pods
b("chest", (-.9, 12.4, 2.4), (1.8, 11.2, 1.7), ["v", on("back", vein((0, 23.4), (.3, 20), (-.3, 17), (0, 12.6), forks=((1, (.8, 18.6)), (2, (-.8, 15.4)))))])
b("chest", (1, 17, 2.5), (3.3, 6, 2.2), ["p", bark, on("back", vein((1, 22.4), (2.4, 21), (3, 18.8), (4, 17.4), forks=((1, (3.8, 22)),))), on("back", vein((-1, 21.4), (-2.6, 20.6), (-3, 18), (-2.2, 17.2), forks=((1, (-4, 21.4)),)))], rot=(0, 9, 5), pair=True)
b("chest", (2, 18, 4.5), (1.3, 4, .7), [slit], rot=(0, 9, 14), pair=True)
b("chest", (1.2, 14, 2.4), (2.6, 3.2, 1.4), ["v", bark], rot=(0, 9, 12), pair=True)
b("chest", (3.6, 22.8, 1.4), (1, 3.4, 1.2), ["v"], rot=(-30, 0, -22), pair=True)
b("boosters", (1.6, 12.6, 2.6), (1.6, 1.8, 1.3), ["d", on("down back", "g")], pair="same")
# --- arms: thorn of living metal at the elbow, a slit along the forearm
b("arm", (3.9, 13.6, -2), (4, 10.6, 4), ["d"])
b("arm", (4, 20.6, -2.7), (4.6, 3.4, 5.4), ["p", bark, on("left", vein((-2.4, 23.6), (-.8, 22.6), (.4, 21.4), (2.2, 21), forks=((1, (.8, 23.6)), (2, (0, 20.7)))))])
b("arm", (4.6, 23.6, -1.8), (3.2, 1.1, 3.6), ["v", bark])
b("arm", (8.2, 21.6, -1.5), (1, 1.9, 3), ["v"])
b("arm", (4.2, 18.2, -2.2), (3.8, 2.7, 4.4), ["v", bark])
b("arm", (4, 13.6, -2.5), (4.3, 4.6, 5), ["p", bark, on("left", vein((1.8, 18), (.8, 16.4), (-.4, 15.6), (-1.4, 13.8), forks=((1, (1.8, 14.6)),))), on("front", vein((4.6, 18), (5.6, 16.4), (6.6, 15.2), (7, 13.8)))])
b("arm", (8, 14.2, -.7), (.8, 3.6, 1.4), [slit], rot=(10, 0, 0))
b("arm", (5.4, 16.2, 2.2), (1.4, 1.4, 2.6), ["v"], rot=(24, 0, 0))
b("arm", (5.7, 16.9, 4.4), (.8, .8, 1.6), ["s"], rot=(24, 0, 0), pivot=(6.1, 16.9, 3.5))
b("hand", (3.8, 11.4, -2.2), (4.1, 2.5, 4.4), ["d", on("front left back", field(lambda a, y: ("p", 2) if y < 12.6 + math.sin(a * 2) * .3 else None))])
b("hand", (5, 11, -1), (2, .6, 2), ["s", on("down", "g")])
# --- legs
b("leg", (.02, 4.6, -2.1), (3.9, 7.6, 4.2), ["d"])
b("leg", (.1, 7, -2.7), (4.1, 4.9, 5.2), ["p", bark, on("front", vein((3.6, 11.7), (2.8, 10.2), (1.6, 9), (1.4, 7.2), forks=((1, (1.2, 10.8)), (2, (3.2, 7.8))))), on("left", vein((-2.2, 11.7), (-.6, 10), (.4, 8.6), (1.8, 7.2), forks=((1, (1.4, 10.8)),)))])
b("leg", (4, 8, -1.6), (.8, 3, 3), ["v"], rot=(0, 0, -6))
b("leg", (.6, 4.9, -3), (2.9, 2.5, 1.4), ["v", bark])
b("boot", (.1, -.3, -2.4), (4, 5.2, 4.8), ["p", bark, on("left", vein((1.6, 4.7), (.4, 3.2), (-.6, 2), (-1.8, .2), forks=((1, (1.6, 1.8)),)))])
b("boot", (.7, 1.4, -3), (2.7, 3, .9), ["v", on("front", vein((2.8, 4.2), (2, 3), (1.8, 1.6)))])
b("boot", (1.1, 1.6, 2.2), (1.8, 2.8, 1.1), [slit])
b("boot", (.4, -.4, -4.3), (3.3, 1.6, 2.2), ["p", bark])
b("boot", (1.3, -.4, -5), (1.5, 1, 1), ["v"])
b("boot", (1, -.6, -1.4), (2.2, .4, 2.8), ["d", on("down", "g")])
S.points.update(hand=(6, 11, 0), core=(0, 20.8, -5.1), thrust=[("boot", (2.1, -.6, 0)), ("chest", (2.4, 12.6, 3.3))])
