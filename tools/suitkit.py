"""Shared ground of the suit files in tools/suits: skeleton, boxes, per-face UV, five-tone ramps, line, bevel, rivet, export.

No motif and no shape lives here: those belong to each suit's own file.
Space: 1 unit = 1/16 block, y up, front = -z, x+ = the pilot's LEFT. Limbs are written on the x+ side and mirrored.
"""
import colorsys, functools, json, math, pathlib, re, struct, subprocess, zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/starkarmory"
ORIGINAL = ROOT / "art/original"
FACES = ("front", "back", "left", "right", "up", "down")
GEO_FACE = {"front": "north", "back": "south", "left": "west", "right": "east", "up": "up", "down": "down"}
SKELETON = [("armorHead", None, (0, 24, 0)), ("armorBody", None, (0, 24, 0)), ("armorRightArm", None, (-5, 22, 0)), ("armorLeftArm", None, (5, 22, 0)),
            ("armorRightLeg", None, (-1.9, 12, 0)), ("armorLeftLeg", None, (1.9, 12, 0)), ("armorRightBoot", None, (-1.9, 12, 0)), ("armorLeftBoot", None, (1.9, 12, 0)),
            ("helmet", "armorHead", (0, 24, 0)), ("faceplate", "helmet", (0, 32, -5)), ("chest", "armorBody", (0, 24, 0)), ("reactor", "chest", (0, 24, 0)),
            ("shoulder_pods", "chest", (0, 24, 0)), ("back_cannon", "chest", (0, 24, 0)), ("boosters", "chest", (0, 24, 0)), ("triangle_reactor", "chest", (0, 24, 0)),
            ("shoulder_rifle", "chest", (0, 24, 0)), ("right_arm", "armorRightArm", (-5, 22, 0)), ("right_hand", "right_arm", (-5, 22, 0)), ("minigun", "right_arm", (-5, 22, 0)),
            ("left_arm", "armorLeftArm", (5, 22, 0)), ("left_hand", "left_arm", (5, 22, 0)), ("claws", "left_hand", (5, 22, 0)), ("wrist_shield", "left_arm", (5, 22, 0)),
            ("gauntlet", "left_hand", (5, 22, 0)), ("right_leg", "armorRightLeg", (-1.9, 12, 0)), ("left_leg", "armorLeftLeg", (1.9, 12, 0)),
            ("right_boot", "armorRightBoot", (-1.9, 12, 0)), ("left_boot", "armorLeftBoot", (1.9, 12, 0))]
PARENT = {n: p for n, p, _ in SKELETON}
PIECE = {"helmet": "helmet", "faceplate": "helmet", "chest": "chest", "reactor": "chest", "shoulder_pods": "chest", "back_cannon": "chest", "boosters": "chest",
         "triangle_reactor": "chest", "shoulder_rifle": "chest", "right_arm": "right_arm", "minigun": "right_arm", "right_hand": "right_hand", "left_arm": "left_arm",
         "wrist_shield": "left_arm", "left_hand": "left_hand", "claws": "left_hand", "gauntlet": "left_hand", "right_leg": "right_leg", "left_leg": "left_leg",
         "right_boot": "right_boot", "left_boot": "left_boot"}
LIMBS = {"arm": ("left_arm", "right_arm"), "hand": ("left_hand", "right_hand"), "leg": ("left_leg", "right_leg"), "boot": ("left_boot", "right_boot")}
BODY = {"head": ((-4, 24, -4), (4, 32, 4)), "body": ((-4, 12, -2), (4, 24, 2)), "right_arm": ((-8, 12, -2), (-4, 24, 2)), "left_arm": ((4, 12, -2), (8, 24, 2)),
        "right_leg": ((-3.9, 0, -2), (.1, 12, 2)), "left_leg": ((-.1, 0, -2), (3.9, 12, 2))}


NOT_V = {"mark_1", "mark_9", "mark_11", "mark_13", "mark_14", "mark_15", "mark_16", "mark_17", "mark_23", "mark_24", "mark_25", "mark_26", "mark_28", "mark_29", "mark_33",
         "mark_34", "mark_35", "mark_36", "mark_37", "mark_38", "mark_41", "mark_44", "mark_48", "iron_monger", "iron_patriot", "space_armor", "stealth_armor", "superior_iron_man", "thorbuster", "war_machine_mk2"}


def rgba(path):
    """The raw RGBA bytes of a PNG: through Pillow, or ffmpeg where Pillow is missing."""
    try:
        from PIL import Image
        return Image.open(path).convert("RGBA").tobytes()
    except ImportError:
        return subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-f", "rawvideo", "-pix_fmt", "rgba", "-"], capture_output=True, check=True).stdout


def write_png(path, w, h, px):
    raw = b"".join(b"\0" + bytes(px[y * w * 4:(y + 1) * w * 4]) for y in range(h))
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def ramp(color):
    """Five tones: shadows turn towards blue, lights towards yellow."""
    if not isinstance(color, str):
        return [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in color]
    r, g, b = (int(color[i:i + 2], 16) / 255 for i in (1, 3, 5))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    steps = (.48, .7, .92, 1.0, 1.08) if v > .84 else (.42, .68, 1.0, 1.24, 1.52)
    out = []
    for k, m in enumerate(steps):
        goal, amount = ((.66, (2 - k) * .035) if k < 2 else (.14, (k - 2) * .03))
        turn = (goal - h + .5) % 1 - .5
        hue = (h + max(-amount, min(amount, turn))) % 1
        value = v * m
        sat = s * (1 + (2 - k) * .1) + (.05 * (2 - k) if k < 2 else 0)
        if value > 1:
            sat, value = sat * (1 - min(.6, (value - 1) * 1.6)), 1
        out.append(tuple(round(255 * c) for c in colorsys.hsv_to_rgb(hue, max(0, min(1, sat)), value)))
    return out


def matmul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def rotation(deg):
    (sx, cx), (sy, cy), (sz, cz) = ((math.sin(math.radians(a)), math.cos(math.radians(a))) for a in deg)
    return matmul(matmul([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]], [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]), [[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


class Box:
    def __init__(self, bone, at, size, paint, rot, pivot, twin=None):
        self.bone, self.at, self.size, self.paint, self.rot, self.twin = bone, tuple(at), tuple(size), paint, rot, twin
        self.pivot = tuple(pivot) if pivot else tuple(a + s / 2 for a, s in zip(at, size))
        self.m = rotation(rot) if rot else None
        self.uv, self.hull = {}, {}

    def out(self, p):
        if not self.m:
            return p
        q = [p[i] - self.pivot[i] for i in range(3)]
        return tuple(self.pivot[i] + sum(self.m[i][k] * q[k] for k in range(3)) for i in range(3))

    def inside(self, p, eps=0.0):
        if self.m:
            q = [p[i] - self.pivot[i] for i in range(3)]
            p = [self.pivot[i] + sum(self.m[k][i] * q[k] for k in range(3)) for i in range(3)]
        return all(self.at[i] + eps < p[i] < self.at[i] + self.size[i] - eps for i in range(3))

    def point(self, face, a, b, lift=0.0):
        """Point of a face from its 0..1 coordinates (left to right, top to bottom, as seen from outside)."""
        (x, y, z), (w, h, d) = self.at, self.size
        return {"front": (x + w * a, y + h * (1 - b), z - lift), "back": (x + w * (1 - a), y + h * (1 - b), z + d + lift),
                "left": (x + w + lift, y + h * (1 - b), z + d * a), "right": (x - lift, y + h * (1 - b), z + d * (1 - a)),
                "up": (x + w * a, y + h + lift, z + d * (1 - b)), "down": (x + w * a, y - lift, z + d * b)}[face]

    def span(self, face):
        w, h, d = self.size
        return (w, h) if face in ("front", "back") else (d, h) if face in ("left", "right") else (w, d)


class Canvas:
    """One face. Pixels hold (ramp, tone 0..4), or ("#rrggbb", tone), or None for a hole.
    i, j, w, h count cells of half a unit; each() works on single pixels in world units."""
    def __init__(self, box, face, dens):
        self.box, self.face = box, face
        sw, sh = box.span(face)
        self.pw, self.ph = max(1, math.floor(sw * dens + .3)), max(1, math.floor(sh * dens + .3))
        self.w, self.h = max(1, round(sw * 2)), max(1, round(sh * 2))
        self.px = [[None] * self.pw for _ in range(self.ph)]

    def ab(self, i, j):
        x, y, z = self.box.point(self.face, (i + .5) / self.pw, (j + .5) / self.ph)
        return (x, y) if self.face in ("front", "back") else (z, y) if self.face in ("left", "right") else (x, z)

    def cell(self, i, j):
        if 0 <= i < self.w and 0 <= j < self.h:
            for y in range(j * self.ph // self.h, max(j * self.ph // self.h + 1, (j + 1) * self.ph // self.h)):
                for x in range(i * self.pw // self.w, max(i * self.pw // self.w + 1, (i + 1) * self.pw // self.w)):
                    if x < self.pw and y < self.ph:
                        yield x, y

    def set(self, i, j, name, tone=2):
        for x, y in self.cell(i, j):
            self.px[y][x] = (name, tone)

    def shade(self, i, j, by):
        for x, y in self.cell(i, j):
            self.dim(x, y, by)

    def dim(self, x, y, by):
        if self.px[y][x]:
            n, t = self.px[y][x]
            self.px[y][x] = (n, t + by)

    def fill(self, name):
        tone = 2 + {"up": 1, "left": -1, "down": -1}.get(self.face, 0)
        self.px = [[(name, tone)] * self.pw for _ in range(self.ph)]

    def rect(self, i, j, w, h, name, tone=2):
        for y in range(j, j + h):
            for x in range(i, i + w):
                self.set(x, y, name, tone)

    def line(self, i0, j0, i1, j1, name, tone=2):
        n = max(abs(i1 - i0), abs(j1 - j0), 1)
        for k in range(n + 1):
            self.set(round(i0 + (i1 - i0) * k / n), round(j0 + (j1 - j0) * k / n), name, tone)

    def rivet(self, i, j, name):
        spots = list(self.cell(i, j))
        if spots:
            x, y = spots[0]
            for dx, dy, t in ((0, 0, 4), (1, 0, 3), (0, 1, 3), (1, 1, 1), (2, 1, 0), (1, 2, 0), (2, 2, 0)):
                if x + dx < self.pw and y + dy < self.ph:
                    self.px[y + dy][x + dx] = (name, t)

    def each(self, fn):
        """fn(a, b) in world units returns None, a tone shift, or (ramp, tone)."""
        for j in range(self.ph):
            for i in range(self.pw):
                got = fn(*self.ab(i, j))
                if isinstance(got, tuple):
                    self.px[j][i] = got
                elif got:
                    self.dim(i, j, got)


def on(faces, *layers):
    """Layers only on some faces: on('front up', motif)."""
    faces = faces.split()
    return lambda c: [apply(c, l) for l in layers] if c.face in faces else None


def apply(canvas, layer):
    if isinstance(layer, str):
        canvas.fill(layer)
    elif isinstance(layer, (list, tuple)):
        for l in layer:
            apply(canvas, l)
    elif layer:
        layer(canvas)


def field(fn):
    return lambda c: c.each(fn)


def reactor(x0, y0, r, coils=10, rim="s", shape=math.hypot, heart=.42):
    """Arc reactor on the front: bright heart, broken ring of coils, rim. shape(dx, dy) is the distance that gives the outline."""
    def draw(x, y):
        d, turn = shape(x - x0, y - y0) / r, math.atan2(y - y0, x - x0)
        if d < heart:
            return "g", 4
        if d < heart + .13:
            return "d", 1
        if d < .8:
            return ("d", 1) if (turn * coils / math.tau + .5) % 1 < .26 else ("g", 3)
        return ("d", 0) if d < .93 else (rim, 3) if y > y0 else (rim, 1)
    return on("front", field(draw))


def _in(pts, a, b):
    odd = False
    for (x0, y0), (x1, y1) in zip(pts, pts[1:] + pts[:1]):
        if (y0 > b) != (y1 > b) and a < x0 + (b - y0) * (x1 - x0) / (y1 - y0):
            odd = not odd
    return odd


def _far(pts, a, b):
    best = 99
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        dx, dy = x1 - x0, y1 - y0
        t = max(0, min(1, ((a - x0) * dx + (b - y0) * dy) / (dx * dx + dy * dy or 1)))
        best = min(best, math.hypot(a - x0 - t * dx, b - y0 - t * dy))
    return best


def plates(faces, *shapes, mid=0):
    """Armour plates drawn in world units. (ink, tone, points) is a plate with its own lit and shaded edge,
    ("/", points) a seam, ("+", points) a lit edge. mid: on front, back, up and down x is measured from there, both ways; None leaves it as it is."""
    def draw(c):
        fold = mid is not None and c.face not in ("left", "right")
        for kind, *rest in shapes:
            pts = [tuple(p) for p in rest[-1]]
            if kind in "/+":
                c.each(lambda a, b: (-2 if kind == "/" else 1) if _far(pts, abs(a - mid) if fold else a, b) < .15 else None)
                continue

            def fill(a, b):
                a = abs(a - mid) if fold else a
                if not _in(pts, a, b):
                    return None
                return kind, rest[0] + (1 if not _in(pts, a, b + .26) else -1 if not _in(pts, a, b - .26) else 0)
            c.each(fill)
    return on(faces, draw)


def rivets(name, *spots):
    """Rivets at 0..1 positions of the face."""
    return lambda c: [c.rivet(round(u * (c.w - 2)), round(v * (c.h - 2)), name) for u, v in spots]


def mirrored(grid):
    """Right half copied on the left and flipped: both halves of the helmet are the same, without the light painted in the left corner."""
    w = len(grid[0])
    return [[r[max(x, w - 1 - x)] for x in range(w)] for r in grid]


def matte(grid):
    """Side of a helmet: takes away the painted triangle of light at the top of each vertical band."""
    lum = lambda p: p[0] * .3 + p[1] * .59 + p[2] * .11
    h, w = len(grid), len(grid[0])
    if h < 15 or w < 15:
        return grid
    out = [list(r) for r in grid]
    common = lambda ps: max(set(ps), key=ps.count)
    low = grid[14]
    body = common(low)
    top = common([p for p in grid[0][w // 2:] if lum(p) > lum(body)] or [body])
    tint = lambda p: [v / (sum(p[:3]) or 1) for v in p[:3]]
    for x in range(w):
        for y in range(13):
            p, want = grid[y][x], top if y == 0 else low[x]
            if p[3] > 25 and low[x][3] > 25 and lum(p) > lum(want) + 2 and math.dist(tint(p), tint(want)) < .3 and (y or low[x] == body):
                out[y][x] = want
    return out


class Suit:
    def __init__(self, id, name_it, name_en, palette, glow=("g",), metal=(), dens=4, size=256, mech=False, nano=False):
        self.id, self.name_it, self.name_en, self.mech, self.nano = id, name_it, name_en, mech, nano
        self.ramps = {k: ramp(v) for k, v in palette.items()}
        self.palette, self.glow, self.metal, self.dens, self.size = palette, glow, metal, dens, (512 if mech else size)
        self.boxes, self.points = [], {"hand": (6, 10, -1), "core": (0, 20, -4), "thrust": [("boot", (2, -1, 0))]}

    def box(self, bone, at, size, paint, rot=None, pivot=None, pair=False, side=None):
        """bone 'arm', 'hand', 'leg', 'boot': both limbs, written on x+. side='l'/'r': only one (still written on x+).
        pair=True on helmet or chest: a mirrored copy with its own pixels; pair="same": shares them (shoulder blocks, pods)."""
        if bone in LIMBS:
            left, right = LIMBS[bone]
            first = Box(left, at, size, paint, rot, pivot)
            if side != "r":
                self.boxes.append(first)
            if side != "l":
                self.boxes.append(self._mirror(first, right, first if side is None else None))
        else:
            first = Box(bone, at, size, paint, rot, pivot)
            self.boxes.append(first)
            if pair:
                self.boxes.append(self._mirror(first, bone, first if pair == "same" else None))

    @staticmethod
    def _mirror(b, bone, twin):
        at = (-b.at[0] - b.size[0],) + b.at[1:]
        return Box(bone, at, b.size, b.paint, b.rot and (b.rot[0], -b.rot[1], -b.rot[2]), (-b.pivot[0],) + b.pivot[1:], twin)

    # ---------------------------------------------------------------- texture
    def _group(self, box):
        return "faceplate" if box.bone == "faceplate" else PIECE[box.bone]

    @staticmethod
    def _hull(box, face=None):
        """Corners of the straight box around a cube or one of its faces."""
        if face is None and box.at in box.hull:
            return box.hull[box.at]
        pts = [box.out(box.point(f, u, v)) for f in ((face,) if face else ("front", "back")) for u in (0, 1) for v in (0, 1)]
        got = [min(p[i] for p in pts) for i in range(3)], [max(p[i] for p in pts) for i in range(3)]
        if face is None:
            box.hull[box.at] = got
        return got

    def _cover(self, box, face, w, h, near):
        cover, close = ([[False] * w for _ in range(h)] for _ in range(2))
        lo, hi = self._hull(box, face)
        near = [o for o in near if all(a - .55 < d and c < b + .55 for a, b, c, d in zip(lo, hi, *self._hull(o)))]
        if not near:
            return cover, close
        for j in range(h):
            for i in range(w):
                a, b = (i + .5) / w, (j + .5) / h
                # Covered only if all of it is, corners included: a pixel half in the open would show another face of the texture
                cover[j][i] = all(any(o.inside(box.out(box.point(face, (i + u) / w, (j + v) / h, .03))) for o in near)
                                  for u, v in ((.5, .5), (.02, .02), (.98, .02), (.02, .98), (.98, .98)))
                if not cover[j][i]:
                    p = box.out(box.point(face, a, b, .5))
                    close[j][i] = any(o.inside(p) for o in near)
        return cover, close

    def _paint(self, box, face, inner=None):
        """inner: the face towards the body, hardly ever seen, that shares these pixels turned around."""
        near = [o for o in self.boxes if o is not box and self._group(o) == self._group(box)]
        under = box.paint in ("d", ["d"])  # the plain dark suit between the plates: half the pixels, no bevel
        c = Canvas(box, face, self.dens / 2 if under else self.dens)
        ready = box.paint == "original"
        if ready:
            c.px = box.skin[face]
            c.pw, c.ph = len(c.px[0]), len(c.px)
        cover, close = self._cover(box, face, c.pw, c.ph, near)
        if inner:
            other = self._cover(box, inner, c.pw, c.ph, near)[0]
            cover = [[x and y for x, y in zip(r1, reversed(r2))] for r1, r2 in zip(cover, other)]
        if near and all(all(r) for r in cover):
            return None
        if not ready:
            apply(c, box.paint)
        if not ready and not under and c.pw >= 4 and c.ph >= 4:  # bevel: light from the top left, only on edges that are really there
            for i in range(c.pw):
                for j, by in ((0, 1), (c.ph - 1, -1)):
                    if not cover[j][i]:
                        c.dim(i, j, by)
            for j in range(1, c.ph - 1):
                for i, by in ((0, 1), (c.pw - 1, -1)):
                    if not cover[j][i]:
                        c.dim(i, j, by)
        for j in range(c.ph):
            for i in range(c.pw):
                if ready:
                    continue
                if not c.px[j][i]:
                    raise SystemExit(f"{self.id}: unpainted pixel on {box.bone} {box.at} {face}")
                if close[j][i] and c.px[j][i][0] not in self.glow:
                    c.dim(i, j, -1)
                n, t = c.px[j][i]
                c.px[j][i] = (n, max(0, min(4, t)))
        seen = [(i, j) for j in range(c.ph) for i in range(c.pw) if not cover[j][i]] or [(0, 0)]
        # Only what can be seen needs room: the covered margin of a face may lie over other faces.
        c.cx, c.cy = min(i for i, _ in seen), min(j for _, j in seen)
        c.cw, c.ch = max(i for i, _ in seen) - c.cx + 1, max(j for _, j in seen) - c.cy + 1
        return c

    def build(self):
        self.lift()
        seen, rects = {}, []
        for box in self.boxes:
            if box.twin:
                continue
            limb = PIECE[box.bone] not in ("helmet", "chest")
            outer = "right" if box.bone.startswith("right") else "left"
            inner = "left" if outer == "right" else "right"
            for face in FACES:
                if limb and face == inner:
                    continue
                c = self._paint(box, face, inner if limb and face == outer else None)
                if c is None:
                    continue
                if limb and face == outer:
                    box.uv[inner] = (c, True)
                key = tuple(map(tuple, c.px)) + ((c.cx, c.cy, c.cw, c.ch),)
                flip = tuple(tuple(reversed(r)) for r in c.px) + ((c.pw - c.cx - c.cw, c.cy, c.cw, c.ch),)
                if limb and face == outer:
                    rects.append(c)
                    box.uv[face] = (c, False)
                elif key in seen:
                    box.uv[face] = (seen[key], False)
                elif flip in seen:
                    box.uv[face] = (seen[flip], True)
                else:
                    seen[key] = c
                    rects.append(c)
                    box.uv[face] = (c, False)
        self._pack(rects)
        self.sheet = [[None] * self.size for _ in range(self.size)]
        self.where = {}
        for box in self.boxes:
            for face, (c, flip) in box.uv.items():
                for j in range(c.cy, c.cy + c.ch):
                    for i in range(c.cx, c.cx + c.cw):
                        self.sheet[c.y + j][c.x + i] = c.px[j][i]
                        self.where.setdefault((c.x + i, c.y + j), (box, face, ((c.pw - 1 - i if flip else i) + .5) / c.pw, (j + .5) / c.ph))
        swap = {"left": "right", "right": "left"}
        for box in self.boxes:
            if box.twin:
                box.uv = {swap.get(f, f): (c, not flip) for f, (c, flip) in box.twin.uv.items()}
        return self

    def _pack(self, rects):
        rects.sort(key=lambda c: (-max(c.cw, c.ch), -c.cw * c.ch))
        free = [(0, 0, self.size, self.size)]
        self.used = sum(c.cw * c.ch for c in rects) / self.size ** 2
        for c in rects:
            best = min(((min(w - c.cw, h - c.ch), y, x) for x, y, w, h in free if w >= c.cw and h >= c.ch), default=None)
            if best is None:
                raise SystemExit(f"{self.id}: texture too small, faces need {self.used:.0%} of it")
            _, py, px = best
            c.x, c.y = px - c.cx, py - c.cy
            cut = []
            for x, y, w, h in free:
                if px >= x + w or px + c.cw <= x or py >= y + h or py + c.ch <= y:
                    cut.append((x, y, w, h))
                    continue
                cut += [r for r in ((x, y, px - x, h), (px + c.cw, y, x + w - px - c.cw, h), (x, y, w, py - y), (x, py + c.ch, w, y + h - py - c.ch)) if r[2] > 0 and r[3] > 0]
            cut = list(set(cut))
            free = [r for r in cut if not any(o != r and o[0] <= r[0] and o[1] <= r[1] and o[0] + o[2] >= r[0] + r[2] and o[1] + o[3] >= r[1] + r[3] for o in cut)]

    def color(self, i, j):
        got = self.sheet[j][i]
        return None if got is None else self.rgb(got)

    def rgb(self, pixel):
        name, tone = pixel
        return tuple(int(name[i:i + 2], 16) for i in (1, 3, 5)) if name[0] in "#!" else self.ramps[name][tone]

    def lit(self, name):
        return name in self.glow or name[0] == "!"

    # ---------------------------------------------------------------- helmet
    def helmet(self, shell="p", face="s", dark="d", eye="g"):
        """The original Iron Man helmet with the V on the forehead, pixel by pixel: only the colours change.
        Suits that came with a slit, a grille or an oversized helmet wear the one of the Mark III."""
        source = "mark_3" if self.id in NOT_V else self.id
        old = json.loads((ORIGINAL / "suits.json").read_text())[source]
        read = lambda name: rgba(ORIGINAL / f"{name}.png")
        skin, light = read(source), read(source + "_glowmask")
        was = [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in old["palette"]]
        new = [self.ramps[k][2] if k != eye else self.ramps[k][3] for k in (shell, face, dark, eye)]
        lum = lambda c: c[0] * .3 + c[1] * .59 + c[2] * .11
        tint = lambda c: [v / (sum(c) or 1) for v in c]
        known = {}

        def recolor(p, glows):
            if glows:
                k = 3
            else:
                k = min(range(3), key=lambda k: 900 * math.dist(tint(p), tint(was[k])) * min(1, max(p) / 70) + .5 * abs(lum(p) - lum(was[k])))
            share = lum(p) / max(1, lum(was[k]))
            if share <= 1:
                out = [v * share for v in new[k]]
            else:
                up = min(.85, (lum(p) - lum(was[k])) / max(1, 255 - lum(was[k])) * 1.3)
                out = [v + (255 - v) * up for v in new[k]]
            # The colour of its own, then the colour of the palette it stands for: it decides whether the pixel is metal.
            return ("!" if glows else "#") + "%02x%02x%02x" % tuple(int(max(0, min(255, v))) for v in out) + (shell, face, dark, eye)[k], max(0, min(4, round(lum(out) / 51)))

        def pixel(p):
            if p[3] < 26:
                return None
            key = p[:3], p[4]
            if key not in known:
                known[key] = recolor(*key)
            return known[key]
        geo = json.loads((ORIGINAL / f"{old['family']}.json").read_text())["minecraft:geometry"][0]
        for bone in geo["bones"]:
            for cube in bone.get("cubes", []) if bone["name"] in ("helmet", "faceplate") else []:
                grow = cube.get("inflate", 0)
                box = Box(bone["name"], [v - grow for v in cube["origin"]], [v + 2 * grow for v in cube["size"]], "original", None, None)
                (u, v), (w, h, d) = cube["uv"], (int(n) for n in cube["size"])
                places = {"right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h), "up": (u + d, v, w, d), "down": (u + d + w, v, w, d)}
                raw = {f: [[tuple(skin[(y * 512 + x) * 4:(y * 512 + x) * 4 + 4]) + (light[(y * 512 + x) * 4 + 3] > 0,) for x in range(a * 4, (a + fw) * 4)] for y in range(b * 4, (b + fh) * 4)] for f, (a, b, fw, fh) in places.items()}
                if cube["origin"][0] + cube["size"][0] / 2 == 0:  # a piece on the middle line, not an ear
                    raw = {f: matte(g) if f in ("left", "right") else mirrored(g) for f, g in raw.items()}
                    raw["right"] = [r[::-1] for r in raw["left"]]
                box.skin = {f: [[pixel(p) for p in row] for row in grid] for f, grid in raw.items()}
                box.skin["down"].reverse()
                self.boxes.append(box)

    # ---------------------------------------------------------------- checks
    def problems(self):
        out, n = [], len(self.boxes)
        low, high = (120, 180) if self.mech else (60, 110)
        if not low <= n <= high:
            out.append(f"{n} cubes, wanted {low}-{high}")
        for b in self.boxes:
            if min(b.size) <= 0:
                out.append(f"empty cube {b.bone} {b.at}")
            if b.bone == "left_boot" and b.at[1] < 1 and b.at[2] < (-4.6 if self.mech else -3.1):
                out.append(f"foot sticks out {b.at}")
        out += [f"coplanar {b.bone}{b.at} / {o.bone}{o.at} {f}" for b, f, o, _ in self.coplanar(lambda b: b.uv)]
        return out + self.clipping()

    def coplanar(self, faces):
        flat = {}
        for b in self.boxes:
            for f in faces(b):
                ps = [b.out(b.point(f, u, v)) for u, v in ((0, 0), (1, 0), (0, 1))]
                e1, e2 = ([ps[k][i] - ps[0][i] for i in range(3)] for k in (1, 2))
                n = (e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0])
                l = math.hypot(*n)
                n = tuple(c / l for c in n)
                flat.setdefault(tuple(round(c, 3) + 0.0 for c in n), []).append((b, f, n, sum(x * y for x, y in zip(n, ps[0]))))
        for group in flat.values():
            for i, (b, f, n, dist) in enumerate(group):
                for o, g, _, dist2 in group[i + 1:]:
                    if o is b or b.paint == o.paint == "original" or abs(dist - dist2) > .035:
                        continue
                    small, big, face, other = (b, o, f, g) if math.prod(b.span(f)) <= math.prod(o.span(g)) else (o, b, g, f)
                    for k in range(49):
                        p = small.out(small.point(face, (k % 7 + .5) / 7, (k // 7 + .5) / 7))
                        if big.inside(tuple(p[i] - n[i] * .08 for i in range(3))):
                            yield small, face, big, other
                            break

    def lift(self):
        """Two faces on the same plane flicker: the smaller cube comes out by a hair on that side."""
        for _ in range(8):
            todo = {(id(b.twin or b), {"left": "right", "right": "left"}.get(f, f) if b.twin else f) for b, f, _, _ in self.coplanar(lambda b: FACES)}
            if not todo:
                return
            for b in self.boxes:
                for f in FACES:
                    if (id(b.twin or b), {"left": "right", "right": "left"}.get(f, f) if b.twin else f) in todo:
                        axis, end = {"right": (0, 0), "left": (0, 1), "down": (1, 0), "up": (1, 1), "front": (2, 0), "back": (2, 1)}[f]
                        at, size = list(b.at), list(b.size)
                        size[axis] += .05
                        at[axis] -= 0 if end else .05
                        b.at, b.size = tuple(at), tuple(size)

    def clipping(self):
        """Limb pieces swung through the poses of the game: how much of each cube ends up inside another part of the pilot."""
        part = lambda b: {"helmet": "head", "chest": "body", "right_hand": "right_arm", "left_hand": "left_arm", "right_boot": "right_leg", "left_boot": "left_leg"}.get(PIECE[b.bone], PIECE[b.bone])
        joint = {"right_arm": (-5, 22, 0), "left_arm": (5, 22, 0), "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0), "head": (0, 24, 0), "body": (0, 24, 0)}
        poses = {"rest": {}, "walk": dict(right_arm=(35, 0, 0), left_arm=(-35, 0, 0), right_leg=(-40, 0, 0), left_leg=(40, 0, 0)),
                 "run": dict(right_arm=(-60, 0, 0), left_arm=(60, 0, 0), right_leg=(60, 0, 0), left_leg=(-60, 0, 0)),
                 "aim": dict(right_arm=(90, 0, 0), left_arm=(90, 0, 0)), "look": dict(head=(0, 50, 0)), "down": dict(head=(-40, 0, 0)), "crouch": dict(body=(-28.6, 0, 0)), "slam": dict(right_arm=(150, 0, 0), left_arm=(20, 0, 0), right_leg=(35, 0, 0))}
        worst = {}
        base = {}
        for name, pose in poses.items():
            mats = {k: rotation(v) for k, v in pose.items()}
            slide = {"body": (0, -3.2, 0), "head": (0, -4.2, 0), "right_leg": (0, -.2, 4), "left_leg": (0, -.2, 4), "right_arm": (0, -3.2, 0), "left_arm": (0, -3.2, 0)} if name == "crouch" else {}
            if slide:
                mats = {**{k: rotation((0, 0, 0)) for k in slide}, **mats}

            def move(k, p, back=False):
                m = mats.get(k)
                if not m:
                    return p
                j, t = joint[k], slide.get(k, (0, 0, 0))
                q = [p[i] - j[i] - (t[i] if back else 0) for i in range(3)]
                return tuple(j[i] + (0 if back else t[i]) + sum((m[r][i] if back else m[i][r]) * q[r] for r in range(3)) for i in range(3))
            for b in self.boxes:
                mine = part(b)
                pts = [move(mine, b.out(b.point(f, u, v))) for f in FACES for u in (.15, .5, .85) for v in (.15, .5, .85)]
                for other, (lo, hi) in BODY.items():
                    if other == mine or name == "crouch" and {other, mine} == {"head", "body"} or (other not in mats and mine not in mats and name != "rest"):
                        continue
                    n = 0
                    for p in pts:
                        q = move(other, p, True)
                        n += all(lo[i] + .6 < q[i] < hi[i] - .6 for i in range(3))
                    share = n / len(pts)
                    if name == "rest":
                        base[id(b), other] = share
                    elif share - base.get((id(b), other), 0) > (.5 if {other, mine} == {"head", "body"} else .75 if name == "crouch" and mine == "body" else .34):
                        worst[id(b)] = f"clip {b.bone}{b.at} into {other} in '{name}' ({share:.0%})"
        return list(worst.values())

    # ---------------------------------------------------------------- export
    def export(self):
        bones = []
        for name, parent, pivot in SKELETON:
            bone = {"name": name}
            if parent:
                bone["parent"] = parent
            bone["pivot"] = [float(v) for v in pivot]
            cubes = []
            for b in self.boxes:
                if b.bone != name:
                    continue
                cube = {"origin": [round(v, 3) for v in b.at], "size": [round(v, 3) for v in b.size]}
                if b.rot:
                    cube["pivot"] = [round(v, 3) for v in b.pivot]
                    cube["rotation"] = [round(-b.rot[0], 3), round(b.rot[1], 3), round(-b.rot[2], 3)]
                cube["uv"] = {GEO_FACE[f]: {"uv": [c.x + (c.pw if flip else 0), c.y], "uv_size": [-c.pw if flip else c.pw, c.ph]} for f, (c, flip) in b.uv.items()}
                cubes.append(cube)
            if cubes:
                bone["cubes"] = cubes
            bones.append(bone)
        geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.starkarmory.{self.id}", "texture_width": self.size, "texture_height": self.size,
               "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1, 0]}, "bones": bones}]}
        (ASSETS / f"geo/armor/{self.id}.geo.json").write_text(json.dumps(geo, separators=(",", ":")) + "\n")
        n = self.size
        skin, glow, spec, normal, cracks, heavy = (bytearray(n * n * 4) for _ in range(6))
        for j in range(n):
            for i in range(n):
                got = self.sheet[j][i]
                if got is None:
                    continue
                k = (j * n + i) * 4
                rgb, lit = self.rgb(got), self.lit(got[0])
                skin[k:k + 4] = bytes(rgb + (255,))
                if lit:
                    glow[k:k + 4] = bytes(rgb + (255,))
                metal = (got[0][7:] if got[0][0] in "#!" else got[0]) in self.metal
                spec[k:k + 4] = bytes((170 + 12 * got[1] if metal else 90 + 10 * got[1], 230 if metal else 12, 0, 200 + 10 * got[1] if lit else 255))
                level = lambda a, b: self.sheet[b][a][1] if 0 <= a < n and 0 <= b < n and self.sheet[b][a] else got[1]
                dx, dy = level(i - 1, j) - level(i + 1, j), level(i, j - 1) - level(i, j + 1)
                normal[k:k + 4] = bytes((max(0, min(255, 128 + 14 * dx)), max(0, min(255, 128 + 14 * dy)), 255 if got[1] else 200, 200 + 13 * got[1]))
                box, face, a, b = self.where[i, j]
                p = box.out(box.point(face, a, b))
                size = 7.5 if self.mech else 5
                edge, first, second = crack(p, size)
                if first < .55 and edge < .34:
                    cracks[k:k + 4] = bytes((18, 16, 20, 255))
                if first < .9 and edge < .42 or second < .12:
                    tone = (255, 150, 60) if second < .03 and edge < .2 else (14, 12, 16) if edge < .42 else (44, 40, 44)
                    heavy[k:k + 4] = bytes(tone + (255,))
        tex = ASSETS / "textures/armor"
        for suffix, px in (("", skin), ("_glowmask", glow), ("_s", spec), ("_n", normal), ("_damage_1", cracks), ("_damage_2", heavy)):
            write_png(tex / f"{self.id}{suffix}.png", n, n, px)
        if self.nano or self.id == "mark_46":  # its helmet alone is made of nanites
            import gen_nano_masks
            gen_nano_masks.suit(self)


def share(suits):
    """The files all suits have in common: muzzle and thruster points, display names. Only one process may call this."""
    path = ROOT / "src/main/resources/data/starkarmory/suit_points.json"
    table = json.loads(path.read_text()) if path.exists() else {}
    for id, _, _, points, _ in suits:
        table[id] = {"hand": list(points["hand"]), "core": list(points["core"]), "thrust": [{"part": b, "at": list(p)} for b, p in points["thrust"]]}
    path.write_text(json.dumps(dict(sorted(table.items())), indent=1) + "\n")
    for file, k in (("it_it", 1), ("en_us", 2)):
        path = ASSETS / f"lang/{file}.json"
        table = json.loads(path.read_text(encoding="utf-8"))
        for suit in suits:
            design = suit[k].split('"')[1] if '"' in suit[k] else suit[k]
            # in game the Marks have their number in figures and the name of their design, the others the name of their design only
            table[f"suit.starkarmory.{suit[0]}"] = f'Mark {suit[0][5:]} "{design}"' if suit[0].startswith("mark_") else design
        path.write_text(json.dumps(table, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")

    path = ROOT / "src/main/java/com/starksolution/suit/ModSuits.java"
    code = path.read_text(encoding="utf-8")
    for id, _, _, _, colors in suits:
        at = code.index(f'builder("{id}")')
        code = code[:at] + re.sub(r"\.palette\([^)]*\)", ".palette(" + ", ".join(str(int(c[1:], 16)) for c in colors) + ")", code[at:], count=1)
    path.write_text(code, encoding="utf-8", newline="\n")


def rnd(x, y, z, k=0):
    n = (x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ k * 2654435761) & 0xFFFFFFFF
    n = (n ^ n >> 13) * 1274126177 & 0xFFFFFFFF
    return ((n ^ n >> 16) & 0xFFFF) / 65535.0


@functools.lru_cache(maxsize=4096)
def seeds(x, y, z, size):
    """The 27 cells around a cell, with the point each one grows from."""
    return [((q := (x + i, y + j, z + k)), *((q[a] + rnd(*q, a + 1)) * size for a in range(3))) for i in range(-1, 2) for j in range(-1, 2) for k in range(-1, 2)]


def crack(p, size):
    """Distance from the border between two cells of broken metal, and two values of the cell."""
    x, y, z = p
    best = second = 1e9
    key = None
    for q, qx, qy, qz in seeds(math.floor(x / size), math.floor(y / size), math.floor(z / size), size):
        d = (qx - x) ** 2 + (qy - y) ** 2 + (qz - z) ** 2
        if d < best:
            best, second, key = d, best, q
        elif d < second:
            second = d
    return math.sqrt(second) - math.sqrt(best), rnd(*key, 21), rnd(*key, 22)
