package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.mixin.ItemAccessor;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Water and lava buckets, soups and stews, saddles and music discs stack to 16. Item stack sizes are fixed when the game starts,
 * so these settings need a restart, and a server and its players should have them set the same way.
 */
public final class Stacking {
	private static final int STACK_SIZE = 16;

	private Stacking() {
	}

	/** Once every item is registered. Safe to call again. */
	public static void apply() {
		VanillaPlusConfig config = VanillaPlusConfig.get();
		if (config.stackableBuckets) {
			stackHigher(Items.WATER_BUCKET);
			stackHigher(Items.LAVA_BUCKET);
		}
		if (config.stackableSaddles) {
			stackHigher(Items.SADDLE);
		}
		if (config.stackableDiscs) {
			// Every music disc, vanilla or from mods that follow the usual "music_disc_" naming.
			for (var entry : BuiltInRegistries.ITEM.entrySet()) {
				if (entry.getKey().location().getPath().startsWith("music_disc_")) {
					stackHigher(entry.getValue());
				}
			}
		}
		if (config.stackableSoups) {
			stackHigher(Items.MUSHROOM_STEW);
			stackHigher(Items.RABBIT_STEW);
			stackHigher(Items.BEETROOT_SOUP);
			stackHigher(Items.SUSPICIOUS_STEW);
		}
	}

	private static void stackHigher(Item item) {
		((ItemAccessor) item).zacs_vanillaplus$setMaxStackSize(STACK_SIZE);
	}
}
