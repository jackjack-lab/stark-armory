"""All the suits with number and nickname: python tools/poster.py, then tools/poster_labels.ps1 writes the names."""
import json, math, os
from concurrent.futures import ProcessPoolExecutor
from render_preview import VIEWS, everyone, load, paste, raster
from suitkit import ROOT, write_png

S, VW, VH, LABEL, COLS = 8, 216, 352, 56, 9


def draw(id):
    suit = load(id)
    return suit.name_it, [raster(suit, *VIEWS[v], S, VW, VH, (0, 18.5, 0)) for v in ("front", "three")]


if __name__ == "__main__":
    ids = everyone()
    with ProcessPoolExecutor(max(2, min(6, (os.cpu_count() or 4) - 2))) as pool:
        done = list(pool.map(draw, ids))
    w, h = VW * 2 * COLS, (VH + LABEL) * math.ceil(len(ids) / COLS)
    px = bytearray(bytes((196, 200, 206, 255)) * (w * h))
    labels = []
    for n, (name, views) in enumerate(done):
        x, y = n % COLS * VW * 2, n // COLS * (VH + LABEL)
        for v, rows in enumerate(views):
            paste(px, w, x + v * VW, y, rows)
        labels.append({"x": x, "y": y + VH, "w": VW * 2, "h": LABEL, "name": name})
    write_png(ROOT / "build/poster_raw.png", w, h, px)
    (ROOT / "build/poster.json").write_text(json.dumps(labels, ensure_ascii=False), encoding="utf-8")
    print(len(ids), "suits", w, h)
