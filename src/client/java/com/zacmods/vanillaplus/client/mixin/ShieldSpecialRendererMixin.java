package com.zacmods.vanillaplus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zacmods.vanillaplus.client.SeeThroughShield;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemDisplayContext;

@Mixin(ShieldSpecialRenderer.class)
abstract class ShieldSpecialRendererMixin {
	@Shadow
	@Final
	private ShieldModel model;

	/** While blocking in first person, draw the plain shield half see-through instead. */
	@Inject(method = "render(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIZ)V",
			at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$seeThrough(DataComponentMap components, ItemDisplayContext displayContext, PoseStack poseStack,
			MultiBufferSource buffers, int light, int overlay, boolean foil, CallbackInfo ci) {
		if (!SeeThroughShield.active()) {
			return;
		}
		poseStack.pushPose();
		poseStack.scale(1.0F, -1.0F, -1.0F); // the model is stored upside down, as vanilla's own drawing allows for
		model.renderToBuffer(poseStack, ModelBakery.NO_PATTERN_SHIELD.buffer(buffers, RenderType::entityTranslucent), light, overlay, SeeThroughShield.TINT);
		poseStack.popPose();
		ci.cancel();
	}
}
