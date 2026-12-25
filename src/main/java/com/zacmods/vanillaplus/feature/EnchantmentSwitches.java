package com.zacmods.vanillaplus.feature;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * On/off switches for every enchantment, vanilla or from mods. A switched-off enchantment is taken out of the
 * game: the enchanting table doesn't offer it, and it's stripped from loot (chests, fishing, mob drops,
 * bartering) and villager trades. An enchanted book that only had switched-off enchantments gets a random
 * enabled one instead. It also disappears from the creative menu (after rejoining the world).
 * Items that already have it keep it, but it does nothing; switching it back on restores it.
 * <p>
 * Retired enchantments: some of ours are also in another mod under that mod's own ID. Hero's Toolkit has its own
 * Pegasus, and two enchantments both called "Pegasus" that never combine on the anvil would only confuse players.
 * So while that mod is installed, ours is retired: the enchanting table doesn't offer it, new loot and trades get
 * the other mod's version at the same level, and its books leave the creative menu. Unlike a switched-off
 * enchantment, items that already have ours keep it and it keeps working. Remove the other mod and ours is back.
 */
public final class EnchantmentSwitches {
	/** Ours, and the other mod's version that replaces it while that mod is installed. */
	private static final Map<String, String> ALSO_IN_OTHER_MODS = Map.of(
			"zacs_vanillaplus:pegasus", "heros_toolkit:pegasus");

	private static Set<String> cachedFrom;
	private static Set<String> disabled = Set.of();
	private static Map<String, String> retired;
	private static Map<String, String> retiredForTesting;

	private EnchantmentSwitches() {
	}

	public static boolean isOff(Holder<Enchantment> enchantment) {
		Set<String> ids = disabledIds();
		if (ids.isEmpty()) {
			return false;
		}
		return enchantment.unwrapKey().map(key -> ids.contains(key.identifier().toString())).orElse(false);
	}

	/** Retired: ours, while another installed mod has its own version (see the class comment). Still works on items. */
	public static boolean isRetired(Holder<Enchantment> enchantment) {
		Map<String, String> map = retired();
		return !map.isEmpty() && enchantment.unwrapKey().map(key -> map.containsKey(key.identifier().toString())).orElse(false);
	}

	/** Kept out of the enchanting table, new loot, trades and the creative menu: switched off or retired. */
	public static boolean isHidden(Holder<Enchantment> enchantment) {
		return isOff(enchantment) || isRetired(enchantment);
	}

	/** Whether anything is switched off or retired at all (most of the time nothing is, and nothing needs doing). */
	public static boolean anyHidden() {
		return anyOff() || !retired().isEmpty();
	}

	private static Map<String, String> retired() {
		if (retiredForTesting != null) {
			return retiredForTesting;
		}
		if (retired == null) {
			Map<String, String> found = new HashMap<>();
			ALSO_IN_OTHER_MODS.forEach((ours, theirs) -> {
				if (Platform.get().isModLoaded(theirs.substring(0, theirs.indexOf(':')))) {
					found.put(ours, theirs);
				}
			});
			retired = Map.copyOf(found);
		}
		return retired;
	}

	/** Game tests only: pretend these are retired (ours to theirs), or pass null to go back to the installed mods. */
	public static void setRetiredForTesting(Map<String, String> map) {
		retiredForTesting = map;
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
	 * Takes switched-off enchantments off a freshly made item (loot, a trade), and swaps retired ones for the other
	 * mod's version at the same level. An enchanted book left with none gets a random enabled enchantment from
	 * {@code pool} instead, or turns into a plain book if there is none.
	 * Changes the stack in place, and returns the item to use (a new stack only in the plain-book case).
	 */
	public static ItemStack clean(ItemStack stack, RegistryAccess registries, RandomSource random, TagKey<Enchantment> pool) {
		if (stack.isEmpty() || !anyHidden()) {
			return stack;
		}
		ItemEnchantments on = stack.get(DataComponents.ENCHANTMENTS);
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		boolean hasHidden = (on != null && on.keySet().stream().anyMatch(EnchantmentSwitches::isHidden))
				|| (stored != null && stored.keySet().stream().anyMatch(EnchantmentSwitches::isHidden));
		if (!hasHidden) {
			return stack;
		}
		Registry<Enchantment> registry = registries.lookupOrThrow(Registries.ENCHANTMENT);
		ItemEnchantments before = EnchantmentHelper.getEnchantmentsForCrafting(stack);
		for (Holder<Enchantment> enchantment : before.keySet()) {
			if (!isRetired(enchantment)) {
				continue;
			}
			int level = before.getLevel(enchantment);
			String theirs = retired().get(enchantment.unwrapKey().orElseThrow().identifier().toString());
			registry.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(theirs))).ifPresent(replacement ->
					EnchantmentHelper.updateEnchantments(stack, enchantments ->
							enchantments.set(replacement, Math.max(level, enchantments.getLevel(replacement)))));
		}
		EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.removeIf(EnchantmentSwitches::isHidden));
		if (stack.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()) {
			List<Holder<Enchantment>> choices = registry.get(pool).map(set -> set.stream().filter(e -> !isHidden(e)).toList()).orElse(List.of());
			if (choices.isEmpty()) {
				return stack.transmuteCopy(Items.BOOK, stack.getCount());
			}
			Holder<Enchantment> pick = choices.get(random.nextInt(choices.size()));
			int level = 1 + random.nextInt(pick.value().getMaxLevel());
			EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.set(pick, level));
		}
		return stack;
	}

	/** An enchanted book whose enchantments are all switched off or retired (hidden from the creative menu). */
	public static boolean onlySwitchedOff(ItemStack stack) {
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		return stack.is(Items.ENCHANTED_BOOK) && stored != null && !stored.isEmpty() && stored.keySet().stream().allMatch(EnchantmentSwitches::isHidden);
	}
}
