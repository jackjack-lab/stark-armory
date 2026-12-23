"""Checks the flight sounds: mono, no step where the loop closes, same loudness from start to end."""
import array, pathlib, subprocess, sys

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/sounds"
bad = 0
for path in sorted(OUT.glob("*.ogg")):
    channels = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=channels", "-of", "csv=p=0", str(path)], capture_output=True, text=True)
    mono = channels.stdout.strip() == "1"
    if path.stem.split("_inside")[0] not in ("thruster_loop", "flight_turbine", "flight_wind"):
        if not mono:
            print(path.name, "not mono"); bad += 1
        continue
    a = array.array("h", subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-f", "s16le", "-"], capture_output=True).stdout)
    n, w = len(a), 11025
    steps = sorted(abs(a[i + 1] - a[i]) for i in range(0, n - 1, 7))
    seam, usual = abs(a[0] - a[-1]), steps[int(len(steps) * 0.99)]
    # 65 of 32767 is -54 dB, below hearing under any engine; the second difference catches a corner that the plain step would miss
    bend = abs((a[1] - a[0]) - (a[0] - a[-1]))
    bends = sorted(abs(a[i + 2] - 2 * a[i + 1] + a[i]) for i in range(0, n - 2, 7))
    rms = [(sum(x * x for x in a[i:i + w]) / w) ** 0.5 for i in range(0, n - w + 1, w)]
    spread = max(rms) / min(rms) - 1
    ok = mono and seam <= usual * 1.5 and bend <= max(bends[-1], 65) and spread < 0.15
    bad += not ok
    print(f"{path.stem:24} samples {n} seam {seam} (usual max {usual}) bend {bend} (max {bends[-1]}) loudness spread {spread:.1%} {'OK' if ok else 'BAD'}")
sys.exit(bad > 0)
