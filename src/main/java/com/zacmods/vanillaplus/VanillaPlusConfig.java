package com.zacmods.vanillaplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.zacmods.vanillaplus.platform.Platform;

/**
 * Every toggle and number the player can change. Stored in config/zacs_vanillaplus.json.
 * <p>
 * Gameplay settings are read by the server side of the game. In single player that is the same game, so the
 * in-game settings screen changes them directly. On a multiplayer server, the server's own file decides them,
 * and the settings screen only changes the display settings.
 */
public final class VanillaPlusConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static VanillaPlusConfig instance = new VanillaPlusConfig();

	// --- Enchantments ---
	// This mod's enchantments are switched on and off with the others, in disabledEnchantments.
	/** Press the "Repair with XP" key (R by default) to fix Mending items with your experience. */
	public boolean xpRepair = true;
	/** Most blocks Vein Miner breaks in one go, counting the one you mined. */
	public int veinMinerMaxBlocks = 64;
	/** Most logs Lumberjack breaks in one go, counting the one you chopped. */
	public int lumberjackMaxBlocks = 128;
	/** Remove the anvil's "Too Expensive!" limit. */
	public boolean noTooExpensive = true;
	/** Enchantments switched off, by ID (for example "minecraft:thorns"). */
	public java.util.List<String> disabledEnchantments = new java.util.ArrayList<>();
	/** With noTooExpensive on, the most levels the anvil ever charges. */
	public int anvilMaxCost = 39;

	// --- Stacking (needs a restart; the server and players should match) ---
	/** Water and lava buckets stack (to 16). */
	public boolean stackableBuckets = true;
	/** Mushroom stew, rabbit stew, beetroot soup and suspicious stew stack (to 16). */
	public boolean stackableSoups = true;
	/** Saddles stack (to 16). */
	public boolean stackableSaddles = true;
	/** Music discs stack (to 16). */
	public boolean stackableDiscs = true;

	// --- Inventory ---
	/** A trash slot under inventory screens. */
	public boolean trashSlot = true;

	// --- World ---
	/** Doors, trapdoors and fence gates that touch open and close together. */
	public boolean doubleDoors = true;
	/** Sleeping through the night heals half of the health you're missing. */
	public boolean sleepHeals = true;
	/** Landing on farmland never tramples it. */
	public boolean noCropTrampling = true;
	/** Leaves cut off from their tree fall within a couple of seconds. */
	public boolean fastLeafDecay = true;
	/** Press the Crawl key (V by default) to crawl, and again to stand up. */
	public boolean crawl = true;
	/** Use shears on an item frame to hide or show the frame (the item in it stays visible). */
	public boolean shearsHideFrames = true;

	// --- Smelting ---
	/** Blast furnaces smelt sand into glass. Takes effect after /reload or reopening the world. */
	public boolean blastFurnaceGlass = true;
	/** Recipes that turn blocks back into their pieces (quartz block into 4 quartz...). Takes effect after /reload. */
	public boolean uncrafting = true;

	// --- Visuals ---
	/** How much blood when a mob dies. */
	public BloodLevel blood = BloodLevel.LOW;

	// --- Mobs ---
	/** Copper golems treat item frames on chests as filters. */
	public boolean copperGolemFilters = true;

	// --- Pets ---
	public boolean petCommands = true;
	/** Tamed pets slowly heal on their own, faster on Stay. */
	public boolean petRegen = true;
	/** Wandering traders spawn (as in vanilla). Off: no new ones. */
	public boolean wanderingTrader = true;
	/** Chance (in percent) that a newly spawned sheep is a rainbow "jeb_" sheep. 0 turns it off. */
	public int rainbowSheepPercent = 1;
	/** How far (in blocks) a sitting pet guards around its spot, and how close a creeper has to be for a cat to chase it. */
	public int petGuardRadius = 12;

	// --- Death and recovery ---
	public boolean deathBox = true;
	/** Share of the player's experience points the death box keeps (vanilla keeps at most 100 points). */
	public int deathBoxXpPercent = 50;
	/** Tell the player in chat where their death box is. */
	public boolean deathBoxMessage = true;

	// --- Drops ---
	/** What the Warden drops on top of its usual loot. */
	public WardenDrop wardenDrop = WardenDrop.NETHER_STAR;
	/** How often a wither skeleton killed by a player drops its skull. */
	public WitherSkullDrop witherSkullDrop = WitherSkullDrop.REGULAR;

	// --- Display (client) ---
	/** Your own raised shield is half see-through in first person. */
	public boolean seeThroughShield = true;
	public boolean showClock = true;
	/** Your coordinates, and the matching ones in the Overworld or the Nether. */
	public boolean showCoordinates = true;
	public boolean clock24Hour = false;
	public boolean showGameTime = true;
	/** Where to show mob health: a panel on the side, a bar above the mob, both, or neither. */
	public MobHealthDisplay mobHealth = MobHealthDisplay.BOTH;
	public boolean pauseMenuDeathCount = true;
	/** Hold the Zoom key (Z by default) to look through a spyglass without holding one. */
	public boolean zoom = true;
	/** Hide your own armor: never, while you have the Invisibility effect, or always. Other players with the mod see it too. */
	public ArmorHiding hideArmor = ArmorHiding.OFF;

	public enum BloodLevel {
		OFF(0), LOW(1), MEDIUM(2), HIGH(4);

		/** Particles compared with Low. */
		public final int multiplier;

		BloodLevel(int multiplier) {
			this.multiplier = multiplier;
		}
	}

	public enum MobHealthDisplay {
		OFF, PANEL, ABOVE, BOTH;

		public boolean panel() {
			return this == PANEL || this == BOTH;
		}

		public boolean above() {
			return this == ABOVE || this == BOTH;
		}
	}

	public enum ArmorHiding {
		OFF, WHILE_INVISIBLE, ALWAYS
	}

	public enum WardenDrop {
		NETHER_STAR, NETHERITE_UPGRADE, NONE
	}

	public enum WitherSkullDrop {
		/** Vanilla: 2.5%, plus 1% per level of Looting. */
		REGULAR(-1.0F),
		HALF(0.5F),
		ALWAYS(1.0F);

		/** Chance of a skull, from 0 to 1. Not used for REGULAR. */
		public final float chance;

		WitherSkullDrop(float chance) {
			this.chance = chance;
		}
	}

	public static VanillaPlusConfig get() {
		return instance;
	}

	private static Path file() {
		return Platform.get().configDir().resolve(VanillaPlus.MOD_ID + ".json");
	}

	public static void load() {
		Path file = file();
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				VanillaPlusConfig loaded = GSON.fromJson(reader, VanillaPlusConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (IOException | RuntimeException e) {
				VanillaPlus.LOGGER.warn("Couldn't read {}, using the defaults", file, e);
			}
		}
		if (instance.blood == null) {
			instance.blood = BloodLevel.LOW;
		}
		if (instance.disabledEnchantments == null) {
			instance.disabledEnchantments = new java.util.ArrayList<>();
		}
		// 1.0.1 and older had their own Pegasus; switching it off now means the shared one.
		if (instance.disabledEnchantments.remove("zacs_vanillaplus:pegasus") && !instance.disabledEnchantments.contains("heros_toolkit:pegasus")) {
			instance.disabledEnchantments.add("heros_toolkit:pegasus");
		}
		if (instance.hideArmor == null) {
			instance.hideArmor = ArmorHiding.OFF;
		}
		if (instance.mobHealth == null) {
			instance.mobHealth = MobHealthDisplay.BOTH;
		}
		if (instance.wardenDrop == null) {
			instance.wardenDrop = WardenDrop.NETHER_STAR;
		}
		if (instance.witherSkullDrop == null) {
			instance.witherSkullDrop = WitherSkullDrop.REGULAR;
		}
		instance.clamp();
		// Writes back any settings added since the file was made.
		save();
	}

	public static void save() {
		Path file = file();
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			VanillaPlus.LOGGER.warn("Couldn't save {}", file, e);
		}
	}

	private void clamp() {
		veinMinerMaxBlocks = Math.clamp(veinMinerMaxBlocks, 1, 512);
		lumberjackMaxBlocks = Math.clamp(lumberjackMaxBlocks, 1, 512);
		anvilMaxCost = Math.clamp(anvilMaxCost, 1, 39);
		petGuardRadius = Math.clamp(petGuardRadius, 4, 32);
		deathBoxXpPercent = Math.clamp(deathBoxXpPercent, 0, 100);
		rainbowSheepPercent = Math.clamp(rainbowSheepPercent, 0, 100);
	}
}
