package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.ModEnchantments;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Frog Legs (leggings, I-II): built-in Jump Boost. Each level jumps as high as a level of the Jump Boost
 * potion, and, like the potion, adds a block of safe fall distance. LivingEntityMixin asks for these.
 */
public final class FrogLegs {
	private static final float JUMP_PER_LEVEL = 0.1F; // what each level of Jump Boost adds

	private FrogLegs() {
	}

	private static int level(LivingEntity entity) {
		return entity instanceof Player ? Math.min(2, ModEnchantments.level(entity, EquipmentSlot.LEGS, ModEnchantments.FROG_LEGS)) : 0;
	}

	public static float jumpBoost(LivingEntity entity) {
		return JUMP_PER_LEVEL * level(entity);
	}

	public static float safeFall(LivingEntity entity) {
		return level(entity);
	}
}
