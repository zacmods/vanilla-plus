package com.zacmods.vanillaplus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zacmods.vanillaplus.client.HealthBar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** Mob health above the mob: shown in the mob's name tag line. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin<T extends Entity> {
	@Shadow
	protected abstract boolean shouldShowName(T entity);

	@Shadow
	protected abstract void renderNameTag(T entity, Component name, PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick);

	/** A mob whose name isn't showing gets a name tag that is only the bar. */
	@Inject(method = "render", at = @At("TAIL"))
	private void zacs_vanillaplus$healthBar(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
		if (!shouldShowName(entity) && HealthBar.of(entity) != null) {
			renderNameTag(entity, CommonComponents.EMPTY, poseStack, buffers, light, partialTick);
		}
	}

	@ModifyVariable(method = "renderNameTag", at = @At("HEAD"), argsOnly = true)
	private Component zacs_vanillaplus$addHealthBar(Component name, T entity) {
		return HealthBar.withBar(entity, name);
	}
}
