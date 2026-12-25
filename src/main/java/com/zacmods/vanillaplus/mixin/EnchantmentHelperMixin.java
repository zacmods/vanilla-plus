package com.zacmods.vanillaplus.mixin;

import java.util.List;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/** Enchantment switches: a switched-off enchantment counts as level 0 everywhere and isn't offered. */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$offOnItem(Enchantment enchantment, ItemStack item, CallbackInfoReturnable<Integer> cir) {
		if (EnchantmentSwitches.isOff(enchantment)) {
			cir.setReturnValue(0);
		}
	}

	@Inject(method = "getEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/entity/LivingEntity;)I", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$offOnEntity(Enchantment enchantment, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
		if (EnchantmentSwitches.isOff(enchantment)) {
			cir.setReturnValue(0);
		}
	}

	/** Effects (Fire Aspect, Thorns, Protection...) are applied by walking the enchantments: skip switched-off ones. */
	@ModifyVariable(method = "runIterationOnItem", at = @At("HEAD"), argsOnly = true)
	private static EnchantmentHelper.EnchantmentVisitor zacs_vanillaplus$skipOff(EnchantmentHelper.EnchantmentVisitor visitor) {
		return (enchantment, level) -> {
			if (!EnchantmentSwitches.isOff(enchantment)) {
				visitor.accept(enchantment, level);
			}
		};
	}

	/** The enchanting table (and loot that enchants "with levels") picks from this list. */
	@Inject(method = "getAvailableEnchantmentResults", at = @At("RETURN"))
	private static void zacs_vanillaplus$notOffered(int power, ItemStack stack, boolean treasure, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
		cir.getReturnValue().removeIf(offer -> EnchantmentSwitches.isOff(offer.enchantment) || !ModEnchantments.mayOffer(offer.enchantment, stack));
	}
}
