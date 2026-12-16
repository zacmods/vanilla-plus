package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.client.SeeThroughShield;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Inject(method = "renderItemInHand", at = @At("HEAD"))
	private void zacs_vanillaplus$handsStart(CallbackInfo ci) {
		SeeThroughShield.beginFirstPerson();
	}

	@Inject(method = "renderItemInHand", at = @At("RETURN"))
	private void zacs_vanillaplus$handsEnd(CallbackInfo ci) {
		SeeThroughShield.endFirstPerson();
	}
}
