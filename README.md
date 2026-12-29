# Gadget Satchel

Extra utility items for Minecraft servers: a parachute, an ore detector, a grappling hook and a sleeping bag. Part of the [OdieCraft](https://github.com/OdieusG/OdieCraft) kit, and also its own mod for Paper, Fabric, NeoForge and Forge (Minecraft 1.21.1 to latest). Players don't install anything: the server hands each player a small resource pack when they join, which gives the items their own look. More items will be added over time.

## Installation

Players install nothing. Only the server gets the mod; it hands each player the resource pack when they join.

1. **Pick the jar** for your server type and Minecraft version from the [GitHub releases](https://github.com/OdieusG/Gadget_Satchel/releases) (table below). Each jar's name says both, for example `gadgetsatchel-fabric-0.3.0+1.21.11.jar`.
2. **Check Java:** Minecraft 1.21.x servers run on Java 21; 26.x servers need Java 25.
3. **Put the jar in place and start the server:**
   - **Paper:** the server's `plugins` folder. One jar covers Paper 1.21.1 to 26.4.1.
   - **Fabric:** the server's `mods` folder, together with [Fabric API](https://modrinth.com/mod/fabric-api) for the same Minecraft version. Needs Fabric Loader 0.20.1 or newer.
   - **NeoForge:** the server's `mods` folder.
   - **Forge:** the server's `mods` folder.
4. **Let players fetch the pack:** the mod serves it from its own small web server on port **25600** (TCP). For players outside your network, open that port in your firewall or router, or host the pack yourself (see [The resource pack](#the-resource-pack)).
5. **Settings:** the first start writes the config file (see [Configuration](#configuration)). The defaults work as they are.

To try the items, an operator can give them (see [Commands](#commands)).

### Which jar

| Jar | Server type | Minecraft |
|---|---|---|
| `gadgetsatchel-paper-0.3.0+1.21.1-26.4.1.jar` | Paper | 1.21.1 to 26.4.1 |
| `gadgetsatchel-fabric-0.3.0+1.21.1.jar` | Fabric | 1.21.1 |
| `gadgetsatchel-fabric-0.3.0+1.21.2-1.21.4.jar` | Fabric | 1.21.2 to 1.21.4 |
| `gadgetsatchel-fabric-0.3.0+1.21.5-1.21.8.jar` | Fabric | 1.21.5 to 1.21.8 |
| `gadgetsatchel-fabric-0.3.0+1.21.9-1.21.10.jar` | Fabric | 1.21.9 to 1.21.10 |
| `gadgetsatchel-fabric-0.3.0+1.21.11.jar` | Fabric | 1.21.11 |
| `gadgetsatchel-fabric-0.3.0+26.1-26.1.2.jar` | Fabric | 26.1 to 26.1.2 |
| `gadgetsatchel-fabric-0.3.0+26.2.jar` | Fabric | 26.2 |
| `gadgetsatchel-fabric-0.3.0+26.3.jar` | Fabric | 26.3 |
| `gadgetsatchel-fabric-0.3.0+26.4-26.4.1.jar` | Fabric | 26.4 to 26.4.1 |
| `gadgetsatchel-neoforge-0.3.0+1.21.1.jar` | NeoForge | 1.21.1 |
| `gadgetsatchel-neoforge-0.3.0+1.21.2-1.21.4.jar` | NeoForge | 1.21.2 to 1.21.4 |
| `gadgetsatchel-neoforge-0.3.0+1.21.5-1.21.8.jar` | NeoForge | 1.21.5 to 1.21.8 |
| `gadgetsatchel-neoforge-0.3.0+1.21.9-1.21.10.jar` | NeoForge | 1.21.9 to 1.21.10 |
| `gadgetsatchel-neoforge-0.3.0+1.21.11.jar` | NeoForge | 1.21.11 |
| `gadgetsatchel-neoforge-0.3.0+26.1-26.1.2.jar` | NeoForge | 26.1 to 26.1.2 |
| `gadgetsatchel-neoforge-0.3.0+26.2.jar` | NeoForge | 26.2 |
| `gadgetsatchel-neoforge-0.3.0+26.3.jar` | NeoForge | 26.3 |
| `gadgetsatchel-neoforge-0.3.0+26.4-26.4.1.jar` | NeoForge | 26.4 to 26.4.1 |
| `gadgetsatchel-forge-0.3.0+1.21.1.jar` | Forge | 1.21.1 |
| `gadgetsatchel-forge-0.3.0+1.21.2-1.21.4.jar` | Forge | 1.21.2 to 1.21.4 |
| `gadgetsatchel-forge-0.3.0+1.21.5.jar` | Forge | 1.21.5 |
| `gadgetsatchel-forge-0.3.0+1.21.6-1.21.8.jar` | Forge | 1.21.6 to 1.21.8 |
| `gadgetsatchel-forge-0.3.0+1.21.9-1.21.10.jar` | Forge | 1.21.9 to 1.21.10 |
| `gadgetsatchel-forge-0.3.0+1.21.11.jar` | Forge | 1.21.11 |
| `gadgetsatchel-forge-0.3.0+26.1-26.1.2.jar` | Forge | 26.1 to 26.1.2 |
| `gadgetsatchel-forge-0.3.0+26.2.jar` | Forge | 26.2 |
| `gadgetsatchel-forge-0.3.0+26.3.jar` | Forge | 26.3 |
| `gadgetsatchel-forge-0.3.0+26.4-26.4.1.jar` | Forge | 26.4 to 26.4.1 |

Each release also has a zip per server type (`gadgetsatchel-paper-0.3.0.zip` and so on), `gadgetsatchel-all-0.3.0.zip` with every jar, each with a readme saying which jar fits which version, and the resource pack zip.

## Items

New items stack, 16 to a slot by default (`stacking.stack_size`). An item splits off on its own once it's used: an ore detector you've held, a grappling hook you've thrown, a Nether compass that has searched, or a pet unit or creature catcher holding an animal. A fully recharged detector, a fully repaired hook and an emptied unit stack again. Sleeping bags stack only with the same colour. Fuel cells have their own stack size.

### Parachute
- **Craft:** 4 phantom membrane, 4 string, 1 leather (`MSM / SLS / MSM`).
- **Fit:** put any chestplate and a parachute in an anvil. The chestplate becomes "Iron Chestplate with Parachute" (and so on) and its tooltip shows the uses left (5 by default).
- **Use:** it opens by itself after you fall more than 5 blocks. Jump while falling to open it early (on Minecraft 1.21.1, sneak instead: 1.21.1 doesn't tell the server about mid-air jumps). While open you fall at a gentle 2 blocks a second (`parachute.fall_speed`, in blocks per tick, 0.1 by default), can steer by holding forward (1.21.2 and later), and can still use bows, weapons and blocks. It closes when you land or hit water and uses up one opening. At 0 the chestplate is a plain chestplate again.
- Players can turn auto-open off or on for themselves with `/gadgetsatchel parachute auto off|on`.
- Operators can let a grindstone take the parachute off and give the parachute item back (`parachute.grindstone_removal`, off by default).

### Ore detector
- **Craft:** a redstone torch on top, iron ingot, compass, iron ingot in the middle, iron ingot, redstone dust, iron ingot at the bottom (` T / ICI / IRI`). Operators can turn the recipe off (`ore_detector.recipe = false`); on Fabric, NeoForge and Forge a data pack recipe named `gadgetsatchel:ore_detector` replaces it.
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

### Jetpack
- **Craft:** iron ingot, redstone block, iron ingot on top, iron ingot, hopper, iron ingot in the middle, a blaze rod in each bottom corner (`IRI / IHI / B B`).
- **Fit:** put any chestplate and the jetpack in an anvil. A chestplate can carry a jetpack and a parachute at the same time ("Iron Chestplate with Jetpack and Parachute"). It's a chestplate, so it can't be worn with an elytra.
- **Fuel:** fuel cells, crafted from a ghast tear and 4 blaze powder in a glass bottle (any shape). Each cell gives 30 seconds of flight (`jetpack.seconds_per_cell`). Cells are burnt from your inventory one at a time, only while the jetpack is firing; the chestplate's tooltip shows the fuel left in the loaded cell.
- **Use:** hold jump in the air to fly up (on Minecraft 1.21.1, hold sneak in the air instead: 1.21.1 doesn't tell the server about held jumps). Steer with the movement keys (on 1.21.1 you steer like in a normal jump). Let go to fall; a quick normal jump doesn't fire it. No fall damage while it's firing.
- **Out of fuel:** if the last cell runs dry in mid-air while you're flying, the chestplate's parachute opens by itself (`jetpack.parachute_on_empty`).
- Operators can let a grindstone take the jetpack off and give the jetpack item back (`jetpack.grindstone_removal`, off by default).

### Nether compass
- **Craft:** nether quartz, ender pearl, nether quartz on top, blaze powder, compass, blaze powder in the middle, nether quartz, blaze powder, nether quartz at the bottom (`QPQ / BCB / QBQ`).
- **Use:** in the Nether, right-click to look for the nearest bastion, and right-click again to switch to the nearest fortress (it keeps switching back and forth). The needle points at what it found and the tooltip says which one. Each search uses 1 blaze powder, taken only when something is found.
- **Undiscovered only:** like an explorer map, it skips bastions and fortresses that a map or compass already found, so every search finds a new one (searches up to 6000 blocks away, `nether_compass.search_radius`).
- It has no on/off. Right-clicking a lodestone with it does nothing, so it can't be turned into a lodestone compass. Outside the Nether it does nothing.

### Fireball deflector (shield upgrade)
- **Craft:** 8 magma cream around a blaze rod (`MMM / MBM / MMM`).
- **Fit:** put any shield and the deflector in an anvil. It becomes "Shield with Fireball Deflector" and keeps its banner.
- **Use:** block a blaze's fireball (or a fire charge) and it flies straight back at whoever threw it. Blazes don't burn, so a sent-back fireball does plain damage instead: 6 by default (`fireball_deflector.reflected_damage`), and a blaze has 20 health. Each one sent back costs the shield 1 durability.

### Pet containment unit
- **Craft:** an ender pearl in the middle, glass on the 4 sides, iron ingots in the 4 corners (`IGI / GPG / IGI`).
- **Use:** right-click your own tamed animal (wolf, cat, parrot, horse, donkey, mule, llama, a fox that trusts you, or any other tamed mob), or a farm animal, to put it in. It's saved whole: name, health, owner, collar, saddle, armour and chest. Right-click a block to let it out on that side. Take it through portals, teleports and other dimensions with you.
- **Farm animals:** cows, mooshrooms, sheep, pigs, chickens, goats, rabbits, bees, turtles, frogs, armadillos, sniffers, striders, pandas, foxes, ocelots, polar bears, and untamed horses, donkeys, mules, llamas and camels (`pet_containment_unit.livestock`). Anyone can catch one and anyone can let it out.
- One animal per unit, and it can be used again and again. Only a tamed pet's owner can let it out (`pet_containment_unit.owner_only`). An animal on a lead, or with someone riding it, has to be freed first.

### Creature catcher
- **Craft:** an eye of ender in the middle, glass on the 4 sides, gold ingots in the 4 corners (`OGO / GEG / OGO`).
- **Use:** right-click a villager or a mob (hostile mobs and iron golems too) to catch it, and right-click a block to let it out on that side. It's saved whole, so a villager keeps its job, level and trades. Handy for setting up trading halls and farms without boats or minecarts.
- One creature per catcher, reusable, and anyone holding it can let the creature out. Bosses never go in (wither, ender dragon, warden, elder guardian; `creature_catcher.excluded`), and neither does someone else's tamed pet. A mob on a lead, or with something riding it, has to be freed first.

## Recipes

Every player finds these in the vanilla recipe book from the moment they join; nothing has to be unlocked first. A recipe an operator turns off (the item's `enabled` or `recipe` setting) is taken out of the book again. On Minecraft 1.21.1 and 1.21.5 and later the book shows each item with its own name and picture; with the Fabric, NeoForge and Forge jars for 1.21.2 to 1.21.4 it shows the name on the plain base item (Paper always shows the picture).

| Item | Recipe (crafting table) | In the book |
|---|---|---|
| Parachute | `MSM / SLS / MSM` (M phantom membrane, S string, L leather) | Yes |
| Ore detector | ` T / ICI / IRI` (T redstone torch, I iron ingot, C compass, R redstone dust) | Yes |
| Grappling hook | `  I / STI / LSI` (I iron ingot, S string, T tripwire hook, L lead) | Yes |
| Sleeping bag (16 colours) | `WWW / LLL` (W wool of one colour, L leather) | Yes, one per colour |
| Jetpack | `IRI / IHI / B B` (I iron ingot, R redstone block, H hopper, B blaze rod) | Yes |
| Jetpack fuel cell | a glass bottle, a ghast tear and 4 blaze powder, in any shape | Yes |
| Nether compass | `QPQ / BCB / QBQ` (Q nether quartz, P ender pearl, B blaze powder, C compass) | Yes |
| Fireball deflector | `MMM / MBM / MMM` (M magma cream, B blaze rod) | Yes |
| Pet containment unit | `IGI / GPG / IGI` (I iron ingot, G glass, P ender pearl) | Yes |
| Creature catcher | `OGO / GEG / OGO` (O gold ingot, G glass, E eye of ender) | Yes |
| Ore detector recharge | the detector with 1 to 8 redstone dust (25% each), or with a redstone block (full), in any shape | No, since any firework star fits it |
| Parachute on a chestplate | any chestplate and a parachute in an anvil (1 level) | No (anvil) |
| Deflector on a shield | any shield and the deflector in an anvil (1 level) | No (anvil) |
| Jetpack on a chestplate | any chestplate and the jetpack in an anvil (1 level); can go next to a parachute | No (anvil) |
| Grappling hook repair | the hook and iron ingots in an anvil (16 throws per ingot) | No (anvil) |

Each pattern lists the rows of the crafting grid from top to bottom; a space is an empty slot.

## The resource pack

The mod hands players its resource pack when they join, from a small web server built into the mod on port **25600** (TCP). For players outside your network, open that port in your firewall or router. The link uses the same address the player typed to join; set `resource_pack.public_host` if that doesn't work for your setup. To host the pack yourself instead, upload the pack zip (attached to each release, or see `/gadgetsatchel pack`) and set `resource_pack.url`. Set `resource_pack.required = true` to kick players who decline it. Without the pack the items still work, they just look like the vanilla items they're based on.

## Commands

| Command | Who | What it does |
|---|---|---|
| `/gadgetsatchel give <player> parachute [amount]` | Operators (level 2) | Gives a parachute |
| `/gadgetsatchel give <player> ore_detector [amount]` | Operators | Gives a charged ore detector |
| `/gadgetsatchel give <player> grappling_hook [amount]` | Operators | Gives a grappling hook |
| `/gadgetsatchel give <player> sleeping_bag [colour] [amount]` | Operators | Gives a sleeping bag; white if no colour is given |
| `/gadgetsatchel give <player> jetpack [amount]` | Operators | Gives a jetpack (fit it to a chestplate in an anvil) |
| `/gadgetsatchel give <player> fuel_cell [amount]` | Operators | Gives a jetpack fuel cell |
| `/gadgetsatchel give <player> nether_compass [amount]` | Operators | Gives a Nether compass |
| `/gadgetsatchel give <player> fireball_deflector [amount]` | Operators | Gives a fireball deflector (fit it to a shield in an anvil) |
| `/gadgetsatchel give <player> pet_containment_unit [amount]` | Operators | Gives an empty pet containment unit |
| `/gadgetsatchel give <player> creature_catcher [amount]` | Operators | Gives an empty creature catcher |
| `/gadgetsatchel parachute auto on\|off` | Every player | Turns parachute auto-open on or off for yourself |
| `/gadgetsatchel set <section.key> [value]` | Operators | Shows or changes a setting, saved to the config file |
| `/gadgetsatchel reload` | Operators | Reloads the config file |
| `/gadgetsatchel pack` | Operators | Shows where the resource pack is served from |

Every give takes an optional amount at the end, 1 to 64 (1 if it's left off), for example `/gadgetsatchel give Steve sleeping_bag red 5`. Items arrive in stacks; anything that doesn't fit drops at the player's feet.

`<player>` is a player's name; on Fabric, NeoForge and Forge it can also be a selector such as `@s`. Colours: white, orange, magenta, light_blue, yellow, lime, pink, gray, light_gray, cyan, purple, blue, brown, green, red, black. There is no give command for a chestplate with a parachute: put a chestplate and a parachute in an anvil. On Paper the operator commands need the `gadgetsatchel.admin` permission, which operators have.

## Configuration

The first start writes the config file:

| Server | Config file |
|---|---|
| Fabric, NeoForge, Forge | `config/gadgetsatchel.toml` (in the server folder) |
| Paper | `plugins/GadgetSatchel/config.toml` |

Every setting has a comment in the file. Change a value there and run `/gadgetsatchel reload`, or use `/gadgetsatchel set <section.key> <value>` in game. Changes apply immediately; an invalid value is rejected and the current settings stay. Settings added in a newer version are written into the file with their defaults. Every item section also has `enabled` and `recipe` switches (both on by default).

The main settings and their defaults:

| Setting | Default | Meaning |
|---|---|---|
| `resource_pack.port` | `25600` | Port of the built-in pack server; `0` turns it off |
| `resource_pack.public_host` | empty | Address players download the pack from; empty uses the address they joined with |
| `resource_pack.url` | empty | Your own link to the pack zip instead of the built-in server |
| `resource_pack.required` | `false` | Kick players who decline the pack |
| `stacking.stack_size` | `16` | New, unused items per inventory slot (1 to 64) |
| `parachute.uses` | `5` | Openings before a parachute is used up |
| `parachute.auto_open_fall_blocks` | `5` | Opens after falling more than this many blocks |
| `parachute.fall_speed` | `0.1` | Fastest fall under an open parachute, in blocks per tick (0.1 is 2 blocks a second) |
| `parachute.steering_speed` | `0.25` | Sideways speed while holding forward, blocks per tick; `0` turns steering off |
| `parachute.grindstone_removal` | `false` | Let a grindstone take the parachute off a chestplate |
| `ore_detector.range` | `24` | How far ahead the detector looks, in blocks |
| `ore_detector.battery_seconds` | `600` | Seconds of use from a full battery |
| `ore_detector.redstone_charge_percent` | `25` | Charge added per redstone dust |
| `ore_detector.ores` | all vanilla ores | Ores to find, most valuable first, each with its light colour |
| `grappling_hook.range` | `32` | Longest throw, in blocks |
| `grappling_hook.damage` | `2.0` | Damage to a mob or player the blade hits; `0` lets you herd animals |
| `grappling_hook.pull_players` | `true` | Let the hook pull players (still only where PvP is on) |
| `grappling_hook.cooldown_ticks` | `20` | Wait between throws (20 ticks is 1 second) |
| `grappling_hook.durability` | `64` | Throws before it breaks |
| `sleeping_bag.monsters_block_sleep` | `true` | Monsters nearby stop you sleeping, like a bed |
| `jetpack.seconds_per_cell` | `30` | Seconds of flight per fuel cell |
| `jetpack.climb_speed` | `0.5` | Fastest climb, in blocks per tick (0.5 is 10 blocks a second) |
| `jetpack.acceleration` | `0.12` | How quickly it speeds you up, blocks per tick each tick (gravity is 0.08) |
| `jetpack.flying_speed` | `0.5` | Sideways speed while holding a movement key; `0` turns steering off |
| `jetpack.start_delay_ticks` | `5` | Ticks jump has to be held in the air before it fires |
| `jetpack.fuel_cell_stack_size` | `16` | Fuel cells per inventory slot |
| `jetpack.parachute_on_empty` | `true` | Open the chestplate's parachute when the fuel runs out in mid-air |
| `jetpack.grindstone_removal` | `false` | Let a grindstone take the jetpack off a chestplate |
| `nether_compass.search_radius` | `6000` | How far a search looks, in blocks |
| `nether_compass.blaze_powder_per_search` | `1` | Blaze powder per search (taken only when something is found); `0` makes it free |
| `nether_compass.cooldown_ticks` | `20` | Wait between searches (20 ticks is 1 second) |
| `fireball_deflector.reflected_damage` | `6.0` | Damage a sent-back fireball does to the mob it hits |
| `fireball_deflector.shield_damage_per_deflect` | `1` | Shield durability used per fireball sent back |
| `pet_containment_unit.owner_only` | `true` | Only a tamed pet's owner can let it out (farm animals: anyone) |
| `pet_containment_unit.livestock` | the farm animals above | Untamed animals the unit also holds (entity ids) |
| `creature_catcher.excluded` | the 4 bosses | Mobs the catcher never takes (entity ids) |
| `creature_catcher.allowed` | empty | If set, the only mobs the catcher takes (entity ids) |

## Building

`./gradlew release` builds every jar, the download zips and the resource pack zip into `build/release`. The pack's art and models are made by `python3 tools/make_pack.py` and the recipes by `python3 tools/make_recipes.py`.

Publishing a release on GitHub runs the **Release jars** workflow, which builds every jar and attaches it to that release. It can also be run by hand from the Actions tab for an existing release tag.
