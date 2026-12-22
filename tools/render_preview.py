"""Previews of the suits, no game needed: python tools/render_preview.py mark_3 mark_24 (or: all).

Per suit art/preview/<id>.png: front, side, back, three quarters; in colour, in grey, as a black silhouette.
Also writes the 16x16 item icons and art/preview/_sheet_N.png with many suits side by side.
"""
import importlib, math, os, sys, time
from concurrent.futures import ProcessPoolExecutor
from suitkit import ASSETS, PIECE, ROOT, rotation, share, write_png

VIEWS = {"front": (0, 0), "side": (90, 0), "back": (180, 0), "three": (-35, -14)}
BACK = (196, 200, 206)


def load(id):
    return importlib.import_module(f"suits.{id}").S.build()


def raster(suit, yaw, pitch, scale, w, h, center=(0, 16, 0), pieces=None):
    """Orthographic, z-buffered. Returns rows of (r, g, b) or None."""
    m = rotation((pitch, 0, 0))
    y = rotation((0, yaw, 0))
    m = [[sum(m[i][k] * y[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    depth, out = [[1e9] * w for _ in range(h)], [[None] * w for _ in range(h)]
    for box in suit.boxes:
        if pieces and PIECE[box.bone] not in pieces:
            continue
        for face, (c, flip) in box.uv.items():
            q = []
            for u, v in ((0, 0), (1, 0), (0, 1)):
                p = box.out(box.point(face, u, v))
                p = [p[i] - center[i] for i in range(3)]
                q.append([sum(m[i][k] * p[k] for k in range(3)) for i in range(3)])
            o, e, f = q[0], [q[1][i] - q[0][i] for i in range(3)], [q[2][i] - q[0][i] for i in range(3)]
            # screen: x right = +x (front view shows the pilot's right hand on the left), y down
            ox, oy = w / 2 + o[0] * scale, h / 2 - o[1] * scale
            ex, ey, fx, fy = e[0] * scale, -e[1] * scale, f[0] * scale, -f[1] * scale
            det = ex * fy - ey * fx
            if det < 1e-6:  # seen from behind or edge on
                continue
            xs, ys = [ox, ox + ex, ox + fx, ox + ex + fx], [oy, oy + ey, oy + fy, oy + ey + fy]
            n = [e[1] * f[2] - e[2] * f[1], e[2] * f[0] - e[0] * f[2], e[0] * f[1] - e[1] * f[0]]
            light = max(.72, min(1.06, .84 + .2 * (n[1] * .7 - n[0] * .25 - n[2] * .45) / (math.hypot(*n) or 1)))
            for j in range(max(0, math.floor(min(ys))), min(h, math.ceil(max(ys)) + 1)):
                for i in range(max(0, math.floor(min(xs))), min(w, math.ceil(max(xs)) + 1)):
                    dx, dy = i + .5 - ox, j + .5 - oy
                    a, b = (dx * fy - dy * fx) / det, (ex * dy - ey * dx) / det
                    if 0 <= a < 1 and 0 <= b < 1:
                        z = o[2] + e[2] * a + f[2] * b
                        if z < depth[j][i]:
                            tx, ty = int(a * c.pw), int(b * c.ph)
                            pixel = c.px[ty][c.pw - 1 - tx if flip else tx]
                            if pixel is None:
                                continue
                            depth[j][i] = z
                            rgb = suit.rgb(pixel)
                            out[j][i] = rgb if suit.lit(pixel[0]) else tuple(min(255, int(v * light)) for v in rgb)
    return out


def grey(rgb):
    v = int(rgb[0] * .3 + rgb[1] * .59 + rgb[2] * .11)
    return v, v, v


def paste(px, w, x0, y0, rows, tint=None):
    for j, row in enumerate(rows):
        for i, c in enumerate(row):
            if c:
                k = ((y0 + j) * w + x0 + i) * 4
                px[k:k + 3] = bytes(tint(c) if tint else c)


def icon(suit, pieces, center, reach):
    rows = raster(suit, -20 if len(pieces) == 1 else 0, -8, 56 / reach, 64, 64, center, pieces)
    small = [[None] * 16 for _ in range(16)]
    for j in range(16):
        for i in range(16):
            got = sorted((c for y in range(4) for c in rows[j * 4 + y][i * 4:i * 4 + 4] if c), key=sum)
            if len(got) >= 7:
                small[j][i] = got[len(got) // 2]
    px = bytearray(16 * 16 * 4)
    for j in range(16):
        for i in range(16):
            c = small[j][i]
            if c:
                rim = any(not (0 <= i + a < 16 and 0 <= j + b < 16) or small[j + b][i + a] is None for a, b in ((1, 0), (0, 1)))
                px[(j * 16 + i) * 4:(j * 16 + i) * 4 + 4] = bytes(tuple(int(v * (.62 if rim else 1)) for v in c) + (255,))
    return px


ICONS = {"helmet": (("helmet",),), "chestplate": (("chest", "left_arm", "right_arm", "left_hand", "right_hand"),), "leggings": (("left_leg", "right_leg"),), "boots": (("left_boot", "right_boot"),)}


def bounds(suit, pieces):
    pts = [b.out(b.point(f, u, v)) for b in suit.boxes if PIECE[b.bone] in pieces for f in ("front", "back") for u in (0, 1) for v in (0, 1)]
    lo, hi = [min(p[i] for p in pts) for i in range(3)], [max(p[i] for p in pts) for i in range(3)]
    return [(a + b) / 2 for a, b in zip(lo, hi)], max(hi[0] - lo[0], hi[1] - lo[1])


def work(id):
    start = time.time()
    suit = load(id)
    issues = suit.problems()
    suit.export()
    # Colour large, grey and silhouette at half size, all from one pass.
    s = 10  # the same for everyone, or the silhouettes could not be compared
    w, h = 300, 440
    px = bytearray(bytes(BACK + (255,)) * (w * 4 * h * 2))
    small = {}
    for n, (view, (yaw, pitch)) in enumerate(VIEWS.items()):
        rows = raster(suit, yaw, pitch, s, w, h, (0, 18.5, 0))
        half = [r[::2] for r in rows[::2]]
        paste(px, w * 4, n * w, 0, rows)
        paste(px, w * 4, n * w // 2, h, half, grey)
        paste(px, w * 4, w * 2 + n * w // 2, h, half, lambda c: (0, 0, 0))
        if view != "back":
            small[view] = [[grey(c)[0] if c else None for c in row[::8]] for row in rows[::8]]
        if view != "side":
            small["color_" + view] = half
    write_png(ROOT / f"art/preview/{id}.png", w * 4, h * 3 // 2, px[:w * 4 * (h * 3 // 2) * 4])
    for kind, (pieces,) in ICONS.items():
        center, reach = bounds(suit, pieces)
        write_png(ASSETS / f"textures/item/{id}_{kind}.png", 16, 16, icon(suit, pieces, center, reach))
    main = [v if isinstance(v, str) else v[2] for k, v in suit.palette.items() if k not in "dg"]
    colors = main[0], main[1], suit.palette["d"], suit.palette["g"]
    print(f"{id}: {len(suit.boxes)} cubes, texture {suit.used:.0%}, {time.time() - start:.1f}s" + "".join("\n   ! " + i for i in issues), flush=True)
    return id, len(suit.boxes), issues, small, (id, suit.name_it, suit.name_en, suit.points, colors)


def sheet(results, name, columns=4):
    """Many suits side by side: front, three quarters, back."""
    w, h = 150, 220
    rows = math.ceil(len(results) / columns)
    full = w * 3 * columns
    px = bytearray(bytes(BACK + (255,)) * (full * rows * h))
    for k, result in enumerate(results):
        for v, view in enumerate(("color_front", "color_three", "color_back")):
            paste(px, full, (k % columns) * w * 3 + v * w, k // columns * h, result[3][view])
    write_png(ROOT / f"art/preview/{name}.png", full, rows * h, px)


def everyone():
    return sorted((p.stem for p in (ROOT / "tools/suits").glob("*.py")), key=lambda s: (not s.startswith("mark_"), int(s[5:]) if s[5:].isdigit() else 0, s))


if __name__ == "__main__":
    ids = everyone() if sys.argv[1:] == ["all"] else sys.argv[1:]
    with ProcessPoolExecutor(1 if len(ids) < 2 else max(2, min(6, (os.cpu_count() or 4) - 2))) as pool:
        done = list(pool.map(work, ids))
    share([d[4] for d in done])
    if len(ids) > 1:
        sheet(done, "_sheet", 2 if len(ids) < 7 else 4)
