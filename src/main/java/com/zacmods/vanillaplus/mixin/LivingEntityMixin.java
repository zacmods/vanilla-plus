package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.BoomShield;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	/** Boom Shield: less damage from the Warden's sonic boom. */
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float zacs_vanillaplus$boomShield(float amount, ServerLevel level, DamageSource source, float originalAmount) {
		return BoomShield.adjust((LivingEntity) (Object) this, source, amount);
	}
}
