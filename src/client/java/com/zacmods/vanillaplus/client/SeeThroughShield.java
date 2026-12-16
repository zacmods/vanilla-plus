package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;

/**
 * See-through shields: while you're blocking, your own shield is drawn half see-through in first person,
 * so it doesn't hide what's in front of you. Other players' shields look normal. A banner design on the
 * shield is left off while it's see-through.
 */
public final class SeeThroughShield {
	/** Half see-through: alpha 0x80 on a white tint. */
	public static final int TINT = 0x80FFFFFF;
	private static boolean drawingFirstPerson;

	private SeeThroughShield() {
	}

	/** Called as the game starts drawing what's in your hands. */
	public static void beginFirstPerson() {
		Minecraft mc = Minecraft.getInstance();
		drawingFirstPerson = VanillaPlusConfig.get().seeThroughShield && mc.player != null && mc.player.isUsingItem()
				&& mc.player.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
	}

	public static void endFirstPerson() {
		drawingFirstPerson = false;
	}

	public static boolean active() {
		return drawingFirstPerson;
	}
}
