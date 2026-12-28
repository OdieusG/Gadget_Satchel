#!/usr/bin/env python3
"""Writes the crafting recipes in both data-pack formats:
src/recipes/legacy  (Minecraft 1.21.1: ingredients as {"item": ...})
src/recipes/modern  (Minecraft 1.21.2 and later: ingredients as plain ids)
Each result is the base item with a "recipe" marker in our custom data; the mod swaps it for
the real item (and refuses it when that item or its recipe is turned off in the config).
Run again after changing a recipe: python3 tools/make_recipes.py
"""
import json
import os
import shutil

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "recipes")
NS = "gadgetsatchel"
COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]


def result(base, marker):
    return {"id": base, "count": 1,
            "components": {"minecraft:custom_data": {NS: {"recipe": marker}}}}


def ingredient(value, legacy):
    if legacy:
        return {"tag": value[1:]} if value.startswith("#") else {"item": value}
    return value


def shaped(pattern, key, base, marker):
    return lambda legacy: {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": pattern,
        "key": {k: ingredient(v, legacy) for k, v in key.items()},
        "result": result(base, marker),
    }


def shapeless(ingredients, base, marker):
    return lambda legacy: {
        "type": "minecraft:crafting_shapeless",
        "category": "equipment",
        "ingredients": [ingredient(v, legacy) for v in ingredients],
        "result": result(base, marker),
    }


RECIPES = {
    "parachute": shaped(["MSM", "SLS", "MSM"],
                        {"M": "minecraft:phantom_membrane", "S": "minecraft:string", "L": "minecraft:leather"},
                        "minecraft:paper", "parachute"),
    # Placeholder recipe until G picks one (admins can turn it off or replace it with a data pack).
    "ore_detector": shaped([" T ", "ICI", "IRI"],
                           {"T": "minecraft:redstone_torch", "I": "minecraft:iron_ingot",
                            "C": "minecraft:compass", "R": "minecraft:redstone"},
                           "minecraft:firework_star", "ore_detector"),
    "ore_detector_refill_block": shapeless(["minecraft:firework_star", "minecraft:redstone_block"],
                                           "minecraft:firework_star", "ore_detector_refill"),
    "grappling_hook": shaped(["  I", "STI", "LSI"],
                             {"I": "minecraft:iron_ingot", "S": "minecraft:string",
                              "T": "minecraft:tripwire_hook", "L": "minecraft:lead"},
                             "minecraft:carrot_on_a_stick", "grappling_hook"),
}
for dust in range(1, 9):
    RECIPES["ore_detector_refill_dust_%d" % dust] = shapeless(
        ["minecraft:firework_star"] + ["minecraft:redstone"] * dust, "minecraft:firework_star", "ore_detector_refill")
for color in COLORS:
    RECIPES["sleeping_bag_" + color] = shaped(["WWW", "LLL"],
                                              {"W": "minecraft:%s_wool" % color, "L": "minecraft:leather"},
                                              "minecraft:paper", "sleeping_bag_" + color)


def main():
    for legacy, folder in ((True, "legacy"), (False, "modern")):
        directory = os.path.join(ROOT, folder, "data", NS, "recipe")
        if os.path.isdir(directory):
            shutil.rmtree(directory)
        os.makedirs(directory)
        for name, make in RECIPES.items():
            with open(os.path.join(directory, name + ".json"), "w", newline="\n") as handle:
                json.dump(make(legacy), handle, indent=2)
                handle.write("\n")


if __name__ == "__main__":
    main()
