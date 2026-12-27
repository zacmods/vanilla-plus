package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.Pets;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.TamableAnimal;

@Mixin(TamableAnimal.class)
abstract class TamableAnimalMixin {
	/** Stay ends as soon as anything stands the pet up. */
	@Inject(method = "setOrderedToSit", at = @At("HEAD"))
	private void zacs_vanillaplus$endStay(boolean sit, CallbackInfo ci) {
		if (!sit) {
			Pets.onStoodUp((TamableAnimal) (Object) this);
		}
	}
}
