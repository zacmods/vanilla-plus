package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.client.HealthBar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	/** Mob health above the mob: shown in the mob's name tag line. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
	private void zacs_vanillaplus$healthBar(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		HealthBar.apply(entity, state, partialTick);
	}
}
