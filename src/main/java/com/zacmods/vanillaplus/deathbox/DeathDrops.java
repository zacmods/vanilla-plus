package com.zacmods.vanillaplus.deathbox;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Items that other mods drop for a dying player, such as Trinkets slots (Wearable Relics' amulets),
 * go into the death box too.
 *
 * <p>Those mods drop their items while the game runs the player's death drops, before the main
 * inventory is spilled. From {@link #begin} until {@link #finish}, items the dying player's level
 * would spawn are held back here instead; the death box then takes them, or they are put back in
 * the world exactly as they were. Runs on the server thread only.
 */
public final class DeathDrops {
	private static ServerPlayer dying;
	private static final List<ItemEntity> HELD = new ArrayList<>();

	private DeathDrops() {
	}

	/** The player's death drops are starting. */
	public static void begin(ServerPlayer player) {
		release(); // never carry anything over from an earlier death
		dying = player;
	}

	/** Called when {@code level} is about to spawn {@code entity}. True if it was held back. */
	public static boolean hold(ServerLevel level, Entity entity) {
		if (dying == null || !(entity instanceof ItemEntity item) || level != dying.level()) {
			return false;
		}
		HELD.add(item);
		return true;
	}

	/** Stops holding items back and hands over copies of what was held. Call {@link #release} if they don't go in a box. */
	public static List<ItemStack> finish() {
		dying = null;
		List<ItemStack> stacks = new ArrayList<>();
		for (ItemEntity item : HELD) {
			if (!item.getItem().isEmpty()) {
				stacks.add(item.getItem().copy());
			}
		}
		return stacks;
	}

	/** The held items went into a box: forget them. */
	public static void stored() {
		HELD.clear();
	}

	/** Stops holding items back and spawns anything still held, as the other mod meant to. */
	public static void release() {
		dying = null;
		List<ItemEntity> held = new ArrayList<>(HELD);
		HELD.clear();
		for (ItemEntity item : held) {
			item.level().addFreshEntity(item);
		}
	}
}
