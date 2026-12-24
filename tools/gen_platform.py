"""Draws the dressing platform, its arms, the crude frame, the carousel and the holographic table."""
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


def strip(front, back):
    """A platform in a row that runs from top to bottom; only its two ends have an edge."""
    def draw(x, y):
        edges = [(x, 1), (47 - x, 1)] + ([(y, 1)] if front else []) + ([(47 - y, 1)] if back else [])
        edge = min(e for e, _ in edges)
        if edge == 0:
            return (*mix(STEEL, (255, 255, 255), 0.12), 255)
        if edge == 1:
            return (*DARK, 255)
        for rail in (7, 41):
            far, end = abs(x + 0.5 - rail), (front and y < 4) or (back and y > 43)
            if end and far < 5.6 and ((front and y == 3) or (back and y == 44)):
                return (*(ORANGE if x % 4 < 2 else DARK), 255)
            if not end and far < 3.2:
                return (*(DARK if far > 2.4 or far < 0.6 else mix(STEEL, DARK, 0.2 + 0.1 * grain(x, y, 3))), 255)
            if not end and far < 4.6:
                return (*(ORANGE if (x + y) % 4 < 2 else DARK), 255)
        if x in (15, 32):
            return (*DARK, 255)
        if 15 < x < 32:
            r = math.hypot(x + 0.5 - 24, y + 0.5 - 24)
            if 5.2 < r < 6.2:
                return (150, 214, 236, 255)
            tread = (x // 2 + y // 2) % 2
            return (*mix(STEEL, DARK, 0.25 + (0.25 if tread else 0.0)), 255)
        # Seams every block, also across the joint between two platforms.
        return (*(DARK if y % 16 == 15 else mix(STEEL, DARK, 0.42 + 0.1 * grain(x, y))), 255)
    return draw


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
for part, ends in (("front", (True, False)), ("middle", (False, False)), ("back", (False, True))):
    save(f"block/dressing_platform_{part}.png", 48, 48, strip(*ends))
save("block/dressing_platform_side.png", 16, 16, side)
save("entity/platform_arm.png", 32, 32, arm)
save("block/crude_frame.png", 16, 16, rust)
save("item/dressing_platform.png", 16, 16, icon)


def carousel(x, y):
    u, v = x % 16, y % 16
    if y < 16 and x < 16:  # base and crown
        return (*(mix(STEEL, DARK, 0.3) if v in (0, 15) else mix((52, 56, 66), DARK, 0.5 + 0.3 * grain(x, y))), 255)
    if y < 16:  # plate, with a grip
        return (*mix(STEEL, DARK, 0.62 if (u // 2 + v // 2) % 2 else 0.36), 255)
    if x < 16:  # lamps, off and on
        on = x >= 8
        return (*((255, 226, 170) if on else (74, 66, 58)), 255) if y < 24 else (*DARK, 255)
    if u in (5, 10):  # column
        return (120, 208, 240, 255)
    return (*mix((226, 230, 236), (150, 156, 168), abs(u - 7.5) / 8 + 0.1 * grain(x, y)), 255)


def carousel_icon(x, y):
    rows = """
................
..GGGGGGGGGGGG..
.LGGLGGLGGLGGGL.
..D..........D..
....RR.WW.BB....
....RR.WW.BB....
...RRRR.WBBBB...
...RYYR.WBYYB...
...RRRR.WBBBB...
....RR.WW.BB....
....RR.WW.BB....
....RR.WW.BB....
.GGGGGGGGGGGGGG.
.GLGGLGGLGGLGGG.
..DDDDDDDDDDDD..
................""".split()
    ink = {".": (0, 0, 0, 0), "G": (*STEEL, 255), "D": (*DARK, 255), "L": (255, 226, 170, 255), "R": (176, 34, 34, 255), "Y": (232, 190, 90, 255), "B": (70, 82, 104, 255), "W": (206, 212, 220, 255)}
    return ink[rows[y][x]]


save("entity/carousel.png", 32, 32, carousel)
save("item/carousel.png", 16, 16, carousel_icon)


def module_top(x, y):
    if x in (0, 15) or y in (0, 15):
        return (*mix(STEEL, DARK, 0.75), 255)
    if (x, y) in {(2, 2), (13, 2), (2, 13), (13, 13)}:
        return (255, 226, 170, 255)
    return carousel(16 + x, y)


save("block/carousel_module_top.png", 16, 16, module_top)
save("block/carousel_module_side.png", 16, 16, lambda x, y: carousel(x, y))
save("block/carousel_post.png", 16, 16, lambda x, y: carousel(16 + (x - 6) * 4 + 2 if 6 <= x < 10 else 16 + x, 16 + y))


def holo_table(x, y):
    u, v = x % 16, y % 16
    if y < 16 and x < 16:  # casing, a panel with a thin seam
        return (*(mix((62, 68, 80), DARK, 0.2) if u in (0, 15) or v in (0, 15) else mix((44, 48, 58), DARK, 0.4 + 0.25 * grain(x, y))), 255)
    if y < 16:  # trim
        return (*mix((168, 176, 188), STEEL, 0.4 + 0.3 * grain(x, y) + 0.3 * v / 15), 255)
    if x < 16:  # glass with a grid
        far = math.hypot(u - 7.5, v - 7.5) / 10.6
        return (*mix((30, 116, 156) if u % 4 == 0 or v % 4 == 0 else (12, 52, 80), (96, 214, 250), max(0, 0.55 - far) * 0.9), 255)
    return (*mix((150, 234, 255), (224, 250, 255), 0.5 + 0.5 * grain(x, y)), 255)


def holo_table_icon(x, y):
    rows = """
................
......BB........
.....BBBB.......
.....BWWB.......
......BB........
....B.BB.B......
...B..BB..B.....
......BB........
.....B..B.......
.SSSSSSSSSSSSSS.
.SCCCCCCCCCCCCS.
.DLLLLLLLLLLLLD.
.DDDDDDDDDDDDDD.
....DDSSSSDD....
....DDDDDDDD....
...SSSSSSSSSS...""".split()
    ink = {".": (0, 0, 0, 0), "S": (*STEEL, 255), "D": (*DARK, 255), "C": (40, 130, 170, 255), "L": (150, 234, 255, 255), "B": (95, 217, 255, 220), "W": (224, 250, 255, 255)}
    return ink[rows[y][x]]


save("entity/holo_table.png", 32, 32, holo_table)
save("item/holo_table.png", 16, 16, holo_table_icon)


def platform_models():
    """Rows: the picture follows the row, whichever way each platform looks."""
    import json, pathlib
    base = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/starkarmory"
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    right = {"north": (1, 0), "east": (0, 1), "south": (-1, 0), "west": (0, -1)}
    back = {"north": (0, 1), "east": (-1, 0), "south": (0, -1), "west": (1, 0)}
    for part in ("front", "middle", "back"):
        for side in range(3):
            for depth in range(3):
                model = json.loads((base / f"models/block/dressing_platform_{side}{depth}.json").read_text())
                model["textures"]["top"] = f"starkarmory:block/dressing_platform_{part}"
                (base / f"models/block/dressing_platform_{part}_{side}{depth}.json").write_text(json.dumps(model, indent=2) + "\n", newline="\n")
    variants = {}
    # The top of the picture is where the row begins along Z, and where it ends along X.
    rows = {"single": None, "x_start": ("east", "back"), "x_middle": ("east", "middle"), "x_end": ("east", "front"),
            "z_start": ("north", "front"), "z_middle": ("north", "middle"), "z_end": ("north", "back")}
    for facing in turn:
        for side in range(3):
            for depth in range(3):
                for row, seen in rows.items():
                    name, look, s, d = "", facing, side, depth
                    if seen:
                        look, part = seen
                        x = right[facing][0] * (side - 1) + back[facing][0] * (depth - 1)
                        z = right[facing][1] * (side - 1) + back[facing][1] * (depth - 1)
                        s = right[look][0] * x + right[look][1] * z + 1
                        d = back[look][0] * x + back[look][1] * z + 1
                        name = part + "_"
                    entry = {"model": f"starkarmory:block/dressing_platform_{name}{s}{d}"}
                    if turn[look]:
                        entry["y"] = turn[look]
                    variants[f"depth={depth},facing={facing},row={row},side={side}"] = entry
    (base / "blockstates/dressing_platform.json").write_text(json.dumps({"variants": variants}, indent=2) + "\n", newline="\n")


platform_models()
