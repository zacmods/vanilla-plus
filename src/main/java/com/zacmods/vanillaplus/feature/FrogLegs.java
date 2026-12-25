package com.zacmods.vanillaplus.feature;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.zacmods.vanillaplus.ModEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Frog Legs (leggings, I-II): built-in Jump Boost. Each level jumps as high as a level of the Jump Boost
 * potion, and, like the potion, adds a block of safe fall distance.
 */
public final class FrogLegs {
	private static final UUID JUMP_ID = UUID.nameUUIDFromBytes("zacs_vanillaplus:frog_legs_jump".getBytes(StandardCharsets.UTF_8));
	private static final UUID FALL_ID = UUID.nameUUIDFromBytes("zacs_vanillaplus:frog_legs_fall".getBytes(StandardCharsets.UTF_8));
	private static final double JUMP_PER_LEVEL = 0.1; // what each level of Jump Boost adds
	private static final double SAFE_FALL_PER_LEVEL = 1.0;

	private FrogLegs() {
	}

	public static void tick(ServerPlayer player) {
		int level = Math.min(2, ModEnchantments.level(player, EquipmentSlot.LEGS, ModEnchantments.FROG_LEGS));
		set(player, Attributes.JUMP_STRENGTH, JUMP_ID, JUMP_PER_LEVEL * level);
		set(player, Attributes.SAFE_FALL_DISTANCE, FALL_ID, SAFE_FALL_PER_LEVEL * level);
	}

	private static void set(ServerPlayer player, Holder<Attribute> attribute, UUID id, double wanted) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier current = instance.getModifier(id);
		double have = current == null ? 0.0 : current.amount();
		if (have == wanted) {
			return;
		}
		instance.removeModifier(id);
		if (wanted > 0.0) {
			instance.addTransientModifier(new AttributeModifier(id, "Frog Legs", wanted, AttributeModifier.Operation.ADD_VALUE));
		}
	}
}
