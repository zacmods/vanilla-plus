package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Boom Shield (chestplates for now; which item is still open): cuts the damage from the Warden's sonic boom
 * by 20% per level, up to 80% at level IV. The sonic boom ignores armor and Protection, so this is the only
 * thing that softens it.
 */
public final class BoomShield {
	private BoomShield() {
	}

	public static float adjust(LivingEntity entity, DamageSource source, float amount) {
		if (!VanillaPlusConfig.get().boomShield || !source.is(DamageTypes.SONIC_BOOM)) {
			return amount;
		}
		int level = Math.min(4, ModEnchantments.level(entity, EquipmentSlot.CHEST, ModEnchantments.BOOM_SHIELD));
		return amount * (1.0F - 0.2F * level);
	}
}
