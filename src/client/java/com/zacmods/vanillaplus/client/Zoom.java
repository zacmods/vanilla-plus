package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;

/**
 * Zoom: hold the Zoom key (Z by default) to look through a spyglass without holding one. While it's held your
 * game treats you as using a spyglass (PlayerScopingMixin: the scope view and slower mouse) and zooms in as far
 * as a spyglass does (ZoomFovMixin). Only your own game knows; nothing is sent to the server.
 */
public final class Zoom {
	private static boolean active;

	private Zoom() {
	}

	public static boolean active() {
		return active;
	}

	static void tick(Minecraft client, KeyMapping key) {
		// Keys count as released while a screen is open, so zoom stops there too.
		boolean zooming = VanillaPlusConfig.get().zoom && client.player != null && key.isDown();
		if (zooming != active) {
			active = zooming;
			if (client.player != null) {
				// The same sounds as a real spyglass, heard only by you.
				client.player.playSound(zooming ? SoundEvents.SPYGLASS_USE : SoundEvents.SPYGLASS_STOP_USING, 1.0F, 1.0F);
			}
		}
	}
}
