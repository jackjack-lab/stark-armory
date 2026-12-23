"""Draws the dressing platform, its arms and the crude frame."""
import math, random
from png import mix, save

STEEL, DARK, ORANGE = (118, 124, 134), (34, 38, 46), (216, 138, 40)
ARMS = [(24 + sx * 17, 24 + dz * 14) for sx in (-1, 1) for dz in (-1, 0, 1)]


def grain(x, y, seed=0):
    return random.Random(x * 131 + y * 7919 + seed).random() - 0.5


def top(x, y):
    base = mix(STEEL, DARK, 0.42 + 0.1 * grain(x, y))
    edge = min(x, y, 47 - x, 47 - y)
    if edge == 0:
        return (*mix(STEEL, (255, 255, 255), 0.12), 255)
    if edge == 1:
        return (*DARK, 255)
    for ax, ay in ARMS:
        dx, dy = x + 0.5 - ax, y + 0.5 - ay
        far = max(abs(dx), abs(dy))
        if far < 4.5:
            seam = far > 3.6 or abs(dy) < 0.6
            return (*(DARK if seam else mix(STEEL, DARK, 0.2 + 0.1 * grain(x, y, 3))), 255)
        if far < 5.6:
            return (*(ORANGE if (x + y) % 4 < 2 else DARK), 255)
    r = math.hypot(x + 0.5 - 24, y + 0.5 - 24)
    if 8.2 < r < 9.2:
        return (150, 214, 236, 255)
    if r < 8.2:
        return (*mix(STEEL, DARK, 0.25 + (0.25 if (x // 2 + y // 2) % 2 else 0.0)), 255)
    if 9.2 <= r < 10.2 or x in (15, 32) and 2 < y < 45 and r > 11:
        return (*DARK, 255)
    return (*base, 255)


def side(x, y):
    if y == 0 or x == 0:
        return (*STEEL, 255)
    if y in (5, 10):
        return (*DARK, 255)
    return (*mix(STEEL, DARK, 0.5 + 0.12 * grain(x, y)), 255)


def arm(x, y):
    u, v = x % 16, y % 16
    if y < 16 and x < 16:  # casing
        if u in (0, 15) or v in (0, 15):
            return (*mix(ORANGE, DARK, 0.45), 255)
        return (*(DARK if v in (4, 11) else mix(ORANGE, (255, 214, 130), 0.2 * (8 - u) / 8 + 0.1 * grain(x, y))), 255)
    if y < 16:  # piston
        return (*mix((206, 212, 220), (92, 98, 110), abs(u - 5) / 11), 255)
    if x < 16:  # joint
        r = math.hypot(u - 7.5, v - 7.5)
        return (*((176, 184, 194) if r < 3 else DARK if r < 5 else mix(STEEL, DARK, 0.4 + 0.1 * grain(x, y))), 255)
    depth = min(u, v, 15 - u, 15 - v) / 7  # pit
    return (*mix((60, 64, 72), (4, 5, 7), min(1, depth * 1.8)), 255)


def rust(x, y):
    n = grain(x // 2, y // 2, 9) + 0.5 * grain(x, y, 5)
    c = mix((112, 106, 102), (142, 84, 48), max(0, min(1, 0.4 + n)))
    return (*mix(c, (40, 34, 32), 0.45 if x % 8 == 0 or y % 8 == 0 else 0), 255)


def icon(x, y):
    # The platform seen at an angle, with one arm up.
    if 8 <= y <= 13:
        half = 7.5 - abs(y - 10.5) * 0.9
        if abs(x - 7.5) <= half:
            if y >= 12:
                return (*DARK, 255)
            return (150, 214, 236, 255) if abs(x - 7.5) < 2.5 and y in (9, 10) else (*STEEL, 255)
    if (x, y) in {(12, 8), (12, 7), (12, 6), (12, 5), (11, 4), (10, 3), (9, 3), (8, 3), (3, 8), (3, 7), (3, 6), (4, 5), (5, 5)}:
        return (*ORANGE, 255)
    return (210, 216, 224, 255) if (x, y) in {(7, 3), (7, 2), (7, 4), (6, 5), (6, 4), (6, 6)} else (0, 0, 0, 0)


save("block/dressing_platform_top.png", 48, 48, top)
save("block/dressing_platform_side.png", 16, 16, side)
save("entity/platform_arm.png", 32, 32, arm)
save("block/crude_frame.png", 16, 16, rust)
save("item/dressing_platform.png", 16, 16, icon)
