"""The slice of the thruster flames: a round white glow, coloured by ThrusterFlame."""
import math
from png import save

SIZE = 32


def glow(x, y):
    d = math.hypot(x - SIZE / 2 + 0.5, y - SIZE / 2 + 0.5) / (SIZE / 2 - 0.5)
    t = min(1, max(0, (d - 0.35) / 0.65))
    return 255, 255, 255, 255 * (1 - t * t * (3 - 2 * t))


save("particle/thruster_flame_0.png", SIZE, SIZE, glow)
