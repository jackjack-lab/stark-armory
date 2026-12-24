"""Writes the crafting recipes added from version 0.5 on, each with the advancement that shows it in the recipe book."""
import json, pathlib

DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/starkarmory"
M, S, F = "minecraft:", "starkarmory:", "#forge:"


def ingredient(name):
    return {"tag": name[1:]} if name[0] == "#" else {"item": name}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf8", newline="\n")


def recipe(name, pattern, key, unlock, count=1, folder="misc", gives=None):
    rows = pattern.split("/")
    result = {"item": S + (gives or name), **({"count": count} if count > 1 else {})}
    write(DATA / f"recipes/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "key": {k: ingredient(v) for k, v in key.items()},
        "pattern": rows, "result": result, "show_notification": True})
    seen = {"tag": unlock[1:]} if unlock[0] == "#" else {"items": [unlock]}
    write(DATA / f"advancements/recipes/{folder}/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_part": {"conditions": {"items": [seen]}, "trigger": "minecraft:inventory_changed"},
            "has_the_recipe": {"conditions": {"recipe": S + name}, "trigger": "minecraft:recipe_unlocked"}},
        "requirements": [["has_part", "has_the_recipe"]], "rewards": {"recipes": [S + name]}, "sends_telemetry_event": False})


# Chest reactors: the third is made at the workbench, with the research on the new element.
recipe("chest_reactor_1", "TLT/GCG/TRT", {"T": F + "ingots/titanium", "L": M + "leather", "G": F + "glass", "C": S + "arc_reactor_core", "R": F + "dusts/redstone"}, S + "arc_reactor_core")
recipe("chest_reactor_2", "ADA/GCG/ANA", {"A": S + "gold_titanium_alloy", "D": F + "gems/diamond", "G": F + "glass", "C": S + "chest_reactor_1", "N": S + "repulsor_node"}, S + "chest_reactor_1")
recipe("chest_reactor_4", "NEN/WCW/NEN", {"N": S + "nanites", "E": S + "new_element", "W": F + "nether_stars", "C": S + "new_element_reactor"}, S + "new_element_reactor")
for kind, first, second, third in (
        ("capacity", F + "ingots/palladium", F + "gems/diamond", F + "ingots/netherite"),
        ("generation", S + "repulsor_node", M + "blaze_rod", S + "new_element"),
        ("efficiency", S + "hud_chip", S + "ai_core", S + "nanites")):
    recipe(f"reactor_{kind}_1", "TXT/XRX/TXT", {"T": F + "ingots/titanium", "X": first, "R": F + "storage_blocks/redstone"}, S + "chest_reactor_1")
    recipe(f"reactor_{kind}_2", "AXA/RUR/AXA", {"A": S + "gold_titanium_alloy", "X": second, "R": F + "storage_blocks/redstone", "U": S + f"reactor_{kind}_1"}, S + f"reactor_{kind}_1")
    recipe(f"reactor_{kind}_3", "PXP/SUS/PXP", {"P": S + "alloy_plate", "X": third, "S": M + "echo_shard", "U": S + f"reactor_{kind}_2"}, S + f"reactor_{kind}_2")
recipe("energy_repeater", "ENE/ T /TPT", {"E": F + "gems/amethyst", "N": S + "repulsor_node", "T": F + "ingots/titanium", "P": F + "ingots/palladium"}, S + "repulsor_node", folder="decorations")
recipe("prototype_bench", "PCP/TWT/T T", {"P": S + "alloy_plate", "C": S + "hud_chip", "T": F + "ingots/titanium", "W": M + "crafting_table"}, S + "hud_chip", folder="decorations")
recipe("crude_frame", "ICI/I L/PPP", {"I": F + "ingots/iron", "C": M + "chain", "L": M + "lever", "P": "#minecraft:planks"}, F + "ingots/iron", folder="decorations")
recipe("dressing_platform", "SPS/TBT/TRT", {"S": S + "servo_motor", "P": M + "piston", "T": F + "ingots/titanium", "B": F + "storage_blocks/titanium", "R": F + "storage_blocks/redstone"}, S + "servo_motor", folder="decorations")
recipe("dressing_platform_from_gantry", "TGT", {"T": F + "ingots/titanium", "G": S + "gantry"}, S + "gantry", folder="decorations", gives="dressing_platform")
recipe("carousel_module", "TST/THT/TRT", {"T": F + "ingots/titanium", "S": S + "servo_motor", "H": S + "hall_of_armor", "R": F + "storage_blocks/redstone"}, S + "hall_of_armor", count=6, folder="decorations")
recipe("carousel_post", "T/L/T", {"T": F + "ingots/titanium", "L": M + "glowstone_dust"}, S + "carousel_module", count=4, folder="decorations")
recipe("holo_table", "GGG/CAC/TRT", {"G": F + "glass", "C": S + "hud_chip", "A": S + "ai_core", "T": F + "storage_blocks/titanium", "R": F + "storage_blocks/redstone"}, S + "ai_core", folder="decorations")
