package com.zacmods.vanillaplus.neoforge.mixin;

import com.zacmods.vanillaplus.feature.MiningEnchantments;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

	/** What the block was, from just before it broke. */
	@Unique
	private BlockState zacs_vanillaplus$before;

	@Inject(method = "destroyBlock", at = @At("HEAD"))
	private void zacs_vanillaplus$beforeBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		zacs_vanillaplus$before = level.getBlockState(pos);
		MiningEnchantments.beforeBreak(level, player, pos);
	}

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void zacs_vanillaplus$afterBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			MiningEnchantments.afterBreak(level, player, pos, zacs_vanillaplus$before);
		}
	}
}
