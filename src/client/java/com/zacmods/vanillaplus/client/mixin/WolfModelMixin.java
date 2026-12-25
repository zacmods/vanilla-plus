package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.feature.Pets;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.Wolf;

/**
 * The lying-down pose for a dog on Stay: the whole dog sinks to the ground, its legs fold forward under it
 * like a dog lying on its belly, its head drops a little and its tail lies flat behind it.
 */
@Mixin(WolfModel.class)
abstract class WolfModelMixin {
	@Unique
	private static final float HALF_PI = (float) (Math.PI / 2.0);
	/** How far the dog sinks. Model units are 1/16 of a block, +y is down, and a dog's legs are 8 long. */
	@Unique
	private static final float SINK = 6.5F;

	@Shadow
	@Final
	private ModelPart head;
	@Shadow
	@Final
	private ModelPart body;
	@Shadow
	@Final
	private ModelPart upperBody;
	@Shadow
	@Final
	private ModelPart rightHindLeg;
	@Shadow
	@Final
	private ModelPart leftHindLeg;
	@Shadow
	@Final
	private ModelPart rightFrontLeg;
	@Shadow
	@Final
	private ModelPart leftFrontLeg;
	@Shadow
	@Final
	private ModelPart tail;

	@Unique
	private static boolean zacs_vanillaplus$lying(Wolf wolf) {
		return VanillaPlusConfig.get().petCommands && wolf.isInSittingPose() && Pets.isStayingForDisplay(wolf);
	}

	/** The lying pose starts from the standing one, not the sitting one. */
	@Redirect(method = "prepareMobModel(Lnet/minecraft/world/entity/animal/Wolf;FFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Wolf;isInSittingPose()Z"))
	private boolean zacs_vanillaplus$notSitting(Wolf wolf) {
		return wolf.isInSittingPose() && !zacs_vanillaplus$lying(wolf);
	}

	@Inject(method = "prepareMobModel(Lnet/minecraft/world/entity/animal/Wolf;FFF)V", at = @At("TAIL"))
	private void zacs_vanillaplus$lieDown(Wolf wolf, float walk, float walkSpeed, float partialTick, CallbackInfo ci) {
		boolean lying = zacs_vanillaplus$lying(wolf);
		// Vanilla never moves these back by itself. A puppy's head is drawn full size, the rest of it half size.
		head.y = head.getInitialPose().y + (lying ? wolf.isBaby() ? SINK / 2.0F : SINK : 0.0F);
		rightHindLeg.yRot = lying ? 0.25F : 0.0F;
		leftHindLeg.yRot = lying ? -0.25F : 0.0F;
		if (!lying) {
			return;
		}
		for (ModelPart part : new ModelPart[] {body, upperBody, tail, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
			part.y += SINK;
		}
		rightFrontLeg.xRot = -HALF_PI;
		leftFrontLeg.xRot = -HALF_PI;
		rightHindLeg.xRot = -HALF_PI + 0.15F;
		leftHindLeg.xRot = -HALF_PI + 0.15F;
	}

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Wolf;FFFFF)V", at = @At("TAIL"))
	private void zacs_vanillaplus$headAndTail(Wolf wolf, float walk, float walkSpeed, float age, float headYaw, float headPitch, CallbackInfo ci) {
		if (zacs_vanillaplus$lying(wolf)) {
			head.xRot += 0.1F;
			tail.xRot = 1.35F;
		}
	}
}
