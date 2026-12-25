package com.zacmods.vanillaplus.feature;

import java.util.function.Consumer;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.mixin.ItemComponentsAccessor;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Water and lava buckets, soups and stews, saddles and music discs stack to 16. Item stack sizes are fixed when the game starts,
 * so these settings need a restart, and a server and its players should have them set the same way.
 */
public final class Stacking {
	public static final int STACK_SIZE = 16;

	private Stacking() {
	}

	/** For the loaders without an event for this on Minecraft 1.20.5 (Fabric, NeoForge). Safe to call again. */
	public static void apply() {
		forEachItem(item -> ((ItemComponentsAccessor) item).zacs_vanillaplus$setComponents(
				DataComponentMap.builder().addAll(item.components()).set(DataComponents.MAX_STACK_SIZE, STACK_SIZE).build()));
	}

	/** Hands over every item whose stack size changes. The loader's own code then sets it to STACK_SIZE. */
	public static void forEachItem(Consumer<Item> change) {
		VanillaPlusConfig config = VanillaPlusConfig.get();
		if (config.stackableBuckets) {
			change.accept(Items.WATER_BUCKET);
			change.accept(Items.LAVA_BUCKET);
		}
		if (config.stackableSaddles) {
			change.accept(Items.SADDLE);
		}
		if (config.stackableDiscs) {
			// Every music disc, vanilla or from mods that follow the usual "music_disc_" naming.
			for (var entry : BuiltInRegistries.ITEM.entrySet()) {
				if (entry.getKey().location().getPath().startsWith("music_disc_")) {
					change.accept(entry.getValue());
				}
			}
		}
		if (config.stackableSoups) {
			change.accept(Items.MUSHROOM_STEW);
			change.accept(Items.RABBIT_STEW);
			change.accept(Items.BEETROOT_SOUP);
			change.accept(Items.SUSPICIOUS_STEW);
		}
	}
}
