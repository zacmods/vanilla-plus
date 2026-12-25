package com.zacmods.vanillaplus.mixin;

import java.util.stream.Stream;

import com.zacmods.vanillaplus.feature.EnchantmentSwitches;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Enchantment switches: a switched-off enchantment counts as level 0 everywhere and isn't offered. A retired one still works but isn't offered. */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$offOnItem(Holder<Enchantment> enchantment, ItemInstance item, CallbackInfoReturnable<Integer> cir) {
		if (EnchantmentSwitches.isOff(enchantment)) {
			cir.setReturnValue(0);
		}
	}

	@Inject(method = "getEnchantmentLevel", at = @At("HEAD"), cancellable = true)
	private static void zacs_vanillaplus$offOnEntity(Holder<Enchantment> enchantment, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
		if (EnchantmentSwitches.isOff(enchantment)) {
			cir.setReturnValue(0);
		}
	}

	/** Effects (Fire Aspect, Thorns, Protection, Looting...) are applied by walking the enchantments: skip switched-off ones. */
	@ModifyVariable(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V", at = @At("HEAD"), argsOnly = true)
	private static EnchantmentHelper.EnchantmentVisitor zacs_vanillaplus$skipOff(EnchantmentHelper.EnchantmentVisitor visitor) {
		return (enchantment, level) -> {
			if (!EnchantmentSwitches.isOff(enchantment)) {
				visitor.accept(enchantment, level);
			}
		};
	}

	@ModifyVariable(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V", at = @At("HEAD"), argsOnly = true)
	private static EnchantmentHelper.EnchantmentInSlotVisitor zacs_vanillaplus$skipOffInSlot(EnchantmentHelper.EnchantmentInSlotVisitor visitor) {
		return (enchantment, level, item) -> {
			if (!EnchantmentSwitches.isOff(enchantment)) {
				visitor.accept(enchantment, level, item);
			}
		};
	}

	/** The enchanting table (and loot that enchants "with levels") picks from this list. Retired ones aren't offered either. */
	@ModifyVariable(method = "getAvailableEnchantmentResults", at = @At("HEAD"), argsOnly = true)
	private static Stream<Holder<Enchantment>> zacs_vanillaplus$notOffered(Stream<Holder<Enchantment>> candidates) {
		return candidates.filter(enchantment -> !EnchantmentSwitches.isHidden(enchantment));
	}
}
