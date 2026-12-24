package com.zacmods.vanillaplus.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.zacmods.vanillaplus.feature.MiningEnchantments;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;

/** Tells the mining enchantments just before and after a player breaks a block. (Fabric API has events for this; this loader only has a "before" one.) */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
	@Shadow
	@Final
	protected ServerPlayer player;
	@Shadow
	protected ServerLevel level;

	@WrapMethod(method = "destroyBlock")
	private boolean zacs_vanillaplus$mining(BlockPos pos, Operation<Boolean> original) {
		BlockState state = level.getBlockState(pos);
		MiningEnchantments.beforeBreak(level, player, pos);
		boolean broke = original.call(pos);
		if (broke) {
			MiningEnchantments.afterBreak(level, player, pos, state);
		}
		return broke;
	}
}
