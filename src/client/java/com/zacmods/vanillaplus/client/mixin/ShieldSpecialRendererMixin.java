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
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.util.Unit;

@Mixin(ShieldSpecialRenderer.class)
abstract class ShieldSpecialRendererMixin {
	@Shadow
	@Final
	private SpriteGetter sprites;
	@Shadow
	@Final
	private ShieldModel model;

	/** While blocking in first person, draw the plain shield half see-through instead. */
	@Inject(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
			at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$seeThrough(DataComponentMap components, PoseStack poseStack, SubmitNodeCollector collector,
			int light, int overlay, boolean foil, int outlineColor, CallbackInfo ci) {
		if (!SeeThroughShield.active()) {
			return;
		}
		SpriteId sprite = Sheets.SHIELD_BASE_NO_PATTERN;
		collector.submitModel(model, Unit.INSTANCE, poseStack, RenderTypes.entityTranslucent(sprite.atlasLocation()), light, overlay,
				SeeThroughShield.TINT, sprites.get(sprite), outlineColor, null);
		ci.cancel();
	}
}
