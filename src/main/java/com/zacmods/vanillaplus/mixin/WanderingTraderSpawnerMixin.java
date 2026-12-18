package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTraderSpawner;

@Mixin(WanderingTraderSpawner.class)
abstract class WanderingTraderSpawnerMixin {
	/**
	 * Wandering Trader switch: with it off, no wandering trader (or its llamas) spawns. Traders already in the
	 * world stay until they leave as usual, and spawn eggs and /summon still work.
	 */
	@Inject(method = "spawn", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$noTrader(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
		if (!VanillaPlusConfig.get().wanderingTrader) {
			cir.setReturnValue(false);
		}
	}
}
