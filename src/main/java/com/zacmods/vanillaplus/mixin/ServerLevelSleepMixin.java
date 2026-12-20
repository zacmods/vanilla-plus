package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.SleepHealing;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;

@Mixin(ServerLevel.class)
abstract class ServerLevelSleepMixin {
	/** Sleeping through the night heals half of the health you're missing. */
	@Inject(method = "wakeUpAllPlayers", at = @At("HEAD"))
	private void zacs_vanillaplus$sleepHeals(CallbackInfo ci) {
		((ServerLevel) (Object) this).players().stream().filter(p -> p.isSleeping()).forEach(SleepHealing::onNightSkipped);
	}
}
