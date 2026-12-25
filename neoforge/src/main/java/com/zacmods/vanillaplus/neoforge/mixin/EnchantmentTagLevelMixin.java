package com.zacmods.vanillaplus.neoforge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.zacmods.vanillaplus.feature.EnchantmentSwitches;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Enchantment switches: NeoForge asks items for their enchantments through this method of its own in places, skipping the one EnchantmentHelperMixin changes. */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentTagLevelMixin {
	@Inject(method = "getTagEnchantmentLevel", at = @At("HEAD"), cancellable = true, remap = false)
	private static void zacs_vanillaplus$offOnItem(Enchantment enchantment, ItemStack item, CallbackInfoReturnable<Integer> cir) {
		if (EnchantmentSwitches.isOff(enchantment)) {
			cir.setReturnValue(0);
		}
	}
}
