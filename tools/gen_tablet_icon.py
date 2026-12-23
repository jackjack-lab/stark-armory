"""Draws the 16x16 icon of the Armory Tablet: a slab of titanium with a holographic suit on the screen."""
import pathlib, struct, zlib

ART = """
................
..kkkkkkkkkkkk..
.kmmmmmmmmmmmmk.
.kmddddddddddsk.
.kmdddcccddddsk.
.kmdddcwcdbbdsk.
.kmddcccccdddsk.
.kmdcdcwcdcbdsk.
.kmdcdcccdcddsk.
.kmddddcdddbbsk.
.kmdddcdcddddsk.
.kmdddcdcdbbdsk.
.kmddddddddddsk.
.kssssssgsssssk.
..kkkkkkkkkkkk..
................
""".split()
INK = {".": (0, 0, 0, 0), "k": (24, 28, 36, 255), "m": (176, 186, 198, 255), "s": (112, 122, 138, 255), "d": (11, 38, 58, 255),
       "c": (79, 214, 255, 255), "w": (226, 252, 255, 255), "b": (38, 116, 150, 255), "g": (242, 184, 60, 255)}
raw = b"".join(b"\0" + b"".join(bytes(INK[p]) for p in row) for row in ART)
chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
out = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/textures/item/armory_tablet.png"
out.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
