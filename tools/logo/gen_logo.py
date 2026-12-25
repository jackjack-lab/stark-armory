"""Logo of the mod: own lettering, drawn as strokes. python tools/logo/gen_logo.py  -> icon.png (400x400), wide.png (1200x400)."""
import pathlib, subprocess, tempfile
HERE = pathlib.Path(__file__).resolve().parent
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
# Letters in a box 100 high; every stroke is 24 thick.
G = {
    "S": (90, "M88,12 H24 L12,24 V38 L24,50 H66 L78,62 V76 L66,88 H2"),
    "T": (92, "M0,12 H92 M46,12 V100"),
    "A": (92, "M12,100 V36 L36,12 H56 L80,36 V100 M12,68 H80"),
    "R": (92, "M12,100 V12 H66 L78,24 V46 L66,58 H12 M42,54 L88,110"),
    "K": (92, "M12,0 V100 M98,-14 L36,50 L98,114 M12,50 H40"),
    "O": (92, "M24,12 H68 L80,24 V76 L68,88 H24 L12,76 V24 Z"),
    "L": (80, "M12,0 V88 H80"),
    "U": (92, "M12,0 V76 L24,88 H68 L80,76 V0"),
    "I": (24, "M12,0 V100"),
    "N": (92, "M12,100 V0 M12,10 L80,90 M80,100 V0"),
}


def word(text, gap):
    x, out, marks = 0, [], []
    for i, c in enumerate(text):
        w, d = G[c]
        if c == "O" and not marks:
            marks.append(x + 46)
            w = 104
            marks[0] = x + 52
        else:
            out.append(f'<path transform="translate({x},0)" d="{d}"/>')
        x += w + gap
    return "".join(out), x - gap, marks


def reactor(cx):
    teeth = "".join(f'<path d="M0,-40 V-27" transform="rotate({a})" stroke="#0a1220" stroke-width="7"/>' for a in range(18, 378, 36))
    return (f'<g transform="translate({cx},50) skewX(12)"><circle r="66" fill="url(#halo)" stroke="none"/><circle r="42" fill="none" stroke="#7fe9ff" stroke-width="17"/>{teeth}'
            f'<circle r="21" fill="none" stroke="#c9f7ff" stroke-width="4"/><circle r="12" fill="#ffffff" stroke="none"/></g>')


def lockup(width):
    """Both lines, as wide as asked; returns the drawing and its height."""
    top, tw, _ = word("STARK", 15)
    low, lw, o = word("SOLUTION", 26)
    a, b = width / tw, width * 0.80 / lw
    h1, h2, space = 100 * a, 100 * b, 20 * a
    side = width * 0.075
    y = h1 + space
    art = f'''<g transform="skewX(-12)" fill="none" stroke-linejoin="miter" stroke-miterlimit="6">
      <g transform="scale({a})" stroke="url(#steel)" stroke-width="24" clip-path="url(#line)">{top}</g>
      <path d="M{-width*.02},{h1*.655} L{width*1.02},{h1*.545}" stroke="url(#cut)" stroke-width="{h1*.035}"/>
      <path d="M0,{y+h2*.5} H{side} M{width-side},{y+h2*.5} H{width}" stroke="#e2392b" stroke-width="{h2*.26}"/>
      <g transform="translate({width*.10},{y}) scale({b})" stroke="url(#steel2)" stroke-width="20"><g clip-path="url(#line)">{low}</g>{reactor(o[0])}</g></g>'''
    return art, y + h2


DEFS = '''<defs><clipPath id="line"><rect x="-20" y="0" width="1200" height="100"/></clipPath><linearGradient id="steel" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="100"><stop offset="0" stop-color="#ffffff"/><stop offset=".48" stop-color="#c3ccd8"/><stop offset=".52" stop-color="#8e9aab"/><stop offset="1" stop-color="#e6ebf2"/></linearGradient>
<linearGradient id="steel2" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="100"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#b4bfcd"/></linearGradient>
<linearGradient id="cut" x1="0" x2="1" y1="0" y2="0" gradientUnits="objectBoundingBox"><stop offset="0" stop-color="#0b1424"/><stop offset="1" stop-color="#0b1424"/></linearGradient>
<radialGradient id="halo"><stop offset=".45" stop-color="#4fdcff" stop-opacity=".75"/><stop offset="1" stop-color="#4fdcff" stop-opacity="0"/></radialGradient>
<radialGradient id="bg" cx=".5" cy=".45" r=".75"><stop offset="0" stop-color="#1b2d4a"/><stop offset="1" stop-color="#070c16"/></radialGradient></defs>'''


def picture(name, w, h, body):
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">{DEFS}<rect width="{w}" height="{h}" fill="url(#bg)"/>{body}</svg>'
    (HERE / f"{name}.svg").write_text(svg, encoding="utf-8")
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as tmp:
        page = pathlib.Path(tmp) / "p.html"
        page.write_text(f'<body style="margin:0;overflow:hidden">{svg}</body>', encoding="utf-8")
        subprocess.run([EDGE, "--headless", "--disable-gpu", f"--user-data-dir={tmp}/e", "--hide-scrollbars", f"--window-size={w},{h}",
                        f"--screenshot={HERE / (name + '.png')}", page.as_uri()], check=True, timeout=60, capture_output=True)


def place(width, w, h):
    art, high = lockup(width)
    lean = high * 0.2126
    return f'<g transform="translate({(w - width + lean) / 2},{(h - high) / 2})">{art}</g>'


def big(cx, cy, r):
    """A reactor of its own, for the square picture."""
    coils = "".join(f'<path d="M{-r*.17},{-r*.93} H{r*.17} L{r*.12},{-r*.66} H{-r*.12} Z" transform="rotate({a})" fill="#b98a4a" stroke="#0a1220" stroke-width="3"/>' for a in range(0, 360, 36))
    return (f'<g transform="translate({cx},{cy})"><circle r="{r*1.45}" fill="url(#halo)" opacity=".6"/><circle r="{r}" fill="#0a1220" stroke="#aeb9c8" stroke-width="7"/>'
            f'<circle r="{r*.8}" fill="none" stroke="#7fe9ff" stroke-width="{r*.2}"/>{coils}<circle r="{r*.5}" fill="none" stroke="#c9f7ff" stroke-width="5"/>'
            f'<circle r="{r*.33}" fill="#7fe9ff"/><circle r="{r*.22}" fill="#ffffff"/></g>')


def low(width, w, top):
    art, high = lockup(width)
    return f'<g transform="translate({(w - width + high * 0.2126) / 2},{top})">{art}</g>'


picture("icon", 400, 400, big(200, 122, 88) + low(330, 400, 250))
picture("wide", 1200, 400, place(860, 1200, 400))
