#!/usr/bin/env python3
"""Writes the item resource pack into /pack: textures (original pixel art), models and the
item definitions for every Minecraft version from 1.21.1 up.

Items are vanilla items with a custom_model_data number. Minecraft 1.21.1 to 1.21.3 pick the
model with "overrides" in models/item/<base>.json; 1.21.4 and later use items/<base>.json.
Run it again after changing art or adding an item: python3 tools/make_pack.py
"""
import json
import os
import shutil
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "pack")
NS = "gadgetsatchel"
CMD_BASE = 4810000
COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
# Wool colours, used to colour the sleeping bags.
WOOL = {"white": (233, 236, 236), "orange": (240, 118, 19), "magenta": (189, 68, 179),
        "light_blue": (58, 175, 217), "yellow": (248, 197, 39), "lime": (112, 185, 25),
        "pink": (237, 141, 172), "gray": (62, 68, 71), "light_gray": (142, 142, 134),
        "cyan": (21, 137, 145), "purple": (121, 42, 172), "blue": (53, 57, 157),
        "brown": (114, 71, 40), "green": (84, 109, 27), "red": (160, 39, 34), "black": (20, 21, 25)}

# The numbers must match GadgetItem in core.
ITEMS = [  # (cmd offset, base item, model name)
    (1, "paper", "parachute"),
    (2, "firework_star", "ore_detector"),
    (3, "carrot_on_a_stick", "grappling_hook"),
    (4, "carrot_on_a_stick", "grappling_hook_blade"),
    (5, "paper", "jetpack"),
    (6, "paper", "fuel_cell"),
]
for index, color in enumerate(COLORS):
    ITEMS.append((10 + index, "paper", "sleeping_bag_" + color))
    ITEMS.append((30 + index, "paper", "sleeping_bag_placed_" + color))

# Vanilla models of the base items, so items without our number look normal.
VANILLA_MODELS = {
    "paper": {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/paper"}},
    "firework_star": {"parent": "minecraft:item/generated",
                      "textures": {"layer0": "minecraft:item/firework_star",
                                   "layer1": "minecraft:item/firework_star_overlay"}},
    "carrot_on_a_stick": {"parent": "minecraft:item/handheld_rod",
                          "textures": {"layer0": "minecraft:item/carrot_on_a_stick"}},
}
# How 1.21.4+ colours each base item (only the firework star is tinted).
FIREWORK_TINTS = [{"type": "minecraft:constant", "value": -1},
                  {"type": "minecraft:firework", "default": -7697782}]
VANILLA_TINTS = {"firework_star": FIREWORK_TINTS}


def write_json(path, data):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", newline="\n") as handle:
        json.dump(data, handle, indent=2)
        handle.write("\n")


def save(image, name):
    full = os.path.join(ROOT, "assets", NS, "textures", "item", name + ".png")
    os.makedirs(os.path.dirname(full), exist_ok=True)
    image.save(full, optimize=True)


def canvas(width=16, height=16):
    return Image.new("RGBA", (width, height), (0, 0, 0, 0))


def draw(image, rows, palette, x0=0, y0=0):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and ch != " ":
                image.putpixel((x0 + x, y0 + y), palette[ch] + ((255,) if len(palette[ch]) == 3 else ()))


def shade(color, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in color[:3])


# ---------- art ----------

def parachute():
    # A packed parachute: a canvas pack with a red-and-white canopy peeking out and a ripcord.
    rows = [
        "................",
        "....rwrwrwr.....",
        "...rwrwrwrwr....",
        "..kkkkkkkkkkk...",
        "..kgggggggggk...",
        "..kgGGGGGGGgk...",
        "..kgGsssssGgk...",
        "..kgGs...sGgkyy.",
        "..kgGs...sGgk.y.",
        "..kgGsssssGgk.y.",
        "..kgGGGGGGGgk.O.",
        "..kgggggggggk...",
        "..kGkkkkkkkGk...",
        "..kGk.....kGk...",
        "..kkk.....kkk...",
        "................",
    ]
    palette = {"r": (196, 40, 40), "w": (236, 236, 230), "k": (52, 46, 30), "g": (110, 112, 62),
               "G": (90, 92, 50), "s": (160, 130, 80), "y": (220, 200, 120), "O": (230, 120, 30)}
    image = canvas()
    draw(image, rows, palette)
    save(image, "parachute")


def ore_detector():
    # A handheld scanner with an antenna; layer 1 is the light, tinted with the ore's colour.
    body = [
        "..........a.....",
        "..........a.....",
        "..........a.....",
        "....kkkkkkakk...",
        "...kmmmmmmmmmk..",
        "...km.......mk..",
        "...km.......mk..",
        "...kmmmmmmmmmk..",
        "...kmssssssmmk..",
        "...kmsdddddsmk..",
        "...kmsdddddsmk..",
        "...kmssssssmmk..",
        "...kmmbbmbbmmk..",
        "...kmmmmmmmmmk..",
        "....kkkkkkkkk...",
        "................",
    ]
    palette = {"a": (60, 60, 64), "k": (34, 34, 38), "m": (128, 132, 140), "s": (80, 84, 90),
               "d": (40, 90, 60), "b": (180, 60, 50)}
    image = canvas()
    draw(image, body, palette)
    save(image, "ore_detector")
    light = [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....wwwwwww....",
        ".....wWWWWWw....",
        "................",
    ]
    image = canvas()
    draw(image, light, {"w": (200, 200, 200), "W": (255, 255, 255)})
    save(image, "ore_detector_light")


def grappling_hook():
    # A coiled rope with a crescent blade on the end.
    rows = [
        "..........sS....",
        ".........sSS....",
        "........sSS.....",
        ".......sSSl.....",
        "........iil.....",
        ".........ril....",
        "..rrrr...r.l....",
        ".rRRRRr..r......",
        "rR.rr.Rr.r......",
        "rR.r.rRr.r......",
        "rR.rrRRr.r......",
        ".rRRRRrrr.......",
        "..rrrr..........",
        "................",
        "................",
        "................",
    ]
    palette = {"s": (150, 156, 166), "S": (214, 220, 228), "l": (70, 72, 80), "i": (110, 110, 118),
               "r": (120, 84, 44), "R": (168, 124, 70)}
    image = canvas()
    draw(image, rows, palette)
    save(image, "grappling_hook")
    blade = [
        "...........sS...",
        "..........sSS...",
        ".........sSS....",
        "........sSSl....",
        ".......sSSl.....",
        "........iil.....",
        ".........il.....",
        "........ri......",
        ".......r........",
        "......r.........",
        ".....r..........",
        "....r...........",
        "...r............",
        "................",
        "................",
        "................",
    ]
    image = canvas()
    draw(image, blade, palette)
    save(image, "grappling_hook_blade")


def sleeping_bags():
    # A rolled-up bag tied with two leather straps; the cloth is the wool colour.
    rolled = [
        "................",
        "................",
        "................",
        "...cccccccccc...",
        "..cCCCCCCCCCCc..",
        ".cCCLCCCCCLCCCc.",
        ".cCcLcCCCcLcCDc.",
        ".cCCLCCCCCLCCDc.",
        ".cCcLcCCCcLcCDc.",
        ".cCCLCCCCCLCDDc.",
        "..cDLDDDDDLDDc..",
        "...cLccccccLc...",
        "................",
        "................",
        "................",
        "................",
    ]
    for color in COLORS:
        wool = WOOL[color]
        palette = {"C": wool, "c": shade(wool, 0.62), "D": shade(wool, 0.8), "L": (96, 60, 30)}
        image = canvas()
        draw(image, rolled, palette)
        save(image, "sleeping_bag_" + color)
        # The laid-out bag: quilted cloth, used on the 3D model.
        top = canvas()
        for y in range(16):
            for x in range(16):
                quilt = (x % 4 == 0) or (y % 4 == 0)
                top.putpixel((x, y), shade(wool, 0.82 if quilt else 1.0) + (255,))
        save(top, "sleeping_bag_cloth_" + color)
    pillow = canvas()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            pillow.putpixel((x, y), (205, 205, 196, 255) if edge else (238, 238, 230, 255))
    save(pillow, "sleeping_bag_pillow")


def jetpack():
    # Two steel tanks on a leather harness, with flame-scorched nozzles at the bottom.
    rows = [
        "................",
        "...kkk....kkk...",
        "..kSSsk..kSSsk..",
        "..kSssk..kSssk..",
        "..kSssLLLLSssk..",
        "..kSssLbbLSssk..",
        "..kRRRLbbLRRRk..",
        "..kSssLLLLSssk..",
        "..kSssk..kSssk..",
        "..kSssk..kSssk..",
        "..kSssk..kSssk..",
        "...kgk....kgk...",
        "...kgk....kgk...",
        "...oOo....oOo...",
        "....y......y....",
        "................",
    ]
    palette = {"k": (40, 42, 48), "S": (220, 224, 230), "s": (150, 156, 166), "L": (110, 70, 36),
               "b": (200, 170, 70), "R": (170, 40, 36), "g": (80, 82, 88), "o": (230, 110, 30),
               "O": (255, 190, 60), "y": (255, 236, 140)}
    image = canvas()
    draw(image, rows, palette)
    save(image, "jetpack")


def fuel_cell():
    # A stoppered glass bottle of glowing orange fuel.
    rows = [
        "................",
        "......ccc.......",
        "......ccc.......",
        ".......w........",
        "......w.w.......",
        ".....w...w......",
        "....w.....w.....",
        "...wOOOOOOOw....",
        "...wOyyOOOOw....",
        "...wOyOOOooW....",
        "...wOOOOOooW....",
        "...wOOOOoooW....",
        "....wooooow.....",
        ".....WWWWW......",
        "................",
        "................",
    ]
    palette = {"c": (130, 90, 50), "w": (200, 220, 235), "W": (150, 170, 190), "O": (255, 150, 30),
               "o": (220, 90, 20), "y": (255, 230, 120)}
    image = canvas()
    draw(image, rows, palette)
    save(image, "fuel_cell")


def pack_icon():
    image = Image.new("RGBA", (64, 64), (40, 32, 24, 255))
    bag = [
        "....kkkkkk......",
        "...k......k.....",
        "...k......k.....",
        ".kkkkkkkkkkkkk..",
        "kbbbbbbbbbbbbbk.",
        "kbBBBBBBBBBBBbk.",
        "kbBBBByyBBBBBbk.",
        "kbBBBByyBBBBBbk.",
        "kbbbbbbbbbbbbbk.",
        "kbBBBBBBBBBBBbk.",
        "kbBBBBBBBBBBBbk.",
        "kbBBBBBBBBBBBbk.",
        "kbbbbbbbbbbbbbk.",
        ".kkkkkkkkkkkkk..",
        "................",
        "................",
    ]
    small = canvas()
    draw(small, bag, {"k": (40, 26, 14), "b": (120, 78, 40), "B": (152, 102, 56), "y": (226, 190, 80)})
    image.alpha_composite(small.resize((60, 60), Image.NEAREST), (3, 4))
    image.save(os.path.join(ROOT, "pack.png"), optimize=True)


# ---------- models ----------

def item_model(name, layers, parent="minecraft:item/generated"):
    textures = {"layer%d" % i: layer for i, layer in enumerate(layers)}
    write_json("assets/%s/models/item/%s.json" % (NS, name), {"parent": parent, "textures": textures})


def placed_bag_model(color):
    cloth = "%s:item/sleeping_bag_cloth_%s" % (NS, color)
    pillow = "%s:item/sleeping_bag_pillow" % NS

    def faces(texture):
        return {side: {"uv": [0, 0, 16, 16], "texture": "#" + texture}
                for side in ("north", "south", "east", "west", "up", "down")}
    # Drawn one block below the display entity, which floats one block over the bag's hitbox.
    model = {
        "textures": {"cloth": cloth, "pillow": pillow, "particle": cloth},
        "elements": [
            {"from": [1, -8, -8], "to": [15, -5.5, 24], "faces": faces("cloth")},
            {"from": [1.5, -5.5, -8], "to": [14.5, -4.5, 14], "faces": faces("cloth")},
            {"from": [2.5, -5.5, 16], "to": [13.5, -3.5, 23], "faces": faces("pillow")},
        ],
        "display": {"fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}},
    }
    write_json("assets/%s/models/item/sleeping_bag_placed_%s.json" % (NS, color), model)


def models():
    item_model("parachute", ["%s:item/parachute" % NS])
    item_model("ore_detector", ["%s:item/ore_detector" % NS, "%s:item/ore_detector_light" % NS])
    item_model("grappling_hook", ["%s:item/grappling_hook" % NS], "minecraft:item/handheld_rod")
    item_model("grappling_hook_blade", ["%s:item/grappling_hook_blade" % NS])
    item_model("jetpack", ["%s:item/jetpack" % NS])
    item_model("fuel_cell", ["%s:item/fuel_cell" % NS])
    for color in COLORS:
        item_model("sleeping_bag_" + color, ["%s:item/sleeping_bag_%s" % (NS, color)])
        placed_bag_model(color)


def base_item_definitions():
    by_base = {}
    for offset, base, name in ITEMS:
        by_base.setdefault(base, []).append((CMD_BASE + offset, name))
    for base, entries in by_base.items():
        entries.sort()
        vanilla_copy = "%s:item/vanilla_%s" % (NS, base)
        write_json("assets/%s/models/item/vanilla_%s.json" % (NS, base), VANILLA_MODELS[base])
        # 1.21.1 to 1.21.3: overrides in the base item's model. The last match wins.
        overrides = [{"predicate": {"custom_model_data": cmd}, "model": "%s:item/%s" % (NS, name)}
                     for cmd, name in entries]
        overrides.append({"predicate": {"custom_model_data": entries[-1][0] + 1}, "model": vanilla_copy})
        legacy = dict(VANILLA_MODELS[base])
        legacy["overrides"] = overrides
        write_json("assets/minecraft/models/item/%s.json" % base, legacy)
        # 1.21.4 and later: the item definition picks the model from custom_model_data.
        tints = VANILLA_TINTS.get(base)

        def model(reference):
            result = {"type": "minecraft:model", "model": reference}
            if tints:
                result["tints"] = tints
            return result
        definition = {"model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "index": 0,
            "entries": [{"threshold": cmd, "model": model("%s:item/%s" % (NS, name))} for cmd, name in entries]
                       + [{"threshold": entries[-1][0] + 1, "model": model("minecraft:item/" + base)}],
            "fallback": model("minecraft:item/" + base),
        }}
        write_json("assets/minecraft/items/%s.json" % base, definition)


def main():
    if os.path.isdir(os.path.join(ROOT, "assets")):
        shutil.rmtree(os.path.join(ROOT, "assets"))
    parachute()
    ore_detector()
    grappling_hook()
    sleeping_bags()
    jetpack()
    fuel_cell()
    pack_icon()
    models()
    base_item_definitions()


if __name__ == "__main__":
    main()
