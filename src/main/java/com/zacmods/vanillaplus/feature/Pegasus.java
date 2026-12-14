package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Pegasus (boots): sprint 15% faster per level, up to III. Same numbers as Hero's Toolkit's Pegasus.
 * Done in code (not as a data-driven enchantment effect) so the settings toggle can switch it off.
 * Not while riding, swimming, flying or gliding. Stacks with Speed potions like any other speed bonus.
 */
public final class Pegasus {
	private static final Identifier MODIFIER_ID = VanillaPlus.id("pegasus");
	private static final double BONUS_PER_LEVEL = 0.15;

	private Pegasus() {
	}

	public static void tick(ServerPlayer player) {
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		double wanted = 0.0;
		if (VanillaPlusConfig.get().pegasus && player.isSprinting() && !player.isPassenger() && !player.isSwimming()
				&& !player.isFallFlying() && !player.getAbilities().flying) {
			wanted = BONUS_PER_LEVEL * ModEnchantments.level(player, EquipmentSlot.FEET, ModEnchantments.PEGASUS);
		}
		AttributeModifier current = speed.getModifier(MODIFIER_ID);
		double have = current == null ? 0.0 : current.amount();
		if (have == wanted) {
			return;
		}
		speed.removeModifier(MODIFIER_ID);
		if (wanted > 0.0) {
			speed.addTransientModifier(new AttributeModifier(MODIFIER_ID, wanted, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}
}
