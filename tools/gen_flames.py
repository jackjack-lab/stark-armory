"""The fire that comes out of the thrusters: six frames, from white hot to the last red wisp."""
import math, random
from png import save

FRAMES = [((255, 253, 236), (255, 226, 130)), ((255, 240, 170), (255, 190, 66)), ((255, 214, 96), (255, 146, 34)),
          ((255, 176, 52), (240, 98, 20)), ((246, 122, 28), (196, 58, 16)), ((206, 74, 22), (112, 34, 18))]
for frame, (core, rim) in enumerate(FRAMES):
    rng = random.Random(40 + frame)
    bumps = [rng.uniform(-1, 1) for _ in range(7)]
    radius = (6.6, 7.4, 7.2, 6.6, 5.4, 4.0)[frame]

    def pixel(x, y):
        dx, dy = x - 7.5, y - 7.5
        angle = math.atan2(dy, dx)
        edge = radius + 0.9 * frame / 2 * sum(b * math.sin(angle * (k + 2) + k) for k, b in enumerate(bumps)) / 3
        d = math.hypot(dx, dy) / max(edge, 1)
        if d >= 1:
            return 0, 0, 0, 0
        t = min(1, max(0, (d - 0.35) / 0.5))
        return tuple(a + (b - a) * t for a, b in zip(core, rim)) + (255 if d < 0.72 else 150,)

    save(f"particle/thruster_flame_{frame}.png", 16, 16, pixel)
