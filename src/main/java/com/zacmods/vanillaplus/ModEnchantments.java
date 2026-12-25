package com.zacmods.vanillaplus;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The mod's enchantments: which items take them, how rare they are and what they cost. What they do is in the
 * classes that read their level. (From Minecraft 1.21 these are data files.)
 */
public final class ModEnchantments {
	/** By name, for each loader's entry point to register. */
	public static final Map<String, Enchantment> ALL = new LinkedHashMap<>();

	private static final TagKey<Item> AREA_MINER_ITEMS = TagKey.create(Registries.ITEM, VanillaPlus.id("enchantable/area_miner"));

	// name, items, rarity, max level, cheapest and dearest cost at level I, more per level, slot
	public static final Enchantment PEGASUS = add("pegasus", EnchantmentCategory.ARMOR_FEET, null, Enchantment.Rarity.RARE, 3, 10, 25, 10, EquipmentSlot.FEET);
	public static final Enchantment LUMEN = add("lumen", EnchantmentCategory.ARMOR_HEAD, null, Enchantment.Rarity.RARE, 1, 15, 45, 0, EquipmentSlot.HEAD);
	public static final Enchantment BOOM_SHIELD = add("boom_shield", EnchantmentCategory.ARMOR_CHEST, null, Enchantment.Rarity.RARE, 4, 10, 25, 10, EquipmentSlot.CHEST);
	public static final Enchantment VEIN_MINER = add("vein_miner", EnchantmentCategory.DIGGER, ItemTags.PICKAXES, Enchantment.Rarity.VERY_RARE, 1, 20, 60, 0, EquipmentSlot.MAINHAND);
	public static final Enchantment AREA_MINER = add("area_miner", EnchantmentCategory.DIGGER, AREA_MINER_ITEMS, Enchantment.Rarity.VERY_RARE, 3, 15, 65, 10, EquipmentSlot.MAINHAND);
	public static final Enchantment LUMBERJACK = add("lumberjack", EnchantmentCategory.DIGGER, ItemTags.AXES, Enchantment.Rarity.VERY_RARE, 1, 20, 60, 0, EquipmentSlot.MAINHAND);
	public static final Enchantment FROG_LEGS = add("frog_legs", EnchantmentCategory.ARMOR_LEGS, null, Enchantment.Rarity.RARE, 2, 10, 25, 10, EquipmentSlot.LEGS);
	public static final Enchantment NIGHT_VISION = add("night_vision", EnchantmentCategory.ARMOR_HEAD, null, Enchantment.Rarity.RARE, 1, 15, 45, 0, EquipmentSlot.HEAD);

	private ModEnchantments() {
	}

	private static Enchantment add(String name, EnchantmentCategory category, TagKey<Item> only, Enchantment.Rarity rarity, int maxLevel, int minCost, int maxCost, int costPerLevel, EquipmentSlot slot) {
		Enchantment enchantment = new ModEnchantment(category, only, rarity, maxLevel, minCost, maxCost, costPerLevel, slot);
		ALL.put(name, enchantment);
		return enchantment;
	}

	/** Whether the enchanting table may offer this on the item. The game itself only looks at the category (any digging tool, say). */
	public static boolean mayOffer(Enchantment enchantment, ItemStack stack) {
		return !(enchantment instanceof ModEnchantment ours) || stack.is(Items.BOOK) || ours.canEnchant(stack);
	}

	private static final class ModEnchantment extends Enchantment {
		/** The items of the category this goes on, or null for all of them. */
		private final TagKey<Item> only;
		private final int maxLevel;
		private final int minCost;
		private final int maxCost;
		private final int costPerLevel;

		ModEnchantment(EnchantmentCategory category, TagKey<Item> only, Rarity rarity, int maxLevel, int minCost, int maxCost, int costPerLevel, EquipmentSlot slot) {
			super(rarity, category, new EquipmentSlot[] {slot});
			this.only = only;
			this.maxLevel = maxLevel;
			this.minCost = minCost;
			this.maxCost = maxCost;
			this.costPerLevel = costPerLevel;
		}

		@Override
		public int getMaxLevel() {
			return maxLevel;
		}

		@Override
		public int getMinCost(int level) {
			return minCost + costPerLevel * (level - 1);
		}

		@Override
		public int getMaxCost(int level) {
			return maxCost + costPerLevel * (level - 1);
		}

		@Override
		public boolean canEnchant(ItemStack stack) {
			return only == null ? super.canEnchant(stack) : stack.is(only);
		}

		/** Vein Miner and Area Miner can't go on the same tool. */
		@Override
		protected boolean checkCompatibility(Enchantment other) {
			return super.checkCompatibility(other) && !(isMining(this) && isMining(other));
		}

		private static boolean isMining(Enchantment enchantment) {
			return enchantment == VEIN_MINER || enchantment == AREA_MINER;
		}
	}

	/** Level of the enchantment on the stack, or 0. */
	public static int level(ItemStack stack, Enchantment enchantment) {
		return stack.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
	}

	public static int level(LivingEntity entity, EquipmentSlot slot, Enchantment enchantment) {
		return level(entity.getItemBySlot(slot), enchantment);
	}
}
