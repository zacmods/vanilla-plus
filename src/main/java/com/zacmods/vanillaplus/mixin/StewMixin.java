package com.zacmods.vanillaplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SuspiciousStewItem;
import net.minecraft.world.level.Level;

@Mixin({BowlFoodItem.class, SuspiciousStewItem.class})
abstract class StewMixin {
	/**
	 * Stackable soups: vanilla swaps the whole stack for one bowl when you eat, which would throw the rest away.
	 * Keep what's left of the stack and hand back the bowl separately. (From Minecraft 1.21 the game does this itself.)
	 */
	@Inject(method = "finishUsingItem", at = @At("RETURN"), cancellable = true)
	private void zacs_vanillaplus$keepTheRest(ItemStack stack, Level level, LivingEntity eater, CallbackInfoReturnable<ItemStack> cir) {
		ItemStack bowl = cir.getReturnValue();
		if (stack.isEmpty() || bowl == stack || !bowl.is(Items.BOWL)) {
			return;
		}
		if (!level.isClientSide() && !(eater instanceof Player player && player.getInventory().add(bowl))) {
			eater.spawnAtLocation(bowl);
		}
		cir.setReturnValue(stack);
	}
}
