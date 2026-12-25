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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The mod's enchantments: which items take them, how rare they are and what they cost. What they do is in the
 * classes that read their level. (From Minecraft 1.21 these are data files.)
 */
public final class ModEnchantments {
	/** By name, for each loader's entry point to register. */
	public static final Map<String, Enchantment> ALL = new LinkedHashMap<>();

	private static final TagKey<Item> AREA_MINER_ITEMS = TagKey.create(Registries.ITEM, VanillaPlus.id("enchantable/area_miner"));

	// name, items, weight, max level, cheapest and dearest cost at level I, more per level, anvil cost, slot
	public static final Enchantment PEGASUS = add("pegasus", ItemTags.FOOT_ARMOR_ENCHANTABLE, 2, 3, 10, 25, 10, 4, EquipmentSlot.FEET);
	public static final Enchantment LUMEN = add("lumen", ItemTags.HEAD_ARMOR_ENCHANTABLE, 2, 1, 15, 45, 0, 4, EquipmentSlot.HEAD);
	public static final Enchantment BOOM_SHIELD = add("boom_shield", ItemTags.CHEST_ARMOR_ENCHANTABLE, 2, 4, 10, 25, 10, 4, EquipmentSlot.CHEST);
	public static final Enchantment VEIN_MINER = add("vein_miner", ItemTags.PICKAXES, 1, 1, 20, 60, 0, 8, EquipmentSlot.MAINHAND);
	public static final Enchantment AREA_MINER = add("area_miner", AREA_MINER_ITEMS, 1, 3, 15, 65, 10, 8, EquipmentSlot.MAINHAND);
	public static final Enchantment LUMBERJACK = add("lumberjack", ItemTags.AXES, 1, 1, 20, 60, 0, 8, EquipmentSlot.MAINHAND);
	public static final Enchantment FROG_LEGS = add("frog_legs", ItemTags.LEG_ARMOR_ENCHANTABLE, 2, 2, 10, 25, 10, 4, EquipmentSlot.LEGS);
	public static final Enchantment NIGHT_VISION = add("night_vision", ItemTags.HEAD_ARMOR_ENCHANTABLE, 2, 1, 15, 45, 0, 4, EquipmentSlot.HEAD);

	private ModEnchantments() {
	}

	private static Enchantment add(String name, TagKey<Item> items, int weight, int maxLevel, int minCost, int maxCost, int costPerLevel, int anvilCost, EquipmentSlot slot) {
		Enchantment enchantment = new ModEnchantment(Enchantment.definition(items, weight, maxLevel, Enchantment.dynamicCost(minCost, costPerLevel),
				Enchantment.dynamicCost(maxCost, costPerLevel), anvilCost, slot));
		ALL.put(name, enchantment);
		return enchantment;
	}

	/** Vein Miner and Area Miner can't go on the same tool. */
	private static final class ModEnchantment extends Enchantment {
		ModEnchantment(EnchantmentDefinition definition) {
			super(definition);
		}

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
