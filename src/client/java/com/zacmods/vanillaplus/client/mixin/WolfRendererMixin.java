package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.client.StayPoseRenderState;
import com.zacmods.vanillaplus.feature.Pets;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.world.entity.animal.wolf.Wolf;

@Mixin(WolfRenderer.class)
abstract class WolfRendererMixin {
	/** A dog on Stay is drawn lying down instead of sitting. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/wolf/Wolf;Lnet/minecraft/client/renderer/entity/state/WolfRenderState;F)V", at = @At("TAIL"))
	private void zacs_vanillaplus$stayPose(Wolf wolf, WolfRenderState state, float partialTick, CallbackInfo ci) {
		boolean lying = VanillaPlusConfig.get().petCommands && wolf.isInSittingPose() && Pets.isStayingForDisplay(wolf);
		((StayPoseRenderState) state).zacs_vanillaplus$setLying(lying);
		if (lying) {
			state.isSitting = false; // the lying pose replaces the sitting one
		}
	}
}
