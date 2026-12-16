package com.zacmods.vanillaplus.feature;

import java.util.HashSet;
import java.util.Set;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * On/off switches for every enchantment, vanilla or from mods. A switched-off enchantment does nothing,
 * even on items that already have it, and the enchanting table stops offering it. Items keep it, so
 * switching it back on restores it. (Books from loot or trades can still carry it; they just do nothing.)
 */
public final class EnchantmentSwitches {
	private static Set<String> cachedFrom;
	private static Set<String> disabled = Set.of();

	private EnchantmentSwitches() {
	}

	public static boolean isOff(Holder<Enchantment> enchantment) {
		Set<String> ids = disabledIds();
		if (ids.isEmpty()) {
			return false;
		}
		return enchantment.unwrapKey().map(key -> ids.contains(key.identifier().toString())).orElse(false);
	}

	private static Set<String> disabledIds() {
		VanillaPlusConfig config = VanillaPlusConfig.get();
		java.util.List<String> list = config.disabledEnchantments;
		if (list == null || list.isEmpty()) {
			return Set.of();
		}
		if (cachedFrom == null || !cachedFrom.equals(new HashSet<>(list))) {
			cachedFrom = new HashSet<>(list);
			disabled = Set.copyOf(cachedFrom);
		}
		return disabled;
	}
}
