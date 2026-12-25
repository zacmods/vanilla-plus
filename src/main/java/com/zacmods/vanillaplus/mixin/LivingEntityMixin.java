package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.BoomShield;
import com.zacmods.vanillaplus.feature.FrogLegs;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	/** Boom Shield: less damage from the Warden's sonic boom. */
	@ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
	private float zacs_vanillaplus$boomShield(float amount, DamageSource source, float originalAmount) {
		return BoomShield.adjust((LivingEntity) (Object) this, source, amount);
	}

	/** Frog Legs: jumps like the potion. */
	@Inject(method = "getJumpBoostPower", at = @At("RETURN"), cancellable = true)
	private void zacs_vanillaplus$frogLegsJump(CallbackInfoReturnable<Float> cir) {
		float boost = FrogLegs.jumpBoost((LivingEntity) (Object) this);
		if (boost > 0.0F) {
			cir.setReturnValue(cir.getReturnValueF() + boost);
		}
	}

	/** Frog Legs: lands like the potion. */
	@ModifyVariable(method = "calculateFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float zacs_vanillaplus$frogLegsLand(float distance) {
		return distance - FrogLegs.safeFall((LivingEntity) (Object) this);
	}
}
