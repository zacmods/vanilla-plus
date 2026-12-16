package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.FastLeafDecay;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(LeavesBlock.class)
abstract class LeavesBlockMixin {
	/** Fast leaf decay: after vanilla updates a leaf's distance from the nearest log. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void zacs_vanillaplus$fastDecay(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		FastLeafDecay.afterUpdate(level, pos, random);
	}
}
