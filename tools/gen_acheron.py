"""Models, textures and glow of the Acheron Consortium, its blocks and its sounds' pictures: everything drawn from here.

Usage: python gen_acheron.py   (from tools/). Writes textures and client/render/acheron/AcheronLayers.java.

A box is (x, y, z, w, h, d, material, {face: pattern}); faces are front, back, left, right, top, bottom.
"""
import math, pathlib, random
from png import mix, save

JAVA = pathlib.Path(__file__).resolve().parent.parent / "src/main/java/com/starksolution/client/render/acheron/AcheronLayers.java"
IRON, COPPER, BLACK, IVORY, RUST = (74, 78, 88), (74, 132, 118), (30, 31, 38), (206, 198, 182), (126, 72, 46)
VIOLET, MOLTEN, PALE = (196, 92, 255), (255, 138, 32), (226, 196, 255)

ARM_R, ARM_L, LEG_R, LEG_L = (-5, 2, 0), (5, 2, 0), (-2, 12, 0), (2, 12, 0)
MODELS = {
    "soldier": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, IRON, {"front": "slit"}), (-1, -10, -3, 2, 2, 7, COPPER, {}), (-5, -5, -2, 1, 4, 4, COPPER, {}), (4, -5, -2, 1, 4, 4, COPPER, {})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 12, 4, IRON, {}), (-5, 0, -3, 10, 6, 6, COPPER, {"front": "core"}), (-3, 1, 3, 6, 8, 3, BLACK, {"back": "vents"}), (-4, 9, -3, 8, 2, 6, BLACK, {})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 8, 4, IRON, {}), (-4, -3, -3, 5, 4, 6, COPPER, {}), (-4, 5, -3, 6, 6, 6, BLACK, {"bottom": "lens", "right": "seam"})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 12, 4, IRON, {}), (-1, -3, -3, 5, 4, 6, COPPER, {}), (2, 3, -3, 2, 7, 6, IRON, {"left": "seam"})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 4, 12, 4, IRON, {}), (-2, 5, -3, 4, 4, 1, COPPER, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 4, 12, 4, IRON, {}), (-2, 5, -3, 4, 4, 1, COPPER, {})]),
    }),
    "technician": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, RUST, {}), (-3, -6, -5, 6, 5, 1, BLACK, {"front": "goggles"}), (-4, -9, -2, 8, 1, 6, COPPER, {})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 12, 4, RUST, {"front": "straps"}), (-4, 0, 2, 8, 9, 4, IRON, {"back": "vents"}), (-5, 9, -3, 10, 3, 6, BLACK, {})]),
        "crane": ((3, 1, 5), [(-1, -9, -1, 2, 9, 2, COPPER, {}), (-1, -10, -8, 2, 2, 9, COPPER, {}), (-1, -8, -8, 2, 3, 2, BLACK, {"bottom": "lens"})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 10, 4, RUST, {}), (-2, 8, -3, 2, 5, 5, IRON, {"bottom": "lens"})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 12, 4, RUST, {}), (-1, 6, -3, 4, 3, 6, IRON, {})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 4, 12, 4, BLACK, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 4, 12, 4, BLACK, {})]),
    }),
    "scout": (VIOLET, {
        "body": ((0, 18, 0), [(-4, -3, -4, 8, 6, 8, IRON, {"front": "lens"}), (-3, -4, -3, 6, 1, 6, COPPER, {}), (-2, 3, -2, 4, 2, 4, BLACK, {"bottom": "lens"}), (-1, -7, 2, 2, 4, 1, COPPER, {})]),
        "fin_r": ((-4, 18, 0), [(-6, -1, -3, 6, 2, 6, COPPER, {"bottom": "vents"}), (-7, -3, -2, 1, 6, 4, BLACK, {})]),
        "fin_l": ((4, 18, 0), [(0, -1, -3, 6, 2, 6, COPPER, {"bottom": "vents"}), (6, -3, -2, 1, 6, 4, BLACK, {})]),
    }),
    "turret": (VIOLET, {
        "base": ((0, 24, 0), [(-6, -3, -6, 12, 3, 12, IRON, {}), (-3, -10, -3, 6, 7, 6, BLACK, {"front": "seam", "back": "seam"}), (-7, -5, -2, 2, 5, 4, COPPER, {}), (5, -5, -2, 2, 5, 4, COPPER, {})]),
        "head": ((0, 11, 0), [(-5, -5, -5, 10, 8, 10, IRON, {"front": "slit"}), (-8, -3, -3, 3, 5, 6, COPPER, {}), (5, -3, -3, 3, 5, 6, COPPER, {}), (-8, -2, -13, 2, 2, 10, BLACK, {"front": "lens"}), (6, -2, -13, 2, 2, 10, BLACK, {"front": "lens"}), (-2, -7, 0, 4, 2, 4, BLACK, {})]),
    }),
    "smelter": (MOLTEN, {
        "head": ((0, 0, -2), [(-3, -5, -4, 6, 6, 6, BLACK, {"front": "grill"}), (-4, -6, -5, 8, 2, 8, RUST, {})]),
        "body": ((0, 0, 0), [(-7, -2, -4, 14, 9, 9, IRON, {"front": "furnace"}), (-5, 7, -3, 10, 5, 6, BLACK, {"front": "seam", "back": "seam"}), (-6, -4, 5, 12, 11, 6, RUST, {"back": "furnace", "top": "molten"}), (-5, -13, 6, 3, 9, 3, BLACK, {"top": "molten"}), (2, -13, 6, 3, 9, 3, BLACK, {"top": "molten"})]),
        "right_arm": ((-7, 1, 0), [(-5, -4, -4, 6, 6, 8, RUST, {"right": "seam"}), (-4, 2, -2, 4, 6, 4, BLACK, {}), (-5, 7, -3, 6, 6, 6, IRON, {"bottom": "molten", "front": "seam"})]),
        "left_arm": ((7, 1, 0), [(-1, -4, -4, 6, 6, 8, RUST, {"left": "seam"}), (0, 2, -2, 4, 7, 4, BLACK, {}), (1, 9, -7, 2, 2, 12, IRON, {}), (-2, 6, -14, 8, 8, 7, IRON, {"front": "molten", "top": "molten"})]),
        "right_leg": ((-3, 12, 0), [(-3, 0, -3, 5, 12, 6, IRON, {}), (-3, 4, -4, 5, 4, 1, RUST, {"front": "seam"})]),
        "left_leg": ((3, 12, 0), [(-2, 0, -3, 5, 12, 6, IRON, {}), (-2, 4, -4, 5, 4, 1, RUST, {"front": "seam"})]),
    }),
    "flock": (PALE, {
        "head": ((0, 0, 0), [(-3, -8, -4, 6, 8, 7, BLACK, {"front": "chevron"}), (-1, -6, -6, 2, 3, 2, COPPER, {}), (-1, -12, 0, 2, 5, 3, COPPER, {}), (-4, -11, 0, 1, 6, 2, COPPER, {}), (3, -11, 0, 1, 6, 2, COPPER, {})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 7, 4, IRON, {"front": "core"}), (-3, 7, -2, 6, 5, 4, BLACK, {}), (-2, 0, 2, 4, 9, 3, COPPER, {"back": "seam"})]),
        "wing_r": ((-2, 2, 4), [(-9, -3, 0, 9, 3, 1, COPPER, {"back": "seam"}), (-17, -5, 0, 8, 3, 1, IRON, {}), (-9, 0, 0, 3, 11, 1, BLACK, {"back": "seam"}), (-13, -2, 0, 3, 14, 1, IRON, {"back": "seam"}), (-17, -2, 0, 3, 17, 1, BLACK, {"back": "seam"})]),
        "wing_l": ((2, 2, 4), [(0, -3, 0, 9, 3, 1, COPPER, {"back": "seam"}), (9, -5, 0, 8, 3, 1, IRON, {}), (6, 0, 0, 3, 11, 1, BLACK, {"back": "seam"}), (10, -2, 0, 3, 14, 1, IRON, {"back": "seam"}), (14, -2, 0, 3, 17, 1, BLACK, {"back": "seam"})]),
        "right_arm": ((-5, 2, 0), [(-2, -2, -2, 3, 12, 4, IRON, {"bottom": "lens"}), (-3, 4, -2, 1, 7, 4, COPPER, {})]),
        "left_arm": ((5, 2, 0), [(-1, -2, -2, 3, 12, 4, IRON, {"bottom": "lens"}), (2, 4, -2, 1, 7, 4, COPPER, {})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 3, 12, 4, BLACK, {"bottom": "lens"}), (-2, 6, 2, 3, 5, 1, COPPER, {})]),
        "left_leg": (LEG_L, [(-1, 0, -2, 3, 12, 4, BLACK, {"bottom": "lens"}), (-1, 6, 2, 3, 5, 1, COPPER, {})]),
    }),
    "auditor": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -9, -4, 8, 9, 7, IVORY, {"front": "lenses"}), (-5, -10, -1, 10, 3, 5, BLACK, {})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 12, 4, BLACK, {}), (-5, -1, -3, 4, 9, 6, IVORY, {}), (1, -1, -3, 4, 9, 6, IVORY, {}), (-1, 2, -3, 2, 7, 1, IRON, {"front": "seam"}), (-6, -2, -2, 12, 2, 5, IRON, {})]),
        "skirt": ((0, 11, 0), [(-5, 0, -3, 3, 11, 6, IVORY, {"front": "hem", "right": "hem", "back": "hem"}), (2, 0, -3, 3, 11, 6, IVORY, {"front": "hem", "left": "hem", "back": "hem"}), (-2, 0, 2, 4, 12, 1, BLACK, {"back": "hem"})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 13, 4, IVORY, {"right": "seam"}), (-4, 6, -3, 5, 2, 6, BLACK, {})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 13, 4, IVORY, {"left": "seam"}), (-1, 6, -3, 5, 2, 6, BLACK, {})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 4, 12, 4, BLACK, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 4, 12, 4, BLACK, {})]),
        **{f"seal{i}": ((0, 4, 0), [(-3, -4, -16, 6, 8, 1, BLACK, {"front": "page", "back": "page"})]) for i in range(4)},
    }),
    "shield": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, IRON, {"front": "slit"}), (-5, -9, -5, 10, 3, 10, BLACK, {})]),
        "body": ((0, 0, 0), [(-5, 0, -3, 10, 12, 6, IRON, {"back": "vents"}), (-6, 0, -2, 12, 4, 5, COPPER, {})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 10, 4, IRON, {}), (-4, -3, -3, 5, 5, 6, BLACK, {}), (-3, 8, -4, 4, 4, 7, BLACK, {"front": "lens"})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 12, 4, IRON, {}), (-1, -3, -3, 5, 5, 6, BLACK, {}), (-10, 9, -9, 14, 2, 18, COPPER, {"bottom": "core"}), (-8, 11, -6, 10, 1, 12, BLACK, {"bottom": "seam"})]),
        "right_leg": (LEG_R, [(-3, 0, -3, 5, 12, 5, IRON, {})]),
        "left_leg": (LEG_L, [(-2, 0, -3, 5, 12, 5, IRON, {})]),
    }),
    "sniper": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, BLACK, {}), (-5, -9, -4, 10, 5, 9, COPPER, {}), (0, -6, -8, 3, 3, 4, IRON, {"front": "lens"})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 12, 4, BLACK, {"front": "straps"}), (-4, 0, 2, 8, 14, 1, COPPER, {})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 3, 12, 4, BLACK, {}), (-4, 6, -3, 4, 17, 3, IRON, {"bottom": "lens", "right": "seam"}), (-3, 9, -5, 2, 5, 2, COPPER, {})]),
        "left_arm": (ARM_L, [(0, -2, -2, 3, 12, 4, BLACK, {})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 4, 12, 4, BLACK, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 4, 12, 4, BLACK, {})]),
    }),
    "raider": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, COPPER, {"front": "chevron"}), (-1, -11, -3, 2, 3, 8, BLACK, {})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 12, 4, IRON, {"front": "core"}), (-5, -1, 2, 4, 11, 5, BLACK, {"bottom": "lens", "back": "seam"}), (1, -1, 2, 4, 11, 5, BLACK, {"bottom": "lens", "back": "seam"}), (-9, 2, 3, 4, 3, 2, COPPER, {}), (5, 2, 3, 4, 3, 2, COPPER, {})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 9, 4, IRON, {}), (-4, 5, -3, 5, 6, 5, COPPER, {"bottom": "lens"})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 9, 4, IRON, {}), (-1, 5, -3, 5, 6, 5, COPPER, {"bottom": "lens"})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 4, 11, 4, BLACK, {"bottom": "lens"}), (-2, 6, 2, 3, 4, 2, COPPER, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 4, 11, 4, BLACK, {"bottom": "lens"}), (-1, 6, 2, 3, 4, 2, COPPER, {})]),
    }),
    "mortar": (MOLTEN, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, RUST, {"front": "grill"}), (-5, -10, -5, 10, 3, 10, IRON, {})]),
        "body": ((0, 0, 0), [(-5, 0, -3, 10, 12, 6, RUST, {"front": "straps"}), (-4, 2, 3, 8, 9, 4, BLACK, {"back": "vents"}), (3, -11, 2, 5, 16, 5, IRON, {"top": "molten", "back": "seam"})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 12, 4, RUST, {}), (-4, 6, -3, 5, 4, 6, BLACK, {})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 12, 4, RUST, {}), (0, 9, -3, 5, 5, 5, IRON, {"front": "molten"})]),
        "right_leg": (LEG_R, [(-3, 0, -2, 5, 12, 5, IRON, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 5, 12, 5, IRON, {})]),
    }),
    "hound": (VIOLET, {
        "head": ((0, 13, -8), [(-3, -4, -7, 6, 6, 7, IRON, {"front": "slit"}), (-2, 2, -7, 4, 1, 6, BLACK, {}), (-4, -6, -3, 2, 4, 3, COPPER, {}), (2, -6, -3, 2, 4, 3, COPPER, {})]),
        "body": ((0, 13, 0), [(-4, -4, -8, 8, 7, 8, IRON, {"left": "vents", "right": "vents"}), (-3, -3, 0, 6, 5, 8, BLACK, {"top": "seam"}), (-1, -6, -5, 2, 2, 11, COPPER, {})]),
        "tail": ((0, 11, 8), [(-1, -1, 0, 2, 2, 8, COPPER, {"back": "lens"})]),
        "leg_fr": ((-4, 14, -6), [(-2, -1, -2, 3, 6, 4, COPPER, {}), (-1, 5, -1, 2, 5, 2, BLACK, {})]),
        "leg_fl": ((4, 14, -6), [(-1, -1, -2, 3, 6, 4, COPPER, {}), (-1, 5, -1, 2, 5, 2, BLACK, {})]),
        "leg_br": ((-3, 14, 6), [(-2, -1, -2, 3, 6, 4, COPPER, {}), (-1, 5, 0, 2, 5, 2, BLACK, {})]),
        "leg_bl": ((3, 14, 6), [(-1, -1, -2, 3, 6, 4, COPPER, {}), (-1, 5, 0, 2, 5, 2, BLACK, {})]),
    }),
    "jammer": (PALE, {
        "base": ((0, 24, 0), [(-7, -3, -7, 14, 3, 14, IRON, {}), (-4, -12, -4, 8, 9, 8, BLACK, {"front": "vents", "back": "vents"}), (-2, -30, -2, 4, 18, 4, COPPER, {"front": "seam", "back": "seam", "left": "seam", "right": "seam"})]),
        "ring": ((0, -2, 0), [(-8, -1, -8, 16, 2, 2, IRON, {"front": "vents"}), (-8, -1, 6, 16, 2, 2, IRON, {"back": "vents"}), (-8, -1, -6, 2, 2, 12, IRON, {}), (6, -1, -6, 2, 2, 12, IRON, {})]),
        "core": ((0, -8, 0), [(-3, -3, -3, 6, 6, 6, BLACK, {"front": "core", "back": "core", "left": "core", "right": "core", "top": "lens"})]),
    }),
    "captain": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -8, -4, 8, 8, 8, IVORY, {"front": "slit"}), (-1, -14, -3, 2, 6, 9, COPPER, {"left": "seam", "right": "seam"}), (-5, -5, -3, 1, 5, 6, IRON, {}), (4, -5, -3, 1, 5, 6, IRON, {})]),
        "body": ((0, 0, 0), [(-4, 0, -2, 8, 12, 4, IRON, {}), (-5, 0, -3, 10, 7, 6, IVORY, {"front": "core"}), (-1, -16, 3, 2, 20, 2, BLACK, {}), (1, -15, 4, 9, 7, 1, BLACK, {"front": "chevron", "back": "chevron"})]),
        "skirt": ((0, 9, 0), [(-5, 0, 2, 10, 12, 1, BLACK, {"back": "hem"})]),
        "right_arm": (ARM_R, [(-3, -2, -2, 4, 8, 4, IRON, {}), (-4, -4, -3, 5, 5, 6, IVORY, {}), (-4, 5, -3, 6, 6, 6, BLACK, {"bottom": "lens", "right": "seam"})]),
        "left_arm": (ARM_L, [(-1, -2, -2, 4, 12, 4, IRON, {}), (-1, -4, -3, 5, 5, 6, IVORY, {})]),
        "right_leg": (LEG_R, [(-2, 0, -2, 4, 12, 4, IRON, {}), (-2, 5, -3, 4, 4, 1, IVORY, {})]),
        "left_leg": (LEG_L, [(-2, 0, -2, 4, 12, 4, IRON, {}), (-2, 5, -3, 4, 4, 1, IVORY, {})]),
    }),
    "castellan": (VIOLET, {
        "head": ((0, 0, 0), [(-4, -9, -4, 8, 9, 8, BLACK, {"front": "grill"}), (-6, -13, -2, 2, 7, 4, COPPER, {}), (4, -13, -2, 2, 7, 4, COPPER, {}), (-4, -11, -3, 8, 2, 6, IRON, {"front": "seam"})]),
        "body": ((0, 0, 0), [(-7, -1, -4, 14, 9, 8, IRON, {"front": "core"}), (-5, 8, -3, 10, 4, 6, BLACK, {}), (-8, -3, -3, 16, 3, 7, COPPER, {}), (-4, 0, 4, 8, 8, 3, BLACK, {"back": "vents"})]),
        "skirt": ((0, 11, 0), [(-6, 0, -4, 12, 6, 1, COPPER, {"front": "hem"}), (-6, 0, 3, 12, 11, 1, BLACK, {"back": "hem"})]),
        "right_arm": ((-7, 1, 0), [(-5, -4, -4, 6, 7, 8, COPPER, {"right": "seam"}), (-4, 3, -2, 4, 7, 4, IRON, {}), (-3, 8, -14, 2, 2, 16, BLACK, {}), (-6, 5, -20, 8, 8, 7, IRON, {"front": "lens", "left": "seam", "right": "seam", "top": "seam"})]),
        "left_arm": ((7, 1, 0), [(-1, -4, -4, 6, 7, 8, COPPER, {"left": "seam"}), (0, 3, -2, 4, 7, 4, IRON, {}), (-9, 10, -11, 16, 2, 22, IRON, {"bottom": "core"}), (-6, 12, -7, 10, 1, 14, COPPER, {})]),
        "right_leg": ((-3, 12, 0), [(-3, 0, -3, 5, 12, 6, IRON, {}), (-3, 3, -4, 5, 5, 1, COPPER, {"front": "seam"})]),
        "left_leg": ((3, 12, 0), [(-2, 0, -3, 5, 12, 6, IRON, {}), (-2, 3, -4, 5, 5, 1, COPPER, {"front": "seam"})]),
    }),
}

# Darker and richer with the rank: the plates of a veteran, then of an elite.
RANKED = ("soldier", "shield", "sniper", "raider", "mortar", "hound", "technician")
RANKS = {1: {COPPER: (150, 104, 62), IRON: (62, 64, 78)}, 2: {COPPER: (176, 150, 92), IRON: (44, 40, 58), RUST: (84, 40, 52)}}


def glow(kind, u, v, w, h):
    """How much of the light shows at a pixel of a face, from 0 to 1."""
    cx, cy = u + 0.5 - w / 2, v + 0.5 - h / 2
    r = math.hypot(cx, cy)
    if kind == "slit":  # one bent slot, off centre
        return 1.0 if v == h // 2 - 1 and 1 <= u < w - 1 or u == w // 2 + 1 and h // 2 - 1 <= v < h - 1 else 0
    if kind == "goggles":
        return 1.0 if v in (1, 2) and u in (1, 4) else 0.6 if v in (1, 2) and u in (0, 5) else 0
    if kind == "core":  # a cracked ring
        return 1.0 if r < 1.1 else 0.8 if 1.9 < r < 2.9 and not (cx > 0 and cy < 0) else 0.7 if cx == cy + 1 and 2 < r < 5 else 0
    if kind == "lens":
        return max(0.0, 1 - r / (min(w, h) * 0.36)) ** 0.5 if r < min(w, h) * 0.36 else 0
    if kind == "seam":
        return 0.85 if u == w // 2 and 0 < v < h - 1 else 0
    if kind == "vents":
        return 0.75 if v % 3 == 1 and 0 < u < w - 1 else 0
    if kind == "furnace":
        return (0.55 + 0.45 * random.Random(u * 31 + v).random()) if abs(cx) < w * 0.32 and abs(cy) < h * 0.3 and u % 3 else 0
    if kind == "molten":
        return 0.6 + 0.4 * random.Random(u * 17 + v * 5).random() if 0 < u < w - 1 and 0 < v < h - 1 else 0
    if kind == "grill":
        return 1.0 if v in (2, 4) and 0 < u < w - 1 else 0
    if kind == "chevron":
        return 1.0 if v == h // 2 - 1 + int(abs(cx) < 1.5) + int(abs(cx) < 0.6) - 1 and 0 < u < w - 1 else 0
    if kind == "lenses":  # a row of small eyes, none of them alike
        return {1: 0.7, 3: 1.0, 4: 1.0, 6: 0.5}.get(u, 0) if v == 3 else 0.6 if v == 5 and u in (2, 5) else 0
    if kind == "hem":
        return 0.7 if v == h - 2 and u % 2 else 0
    if kind == "page":
        return 0.9 if v % 2 == 1 and 0 < u < w - 1 - (v * 7) % 3 else 0.25
    return 0


def paint(material, face, kind, u, v, w, h, seed):
    grain = random.Random(u * 131 + v * 7919 + seed * 53).random() - 0.5
    shade = {"top": 0.14, "front": 0.04, "back": -0.05, "left": -0.02, "right": -0.02, "bottom": -0.2}[face]
    colour = tuple(c * (1 + shade + 0.14 * grain) for c in material)
    if v == 0 or u == 0:
        colour = mix(colour, (255, 255, 255), 0.13)
    if v == h - 1 or u == w - 1:
        colour = mix(colour, (0, 0, 0), 0.3)
    if w > 5 and h > 5 and (u in (1, w - 2)) and (v in (1, h - 2)):
        colour = mix(colour, (0, 0, 0), 0.45)
    if w > 6 and h > 7 and v == h * 2 // 3 and not kind:
        colour = mix(colour, (0, 0, 0), 0.35)
    if random.Random(u // 2 * 7 + v // 2 * 311 + seed).random() > 0.93:
        colour = mix(colour, RUST if material != RUST else BLACK, 0.35)
    if kind == "straps" and (u == w // 4 or u == w - 1 - w // 4):
        colour = BLACK
    return colour


def pack(boxes, width):
    """Shelves, the tallest first."""
    spots, x, y, shelf = {}, 0, 0, 0
    for i in sorted(range(len(boxes)), key=lambda i: -(boxes[i][4] + boxes[i][5])):
        w, h, d = boxes[i][3:6]
        if x + 2 * (w + d) > width:
            x, y, shelf = 0, y + shelf, 0
        spots[i] = (x, y)
        x, shelf = x + 2 * (w + d), max(shelf, h + d)
    return spots, y + shelf


def skins(name, boxes, spots, light, width, height, rank):
    """The texture of one rank; only the first writes the glow, the others share it."""
    skin, shine = {}, {}
    for i, (x, y, z, w, h, d, material, decor) in enumerate(boxes):
        u0, v0 = spots[i]
        plate = RANKS.get(rank, {}).get(material, material)
        for face, (fu, fv, fw, fh) in {"top": (d, 0, w, d), "bottom": (d + w, 0, w, d), "right": (0, d, d, h), "front": (d, d, w, h), "left": (d + w, d, d, h), "back": (2 * d + w, d, w, h)}.items():
            kind = decor.get(face)
            for v in range(fh):
                for u in range(fw):
                    at, g = (u0 + fu + u, v0 + fv + v), glow(kind, u, v, fw, fh)
                    skin[at] = (*mix(paint(plate, face, kind, u, v, fw, fh, i), light, g * 0.85), 255)
                    if g:
                        shine[at] = (*(c * g for c in mix(light, (255, 255, 255), 0.35 * g)), 255)
    save(f"entity/acheron/{name}{f'_{rank}' if rank else ''}.png", width, height, lambda x, y: skin.get((x, y), (0, 0, 0, 0)))
    if not rank:
        save(f"entity/acheron/{name}_glow.png", width, height, lambda x, y: shine.get((x, y), (0, 0, 0, 0)))


def model(name):
    light, parts = MODELS[name]
    boxes = [box for _, content in parts.values() for box in content]
    width = 128
    spots, used = pack(boxes, width)
    height = 64 if used <= 64 else 128
    assert used <= height, (name, used)
    for rank in (0, 1, 2) if name in RANKED else (0,):
        skins(name, boxes, spots, light, width, height, rank)

    out, i = [f"    public static LayerDefinition {name}() {{", "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"], 0
    for part, (pivot, content) in parts.items():
        line = "CubeListBuilder.create()"
        for x, y, z, w, h, d, *_ in content:
            line += f"\n                .texOffs({spots[i][0]}, {spots[i][1]})\n                .addBox({x}.0F, {y}.0F, {z}.0F, {w}.0F, {h}.0F, {d}.0F)"
            i += 1
        out += ["        root.addOrReplaceChild(", f'            "{part}",', f"            {line},", "            PartPose.offset(" + ", ".join(f"{p}.0F" for p in pivot) + ")", "        );"]
    return "\n".join(out + [f"        return LayerDefinition.create(mesh, {width}, {height});", "    }"])


def blocks():
    def plate(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        c = mix(IRON, BLACK, 0.25 + 0.16 * (random.Random(x * 31 + y * 977).random() - 0.5))
        if edge == 0:
            c = mix(c, (0, 0, 0), 0.4)
        elif edge == 1 and (x == 1 or y == 1):
            c = mix(c, (255, 255, 255), 0.12)
        if x in (3, 12) and y in (3, 12):
            c = COPPER
        if 5 <= x <= 10 and y in (7, 8):
            c = mix(c, BLACK, 0.5)
        return c

    def lamp(x, y):
        r = max(abs(x - 7.5), abs(y - 7.5))
        return plate(x, y) if r > 5 else BLACK if r > 4 else mix(VIOLET, (255, 255, 255), 0.55 - r * 0.1)

    def screen(x, y):
        if 2 <= x <= 13 and 2 <= y <= 9:
            on = y % 2 == 1 and x < 13 - (y * 5) % 6
            return mix(VIOLET, (255, 255, 255), 0.25) if on else (38, 18, 54)
        if y in (12, 13) and 3 <= x <= 12 and x % 2:
            return VIOLET if x in (5, 11) else COPPER
        return plate(x, y)

    def valve(open_):
        def pixel(x, y):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            spoke = abs(dx) < 1 or abs(dy) < 1
            if open_:
                spoke = abs(abs(dx) - abs(dy)) < 1
            if 4.5 < r < 6.3 or r < 4.6 and spoke or r < 1.8:
                return (92, 190, 224) if open_ else (196, 62, 40)
            return mix(plate(x, y), (0, 0, 0), 0.25 if r < 6.5 else 0)
        return pixel

    def noise(x, y, seed, amount=0.14):
        return 1 + amount * (random.Random(x * 31 + y * 977 + seed * 7919).random() - 0.5)

    def shade(c, k):
        return tuple(max(0, min(255, int(v * k))) for v in c)

    def dark(x, y):
        # Two wide planks of metal, each with its own edge of light.
        row = y % 8
        c = shade((42, 43, 54), noise(x, y, 1))
        if row == 0:
            c = shade(c, 1.35)
        elif row == 7 or (x + (8 if y > 7 else 0)) % 16 == 15:
            c = shade(c, 0.55)
        return (92, 98, 110) if row == 4 and (x + (8 if y > 7 else 0)) % 16 in (2, 12) else c

    def beam(x, y):
        c = shade((78, 82, 96), noise(x, y, 2))
        if x in (0, 15):
            return shade(c, 0.5)
        if x in (1, 14):
            return shade(c, 1.3)
        if 6 <= x <= 9:
            return shade((40, 41, 50), noise(x, y, 3)) if y % 8 not in (0, 1) else COPPER
        return c

    def beam_top(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        return shade((78, 82, 96), 0.5 if edge == 0 else 1.25 if edge == 1 else 0.6 if edge == 4 else 1.0)

    def panel(x, y):
        c = dark(x, y) if 5 > x or x > 10 else (24, 20, 34)
        return mix(VIOLET, (255, 255, 255), 0.5) if x in (7, 8) and 1 < y < 14 else mix(c, VIOLET, 0.35) if x in (6, 9) and 1 < y < 14 else c

    def grate(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        if edge < 2:
            return shade((92, 98, 110), 0.6 if edge == 0 else 1.1)
        return shade((92, 98, 110), 1.0 if y % 4 == 2 else 0.6) if y % 4 in (2, 3) else None

    def shutter(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        if edge < 2:
            return shade((70, 76, 90), 0.65 if edge == 0 else 1.15)
        if x in (7, 8):
            return shade((70, 76, 90), 0.9)
        return shade((52, 56, 68), (1.25, 0.95, 0.55)[y % 3])

    def pipe(x, y):
        c = shade((74, 132, 118), (0.6, 0.8, 1.0, 1.25, 1.1, 0.95, 0.75, 0.55)[max(0, min(7, x - 4))] * noise(x, y, 4, 0.1))
        return shade((120, 128, 140), 1.1 if y in (6, 8) else 0.8) if 6 <= y <= 9 else c

    def cable(x, y):
        return shade(((28, 28, 34), (150, 92, 60), (34, 34, 42), (120, 70, 170))[x % 4], noise(x, y, 5) * (0.7 if y % 5 == 0 else 1.0))

    def glass(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        if edge == 0:
            return (*shade((70, 62, 96), noise(x, y, 6)), 255)
        return (214, 170, 255, 150) if (x + y) in (9, 10, 15) else (150, 96, 214, 92)

    def crate(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        c = shade((88, 74, 58), noise(x, y, 7))
        if edge < 2 or abs(x - y) < 1:
            c = shade((74, 78, 90), 1.2 if edge == 1 else 0.7 if edge == 0 else 0.95)
        return mix(VIOLET, (255, 255, 255), 0.3) if 10 <= x <= 12 and 3 <= y <= 4 else c

    def door(dents):
        def pixel(x, y):
            c = shade((96, 100, 114), noise(x, y, 8))
            if y in (0, 15) or x in (0, 15):
                c = shade(c, 0.6)
            if 6 <= y <= 9:
                c = (222, 160, 50) if (x + y) // 3 % 2 else (30, 30, 36)
            if x in (7, 8) and not 6 <= y <= 9:
                c = shade((40, 41, 50), 1.0)
            for i in range(dents):
                r = math.hypot(x - (4 + 7 * i), y - (4 + 7 * i))
                c = shade(c, 0.45) if r < 2 else shade(c, 1.35) if r < 3 else c
            return c
        return pixel

    def laser(x, y):
        return (255, 90, 80, 255) if y % 5 == 2 else (255, 30, 24, 120) if y % 5 in (1, 3) else (255, 20, 20, 16)

    def display(x, y):
        if 1 <= x <= 14 and 1 <= y <= 12:
            wave = 7 - int(3.2 * math.sin(x * 0.9))
            return mix(VIOLET, (255, 255, 255), 0.5) if y == wave else (92, 48, 128) if x % 4 == 1 or y % 4 == 1 else (30, 16, 44)
        return mix(VIOLET, (255, 255, 255), 0.4) if y == 14 and x in (11, 13) else dark(x, y)

    def switch(on):
        def pixel(x, y):
            if 4 <= x <= 11 and 2 <= y <= 13:
                if 6 <= x <= 9 and (3 <= y <= 6 if on else 9 <= y <= 12):
                    return (255, 70, 56) if on else (92, 220, 150)
                return (24, 24, 30)
            return dark(x, y)
        return pixel

    def red(x, y):
        r = max(abs(x - 7.5), abs(y - 7.5))
        return plate(x, y) if r > 5 else BLACK if r > 4 else mix((255, 44, 30), (255, 255, 255), 0.5 - r * 0.1)

    def badge(x, y):
        if 3 <= x <= 12 and 2 <= y <= 14:
            if x in (3, 12) or y in (2, 14):
                return (40, 41, 50, 255)
            if y in (3, 4):
                return (74, 132, 118, 255)
            if 5 <= x <= 7 and 6 <= y <= 9:
                return (*mix(VIOLET, (255, 255, 255), 0.35), 255)
            return (92, 98, 110, 255) if y in (11, 13) and x < 11 or 9 <= x <= 10 and y in (6, 8) else (206, 198, 182, 255)
        return (150, 92, 60, 255) if y < 2 and x in (6, 9) or y == 0 and 6 <= x <= 9 else (0, 0, 0, 0)

    def solid(c):
        return (0, 0, 0, 0) if c is None else c if len(c) == 4 else (*c, 255)

    for name, pixel in {"dark_plating": dark, "beam": beam, "beam_top": beam_top, "panel": panel, "grate": grate, "shutter": shutter, "pipe": pipe, "cable": cable, "glass": glass, "crate": crate, "door": door(0), "door_dented_1": door(1), "door_dented_2": door(2), "laser": laser, "screen": display, "switch": switch(True), "switch_off": switch(False), "lamp_alarm": red}.items():
        save(f"block/acheron_{name}.png", 16, 16, lambda x, y: solid(pixel(x, y)))
    save("item/acheron_badge.png", 16, 16, badge)
    for name, pixel in {"acheron_plating": plate, "acheron_lamp": lamp, "acheron_console": screen, "acheron_valve": valve(False), "acheron_valve_open": valve(True)}.items():
        save(f"block/{name}.png", 16, 16, lambda x, y: (*pixel(x, y), 255))


if __name__ == "__main__":
    blocks()
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text("""package com.starksolution.client.render.acheron;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written by tools/gen_acheron.py together with the textures: change it there. */
public final class AcheronLayers {
    private AcheronLayers() {
    }

""" + "\n\n".join(map(model, MODELS)) + "\n}\n", encoding="utf8", newline="\n")
