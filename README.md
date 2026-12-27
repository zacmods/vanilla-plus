# Chocolate Box (Fabric, NeoForge and Forge, Minecraft 1.21.9 and 1.21.10)

An assortment of small quality-of-life treats. Nearly everything is a toggle: press **Esc** and click
**Chocolate Box** (bottom left of the pause menu). Settings are grouped into Enchantments,
Items & Crafting, Mobs & Pets, Death, World and Display. Numbers such as the pet guard radius live in
`config/zacs_vanillaplus.json`.

The mod ID, `zacs_vanillaplus`, comes from its earlier name, Zac's Vanilla+.

## Enchantments

| Enchantment | Goes on | What it does |
|---|---|---|
| Pegasus I–III | Boots | Sprint 15% faster per level. Shared with Hero's Toolkit (see below). |
| Frog Legs I–II | Leggings | Built-in Jump Boost, with the potion's softer landings. |
| Night Vision | Helmets | See in the dark while wearing it. |
| Lumen | Helmets | You glow like a torch (an invisible light block follows your head). |
| Boom Shield I–IV | Chestplates | 20% less damage from the Warden's sonic boom per level. |
| Vein Miner | Pickaxes | Mines the whole ore vein, up to 64 blocks. |
| Lumberjack | Axes | Fells the whole tree, up to 128 logs. |
| Area Miner I–III | Pickaxes, shovels | Mines 3x3 (I), 3 tall by 5 wide (II) or 5x5 (III), flat against the face you hit. |

Sneak to mine a single block with Vein Miner, Lumberjack or Area Miner. Vein Miner and Area Miner can't go on the same pickaxe.
All five turn up in the enchanting table, in loot and from librarians.

Pegasus is the same enchantment as Hero's Toolkit's Pegasus: install either mod or both and there's
one Pegasus, books combine as usual, and boots and books keep it if you later remove one of the two.
Pegasus from Chocolate Box 1.0.1 or older is swapped for it automatically, at the same level, when it
turns up in your inventory, your ender chest, a chest you open or a villager's trades.

## Everything else

- **Repair with XP**: press M (changeable in Controls) to fix Mending items in your hands and armor
  with experience, at Mending's rate (1 point = 2 durability).
- **Crawl**: press V (changeable in Controls) to crawl anywhere, and again to stand up.
  Needs the mod on the server too.
- **Zoom**: hold Z (changeable in Controls) to look through a spyglass without holding one.
- **Enchantment switches**: turn any enchantment, vanilla or modded, on or off
  (Settings, then Enchantments...). A switched-off one is out of the game: not in the enchanting
  table, loot, trades or the creative menu.
- **No crop trampling**: jumping on farmland never turns it to dirt.
- **Uncrafting**: craft blocks back into their pieces (quartz block into 4 quartz, amethyst block into
  4 shards, wool into 4 string, and more).
- **Rainbow sheep**: about 1 in 100 sheep spawns as a rainbow "jeb_" sheep.
- **Fast leaf decay**: leaves cut off from their tree fall within a couple of seconds.
- **No "Too Expensive!"** at the anvil. Costs stop at 39 levels.
- **Water and lava buckets, soups, saddles and music discs stack to 16** (needs a restart to switch).
- **Trash slot** beside inventory screens. Click it holding an item to delete it; click it with an
  empty hand to get the last deleted item back.
- **Double doors, trapdoors and fence gates** open and close together when they make a proper pair (sneak to move one):
  doors side by side with their hinges on the outside, trapdoors that meet in the middle, and fence gates in a line.
- **Sleep heals**: sleeping through the night heals half of the health you're missing.
- **Death box**: when you die, your items (including ones other mods drop for you, such as Trinkets slots)
  and half your experience go into a wrapped box with your name above it. It never despawns, nobody can break it, and only you can open it (click it).
  Died in lava or the void? The box goes to the nearest spot with ground under it. Chat tells you where.
- **Blast furnaces smelt sand into glass**, twice as fast as a furnace.
- **Pets** (cats and dogs): right-click switches Follow/Sit, sneak + right-click puts them on Stay (they lie down).
  On Sit, a dog guards the area around its spot. A badly hurt dog goes back to its spot and rests until it's healed to
  half health. A pet that's stood up (a hit does that to a dog) is no longer on Stay. Pets slowly heal on their own (faster on Stay). Tamed cats always chase creepers off, unless on Stay.
- **Copper golems** treat item frames on chests as filters.
- **Wandering Trader switch**: turn wandering traders off (on by default).
- **The Warden drops a Nether Star**, or a Netherite Upgrade template, or nothing extra (your choice).
- **Wither skulls**: wither skeletons you kill drop their skull at the regular rate, 50% of the time or every time.
- **Blood particles** when mobs die: Off, Low, Medium or High.
- **See-through shield**: your own shield is half see-through while you block.
- **Hide My Armor**: Off, While Invisible (the Invisibility potion hides your armor too) or Always (your armor
  is never shown, but still protects you). Elytras, carved pumpkins and mob heads still show. Armor fitted inside Armor Brackets is hidden too
  (an Elytra Bracket still shows its wings). Other players
  see it too if they have the mod and so does the server.
- **Shears hide item frames**: use shears on an item frame to hide or show the frame; the item in it stays
  visible. Sneak to put shears in a frame instead. A frame hidden this way shows again when it's emptied.
- **On screen**: a real-world clock, the in-game day and time, your Overworld and Nether
  coordinates (top left, below Pipes & Power-Ups' counter if that mod is installed), and mob health (a side panel, a bar
  above hurt mobs, or both). Your death count is on the pause menu.

## Building

GitHub Actions builds the jar on every push (artifact `vanilla-plus-jar`) and runs:

- server game tests (`src/gametest`) for the enchantments, anvil, death box, pets and golems,
- a boot test that starts a real server and client,
- a client test that takes screenshots of the on-screen parts.

Short reports are pushed to the `ci/build-1.21.10`, `ci/server-1.21.10`, `ci/client-1.21.10` and `ci/screens-1.21.10` branches.

### NeoForge and Forge

`src` holds the code every loader shares. What Fabric does its own way is in the `fabric` packages there, and the
NeoForge and Forge versions are in `neoforge/` and `forge/`, each a Gradle build of its own:

    ./gradlew -p neoforge build
    ./gradlew -p forge build

GitHub Actions builds both on every push (artifacts `neoforge-jar` and `forge-jar`), starts each in a real
server and client, and pushes a report to a branch such as `ci/neoforge-1.21.10`. The loader versions are in each
folder's `gradle.properties`; the mod's own version comes from the main `gradle.properties`.
