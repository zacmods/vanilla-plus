package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * The health bar above mobs: a row of 20 thin lines in the mob's name-tag line (red for health left, grey
 * for health lost), after the mob's name if it has one. The lines come from the mod's own tiny font
 * (assets/zacs_vanillaplus/font/health_bar.json): 1 pixel wide and 5 tall, centered in the name tag's dark box
 * with room above and below, instead of a full-height "|". Shown within 16 blocks, for mobs that are hurt or that
 * you're looking at.
 */
public final class HealthBar {
	private static final int SEGMENTS = 20;
	private static final double RANGE_SQ = 16.0 * 16.0;
	private static final FontDescription FONT = new FontDescription.Resource(VanillaPlus.id("health_bar"));

	private HealthBar() {
	}

	public static void apply(Entity entity, EntityRenderState state, float partialTick) {
		if (!VanillaPlusConfig.get().mobHealth.above() || !(entity instanceof LivingEntity mob) || mob instanceof Player
				|| mob instanceof ArmorStand || !mob.isAlive() || mob.isInvisible() || state.distanceToCameraSq > RANGE_SQ) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		float health = mob.getHealth();
		float max = mob.getMaxHealth();
		if (max <= 0 || (health >= max && mc.crosshairPickEntity != mob)) {
			return;
		}
		int filled = Math.clamp(Math.round(SEGMENTS * health / max), health > 0 ? 1 : 0, SEGMENTS);
		MutableComponent bar = Component.literal("|".repeat(filled)).withStyle(style -> style.withFont(FONT).withColor(ChatFormatting.RED))
				.append(Component.literal("|".repeat(SEGMENTS - filled)).withStyle(style -> style.withFont(FONT).withColor(ChatFormatting.DARK_GRAY)));
		state.nameTag = state.nameTag == null ? bar : state.nameTag.copy().append(" ").append(bar);
		if (state.nameTagAttachment == null) {
			state.nameTagAttachment = mob.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, mob.getYRot(partialTick));
		}
	}
}
