"""Draws the white 32x32 icons of the ability wheel from simple shapes. Needs only Python.

Usage: python tools/gen_ability_icons.py [name ...]
"""
import math, pathlib, struct, sys, zlib

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/textures/gui/ability"
SS = 4  # samples per pixel and axis


def line(width, *pts):
    """A stroke through the points, with round ends."""
    def inside(x, y):
        for (ax, ay), (bx, by) in zip(pts, pts[1:]):
            dx, dy = bx - ax, by - ay
            t = max(0, min(1, ((x - ax) * dx + (y - ay) * dy) / ((dx * dx + dy * dy) or 1)))
            if math.hypot(x - ax - t * dx, y - ay - t * dy) <= width / 2:
                return True
        return False
    return inside


def poly(*pts):
    def inside(x, y):
        hit = False
        for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
            if (ay > y) != (by > y) and x < (bx - ax) * (y - ay) / (by - ay) + ax:
                hit = not hit
        return hit
    return inside


def disc(cx, cy, r):
    return lambda x, y: math.hypot(x - cx, y - cy) <= r


def ring(cx, cy, r, width, a0=0, a1=360):
    """An arc from a0 to a1 degrees, clockwise from the right."""
    def inside(x, y):
        return abs(math.hypot(x - cx, y - cy) - r) <= width / 2 and (math.degrees(math.atan2(y - cy, x - cx)) - a0) % 360 <= a1 - a0
    return inside


def box(x0, y0, x1, y1, r=0):
    def inside(x, y):
        dx, dy = max(x0 + r - x, 0, x - x1 + r), max(y0 + r - y, 0, y - y1 + r)
        return math.hypot(dx, dy) <= r if r else x0 <= x <= x1 and y0 <= y <= y1
    return inside


def cut(shape, *holes):
    return lambda x, y: shape(x, y) and not any(h(x, y) for h in holes)


def fist(x, y, s=1.0):
    """A closed hand seen from the side, knuckles to the right."""
    return cut(box(x, y, x + 11 * s, y + 11 * s, 2.5 * s), *[box(x + 5 * s, y + k * s - .35, x + 11 * s, y + k * s + .35) for k in (3, 5.7, 8.4)])


def missile(x, y, n=9):
    """Flying to the right."""
    return [box(x, y - 1.6, x + n, y + 1.6), poly((x + n, y - 1.6), (x + n + 4, y), (x + n, y + 1.6)), poly((x - 1, y - 4), (x + 3, y - 1), (x + 3, y + 1), (x - 1, y + 4), (x + .8, y))]


SPEED = [line(1.4, (2, 9), (8, 9)), line(1.4, (1, 16), (8, 16)), line(1.4, (2, 23), (8, 23))]
ICONS = {
    "claw_dash": SPEED[:0] + [line(1.3, (2, 12), (9, 12)), line(1.3, (1, 20), (8, 20))] + [poly((10 + k * 6, 27), (16 + k * 6, 4), (14.5 + k * 6, 27)) for k in range(3)],
    "bull_charge": [poly((12, 8), (24, 16), (12, 24)), ring(27, 16, 3, 1.6, 270, 450), line(2, (20, 10), (27, 4)), line(2, (20, 22), (27, 28))] + SPEED,
    "rapid_punches": [fist(16, 3, .9), fist(10, 17, .9), line(1.3, (3, 6), (12, 6)), line(1.3, (6, 10), (12, 10)), line(1.3, (1, 20), (7, 20)), line(1.3, (3, 24), (7, 24))],
    "wide_dig": [cut(box(3, 3, 29, 29, 1), *[box(3 + 9 * i + .6, 3 + 9 * j + .6, 11 + 9 * i - .6, 11 + 9 * j - .6) for i in range(3) for j in range(3) if (i, j) != (1, 1)])],
    "sonar": [disc(16, 16, 2.6), ring(16, 16, 7, 1.6), ring(16, 16, 12.5, 1.6), line(1.6, (16, 16), (25, 7)), disc(22, 21, 1.6)],
    "torpedoes": missile(12, 10, 11) + missile(7, 21, 11) + [disc(3, 9, 1.4), disc(7, 12, 1), disc(2, 22, 1), disc(3, 17, 1.4)],
    "hold_grip": [disc(16, 16, 4), ring(16, 16, 10, 2.6, 20, 160), ring(16, 16, 10, 2.6, 200, 340), line(2.4, (6, 13), (9, 16)), line(2.4, (26, 13), (23, 16)), line(2.6, (16, 26), (16, 30))],
    "evade_split": [box(13, 2, 19, 8, 1.5), box(11, 11, 21, 20, 1.5), box(3, 9, 7, 19, 1.5), box(25, 9, 29, 19, 1.5), box(9, 23, 14, 30, 1.5), box(18, 23, 23, 30, 1.5)],
    "piece_throw": [box(17, 9, 28, 21, 3), line(1.4, (3, 11), (13, 11)), line(1.4, (6, 15), (13, 15)), line(1.4, (3, 19), (13, 19)), ring(15, 17, 11, 1.6, 40, 130), poly((5, 21), (11, 24), (5, 29))],
    "mech_flight": [box(9, 4, 23, 15, 3), box(9, 17, 14, 21, 1), box(18, 17, 23, 21, 1), poly((9, 22), (14, 22), (11.5, 30)), poly((18, 22), (23, 22), (20.5, 30)), line(1.4, (4, 8), (4, 18)), line(1.4, (28, 8), (28, 18))],
    "twin_pulse": [box(3, 5, 10, 12, 2), box(3, 20, 10, 27, 2), line(1.6, (11, 8.5), (18, 15)), line(1.6, (11, 23.5), (18, 17)), box(17, 13.5, 30, 18.5, 2.5)],
    "arm_rocket": [fist(17, 8, 1.1), box(6, 9.5, 16.5, 18.5, 1), poly((5, 10), (5, 18), (0, 20), (2, 14), (0, 8)), line(1.4, (3, 24), (13, 24)), line(1.4, (7, 28), (17, 28))],
    "drone_cannon": [disc(6, 6, 2.6), disc(6, 26, 2.6), disc(13, 3.5, 2.6), disc(13, 28.5, 2.6), box(6, 13, 22, 19, 2), line(1.4, (6, 8), (9, 13)), line(1.4, (6, 24), (9, 19)), line(1.4, (13, 6), (14, 13)), line(1.4, (13, 26), (14, 19)), poly((23, 11), (31, 16), (23, 21))],
    "spare_arm": [box(12, 9, 20, 22, 2), fist(11, 22, .8), poly((16, 0), (22, 6), (18, 6), (18, 8), (14, 8), (14, 6), (10, 6)), line(1.4, (5, 10), (5, 20)), line(1.4, (27, 10), (27, 20))],
    "nano_hammer": [box(8, 3, 28, 13, 1.5), line(3, (18, 12), (18, 29)), disc(5, 6, 1), disc(4, 10, 1), disc(14, 27, 1), disc(22, 24, 1)],
    "nano_thruster": [poly((6, 3), (26, 3), (22, 14), (10, 14)), poly((11, 16), (21, 16), (16, 31)), disc(5, 18, 1), disc(27, 18, 1), disc(8, 23, 1), disc(24, 23, 1)],
    "nano_panels": [box(13.5, 10, 18.5, 24, 1.5)] + [line(1.4, (16, 13 + 4 * k), (16 + side * 9, 6 + 9 * k)) for k in range(3) for side in (-1, 1)] + [box(16 + side * 11 - 3, 3 + 9 * k, 16 + side * 11 + 3, 9 + 9 * k, 1) for k in range(3) for side in (-1, 1)],
    "nano_conductor": [poly((18, 1), (8, 16), (15, 16), (12, 31), (24, 12), (17, 12), (22, 1)), line(1.4, (3, 6), (3, 24)), line(1.4, (29, 6), (29, 24)), disc(3, 5, 1.6), disc(29, 5, 1.6)],
    "nano_rams": [box(3, 3, 17, 14, 2.5), box(15, 18, 29, 29, 2.5), box(18, 5, 21, 12), box(30, 20, 31.5, 27), line(1.4, (22, 8.5), (28, 8.5)), line(1.4, (3, 21), (12, 21)), line(1.4, (5, 26), (12, 26))],
    "nano_clamp": [box(11, 1, 21, 9, 1.5), line(3, (12, 9), (5, 18)), line(3, (5, 18), (12, 29)), line(3, (20, 9), (27, 18)), line(3, (27, 18), (20, 29)), disc(16, 19, 3)],
    "nano_drones": [disc(16, 16, 3), ring(16, 16, 11, 1)] + [poly((16, 0), (19, 5), (16, 10), (13, 5)), poly((32, 16), (27, 19), (22, 16), (27, 13)), poly((16, 32), (13, 27), (16, 22), (19, 27)), poly((0, 16), (5, 13), (10, 16), (5, 19))],
}


def png(shapes):
    rows = b""
    for y in range(32):
        rows += b"\0"
        for x in range(32):
            hits = sum(any(s(x + (i + .5) / SS, y + (j + .5) / SS) for s in shapes) for i in range(SS) for j in range(SS))
            rows += bytes((255, 255, 255, round(255 * hits / SS ** 2)))
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 32, 32, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b"")


if __name__ == "__main__":
    for name in sys.argv[1:] or ICONS:
        (OUT / f"{name}.png").write_bytes(png(ICONS[name]))
        print(name)
