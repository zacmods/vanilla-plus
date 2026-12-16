package com.zacmods.vanillaplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.inventory.FurnaceFuelSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Mixin(FurnaceFuelSlot.class)
abstract class FurnaceFuelSlotMixin {
	/** Stackable buckets: the furnace fuel slot holds one lava bucket at a time (see the furnace mixin). */
	@Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$oneLavaBucket(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		if (stack.is(Items.LAVA_BUCKET)) {
			cir.setReturnValue(1);
		}
	}
}
