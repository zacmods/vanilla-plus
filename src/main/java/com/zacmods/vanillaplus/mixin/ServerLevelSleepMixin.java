package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

@Mixin(ServerLevel.class)
abstract class ServerLevelSleepMixin {
	/** Sleeping through the night heals half of the health you're missing. */
	@Inject(method = "wakeUpAllPlayers", at = @At("HEAD"))
	private void zacs_vanillaplus$sleepHeals(CallbackInfo ci) {
		if (!VanillaPlusConfig.get().sleepHeals) {
			return;
		}
		for (ServerPlayer player : ((ServerLevel) (Object) this).players()) {
			if (player.isSleeping() && player.isAlive()) {
				player.heal((player.getMaxHealth() - player.getHealth()) * 0.5F);
			}
		}
	}
}
