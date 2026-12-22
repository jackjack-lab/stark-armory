"""Writes the empty 5x5x5 structure used by the GameTests."""
import gzip, pathlib, struct
s = lambda t: struct.pack(">H", len(t)) + t.encode()
ints = lambda n, v: b"\x09" + s(n) + b"\x03" + struct.pack(">i", len(v)) + b"".join(struct.pack(">i", i) for i in v)
data = (b"\x0a" + s("") + b"\x03" + s("DataVersion") + struct.pack(">i", 3465) + ints("size", [5, 5, 5])
        + b"\x09" + s("entities") + b"\x0a" + struct.pack(">i", 0)
        + b"\x09" + s("blocks") + b"\x0a" + struct.pack(">i", 0)
        + b"\x09" + s("palette") + b"\x0a" + struct.pack(">i", 1) + b"\x08" + s("Name") + s("minecraft:air") + b"\x00" + b"\x00")
out = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/starkarmory/structures/empty.nbt"
out.write_bytes(gzip.compress(data, mtime=0))
