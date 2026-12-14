package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.GolemFilters;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.Container;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;

@Mixin(TransportItemsBetweenContainers.class)
abstract class TransportItemsBetweenContainersMixin {
	/** Copper golem item-frame filters: decides whether the golem may put its item in this chest. */
	@Inject(method = "matchesLeavingItemsRequirement", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$itemFrameFilter(PathfinderMob golem, Container container, CallbackInfoReturnable<Boolean> cir) {
		Boolean allowed = GolemFilters.mayLeaveItem(golem, container);
		if (allowed != null) {
			cir.setReturnValue(allowed);
		}
	}
}
