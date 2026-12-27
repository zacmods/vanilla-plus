package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.deathbox.DeathDrops;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

@Mixin(ServerLevel.class)
abstract class ServerLevelDeathDropsMixin {
	/** Death box: hold back items other mods drop for a dying player (see {@link DeathDrops}). */
	@Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$holdDeathDrops(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (DeathDrops.hold((ServerLevel) (Object) this, entity)) {
			cir.setReturnValue(true);
		}
	}
}
