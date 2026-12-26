"""Blocks, trophies, recipes and chests that came with the islands and the station: pictures, models, states, loot.

Usage: python gen_islands.py   (from tools/).
"""
import json, math, pathlib, random
from gen_acheron import BLACK, COPPER, MODELS, VIOLET, glow, paint, pack
from png import mix, save

RES = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS, DATA = RES / "assets/starkarmory", RES / "data/starkarmory"
MOD = "starkarmory:"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf8", newline="\n")


def noise(x, y, seed, amount=0.14):
    return 1 + amount * (random.Random(x * 31 + y * 977 + seed * 7919).random() - 0.5)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


# Pictures

def engine(lit):
    def pixel(x, y):
        r = max(abs(x - 7.5), abs(y - 7.5))
        if r > 6.6:
            return shade((62, 66, 78), noise(x, y, 11) * (0.7 if r > 7 else 1.1))
        ring = math.hypot(x - 7.5, y - 7.5)
        if not lit:
            return shade((34, 32, 40), noise(x, y, 12) * (1.4 if 4 < ring < 5 else 0.9))
        return mix((255, 250, 255), (150, 84, 255), min(1, ring / 7.5))
    return pixel


def engine_side(x, y):
    c = shade((58, 62, 74), noise(x, y, 13) * (1.25 if y == 0 else 0.6 if y in (7, 15) else 1))
    if y > 9 and x % 4 == 1:
        return mix(VIOLET, (255, 255, 255), 0.2) if y < 15 else c
    return COPPER if y in (3, 4) else c


def membrane(x, y):
    frame, v = divmod(y, 16)
    wave = math.sin((x + frame * 4) * math.pi / 8) * 2 + v
    line = (wave + frame * 4) % 8 < 1.2
    edge = x in (0, 15)
    return (150, 226, 255, 170) if line else (92, 170, 255, 110 if edge else 74)


def vault(sealed):
    def pixel(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        c = shade((66, 70, 84), noise(x, y, 14))
        if edge == 0:
            return shade(c, 0.45)
        if edge == 1:
            return shade(c, 1.35 if x == 1 or y == 1 else 0.8)
        if (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
            return (150, 156, 172)
        if abs(x - y) < 1.5 or abs(x + y - 15) < 1.5:
            return shade((84, 90, 106), noise(x, y, 15))
        return shade(c, 0.85)

    def lit(x, y):
        r = math.hypot(x - 7.5, y - 7.5)
        if r < 2.2:
            return mix((255, 60, 48), (255, 255, 255), 0.35 - r * 0.1) if sealed else (30, 32, 40)
        return BLACK if r < 3.2 else pixel(x, y)
    return lit


def vault_door(sealed):
    def pixel(x, y):
        c = shade((104, 110, 128), noise(x, y, 16))
        if x in (0, 15) or y in (0, 15):
            return shade(c, 0.5)
        r = math.hypot(x - 7.5, y - 7.5)
        if r < 1.6:
            return mix((255, 60, 48), (255, 255, 255), 0.3) if sealed else mix((92, 220, 150), (255, 255, 255), 0.3)
        if 4.4 < r < 5.8 or r < 5 and (abs(x - 7.5) < 1 or abs(y - 7.5) < 1):
            return shade(COPPER, noise(x, y, 17) * 1.1)
        return shade(c, 0.8) if y % 5 == 0 else c
    return pixel


for name, pixel in {"engine": engine(True), "engine_off": engine(False), "engine_side": engine_side, "vault": vault(True), "vault_open": vault(False), "vault_door": vault_door(True), "vault_door_open": vault_door(False)}.items():
    save(f"block/acheron_{name}.png", 16, 16, lambda x, y: (*pixel(x, y), 255))
save("block/acheron_membrane.png", 16, 64, membrane)
write(ASSETS / "textures/block/acheron_membrane.png.mcmeta", {"animation": {"frametime": 5, "interpolate": True}})


# Models and states

def block(name):
    return f"{MOD}block/{name}"


def item(name, parent=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": block(parent or name)})


def model(name, data):
    write(ASSETS / f"models/block/{name}.json", data)


def state(name, variants):
    write(ASSETS / f"blockstates/{name}.json", {"variants": variants})


for off in ("", "_off"):
    model("acheron_engine" + off, {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": block("acheron_dark_plating"), "bottom": block("acheron_engine" + off), "side": block("acheron_engine_side")}})
state("acheron_engine", {"lit=true": {"model": block("acheron_engine")}, "lit=false": {"model": block("acheron_engine_off")}})
item("acheron_engine")

for open_ in ("", "_open"):
    model("acheron_vault" + open_, {"parent": "minecraft:block/cube_all", "textures": {"all": block("acheron_vault" + open_)}})
state("acheron_vault", {"sealed=true": {"model": block("acheron_vault")}, "sealed=false": {"model": block("acheron_vault_open")}})
item("acheron_vault", "acheron_vault_open")


def slab(low, high, near, far, face, edge, both=True):
    """A plate across the block, along x."""
    faces = {"north": {"uv": [0, 0, 16, 16], "texture": face}, "south": {"uv": [0, 0, 16, 16], "texture": face}}
    if both:
        faces["up"] = {"uv": [0, near, 16, far], "texture": edge}
        faces["down"] = {"uv": [0, near, 16, far], "texture": edge}
        faces["east"] = faces["west"] = {"uv": [near, 16 - high, far, 16 - low], "texture": edge}
    return {"from": [0, low, near], "to": [16, high, far], "faces": faces}


model("acheron_membrane", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "ambientocclusion": False, "textures": {"face": block("acheron_membrane"), "particle": block("acheron_membrane")}, "elements": [slab(0, 16, 7, 9, "#face", "#face", False)]})
state("acheron_membrane", {"axis=x": {"model": block("acheron_membrane")}, "axis=z": {"model": block("acheron_membrane"), "y": 90}})
item("acheron_membrane")
for kind, picture in (("", "acheron_vault_door"), ("_unsealed", "acheron_vault_door_open")):
    model("acheron_vault_door" + kind, {"parent": "minecraft:block/block", "textures": {"face": block(picture), "edge": block("acheron_dark_plating"), "particle": block(picture)}, "elements": [slab(0, 16, 3, 13, "#face", "#edge")]})
model("acheron_vault_door_open", {"parent": "minecraft:block/block", "textures": {"edge": block("acheron_dark_plating"), "particle": block("acheron_dark_plating")}, "elements": [slab(0, 1, 3, 13, "#edge", "#edge")]})
variants = {}
for axis in "xz":
    for open_ in ("true", "false"):
        for sealed in ("true", "false"):
            name = "acheron_vault_door" + ("_open" if open_ == "true" else "" if sealed == "true" else "_unsealed")
            variants[f"axis={axis},open={open_},sealed={sealed}"] = {"model": block(name), **({"y": 90} if axis == "z" else {})}
state("acheron_vault_door", variants)
item("acheron_vault_door", "acheron_vault_door_unsealed")


# Trophies: the head of each boss as it is on its shoulders, on a stand

def trophy(name):
    light, parts = MODELS[name]
    boxes = parts["head"][1]
    size = 64
    spots, used = pack(boxes, size)
    assert used <= size, (name, used)
    skin, shine, elements, lights = {}, {}, [], []
    low = [min(box[i] for box in boxes) for i in range(3)]
    high = [max(box[i] + box[i + 3] for box in boxes) for i in range(3)]
    scale = min(1.0, 11 / max(high[i] - low[i] for i in range(3)))
    middle = [(low[i] + high[i]) / 2 for i in range(3)]
    for i, (x, y, z, w, h, d, material, decor) in enumerate(boxes):
        u0, v0 = spots[i]
        faces, bright = {}, {}
        for face, side, (fu, fv, fw, fh) in (
            ("top", "up", (d, 0, w, d)), ("bottom", "down", (d + w, 0, w, d)), ("right", "west", (0, d, d, h)),
            ("front", "north", (d, d, w, h)), ("left", "east", (d + w, d, d, h)), ("back", "south", (2 * d + w, d, w, h))
        ):
            kind = decor.get(face)
            for v in range(fh):
                for u in range(fw):
                    at, g = (u0 + fu + u, v0 + fv + v), glow(kind, u, v, fw, fh)
                    skin[at] = (*mix(paint(material, face, kind, u, v, fw, fh, i), light, g * 0.85), 255)
                    if g:
                        shine[at] = (*(c for c in mix(light, (255, 255, 255), 0.35 * g)), 255)
            uv = [round((u0 + fu + side_) * 16 / size, 4) for side_ in (0, fw)]
            vv = [round((v0 + fv + side_) * 16 / size, 4) for side_ in (0, fh)]
            faces[side] = {"uv": [uv[0], vv[0], uv[1], vv[1]], "texture": "#skin"}
            if kind and any(glow(kind, u, v, fw, fh) for u in range(fw) for v in range(fh)):
                bright[side] = {**faces[side], "texture": "#glow"}

        def corner(px, py, pz, more):
            return [round(8 + (px - middle[0]) * scale + more, 3), round(4 + (high[1] - py) * scale + more, 3), round(8 + (pz - middle[2]) * scale + more, 3)]

        elements.append({"from": corner(x, y + h, z, 0), "to": corner(x + w, y, z + d, 0), "faces": faces})
        if bright:
            lights.append({"from": corner(x, y + h, z, -0.02), "to": corner(x + w, y, z + d, 0.02), "forge_data": {"block_light": 15, "sky_light": 15}, "faces": bright})
    save(f"block/trophy_{name}.png", size, size, lambda x, y: skin.get((x, y), (0, 0, 0, 0)))
    save(f"block/trophy_{name}_glow.png", size, size, lambda x, y: shine.get((x, y), (0, 0, 0, 0)))

    def stand(a, b, texture):
        sides = {"up": [a[0], a[2], b[0], b[2]], "down": [a[0], a[2], b[0], b[2]]}
        for side in ("north", "south"):
            sides[side] = [a[0], 16 - b[1], b[0], 16 - a[1]]
        for side in ("east", "west"):
            sides[side] = [a[2], 16 - b[1], b[2], 16 - a[1]]
        return {"from": a, "to": b, "faces": {side: {"uv": uv, "texture": texture} for side, uv in sides.items()}}

    model(f"trophy_{name}", {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
        "textures": {"skin": block(f"trophy_{name}"), "glow": block(f"trophy_{name}_glow"), "stand": block("acheron_dark_plating"), "plate": "minecraft:block/cut_copper", "particle": block("acheron_dark_plating")},
        "elements": [stand([2, 0, 2], [14, 2, 14], "#stand"), stand([5, 2, 5], [11, 4, 11], "#stand"), stand([5, 0.5, 1.6], [11, 1.5, 2], "#plate")] + elements + lights,
    })
    state(f"trophy_{name}", {f"facing={side}": {"model": block(f"trophy_{name}"), **({"y": turn} if turn else {})} for side, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270))})
    item(f"trophy_{name}")


BOSSES = ("smelter", "castellan", "flock", "auditor")
for boss in BOSSES:
    trophy(boss)


# Loot

def drop(name):
    write(DATA / f"loot_tables/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:survives_explosion"}], "entries": [{"type": "minecraft:item", "name": MOD + name}], "rolls": 1.0}],
        "random_sequence": f"{MOD}blocks/{name}",
    })


NEW = ["acheron_engine", "acheron_membrane", "acheron_vault", "acheron_vault_door"] + [f"trophy_{boss}" for boss in BOSSES]
for name in NEW:
    drop(name)
for tag, names in (("mineable/pickaxe", NEW), ("needs_diamond_tool", ["acheron_vault", "acheron_vault_door"])):
    path = RES / f"data/minecraft/tags/blocks/{tag}.json"
    data = json.loads(path.read_text(encoding="utf8")) if path.exists() else {"values": []}
    data["values"] += [MOD + name for name in names if MOD + name not in data["values"]]
    write(path, data)
for boss in BOSSES:
    path = DATA / f"loot_tables/entities/acheron_{boss}.json"
    data = json.loads(path.read_text(encoding="utf8"))
    data["pools"] = [pool for pool in data["pools"] if not any("trophy" in entry.get("name", "") for entry in pool["entries"])]
    data["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}trophy_{boss}"}]})
    write(path, data)

S, M = MOD, "minecraft:"
CHESTS = {
    "room_dormitory": (3, 6, [(M + "leather", 6, 1, 4), (M + "string", 6, 2, 6), (M + "white_wool", 5, 1, 4), (M + "book", 5, 1, 3), (M + "clock", 3, 1, 1), (M + "emerald", 3, 1, 3), (M + "experience_bottle", 3, 1, 4), (M + "saddle", 1, 1, 1)]),
    "room_armoury": (3, 6, [(S + "repulsor_node", 6, 1, 2), (M + "arrow", 6, 8, 24), (M + "gunpowder", 6, 2, 8), (S + "titanium_ingot", 5, 2, 6), (M + "iron_ingot", 5, 3, 8), (M + "shield", 2, 1, 1), (M + "crossbow", 2, 1, 1), (S + "acheron_badge", 1, 1, 1)]),
    "room_radio": (3, 5, [(S + "hud_chip", 7, 1, 3), (M + "redstone", 7, 4, 12), (M + "copper_ingot", 6, 4, 12), (M + "ender_pearl", 3, 1, 3), (M + "compass", 3, 1, 1), (M + "spyglass", 2, 1, 1), (M + "recovery_compass", 1, 1, 1)]),
    "room_storage": (4, 7, [(M + "iron_ingot", 7, 4, 12), (M + "copper_ingot", 7, 6, 16), (M + "coal", 6, 6, 16), (S + "raw_titanium", 6, 3, 9), (M + "lapis_lazuli", 4, 4, 10), (M + "iron_block", 1, 1, 2), (M + "tnt", 2, 1, 3)]),
    "room_office": (3, 5, [(M + "paper", 6, 4, 12), (M + "book", 6, 2, 5), (M + "gold_ingot", 5, 2, 6), (M + "emerald", 5, 2, 6), (M + "name_tag", 3, 1, 1), (M + "map", 3, 1, 2), (S + "acheron_badge", 3, 1, 1)]),
    "room_workshop": (3, 6, [(S + "servo_motor", 6, 1, 3), (S + "alloy_plate", 5, 1, 3), (S + "thruster", 4, 1, 2), (M + "iron_ingot", 6, 3, 9), (M + "redstone", 6, 4, 10), (M + "blaze_powder", 3, 1, 4), (M + "diamond", 1, 1, 2)]),
    "room_mess": (4, 7, [(M + "cooked_beef", 7, 2, 6), (M + "bread", 7, 3, 8), (M + "baked_potato", 6, 3, 8), (M + "golden_carrot", 4, 2, 6), (M + "honey_bottle", 3, 1, 2), (M + "golden_apple", 2, 1, 1), (M + "cake", 1, 1, 1)]),
    "room_laboratory": (3, 6, [(M + "amethyst_shard", 6, 2, 8), (M + "glowstone_dust", 6, 4, 12), (S + "nanites", 4, 1, 3), (S + "palladium_ingot", 4, 1, 3), (M + "blaze_powder", 4, 2, 5), (M + "experience_bottle", 4, 2, 6), (S + "arc_reactor_core", 1, 1, 1)]),
    "vault": (4, 6, [(M + "diamond", 6, 2, 6), (S + "nanites", 6, 3, 8), (S + "gold_titanium_alloy", 6, 4, 10), (S + "palladium_ingot", 6, 4, 9), (S + "arc_reactor_core", 4, 1, 2), (M + "netherite_scrap", 2, 1, 2), (S + "new_element", 2, 1, 1), (M + "enchanted_golden_apple", 1, 1, 1)]),
    "station": (4, 7, [(M + "prismarine_crystals", 7, 3, 9), (M + "nautilus_shell", 5, 1, 3), (S + "titanium_ingot", 6, 3, 8), (S + "hud_chip", 5, 1, 2), (S + "thruster", 4, 1, 2), (M + "gold_ingot", 5, 3, 8), (M + "diamond", 3, 1, 3), (M + "heart_of_the_sea", 1, 1, 1)]),
}
for name, (least, most, things) in CHESTS.items():
    write(DATA / f"loot_tables/chests/acheron_{name}.json", {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": least, "max": most}, "entries": [
        {"type": "minecraft:item", "name": thing, "weight": weight, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]} for thing, weight, low, high in things
    ]}]})


# Recipes

def ingredient(name):
    return {"tag": name[1:]} if name.startswith("#") else {"item": name if ":" in name else MOD + name}


def learn(name, key):
    write(DATA / f"advancements/recipes/building_blocks/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_it": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"tag": key[1:]} if key.startswith("#") else {"items": [key if ":" in key else MOD + key]}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": MOD + name}},
        },
        "requirements": [["has_it", "has_the_recipe"]],
        "rewards": {"recipes": [MOD + name]},
    })


def shaped(name, count, pattern, key, by="acheron_plating"):
    write(DATA / f"recipes/{name}.json", {"type": "minecraft:crafting_shaped", "category": "building", "key": {k: ingredient(v) for k, v in key.items()}, "pattern": pattern, "result": {"count": count, "item": MOD + name}, "show_notification": True})
    learn(name, by)


def cut(name, count, of):
    full = f"{name}_from_stonecutting"
    write(DATA / f"recipes/{full}.json", {"type": "minecraft:stonecutting", "count": count, "ingredient": ingredient(of), "result": MOD + name})
    learn(full, of)


P, DARK, IRON, PANE, DUST, SHARD, GLOW = "acheron_plating", "acheron_dark_plating", "#forge:ingots/iron", "#forge:glass_panes", "#forge:dusts/redstone", "minecraft:amethyst_shard", "#forge:dusts/glowstone"
shaped(P, 16, ["DID", "I I", "DID"], {"D": "minecraft:cobbled_deepslate", "I": IRON}, "minecraft:cobbled_deepslate")
shaped(DARK, 8, ["PPP", "PBP", "PPP"], {"P": P, "B": "#forge:dyes/black"})
for full, short in ((P, "acheron_plating"), (DARK, "acheron_dark")):
    shaped(short + "_stairs", 4, ["P  ", "PP ", "PPP"], {"P": full}, full)
    shaped(short + "_slab", 6, ["PPP"], {"P": full}, full)
    cut(short + "_stairs", 1, full)
    cut(short + "_slab", 2, full)
shaped("acheron_beam", 2, ["P", "P"], {"P": P})
cut("acheron_beam", 1, P)
shaped("acheron_panel", 4, ["PGP", "PAP"], {"P": P, "G": GLOW, "A": SHARD})
shaped("acheron_lamp", 4, ["PGP", "GAG", "PGP"], {"P": P, "G": GLOW, "A": SHARD})
shaped("acheron_grate", 4, ["BB", "BB"], {"B": "minecraft:iron_bars"}, "minecraft:iron_bars")
shaped("acheron_shutter", 6, ["SSS", "SSS"], {"S": "acheron_plating_slab"})
shaped("acheron_pipe", 4, ["CPC"], {"C": "#forge:ingots/copper", "P": P})
shaped("acheron_cable", 6, ["CRC"], {"C": "#forge:ingots/copper", "R": DUST}, DUST)
shaped("acheron_glass", 8, ["GGG", "GAG", "GGG"], {"G": "#forge:glass/colorless", "A": SHARD}, SHARD)
shaped("acheron_crate", 4, ["WPW", "P P", "WPW"], {"W": "#minecraft:planks", "P": P})
shaped("acheron_screen", 2, ["GGG", "RAR", "PPP"], {"G": PANE, "R": DUST, "A": SHARD, "P": P})
shaped("acheron_door", 3, ["PP", "PP", "PP"], {"P": DARK})
shaped("acheron_laser", 4, ["PRP", "GAG", "PRP"], {"P": P, "R": DUST, "G": PANE, "A": SHARD})
shaped("acheron_switch", 1, ["L", "P"], {"L": "minecraft:lever", "P": P})
shaped("acheron_valve", 1, [" I ", "IPI", " I "], {"I": IRON, "P": "acheron_pipe"}, "acheron_pipe")
shaped("acheron_engine", 3, ["DBD", "BTB", "DDD"], {"D": DARK, "B": "minecraft:blaze_powder", "T": "thruster"}, DARK)
shaped("acheron_membrane", 6, ["CPC", "CAC", "CPC"], {"C": "minecraft:prismarine_crystals", "P": P, "A": SHARD}, "minecraft:prismarine_crystals")
shaped("acheron_vault", 4, ["ODO", "D D", "ODO"], {"O": "minecraft:obsidian", "D": DARK}, DARK)
shaped("acheron_vault_door", 3, ["VV", "VV", "VV"], {"V": "acheron_vault"}, "acheron_vault")

# The station in the world
write(DATA / "worldgen/structure/acheron_station.json", {"type": MOD + "acheron_base", "base": "station", "biomes": f"#{MOD}has_structure/acheron_station", "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin"})
write(DATA / "worldgen/structure_set/acheron_station.json", {"structures": [{"structure": MOD + "acheron_station", "weight": 1}], "placement": {"type": "minecraft:random_spread", "spacing": 36, "separation": 14, "salt": 531180627}})
write(DATA / "tags/worldgen/biome/has_structure/acheron_station.json", {"values": ["#minecraft:is_deep_ocean"]})
