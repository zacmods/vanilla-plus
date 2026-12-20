package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.server.level.ServerPlayer;

/** Sleeping through the night heals half of the health you're missing. */
public final class SleepHealing {
	private SleepHealing() {
	}

	/** Called for each player when the night is skipped, before they get out of bed. */
	public static void onNightSkipped(ServerPlayer player) {
		if (VanillaPlusConfig.get().sleepHeals && player.isSleeping() && player.isAlive()) {
			player.heal((player.getMaxHealth() - player.getHealth()) * 0.5F);
		}
	}
}
