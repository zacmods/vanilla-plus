package com.zacmods.vanillaplus.feature;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import java.util.List;
import java.util.Map;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * On/off switches for every enchantment, vanilla or from mods. A switched-off enchantment is taken out of the
 * game: the enchanting table doesn't offer it, and it's stripped from loot (chests, fishing, mob drops,
 * bartering) and villager trades. An enchanted book that only had switched-off enchantments gets a random
 * enabled one instead. It also disappears from the creative menu (after rejoining the world).
 * Items that already have it keep it, but it does nothing; switching it back on restores it.
 */
public final class EnchantmentSwitches {
	private static Set<String> cachedFrom;
	private static Set<String> disabled = Set.of();

	private EnchantmentSwitches() {
	}

	public static boolean isOff(Enchantment enchantment) {
		Set<String> ids = disabledIds();
		return !ids.isEmpty() && ids.contains(String.valueOf(BuiltInRegistries.ENCHANTMENT.getKey(enchantment)));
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

	/** Whether any enchantment is switched off at all (most of the time none are, and nothing needs doing). */
	public static boolean anyOff() {
		return !disabledIds().isEmpty();
	}

	/**
	 * Takes switched-off enchantments off a freshly made item (loot, a trade). An enchanted book left with none
	 * gets a random enabled enchantment that fits {@code pool} instead, or turns into a plain book if there is none.
	 * Changes the stack in place, and returns the item to use (a new stack only in the plain-book case).
	 */
	public static ItemStack clean(ItemStack stack, RandomSource random, Predicate<Enchantment> pool) {
		if (stack.isEmpty() || !anyOff()) {
			return stack;
		}
		Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
		if (!enchantments.keySet().removeIf(EnchantmentSwitches::isOff)) {
			return stack;
		}
		if (stack.is(Items.ENCHANTED_BOOK)) {
			if (enchantments.isEmpty()) {
				List<Enchantment> choices = BuiltInRegistries.ENCHANTMENT.stream().filter(e -> pool.test(e) && !isOff(e)).toList();
				if (choices.isEmpty()) {
					return new ItemStack(Items.BOOK, stack.getCount());
				}
				Enchantment pick = choices.get(random.nextInt(choices.size()));
				enchantments.put(pick, 1 + random.nextInt(pick.getMaxLevel()));
			}
			stack.removeTagKey(EnchantedBookItem.TAG_STORED_ENCHANTMENTS); // setting them only ever adds to a book
		}
		EnchantmentHelper.setEnchantments(enchantments, stack);
		return stack;
	}

	/** An enchanted book whose enchantments are all switched off (hidden from the creative menu). */
	public static boolean onlySwitchedOff(ItemStack stack) {
		if (!stack.is(Items.ENCHANTED_BOOK)) {
			return false;
		}
		Map<Enchantment, Integer> stored = EnchantmentHelper.getEnchantments(stack);
		return !stored.isEmpty() && stored.keySet().stream().allMatch(EnchantmentSwitches::isOff);
	}
}
