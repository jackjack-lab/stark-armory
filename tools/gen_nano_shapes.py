"""Plates of the nanite shapes with their arrival map, and the blue field from whole to cracked."""
import math
import random

from png import save


def noise(x, y, seed=0):
    return random.Random(x * 7349 + y * 9151 + seed).random()


def plate(x, y):
    u, v = x % 32, y % 32
    rim = u in (0, 31) or v in (0, 31)
    if x >= 32 and y >= 32:  # light
        edge = min(u, v, 31 - u, 31 - v)
        g = 170 + min(85, edge * 22)
        return (g, g, g, 255)
    if y >= 32:
        return (160, 160, 160, 255)
    if x >= 32:  # inner machinery
        g = 40 if rim or v % 8 == 0 else 62 + int(16 * noise(x, y))
        return (g, g + 3, g + 9, 255)
    groove = v == 10 or v == 22 and u > 8 or u == 16 and v > 10 or u == 8 and v > 22
    light = v == 11 or v == 23 and u > 8 or u in (1,) or v == 1
    g = 96 if rim else 120 if groove else 246 if light else 212 + int(16 * noise(x // 2, y // 2)) - v // 3
    return (g, g, g, 255)


def front(x, y):
    """Red: when the nanites get there. Green: when they leave. Blue: shade of the bare cell."""
    v = (y % 32) / 31
    cell = noise(x // 2, y // 2, 5)
    form = 0.85 * v + 0.15 * cell
    back = 0.85 * (1 - v) + 0.15 * cell
    return (1 + round(form * 253), 1 + round(back * 253), round(255 * (0.4 + 0.6 * cell)), 255)


def cracks(step):
    rng = random.Random(11)
    lines = []
    for k in range(4 + 5 * step if step else 0):
        x, y = 64 + rng.uniform(-22, 22), 64 + rng.uniform(-22, 22)
        a = rng.uniform(0, math.tau)
        for _ in range(4 + 2 * step):
            nx, ny = x + math.cos(a) * 9, y + math.sin(a) * 9
            lines.append((x, y, nx, ny))
            x, y, a = nx, ny, a + rng.uniform(-0.9, 0.9)
    return lines


def near(px, py, seg):
    x0, y0, x1, y1 = seg
    dx, dy = x1 - x0, y1 - y0
    t = max(0, min(1, ((px - x0) * dx + (py - y0) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - x0 - t * dx, py - y0 - t * dy)


def field(step):
    lines = cracks(step)

    def pixel(x, y):
        r = math.hypot(x - 63.5, y - 63.5) / 63.5
        if r > 1:
            return (0, 0, 0, 0)
        # Hexagons, 14 pixels across.
        q, s = x / 14, y / 12.12
        best = sorted(math.hypot((x - (i + (j % 2) / 2) * 14), (y - j * 12.12)) for j in range(int(s) - 1, int(s) + 3) for i in range(int(q) - 1, int(q) + 3))
        line = max(0.0, 1 - (best[1] - best[0]) / 1.6)
        rim = max(0.0, (r - 0.9) / 0.1)
        a = 0.2 + 0.16 * r + 0.4 * line + 0.6 * rim
        color = [60 + 90 * line, 150 + 70 * line, 255]
        if lines:
            d = min(near(x, y, seg) for seg in lines)
            if d < 1.0:
                a, color = 0.98, [235, 250, 255]
            elif d < 2.4:
                a = max(a, 0.6)
        return (*(int(min(255, c)) for c in color), int(255 * min(1, a)))

    return pixel


save("entity/nano_plate.png", 64, 64, plate)
save("nano/plate_front.png", 64, 64, front)
for k in range(4):
    save(f"entity/nano_field_{k}.png", 128, 128, field(k))


def supercharged(x, y):
    poly = [(10, 0), (3, 9), (8, 9), (6, 17), (14, 7), (9, 7), (13, 0)]
    inside = False
    for (x0, y0), (x1, y1) in zip(poly, poly[1:] + poly[:1]):
        if (y0 > y + .5) != (y1 > y + .5) and x + .5 < (x1 - x0) * (y + .5 - y0) / (y1 - y0) + x0:
            inside = not inside
    return (127 + y * 5, 216, 255, 255) if inside else (0, 0, 0, 0)


save("mob_effect/supercharged.png", 18, 18, supercharged)
