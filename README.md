# Vanilla Plus (Fabric, Minecraft 26.4)

Lots of small quality-of-life tweaks. Nearly everything is a toggle: press **Esc** and click
**Vanilla Plus** (bottom left of the pause menu). Numbers such as the pet guard radius live in
`config/zacs_vanillaplus.json`.

The name is a placeholder; the mod ID is `zacs_vanillaplus`.

## Enchantments

| Enchantment | Goes on | What it does |
|---|---|---|
| Pegasus I–III | Boots | Sprint 15% faster per level. |
| Lumen | Helmets | You glow like a torch (an invisible light block follows your head). |
| Boom Shield I–IV | Chestplates | 20% less damage from the Warden's sonic boom per level. |
| Vein Miner | Pickaxes, axes | Pickaxe: mines the whole ore vein. Axe: fells the whole tree. Up to 64 blocks. |
| Area Miner I–II | Pickaxes, shovels | Mines 3x3 (I) or 5x5 (II), flat against the face you hit. |

Sneak to mine a single block with Vein Miner or Area Miner. They can't go on the same tool.
All five turn up in the enchanting table, in loot and from librarians.

## Everything else

- **No "Too Expensive!"** at the anvil. Costs stop at 39 levels.
- **Death box**: when you die, your items and half your experience go into a wrapped box with your
  name above it. It never despawns, nobody can break it, and only you can open it (click it).
  Died in lava or the void? The box goes to the nearest spot with ground under it. Chat tells you where.
- **Pets** (cats and dogs): right-click switches Follow/Sit, sneak + right-click puts them on Stay.
  On Sit, a dog guards the area around its spot. Tamed cats always chase creepers off, unless on Stay.
- **Copper golems** treat item frames on chests as filters.
- **The Warden drops a Nether Star.**
- **Blood particles** when mobs die.
- **On screen**: a real-world clock, the in-game day and time, and the health of the mob you're
  looking at. Your death count is on the pause menu.

## Building

GitHub Actions builds the jar on every push (artifact `vanilla-plus-jar`) and runs:

- server game tests (`src/gametest`) for the enchantments, anvil, death box, pets and golems,
- a boot test that starts a real server and client,
- a client test that takes screenshots of the on-screen parts.

Short reports are pushed to the `ci/build`, `ci/server`, `ci/client` and `ci/screens` branches.
