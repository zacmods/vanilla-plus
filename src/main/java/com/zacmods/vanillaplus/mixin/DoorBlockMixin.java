package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.DoubleDoors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

@Mixin(DoorBlock.class)
abstract class DoorBlockMixin {
	/** Double doors: after a player opens or closes a door, its partner follows. */
	@Inject(method = "use", at = @At("RETURN"))
	private void zacs_vanillaplus$partner(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		DoubleDoors.afterDoor(level, pos, player);
	}
}
