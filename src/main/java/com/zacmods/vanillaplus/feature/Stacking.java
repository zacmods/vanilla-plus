package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;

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

	public static void register() {
		DefaultItemComponentEvents.MODIFY.register(context -> {
			VanillaPlusConfig config = VanillaPlusConfig.get();
			if (config.stackableBuckets) {
				for (Item item : new Item[] {Items.WATER_BUCKET, Items.LAVA_BUCKET}) {
					context.modify(item, builder -> builder.set(DataComponents.MAX_STACK_SIZE, STACK_SIZE));
				}
			}
			if (config.stackableSaddles) {
				context.modify(Items.SADDLE, builder -> builder.set(DataComponents.MAX_STACK_SIZE, STACK_SIZE));
			}
			if (config.stackableDiscs) {
				// Every music disc, vanilla or from mods that follow the usual "music_disc_" naming.
				for (var entry : BuiltInRegistries.ITEM.entrySet()) {
					if (entry.getKey().identifier().getPath().startsWith("music_disc_")) {
						context.modify(entry.getValue(), builder -> builder.set(DataComponents.MAX_STACK_SIZE, STACK_SIZE));
					}
				}
			}
			if (config.stackableSoups) {
				for (Item item : new Item[] {Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW}) {
					context.modify(item, builder -> builder.set(DataComponents.MAX_STACK_SIZE, STACK_SIZE));
				}
			}
		});
	}
}
