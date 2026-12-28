# Gadget Satchel

Extra utility items for Minecraft servers: a parachute, an ore detector, a grappling hook and a sleeping bag. Part of the [OdieCraft](https://github.com/OdieusG/OdieCraft) kit, and also its own mod for Paper, Fabric, NeoForge and Forge (Minecraft 1.21.1 to latest). Players don't install anything: the server hands each player a small resource pack when they join, which gives the items their own look. More items will be added over time.

## Items

### Parachute
- **Craft:** 4 phantom membrane, 4 string, 1 leather (`MSM / SLS / MSM`).
- **Fit:** put any chestplate and a parachute in an anvil. The chestplate becomes "Iron Chestplate with Parachute" (and so on) and its tooltip shows the uses left (5 by default).
- **Use:** it opens by itself after you fall more than 5 blocks. Jump while falling to open it early (on Minecraft 1.21.1, sneak instead: 1.21.1 doesn't tell the server about mid-air jumps). While open you fall at a gentle 2 blocks a second (`parachute.fall_speed`, in blocks per tick, 0.1 by default), can steer by holding forward (1.21.2 and later), and can still use bows, weapons and blocks. It closes when you land or hit water and uses up one opening. At 0 the chestplate is a plain chestplate again.
- Players can turn auto-open off or on for themselves with `/gadgetsatchel parachute auto off|on`.
- Operators can let a grindstone take the parachute off and give the parachute item back (`parachute.grindstone_removal`, off by default).

### Ore detector
- **Craft (placeholder recipe):** redstone torch on top, iron ingot, compass, iron ingot in the middle, iron ingot, redstone, iron ingot at the bottom. Operators can turn it off (`ore_detector.recipe = false`) or replace it with a data pack recipe named `gadgetsatchel:ore_detector`.
- **Use:** hold it. A beam 3 blocks wide and 3 tall looks ahead (24 blocks by default) and the light on the remote takes the colour of the most valuable ore in it: ancient debris, then diamond, emerald, gold, lapis, redstone, iron, copper, quartz, coal. Ores don't glow, there are no outlines and no distance readout.
- **Battery:** drains while held (about 10 minutes from full) and shows as the item's bar. Craft the detector with redstone dust to add 25% per dust, or with a redstone block to fill it.
- Operators can change the order, colours and list of ores (`ore_detector.ores`), the range and the battery.

### Grappling hook
- **Craft:** 3 iron ingots, a tripwire hook, a lead and 2 string (`  I / STI / LSI`).
- **Use:** right-click to throw the blade. Aimed up, it catches and pulls you up; aimed ahead at a wall, it pulls you across the gap; aimed down, it lets you down slowly with no fall damage. Hitting a mob or player pulls them to you (players only where PvP is on). Right-click again to let go; sneak to drop off the rope.
- 64 throws by default; repair it in an anvil with iron ingots. 1 second between throws.

### Sleeping bag
- **Craft:** 3 wool of one colour over 3 leather; the wool's colour is the bag's colour.
- **Use:** right-click the top of a block to lay it out (it takes two blocks, like a bed), right-click it again to sleep, hit it to pick it up. It skips the night like a bed but never sets your spawn point, and in the Nether and the End it's safe (you just can't sleep there).
- On Paper, which can't put a player to sleep without a bed block, the player lies on the bag and the plugin skips the night itself once enough players are asleep (the `playersSleepingPercentage` game rule). Sneak to get up.

## The resource pack

The mod hands players its resource pack when they join, from a small web server built into the mod on port **25600** (TCP). For players outside your network, open that port in your firewall or router. The link uses the same address the player typed to join; set `resource_pack.public_host` if that doesn't work for your setup. To host the pack yourself instead, upload the pack zip (attached to each release, or see `/gadgetsatchel pack`) and set `resource_pack.url`. Set `resource_pack.required = true` to kick players who decline it. Without the pack the items still work, they just look like the vanilla items they're based on.

## Configuration

Fabric, NeoForge and Forge create `config/gadgetsatchel.toml`. Paper creates `plugins/GadgetSatchel/config.toml`. Every item has its own section with an `enabled` switch, a `recipe` switch and its own settings.
Operators can see a value with `/gadgetsatchel set <section.key>`, change it with `/gadgetsatchel set <section.key> <value>` and reload the file with `/gadgetsatchel reload`. Changes apply immediately; invalid values are rejected without replacing the current configuration. `/gadgetsatchel give <player> <item> [colour]` gives an item.

## Downloads

Every jar is attached to the [GitHub releases](https://github.com/OdieusG/Gadget_Satchel/releases). Pick the one for your server type and Minecraft version; each jar's name says both. Each release also has a zip per server type (`gadgetsatchel-paper-0.1.0.zip` and so on), `gadgetsatchel-all-0.1.0.zip` with every jar, each with a readme saying which jar fits which version, and the resource pack zip.

| Jar | Server type | Minecraft |
|---|---|---|
| `gadgetsatchel-paper-0.1.0+1.21.1-26.4.1.jar` | Paper | 1.21.1 to 26.4.1 |
| `gadgetsatchel-fabric-0.1.0+1.21.1.jar` | Fabric | 1.21.1 |
| `gadgetsatchel-fabric-0.1.0+1.21.2-1.21.4.jar` | Fabric | 1.21.2 to 1.21.4 |
| `gadgetsatchel-fabric-0.1.0+1.21.5-1.21.8.jar` | Fabric | 1.21.5 to 1.21.8 |
| `gadgetsatchel-fabric-0.1.0+1.21.9-1.21.10.jar` | Fabric | 1.21.9 to 1.21.10 |
| `gadgetsatchel-fabric-0.1.0+1.21.11.jar` | Fabric | 1.21.11 |
| `gadgetsatchel-fabric-0.1.0+26.1-26.1.2.jar` | Fabric | 26.1 to 26.1.2 |
| `gadgetsatchel-fabric-0.1.0+26.2.jar` | Fabric | 26.2 |
| `gadgetsatchel-fabric-0.1.0+26.3.jar` | Fabric | 26.3 |
| `gadgetsatchel-fabric-0.1.0+26.4-26.4.1.jar` | Fabric | 26.4 to 26.4.1 |
| `gadgetsatchel-neoforge-0.1.0+1.21.1.jar` | NeoForge | 1.21.1 |
| `gadgetsatchel-neoforge-0.1.0+1.21.2-1.21.4.jar` | NeoForge | 1.21.2 to 1.21.4 |
| `gadgetsatchel-neoforge-0.1.0+1.21.5-1.21.8.jar` | NeoForge | 1.21.5 to 1.21.8 |
| `gadgetsatchel-neoforge-0.1.0+1.21.9-1.21.10.jar` | NeoForge | 1.21.9 to 1.21.10 |
| `gadgetsatchel-neoforge-0.1.0+1.21.11.jar` | NeoForge | 1.21.11 |
| `gadgetsatchel-neoforge-0.1.0+26.1-26.1.2.jar` | NeoForge | 26.1 to 26.1.2 |
| `gadgetsatchel-neoforge-0.1.0+26.2.jar` | NeoForge | 26.2 |
| `gadgetsatchel-neoforge-0.1.0+26.3.jar` | NeoForge | 26.3 |
| `gadgetsatchel-neoforge-0.1.0+26.4-26.4.1.jar` | NeoForge | 26.4 to 26.4.1 |
| `gadgetsatchel-forge-0.1.0+1.21.1.jar` | Forge | 1.21.1 |
| `gadgetsatchel-forge-0.1.0+1.21.2-1.21.4.jar` | Forge | 1.21.2 to 1.21.4 |
| `gadgetsatchel-forge-0.1.0+1.21.5.jar` | Forge | 1.21.5 |
| `gadgetsatchel-forge-0.1.0+1.21.6-1.21.8.jar` | Forge | 1.21.6 to 1.21.8 |
| `gadgetsatchel-forge-0.1.0+1.21.9-1.21.10.jar` | Forge | 1.21.9 to 1.21.10 |
| `gadgetsatchel-forge-0.1.0+1.21.11.jar` | Forge | 1.21.11 |
| `gadgetsatchel-forge-0.1.0+26.1-26.1.2.jar` | Forge | 26.1 to 26.1.2 |
| `gadgetsatchel-forge-0.1.0+26.2.jar` | Forge | 26.2 |
| `gadgetsatchel-forge-0.1.0+26.3.jar` | Forge | 26.3 |
| `gadgetsatchel-forge-0.1.0+26.4-26.4.1.jar` | Forge | 26.4 to 26.4.1 |

- **Paper:** put the jar in the server's `plugins` folder.
- **Fabric:** put the jar in `mods`, together with Fabric API for the same Minecraft version. Needs Fabric Loader 0.20.1 or newer.
- **NeoForge:** put the jar in `mods`.
- **Forge:** put the jar in `mods`.

Players don't install anything. Minecraft 1.21.x servers run on Java 21; 26.x servers need Java 25.

## Building

`./gradlew release` builds every jar, the download zips and the resource pack zip into `build/release`. The pack's art and models are made by `python3 tools/make_pack.py` and the recipes by `python3 tools/make_recipes.py`.

Publishing a release on GitHub runs the **Release jars** workflow, which builds every jar and attaches it to that release. It can also be run by hand from the Actions tab for an existing release tag.
