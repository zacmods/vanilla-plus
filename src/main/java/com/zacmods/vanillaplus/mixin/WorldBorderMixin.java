package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * No World Border: with the setting on, the border does nothing. Everything counts as inside it, nothing is
 * pushed back or clamped to it, it deals no damage, and it isn't drawn (it's always "far away").
 * The game's own hard edge at 30 million blocks still applies.
 */
@Mixin(WorldBorder.class)
abstract class WorldBorderMixin {
	private static boolean zacs_vanillaplus$off() {
		return VanillaPlusConfig.get().noWorldBorder;
	}

	@Inject(method = "isWithinBounds", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$inside(CallbackInfoReturnable<Boolean> cir) {
		if (zacs_vanillaplus$off()) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "isInsideCloseToBorder", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$notClose(CallbackInfoReturnable<Boolean> cir) {
		if (zacs_vanillaplus$off()) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "getDistanceToBorder", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$farAway(CallbackInfoReturnable<Double> cir) {
		if (zacs_vanillaplus$off()) {
			cir.setReturnValue(Double.MAX_VALUE);
		}
	}

	@Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$noWall(CallbackInfoReturnable<VoxelShape> cir) {
		if (zacs_vanillaplus$off()) {
			cir.setReturnValue(Shapes.empty());
		}
	}

	@Inject(method = "clampToBounds(DDD)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$noClampPos(double x, double y, double z, CallbackInfoReturnable<BlockPos> cir) {
		if (zacs_vanillaplus$off()) {
			cir.setReturnValue(BlockPos.containing(x, y, z));
		}
	}

	@Inject(method = "clampVec3ToBound(DDD)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$noClampVec(double x, double y, double z, CallbackInfoReturnable<Vec3> cir) {
		if (zacs_vanillaplus$off()) {
			cir.setReturnValue(new Vec3(x, y, z));
		}
	}
}
