#!/usr/bin/env python3
"""Writes the crafting recipes in three data-pack formats:
src/recipes/legacy  (Minecraft 1.21.1: ingredients as {"item": ...}, custom model data as a number)
src/recipes/mid     (the 1.21.2-1.21.4 jars: plain ids, no custom model data, because 1.21.2-1.21.3
                     want a number and 1.21.4 wants a list, and one data file can't be both)
src/recipes/modern  (Minecraft 1.21.5 and later: plain ids, custom model data as a list)
Each result is the base item with a "recipe" marker in our custom data, plus the item's name and,
where the format allows, its model number, so the recipe book shows it properly. The mod swaps it
for the real item (and refuses it when that item or its recipe is turned off in the config).
Run again after changing a recipe: python3 tools/make_recipes.py
"""
import json
import os
import shutil

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "recipes")
NS = "gadgetsatchel"
COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]


MODEL_BASE = 4810000  # GadgetKind.MODEL_BASE


def result(base, marker, name, model, fmt):
    components = {"minecraft:custom_data": {NS: {"recipe": marker}}}
    if name:
        # Up to 1.21.4 a text component in an item component is a JSON string; from 1.21.5 it's an object.
        text = {"text": name}
        components["minecraft:item_name"] = text if fmt == "modern" else json.dumps(text)
    if model:
        if fmt == "legacy":
            components["minecraft:custom_model_data"] = model
        elif fmt == "modern":
            components["minecraft:custom_model_data"] = {"floats": [float(model)]}
    return {"id": base, "count": 1, "components": components}


def ingredient(value, legacy):
    if legacy:
        return {"tag": value[1:]} if value.startswith("#") else {"item": value}
    return value


def shaped(pattern, key, base, marker, name=None, model=None):
    return lambda fmt: {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": pattern,
        "key": {k: ingredient(v, fmt == "legacy") for k, v in key.items()},
        "result": result(base, marker, name, model, fmt),
    }


def shapeless(ingredients, base, marker, name=None, model=None):
    return lambda fmt: {
        "type": "minecraft:crafting_shapeless",
        "category": "equipment",
        "ingredients": [ingredient(v, fmt == "legacy") for v in ingredients],
        "result": result(base, marker, name, model, fmt),
    }


RECIPES = {
    "parachute": shaped(["MSM", "SLS", "MSM"],
                        {"M": "minecraft:phantom_membrane", "S": "minecraft:string", "L": "minecraft:leather"},
                        "minecraft:paper", "parachute", "Parachute", MODEL_BASE + 1),
    "ore_detector": shaped([" T ", "ICI", "IRI"],
                           {"T": "minecraft:redstone_torch", "I": "minecraft:iron_ingot",
                            "C": "minecraft:compass", "R": "minecraft:redstone"},
                           "minecraft:firework_star", "ore_detector", "Ore Detector", MODEL_BASE + 2),
    "ore_detector_refill_block": shapeless(["minecraft:firework_star", "minecraft:redstone_block"],
                                           "minecraft:firework_star", "ore_detector_refill"),
    "grappling_hook": shaped(["  I", "STI", "LSI"],
                             {"I": "minecraft:iron_ingot", "S": "minecraft:string",
                              "T": "minecraft:tripwire_hook", "L": "minecraft:lead"},
                             "minecraft:carrot_on_a_stick", "grappling_hook", "Grappling Hook", MODEL_BASE + 3),
    "jetpack": shaped(["IRI", "IHI", "B B"],
                      {"I": "minecraft:iron_ingot", "R": "minecraft:redstone_block",
                       "H": "minecraft:hopper", "B": "minecraft:blaze_rod"},
                      "minecraft:paper", "jetpack", "Jetpack", MODEL_BASE + 5),
    "fuel_cell": shapeless(["minecraft:glass_bottle", "minecraft:ghast_tear"] + ["minecraft:blaze_powder"] * 4,
                           "minecraft:paper", "fuel_cell", "Jetpack Fuel Cell", MODEL_BASE + 6),
    "nether_compass": shaped(["QPQ", "BCB", "QBQ"],
                             {"Q": "minecraft:quartz", "P": "minecraft:ender_pearl",
                              "B": "minecraft:blaze_powder", "C": "minecraft:compass"},
                             "minecraft:compass", "nether_compass", "Nether Compass", MODEL_BASE + 7),
    "fireball_deflector": shaped(["MMM", "MBM", "MMM"], {"M": "minecraft:magma_cream", "B": "minecraft:blaze_rod"},
                                 "minecraft:paper", "fireball_deflector", "Fireball Deflector", MODEL_BASE + 8),
    "pet_containment_unit": shaped(["IGI", "GPG", "IGI"],
                                   {"I": "minecraft:iron_ingot", "G": "minecraft:glass", "P": "minecraft:ender_pearl"},
                                   "minecraft:paper", "pet_containment_unit", "Pet Containment Unit", MODEL_BASE + 9),
    "creature_catcher": shaped(["OGO", "GEG", "OGO"],
                               {"O": "minecraft:gold_ingot", "G": "minecraft:glass", "E": "minecraft:ender_eye"},
                               "minecraft:paper", "creature_catcher", "Creature Catcher", MODEL_BASE + 47),
}
for dust in range(1, 9):
    RECIPES["ore_detector_refill_dust_%d" % dust] = shapeless(
        ["minecraft:firework_star"] + ["minecraft:redstone"] * dust, "minecraft:firework_star", "ore_detector_refill")
for index, color in enumerate(COLORS):
    label = " ".join(part.capitalize() for part in color.split("_")) + " Sleeping Bag"
    RECIPES["sleeping_bag_" + color] = shaped(["WWW", "LLL"],
                                              {"W": "minecraft:%s_wool" % color, "L": "minecraft:leather"},
                                              "minecraft:paper", "sleeping_bag_" + color, label, MODEL_BASE + 10 + index)


def main():
    for folder in ("legacy", "mid", "modern"):
        directory = os.path.join(ROOT, folder, "data", NS, "recipe")
        if os.path.isdir(directory):
            shutil.rmtree(directory)
        os.makedirs(directory)
        for name, make in RECIPES.items():
            with open(os.path.join(directory, name + ".json"), "w", newline="\n") as handle:
                json.dump(make(folder), handle, indent=2)
                handle.write("\n")


if __name__ == "__main__":
    main()
