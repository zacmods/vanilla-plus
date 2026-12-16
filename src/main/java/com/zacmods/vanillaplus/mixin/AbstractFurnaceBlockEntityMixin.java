package com.zacmods.vanillaplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class AbstractFurnaceBlockEntityMixin {
	@Shadow
	protected NonNullList<ItemStack> items;

	/**
	 * Stackable buckets: a furnace only gives back the empty bucket when its fuel slot runs empty, so a stack
	 * of lava buckets burning there would lose its buckets. Hoppers may only put in one lava bucket at a time.
	 */
	@Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$oneLavaBucket(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (slot == AbstractFurnaceBlockEntity.SLOT_FUEL && stack.is(Items.LAVA_BUCKET) && !items.get(AbstractFurnaceBlockEntity.SLOT_FUEL).isEmpty()) {
			cir.setReturnValue(false);
		}
	}
}
