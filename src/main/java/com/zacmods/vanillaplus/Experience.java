package com.zacmods.vanillaplus;

import net.minecraft.world.entity.player.Player;

/** Experience maths. */
public final class Experience {
	private Experience() {
	}

	/** All the experience points the player has, worked out from their level and progress bar. */
	public static int total(Player player) {
		int level = player.experienceLevel;
		long points;
		if (level <= 16) {
			points = (long) level * level + 6L * level;
		} else if (level <= 31) {
			points = (long) (2.5 * level * level - 40.5 * level + 360);
		} else {
			points = (long) (4.5 * level * level - 162.5 * level + 2220);
		}
		points += (long) (player.experienceProgress * player.getXpNeededForNextLevel());
		return (int) Math.min(Integer.MAX_VALUE, Math.max(0, points));
	}
}
