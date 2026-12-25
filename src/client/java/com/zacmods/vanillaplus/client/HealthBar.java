package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * The health bar above mobs: a row of 20 bars in the mob's name-tag line (red for health left, grey for
 * health lost), after the mob's name if it has one. Shown within 16 blocks, for mobs that are hurt or that
 * you're looking at.
 */
public final class HealthBar {
	private static final int SEGMENTS = 20;
	private static final double RANGE_SQ = 16.0 * 16.0;

	private HealthBar() {
	}

	/** The bar for this mob right now, or null if it shouldn't have one. */
	public static MutableComponent of(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		if (!VanillaPlusConfig.get().mobHealth.above() || !(entity instanceof LivingEntity mob) || mob instanceof Player || mob instanceof ArmorStand
				|| !mob.isAlive() || mob.isInvisible() || mc.getEntityRenderDispatcher().distanceToSqr(mob) > RANGE_SQ) {
			return null;
		}
		float health = mob.getHealth();
		float max = mob.getMaxHealth();
		if (max <= 0 || (health >= max && mc.crosshairPickEntity != mob)) {
			return null;
		}
		int filled = Mth.clamp(Math.round(SEGMENTS * health / max), health > 0 ? 1 : 0, SEGMENTS);
		return Component.literal("|".repeat(filled)).withStyle(ChatFormatting.RED)
				.append(Component.literal("|".repeat(SEGMENTS - filled)).withStyle(ChatFormatting.DARK_GRAY));
	}

	/** What a mob's name tag says: its name, then the bar. Just the bar for a mob without a name tag (an empty name). */
	public static Component withBar(Entity entity, Component name) {
		MutableComponent bar = of(entity);
		if (bar == null) {
			return name;
		}
		return name.getString().isEmpty() ? bar : name.copy().append(" ").append(bar);
	}
}
