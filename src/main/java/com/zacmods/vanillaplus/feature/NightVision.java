package com.zacmods.vanillaplus.feature;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.zacmods.vanillaplus.ModEnchantments;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Night Vision (helmets): you see in the dark while wearing it. Gives a quiet Night Vision effect (no
 * particles, no icon) that's topped up while the helmet is on and taken away when it comes off. A Night
 * Vision potion you drank is left alone.
 */
public final class NightVision {
	/** Long enough that the screen never starts the "running out" flicker (which begins at 10 seconds). */
	private static final int DURATION = 20 * 20;
	private static final int TOP_UP_BELOW = 20 * 15;
	private static final Set<UUID> GIVEN = new HashSet<>();

	private NightVision() {
	}

	public static void tick(ServerPlayer player) {
		boolean wearing = player.isAlive() && ModEnchantments.level(player, EquipmentSlot.HEAD, ModEnchantments.NIGHT_VISION) > 0;
		MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
		if (wearing) {
			if (current == null || (isOurs(current) && current.getDuration() < TOP_UP_BELOW)) {
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, DURATION, 0, true, false, false));
				GIVEN.add(player.getUUID());
			}
		} else if (GIVEN.remove(player.getUUID()) && current != null && isOurs(current)) {
			player.removeEffect(MobEffects.NIGHT_VISION);
		}
	}

	/** Ours: ambient, no particles, no icon, and not longer than we give. A potion's effect isn't. */
	private static boolean isOurs(MobEffectInstance effect) {
		return effect.isAmbient() && !effect.isVisible() && !effect.showIcon() && effect.getDuration() <= DURATION;
	}

	public static void forget(UUID player) {
		GIVEN.remove(player);
	}
}
