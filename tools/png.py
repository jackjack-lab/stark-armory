"""Writes RGBA pixels as PNG with nothing but the standard library."""
import pathlib, struct, zlib

TEXTURES = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/textures"


def save(path, width, height, pixel):
    """pixel(x, y) gives (r, g, b, a)."""
    clamp = lambda c: bytes(max(0, min(255, round(v))) for v in c)
    raw = b"".join(b"\0" + b"".join(clamp(pixel(x, y)) for x in range(width)) for y in range(height))
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    out = TEXTURES / path
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def art(path, rows, ink):
    """A drawing made of letters, one per pixel."""
    rows = rows.split()
    save(path, len(rows[0]), len(rows), lambda x, y: ink[rows[y][x]])


def mix(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))
