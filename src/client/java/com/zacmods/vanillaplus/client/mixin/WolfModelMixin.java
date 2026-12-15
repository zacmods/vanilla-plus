package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.client.StayPoseRenderState;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.WolfRenderState;

/**
 * The lying-down pose for a dog on Stay: the whole dog sinks to the ground, its legs fold forward under it
 * like a dog lying on its belly, its head drops a little and its tail lies flat behind it.
 */
@Mixin(WolfModel.class)
abstract class WolfModelMixin {
	private static final float HALF_PI = (float) (Math.PI / 2.0);

	@Shadow
	@Final
	protected ModelPart head;
	@Shadow
	@Final
	protected ModelPart rightHindLeg;
	@Shadow
	@Final
	protected ModelPart leftHindLeg;
	@Shadow
	@Final
	protected ModelPart rightFrontLeg;
	@Shadow
	@Final
	protected ModelPart leftFrontLeg;
	@Shadow
	@Final
	protected ModelPart tail;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/WolfRenderState;)V", at = @At("TAIL"))
	private void zacs_vanillaplus$lieDown(WolfRenderState state, CallbackInfo ci) {
		if (!((StayPoseRenderState) state).zacs_vanillaplus$isLying()) {
			return;
		}
		// Model units are 1/16 of a block, and +y is down. A grown dog's legs are 8 long; a puppy's about half.
		((EntityModel<?>) (Object) this).root().y += state.isBaby ? 3.5F : 6.5F;
		rightFrontLeg.xRot = -HALF_PI;
		leftFrontLeg.xRot = -HALF_PI;
		rightHindLeg.xRot = -HALF_PI + 0.15F;
		leftHindLeg.xRot = -HALF_PI + 0.15F;
		rightHindLeg.yRot = 0.25F;
		leftHindLeg.yRot = -0.25F;
		head.xRot += 0.25F;
		tail.xRot = 1.35F;
	}
}
