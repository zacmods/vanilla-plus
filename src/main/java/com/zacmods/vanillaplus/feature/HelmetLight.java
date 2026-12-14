package com.zacmods.vanillaplus.feature;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Lumen (helmets; name not final): the wearer glows like a torch. An invisible light block follows the
 * player's head, moving as they move, and is removed when they stop wearing the helmet, leave or die.
 * Works in air and in water (the light block holds water like a waterlogged slab).
 */
public final class HelmetLight {
	private static final int LIGHT_LEVEL = 14; // same as a torch
	private static final Map<UUID, Placed> PLACED = new HashMap<>();

	private record Placed(ResourceKey<Level> dimension, BlockPos pos) {
	}

	private HelmetLight() {
	}

	public static void tick(ServerPlayer player) {
		boolean wants = VanillaPlusConfig.get().helmetLight && player.isAlive() && !player.isSpectator()
				&& ModEnchantments.level(player, EquipmentSlot.HEAD, ModEnchantments.LUMEN) > 0;
		Placed old = PLACED.get(player.getUUID());
		if (!wants) {
			if (old != null) {
				remove(player.level().getServer(), player.getUUID());
			}
			return;
		}
		ServerLevel level = player.level();
		BlockPos target = BlockPos.containing(player.getEyePosition());
		if (old != null && old.dimension() == level.dimension() && old.pos().equals(target)) {
			return;
		}
		BlockState there = level.getBlockState(target);
		BlockState light = null;
		if (there.isAir()) {
			light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LIGHT_LEVEL);
		} else if (there.is(Blocks.WATER) && there.getFluidState().isSource()) {
			light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LIGHT_LEVEL).setValue(LightBlock.WATERLOGGED, true);
		}
		if (light == null) {
			return; // head is inside something else (a door, tall grass...): keep the old light where it is
		}
		remove(level.getServer(), player.getUUID());
		level.setBlock(target, light, Block.UPDATE_ALL);
		PLACED.put(player.getUUID(), new Placed(level.dimension(), target));
	}

	/** Takes away the player's light, if it is still there. */
	public static void remove(MinecraftServer server, UUID player) {
		Placed old = PLACED.remove(player);
		if (old == null || server == null) {
			return;
		}
		ServerLevel level = server.getLevel(old.dimension());
		if (level == null || !level.isLoaded(old.pos())) {
			return;
		}
		BlockState state = level.getBlockState(old.pos());
		if (state.is(Blocks.LIGHT)) {
			BlockState back = state.getValue(LightBlock.WATERLOGGED) ? Fluids.WATER.defaultFluidState().createLegacyBlock() : Blocks.AIR.defaultBlockState();
			level.setBlock(old.pos(), back, Block.UPDATE_ALL);
		}
	}

	public static void removeAll(MinecraftServer server) {
		for (UUID id : PLACED.keySet().toArray(new UUID[0])) {
			remove(server, id);
		}
	}
}
