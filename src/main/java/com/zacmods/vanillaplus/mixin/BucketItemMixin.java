package com.zacmods.vanillaplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Mixin(BucketItem.class)
abstract class BucketItemMixin {
	/**
	 * Stackable buckets: pouring one bucket from a stack must not swap the whole stack for one empty bucket.
	 * Take one off the stack and hand back an empty bucket separately.
	 */
	@Inject(method = "getEmptySuccessItem", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$pourOneFromStack(ItemStack stack, Player player, CallbackInfoReturnable<ItemStack> cir) {
		if (stack.getCount() > 1 && !player.getAbilities().instabuild) {
			stack.shrink(1);
			ItemStack empty = new ItemStack(Items.BUCKET);
			if (!player.getInventory().add(empty)) {
				player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), empty));
			}
			cir.setReturnValue(stack);
		}
	}
}
