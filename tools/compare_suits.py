"""Which suits look alike? python tools/compare_suits.py   (about a minute)

1. Stops with an error if two suits share geometry, or drawing up to the colours (helmet excluded: it is the original one).
2. Compares silhouettes and grey versions of every pair, lists the 15 closest and puts them side by side in art/preview/_similar.png.
"""
import itertools, math, os, sys
from concurrent.futures import ProcessPoolExecutor
from render_preview import BACK, VIEWS, everyone, grey, load, paste, raster
from suitkit import ROOT, write_png

HEAD = ("helmet", "faceplate")
S, W, H = 4, 120, 176


def look(id):
    suit = load(id)
    body = [b for b in suit.boxes if b.bone not in HEAD]
    shape = tuple(sorted((b.bone, *(round(v, 2) for v in (*b.at, *b.size, *(b.rot or ())))) for b in body))
    drawing = []
    for b in body:
        for face in sorted(b.uv):
            names = {}
            c = b.uv[face][0]
            drawing.append((c.pw, c.ph, tuple(names.setdefault(p, len(names)) for row in c.px for p in row)))
    parts = {b.bone for b in body}
    from suitkit import PIECE
    pieces = {PIECE[p] for p in parts} - {"helmet"}
    views = {v: raster(suit, *VIEWS[v], S, W, H, (0, 18.5, 0)) for v in VIEWS}
    bare = {v: raster(suit, *VIEWS[v], S, W, H, (0, 18.5, 0), pieces) for v in VIEWS}
    return id, shape, tuple(sorted(drawing)), views, bare


def distance(a, b):
    """0 = the same, 1 = nothing in common. Outline and grey count the same, without the helmet."""
    out = light = 0
    for v in VIEWS:
        both = either = diff = 0
        for ra, rb in zip(a[4][v], b[4][v]):
            for p, q in zip(ra, rb):
                if p or q:
                    either += 1
                    if p and q:
                        both += 1
                        diff += abs(grey(p)[0] - grey(q)[0])
        out += 1 - both / either
        light += diff / max(1, both) / 255
    return out / len(VIEWS) + light / len(VIEWS), out / len(VIEWS), light / len(VIEWS)


def row(args):
    k, looks = args
    return [(distance(looks[0], o), looks[0][0], o[0]) for o in looks[1:]]


if __name__ == "__main__":
    ids = everyone()
    with ProcessPoolExecutor(max(2, min(6, (os.cpu_count() or 4) - 2))) as pool:
        looks = list(pool.map(look, ids))
        bad = [f"{a[0]} and {b[0]}: same {what}" for a, b in itertools.combinations(looks, 2) for what, i in (("geometry", 1), ("drawing", 2)) if a[i] == b[i]]
        pairs = sorted(p for r in pool.map(row, [(k, looks[k:]) for k in range(len(looks) - 1)]) for p in r)
    print(f"{len(ids)} suits, {len(pairs)} pairs")
    by = {l[0]: l for l in looks}
    closest = pairs[:15]
    full = W * 12
    px = bytearray(bytes(BACK + (255,)) * (full * H * 8))
    for n, ((d, out, light), a, b) in enumerate(closest):
        print(f"{d:.3f}  outline {out:.3f}  grey {light:.3f}  {a} / {b}")
        for k, id in enumerate((a, b)):
            for v, view in enumerate(("front", "three", "back")):
                paste(px, full, (n % 2) * W * 6 + k * W * 3 + v * W, n // 2 * H, by[id][3][view], grey if view == "back" else None)
    write_png(ROOT / "art/preview/_similar.png", full, H * 8, px)
    print("\n".join(bad) or "no two suits share geometry or drawing")
    sys.exit(bool(bad))
