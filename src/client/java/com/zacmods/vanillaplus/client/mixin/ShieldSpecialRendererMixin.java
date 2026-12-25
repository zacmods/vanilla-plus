package com.zacmods.vanillaplus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zacmods.vanillaplus.client.SeeThroughShield;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.MaterialSet;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemDisplayContext;

@Mixin(ShieldSpecialRenderer.class)
abstract class ShieldSpecialRendererMixin {
	@Shadow
	@Final
	private MaterialSet materials;
	@Shadow
	@Final
	private ShieldModel model;

	/** While blocking in first person, draw the plain shield half see-through instead. */
	@Inject(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
			at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$seeThrough(DataComponentMap components, ItemDisplayContext displayContext, PoseStack poseStack, SubmitNodeCollector collector,
			int light, int overlay, boolean foil, int outlineColor, CallbackInfo ci) {
		if (!SeeThroughShield.active()) {
			return;
		}
		Material sprite = ModelBakery.NO_PATTERN_SHIELD;
		poseStack.pushPose();
		poseStack.scale(1.0F, -1.0F, -1.0F); // the model is stored upside down; vanilla turns it the same way
		collector.submitModel(model, Unit.INSTANCE, poseStack, RenderTypes.entityTranslucent(sprite.atlasLocation()), light, overlay,
				SeeThroughShield.TINT, materials.get(sprite), outlineColor, null);
		poseStack.popPose();
		ci.cancel();
	}
}
