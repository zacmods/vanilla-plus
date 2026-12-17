package com.zacmods.vanillaplus;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/**
 * The mod's enchantments. Their definitions (max level, which items take them, where they can be found)
 * live in data/zacs_vanillaplus/enchantment/*.json and the enchantment tags; the code reads their level.
 */
public final class ModEnchantments {
	public static final ResourceKey<Enchantment> PEGASUS = key("pegasus");
	public static final ResourceKey<Enchantment> LUMEN = key("lumen");
	public static final ResourceKey<Enchantment> BOOM_SHIELD = key("boom_shield");
	public static final ResourceKey<Enchantment> VEIN_MINER = key("vein_miner");
	public static final ResourceKey<Enchantment> AREA_MINER = key("area_miner");
	public static final ResourceKey<Enchantment> LUMBERJACK = key("lumberjack");
	public static final ResourceKey<Enchantment> FROG_LEGS = key("frog_legs");
	public static final ResourceKey<Enchantment> NIGHT_VISION = key("night_vision");

	private ModEnchantments() {
	}

	private static ResourceKey<Enchantment> key(String path) {
		return ResourceKey.create(Registries.ENCHANTMENT, VanillaPlus.id(path));
	}

	/** Level of the enchantment on the stack, or 0. Safe if a data pack removed the enchantment. */
	public static int level(Level level, ItemStack stack, ResourceKey<Enchantment> enchantment) {
		if (stack.isEmpty()) {
			return 0;
		}
		return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantment)
				.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
				.orElse(0);
	}

	public static int level(LivingEntity entity, EquipmentSlot slot, ResourceKey<Enchantment> enchantment) {
		return level(entity.level(), entity.getItemBySlot(slot), enchantment);
	}
}
