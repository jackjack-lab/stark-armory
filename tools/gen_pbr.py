"""How the plates shine with shaders (labPBR maps, read by Oculus and Iris).

<suit>_s.png: red = smoothness, green = metal (230 and up is a metal), blue = porosity, alpha = light given off (255 none).
The dry maps came with the suits; this only sets how smooth each kind of surface is, so it can run again and again:
bare metal very shiny, paint glossy, dark parts matte, nanotech smooth as a liquid.
<suit>_damage_<n>_s.png: the cracks. The grey edges are bare metal under the paint and shine,
the dark middle is soot and does not, the orange is still hot and glows."""
import pathlib
from PIL import Image

ARMOR = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/starkarmory/textures/armor"
NANOTECH = {"mark_50", "mark_85", "bleeding_edge"}
METAL = 230


def luminance(r, g, b):
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def clamp(v, low, high):
    return max(low, min(high, round(v)))


def plates(suit):
    base = Image.open(ARMOR / (suit + ".png")).convert("RGBA")
    path = ARMOR / (suit + "_s.png")
    old = Image.open(path).convert("RGBA")
    if old.size != base.size:
        return False
    nano = suit in NANOTECH
    out = Image.new("RGBA", old.size)
    src, colour, dst = old.load(), base.load(), out.load()
    for y in range(old.height):
        for x in range(old.width):
            r, g, b, a = src[x, y]
            cr, cg, cb, ca = colour[x, y]
            if a == 0 or ca == 0:
                dst[x, y] = (r, g, b, a)
                continue
            light = luminance(cr, cg, cb)
            # A little of the picture in the shine, so it is not flat.
            grain = (light % 23) / 23 - 0.5
            if g >= METAL:
                smooth = (244 if nano else 228) + 10 * grain
            elif max(cr, cg, cb) < 64:
                # Dark whatever its colour: black joints, rubber, shadows painted in.
                smooth = (150 if nano else 58) + 16 * grain
            else:
                smooth = (214 if nano else 142) + 18 * grain
            dst[x, y] = (clamp(smooth, 0, 252), g, b, a)
    out.save(path)
    return True


def cracks(path):
    image = Image.open(path).convert("RGBA")
    out = Image.new("RGBA", image.size)
    src, dst = image.load(), out.load()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = src[x, y]
            if a == 0:
                dst[x, y] = (0, 0, 0, 0)
            elif r > 200 and g < 200:
                # Still hot: it glows with shaders.
                dst[x, y] = (120, 12, 0, 170)
            elif luminance(r, g, b) < 30:
                dst[x, y] = (32, 12, 40, 255)
            else:
                dst[x, y] = (218, METAL, 0, 255)
    out.save(path.with_name(path.stem + "_s.png"))


done = 0
for base in sorted(ARMOR.glob("*.png")):
    name = base.stem
    if name.endswith(("_s", "_n", "_glowmask")) or "_damage_" in name:
        continue
    if (ARMOR / (name + "_s.png")).exists() and plates(name):
        done += 1
marks = 0
for damage in sorted(ARMOR.glob("*_damage_[0-9].png")):
    cracks(damage)
    marks += 1
print("plates", done, "cracks", marks)
