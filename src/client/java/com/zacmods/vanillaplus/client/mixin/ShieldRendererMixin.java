package com.zacmods.vanillaplus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zacmods.vanillaplus.client.SeeThroughShield;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** This is what draws shields (and chests, banners and the like) as items. */
@Mixin(BlockEntityWithoutLevelRenderer.class)
abstract class ShieldRendererMixin {
	@Shadow
	private ShieldModel shieldModel;

	/** While blocking in first person, draw the plain shield half see-through instead. */
	@Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$seeThrough(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
			MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
		if (!SeeThroughShield.active() || !stack.is(Items.SHIELD)) {
			return;
		}
		poseStack.pushPose();
		poseStack.scale(1.0F, -1.0F, -1.0F); // the model is stored upside down, as vanilla's own drawing allows for
		shieldModel.renderToBuffer(poseStack, ModelBakery.NO_PATTERN_SHIELD.buffer(buffers, RenderType::entityTranslucent), light, overlay, 1.0F, 1.0F, 1.0F, SeeThroughShield.ALPHA);
		poseStack.popPose();
		ci.cancel();
	}
}
