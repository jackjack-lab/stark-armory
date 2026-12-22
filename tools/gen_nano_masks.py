"""Pregenerates the arrival maps of the nanotech front (no libraries needed, ffmpeg reads the old weapon texture).

Every texel of the suit stores WHEN the nanites get there: red = dressing, green = undressing, blue = shade of its cell.
The client cuts the 24 dressing and 16 undressing masks out of these maps, so no shader is involved.
"""
import json, math, pathlib, struct, subprocess, zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory"
CELL = 1.15


def write_png(path, w, h, px):
    raw = b"".join(b"\0" + bytes(px[y * w * 4:(y + 1) * w * 4]) for y in range(h))
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def rnd(x, y, z, k=0):
    n = (x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ k * 2654435761) & 0xFFFFFFFF
    n = (n ^ n >> 13) * 1274126177 & 0xFFFFFFFF
    return ((n ^ n >> 16) & 0xFFFF) / 65535.0


def cell(p):
    """Closest feature point: its random value and how near the border of the cell is."""
    base = [math.floor(c / CELL) for c in p]
    best = second = 1e9
    key = None
    for i in range(-1, 2):
        for j in range(-1, 2):
            for k in range(-1, 2):
                q = (base[0] + i, base[1] + j, base[2] + k)
                d = sum(((q[a] + rnd(*q, a + 1)) * CELL - p[a]) ** 2 for a in range(3))
                if d < best:
                    best, second, key = d, best, q
                elif d < second:
                    second = d
    return rnd(*key, 9), math.sqrt(second) - math.sqrt(best)


clamp = lambda v, a=0.0, b=1.0: max(a, min(b, v))
CHEST = {"chest", "reactor", "shoulder_pods", "back_cannon", "boosters", "triangle_reactor", "shoulder_rifle"}
ARMS = {"right_arm", "left_arm", "minigun", "wrist_shield"}
HANDS = {"right_hand", "left_hand", "claws", "gauntlet"}


def travel(bone, p):
    """Way of the front from the reactor: chest, down arms and legs, hands and feet, helmet last."""
    x, y, z = p
    if bone in CHEST:
        return 0.02 + 0.34 * clamp((math.hypot(x, y - 20) + (z + 3) * 0.9) / 15)
    if bone in ARMS:
        return 0.30 + 0.35 * clamp((24.5 - y) / 13) + 0.01 * clamp((z + 3) / 6)
    if bone in HANDS:
        return 0.66 + 0.11 * clamp((14 - y) / 6)
    if bone in ("right_leg", "left_leg"):
        return 0.30 + 0.35 * clamp((12.5 - y) / 13) + 0.01 * clamp((z + 3) / 6)
    if bone in ("right_boot", "left_boot"):
        return 0.66 + 0.11 * clamp((5 - y) / 6)
    if bone == "faceplate":
        return 0.90 + 0.06 * (1 - clamp(math.hypot(x, y - 28) / 6))
    return 0.80 + 0.13 * clamp((y - 23.5) / 9) + 0.02 * clamp(1 - (z + 4.5) / 9)


def melt(p, t):
    """Not the dressing backwards: thin streams of different speed run to the reactor, the far parts leave first."""
    angle = math.atan2(p[2], p[0] - (6 if p[0] > 3.4 else -6 if p[0] < -3.4 else 0))
    stream = rnd(int(angle * 4.5 + 50), int(abs(p[0]) > 3.4), 7)
    return clamp((1 - t) * 0.72 + stream * 0.22)


def faces(cube, u, v):
    """Box UV: (texture rectangle, function from its 0..1 coordinates to the point in space)."""
    (x, y, z), (w, h, d) = cube["origin"], cube["size"]
    return [
        ((u, v + d, d, h), lambda a, b: (x, y + h * (1 - b), z + d * (1 - a))),
        ((u + d, v + d, w, h), lambda a, b: (x + w * a, y + h * (1 - b), z)),
        ((u + d + w, v + d, d, h), lambda a, b: (x + w, y + h * (1 - b), z + d * a)),
        ((u + 2 * d + w, v + d, w, h), lambda a, b: (x + w * (1 - a), y + h * (1 - b), z + d)),
        ((u + d, v, w, d), lambda a, b: (x + w * a, y + h, z + d * (1 - b))),
        ((u + d + w, v, w, d), lambda a, b: (x + w * a, y, z + d * (1 - b))),
    ]


def paint(px, size, scale, cube, order):
    for (fu, fv, fw, fh), at in faces(cube, *cube["uv"]):
        for ty in range(fh * scale):
            for tx in range(fw * scale):
                p = at((tx + 0.5) / (fw * scale), (ty + 0.5) / (fh * scale))
                shade, border = cell(p)
                form, back = order(p, shade, border)
                i = ((fv * scale + ty) * size[0] + fu * scale + tx) * 4
                shade = shade * (0.45 if border < 0.12 else 1.0)
                px[i:i + 4] = bytes((1 + round(clamp(form) * 253), 1 + round(clamp(back) * 253), round(shade * 255), 255))


def suit(kit):
    """Arrival map of one nanotech suit, on the texture layout of its own model."""
    n = kit.size
    px = bytearray(n * n * 4)
    for (i, j), (box, face, a, b) in kit.where.items():
        p = box.out(box.point(face, a, b))
        shade, border = cell(p)
        t = travel(box.bone, p)
        form, back = t + (shade - 0.5) * 0.05, melt(p, t) + (shade - 0.5) * 0.04
        shade *= 0.45 if border < 0.12 else 1.0
        px[(j * n + i) * 4:(j * n + i) * 4 + 4] = bytes((1 + round(clamp(form) * 253), 1 + round(clamp(back) * 253), round(shade * 255), 255))
    write_png(ROOT / f"textures/nano/{kit.id}_front.png", n, n, px)


def weapons():
    """Blade, shield and cannon grow out of the hand; also paints the cannon on the free part of their texture."""
    path = ROOT / "textures/entity/nano_weapons.png"
    old = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-f", "rawvideo", "-pix_fmt", "rgba", "-"], capture_output=True, check=True).stdout
    w, h = 64, 32
    skin, px = bytearray(old), bytearray(w * h * 4)
    boxes = {
        "blade": ({"origin": (-1.5, 0, -1.5), "size": (1, 13, 3), "uv": (0, 0)}, lambda p: (13 - p[1]) / 13),
        "shield": ({"origin": (-5, 0, -6), "size": (12, 1, 12), "uv": (16, 0)}, lambda p: math.hypot(p[0] - 1, p[2]) / 8.5),
        "barrel": ({"origin": (-3, 0, -3), "size": (6, 9, 6), "uv": (0, 17)}, lambda p: (9 - p[1]) / 9 * 0.8),
        "muzzle": ({"origin": (-2, 0, -2), "size": (4, 3, 4), "uv": (24, 17)}, lambda p: 0.8 + (3 - p[1]) / 3 * 0.2),
    }
    for name, (cube, way) in boxes.items():
        paint(px, (w, h), 1, cube, lambda p, shade, border: ((way(p) * 0.9 + shade * 0.1), ((1 - way(p)) * 0.8 + shade * 0.2)))
        if name in ("barrel", "muzzle"):
            for (fu, fv, fw, fh), at in faces(cube, *cube["uv"]):
                for ty in range(fh):
                    for tx in range(fw):
                        x, y, z = at((tx + 0.5) / fw, (ty + 0.5) / fh)
                        rim = tx in (0, fw - 1) or ty in (0, fh - 1)
                        color = (235, 178, 78) if name == "barrel" and int(y) % 4 == 0 else (92, 14, 18) if rim else (166, 28, 28)
                        if name == "muzzle":
                            color = (190, 240, 255) if fh == 4 and not rim else (58, 60, 70) if rim else (92, 96, 108)
                        i = ((fv + ty) * w + fu + tx) * 4
                        skin[i:i + 4] = bytes(color + (255,))
    write_png(path, w, h, skin)
    write_png(ROOT / "textures/nano/weapons_front.png", w, h, px)


if __name__ == "__main__":
    weapons()
    print("weapon mask written, the suits write theirs with render_preview.py")
