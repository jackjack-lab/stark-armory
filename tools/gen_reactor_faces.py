"""Draws the faces of the reactor blocks: one picture for each size from 1x1 to 5x5 blocks and each level, 8 frames one under the other.
The frame runs only along the outer border; the core is a single one, as long as the face."""
import json, math, random
from png import TEXTURES, mix, save

FRAMES = 8
TIERS = {
    "palladium": ((122, 128, 138), (96, 208, 255)),
    "alloy": ((198, 166, 88), (255, 196, 96)),
    "new_element": ((172, 188, 196), (120, 255, 206)),
    "nanite": ((104, 96, 128), (200, 156, 255)),
}
DARK = (38, 43, 51)


def panel(x, y):
    return mix(DARK, (52, 58, 68), random.Random(x % 16 * 31 + y % 16 * 977).random() * 0.5)


def face(w, h, metal, light):
    W, H = w * 16, h * 16
    R = min(W, H) / 2 - 3.5
    straight = (W - H) / 2
    ring = R * 0.72
    around = 2 * math.pi * ring + 4 * straight
    coils = max(6, round(around / 7))

    def pixel(px, py):
        frame, y = divmod(py, H)
        edge = min(px, y, W - 1 - px, H - 1 - y)
        if edge == 0:
            return (*(c * (1.0 if px == 0 or y == 0 else 0.5) for c in metal), 255)
        if edge == 1:
            corner = (px % 16 in (1, 14) and y in (1, H - 2)) or (y % 16 in (1, 14) and px in (1, W - 2))
            return (*(c * (1.25 if corner else 0.75) for c in metal), 255)
        if edge == 2:
            return (18, 20, 26, 255)
        x, v = px + 0.5 - W / 2, y + 0.5 - H / 2
        over = max(0.0, abs(x) - straight)
        d = math.hypot(over, v) / R
        if d > 1.0:
            return (*panel(px, y), 255)
        # Position along the ring, for the coils that travel around it.
        if abs(x) <= straight:
            along = (x + straight) if v < 0 else 2 * straight + math.pi * ring + (straight - x)
        elif x > 0:
            along = 2 * straight + (math.atan2(v, x - straight) + math.pi / 2) * ring
        else:
            along = 4 * straight + math.pi * ring + (math.atan2(-v, -(x + straight)) + math.pi / 2) * ring
        phase = (along / around * coils + frame / FRAMES) % 1.0
        wave = 0.5 + 0.5 * math.cos(2 * math.pi * (d * 1.5 - frame / FRAMES))
        if d < 0.34:
            return (*mix(light, (255, 255, 255), 0.55 + 0.4 * wave * (1 - d)), 255)
        if d < 0.46:
            return (*mix(light, DARK, 0.45 - 0.35 * wave), 255)
        if d < 0.56:
            return (20, 23, 30, 255)
        if d < 0.86:
            return (*mix(light, (255, 255, 255), 0.15), 255) if phase < 0.5 else (*mix(light, DARK, 0.72), 255)
        return (*(c * 0.62 for c in metal), 255)

    return W, H, pixel


for tier, (metal, light) in TIERS.items():
    for w in range(1, 6):
        for h in range(1, w + 1):
            W, H, pixel = face(w, h, metal, light)
            save(f"entity/reactor/{tier}_{w}x{h}.png", W, H * FRAMES, pixel)
            if w == 1:
                save(f"block/arc_reactor_{tier}.png", W, H * FRAMES, pixel)
                (TEXTURES / f"block/arc_reactor_{tier}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3}}) + "\n", newline="\n")
save("block/arc_reactor_panel.png", 16, 16, lambda x, y: (*panel(x, y), 255))
