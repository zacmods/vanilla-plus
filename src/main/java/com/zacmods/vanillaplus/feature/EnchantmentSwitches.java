package com.zacmods.vanillaplus.feature;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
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

	public static boolean isOff(Holder<Enchantment> enchantment) {
		return isOff(enchantment.value());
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
		ItemEnchantments on = stack.get(DataComponents.ENCHANTMENTS);
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		boolean hasOff = (on != null && on.keySet().stream().anyMatch(e -> isOff(e)))
				|| (stored != null && stored.keySet().stream().anyMatch(e -> isOff(e)));
		if (!hasOff) {
			return stack;
		}
		EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.removeIf(e -> isOff(e)));
		if (stack.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()) {
			List<Enchantment> choices = BuiltInRegistries.ENCHANTMENT.stream().filter(e -> pool.test(e) && !isOff(e)).toList();
			if (choices.isEmpty()) {
				return stack.transmuteCopy(Items.BOOK, stack.getCount());
			}
			Enchantment pick = choices.get(random.nextInt(choices.size()));
			int level = 1 + random.nextInt(pick.getMaxLevel());
			EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.set(pick, level));
		}
		return stack;
	}

	/** An enchanted book whose enchantments are all switched off (hidden from the creative menu). */
	public static boolean onlySwitchedOff(ItemStack stack) {
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		return stack.is(Items.ENCHANTED_BOOK) && stored != null && !stored.isEmpty() && stored.keySet().stream().allMatch(e -> isOff(e));
	}
}
