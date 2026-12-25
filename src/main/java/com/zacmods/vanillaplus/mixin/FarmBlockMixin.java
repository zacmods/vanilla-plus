package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.level.block.FarmBlock;

/**
 * No crop trampling: landing on farmland never turns it back into dirt. Fall damage still happens, and farmland
 * still dries out or goes under a block as usual.
 */
@Mixin(FarmBlock.class)
abstract class FarmBlockMixin {
	/** True while something is landing on farmland. */
	@Unique
	private static final ThreadLocal<Boolean> zacs_vanillaplus$LANDING = ThreadLocal.withInitial(() -> false);

	@Inject(method = "fallOn", at = @At("HEAD"))
	private void zacs_vanillaplus$landing(CallbackInfo ci) {
		zacs_vanillaplus$LANDING.set(true);
	}

	@Inject(method = "fallOn", at = @At("RETURN"))
	private void zacs_vanillaplus$landed(CallbackInfo ci) {
		zacs_vanillaplus$LANDING.set(false);
	}

	@Inject(method = "turnToDirt", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$noTrampling(CallbackInfo ci) {
		if (zacs_vanillaplus$LANDING.get() && VanillaPlusConfig.get().noCropTrampling) {
			ci.cancel();
		}
	}
}
