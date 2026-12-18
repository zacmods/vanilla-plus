package com.zacmods.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(FarmlandBlock.class)
abstract class FarmlandBlockMixin {
	/** No crop trampling: landing on farmland never turns it back into dirt. Fall damage still happens. */
	@WrapWithCondition(method = "fallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToBaseBlock(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
	private boolean zacs_vanillaplus$noTrampling(FarmlandBlock self, Entity entity, BlockState state, Level level, BlockPos pos) {
		return !VanillaPlusConfig.get().noCropTrampling;
	}
}
