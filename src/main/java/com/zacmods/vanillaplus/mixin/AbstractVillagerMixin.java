package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.PegasusUpgrade;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	/**
	 * Enchantment switches: no villager or wandering trader sells a switched-off enchantment. Offers are cleaned
	 * whenever they're read, so villagers that already had such a trade lose it too (a book gets a random
	 * enabled enchantment instead).
	 * Also swaps the old Chocolate Box Pegasus in existing trades for the shared one, at the same level.
	 */
	@Inject(method = "getOffers", at = @At("RETURN"))
	private void zacs_vanillaplus$cleanOffers(CallbackInfoReturnable<MerchantOffers> cir) {
		if (!(((Entity) (Object) this).level() instanceof ServerLevel level) || cir.getReturnValue() == null) {
			return;
		}
		for (MerchantOffer offer : cir.getReturnValue()) {
			PegasusUpgrade.upgrade(offer.getResult(), level.registryAccess());
			if (EnchantmentSwitches.anyOff()) {
				EnchantmentSwitches.clean(offer.getResult(), level.registryAccess(), level.getRandom(), EnchantmentTags.TRADEABLE);
			}
		}
	}
}
