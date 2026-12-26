"""Conta gli ID della mod in un mondo salvato: python tools/scan_world.py MONDO [MONDO_DOPO]. Con due mondi dice cosa manca."""
import collections, gzip, pathlib, re, struct, sys, zlib
ID = re.compile(rb'\x00[\x05-\x60](starkarmory:[a-z0-9_/.]+)')


def scan(world):
    world, chunks, files = pathlib.Path(world), {}, collections.Counter()
    for path in world.rglob('*.mca'):
        raw = path.read_bytes()
        for i in range(min(1024, len(raw) // 4)):
            at = struct.unpack('>I', raw[i * 4:i * 4 + 4])[0] >> 8
            if not at or at * 4096 + 5 > len(raw): continue
            size, kind = struct.unpack('>IB', raw[at * 4096:at * 4096 + 5])
            try: body = raw[at * 4096 + 5:at * 4096 + 4 + size]; body = zlib.decompress(body) if kind == 2 else gzip.decompress(body)
            except Exception: continue
            found = collections.Counter(m.decode() for m in ID.findall(body))
            if found: chunks[(path.relative_to(world).as_posix(), i)] = found
    for path in [*world.glob('data/*.dat'), *world.glob('playerdata/*.dat'), world / 'level.dat']:
        try: body = gzip.decompress(path.read_bytes())
        except Exception: continue
        files[path.relative_to(world).as_posix()] = body.count(b'starkarmory')
    return chunks, files


a, fa = scan(sys.argv[1])
print(len(a), 'chunks,', sum(sum(c.values()) for c in a.values()), 'ids,', len({k for c in a.values() for k in c}), 'kinds', {k: v for k, v in fa.items() if v})
if len(sys.argv) > 2:
    b, fb = scan(sys.argv[2])
    print(len(b), 'chunks,', sum(sum(c.values()) for c in b.values()), 'ids,', len({k for c in b.values() for k in c}), 'kinds', {k: v for k, v in fb.items() if v})
    lost = [(k, i, n, b.get(k, {}).get(i, 0)) for k, c in a.items() for i, n in c.items() if not b.get(k, {}).get(i)]
    print('LOST', len(lost), collections.Counter(i for _, i, _, _ in lost).most_common(12))
    print('DATA LOST', [k for k in fa if fa[k] and not fb.get(k)])
