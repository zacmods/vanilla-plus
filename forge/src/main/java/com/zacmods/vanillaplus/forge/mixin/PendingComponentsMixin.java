package com.zacmods.vanillaplus.forge.mixin;

import com.zacmods.vanillaplus.feature.Stacking;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

/**
 * Changes stack sizes right after the game works out what every item is like. Forge has an event for this
 * (GatherComponentsEvent), but it only changes what Item.components() says, not the item stacks themselves.
 */
@Mixin(targets = "net.minecraft.core.component.DataComponentInitializers$1")
abstract class PendingComponentsMixin {
	@Shadow
	public abstract ResourceKey<? extends Registry<?>> key();

	@Inject(method = "apply", at = @At("RETURN"))
	private void zacs_vanillaplus$stackSizes(CallbackInfo ci) {
		if (!key().identifier().equals(Registries.ITEM.identifier())) {
			return;
		}
		Stacking.forEachItem(item -> {
			var holder = item.builtInRegistryHolder();
			holder.bindComponents(DataComponentMap.builder().addAll(holder.components()).set(DataComponents.MAX_STACK_SIZE, Stacking.STACK_SIZE).build());
		});
	}
}
