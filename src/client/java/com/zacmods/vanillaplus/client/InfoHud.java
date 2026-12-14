package com.zacmods.vanillaplus.client;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * On-screen info, top left: the real-world clock and the in-game time of day. Middle left: the health of
 * the mob you're looking at.
 */
final class InfoHud {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFA0A0A0;
	private static final int BACKGROUND = 0x80000000;
	private static final int BAR_BACK = 0xFF3A1010;
	private static final int BAR_FRONT = 0xFFE03030;
	private static final int BAR_WIDTH = 90;

	private InfoHud() {
	}

	static void extract(GuiGraphicsExtractor graphics) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		VanillaPlusConfig config = VanillaPlusConfig.get();
		Font font = mc.font;

		List<String> lines = new ArrayList<>();
		if (config.showClock) {
			lines.add(formatTime(LocalTime.now().getHour(), LocalTime.now().getMinute(), config.clock24Hour));
		}
		if (config.showGameTime) {
			long ticks = mc.level.getDefaultClockTime();
			long day = ticks / 24000L + 1;
			int timeOfDay = (int) (ticks % 24000L);
			int hour = (timeOfDay / 1000 + 6) % 24; // tick 0 is 6:00 in the morning
			int minute = (timeOfDay % 1000) * 60 / 1000;
			lines.add(Component.translatable("hud.zacs_vanillaplus.game_time", day, formatTime(hour, minute, config.clock24Hour)).getString());
		}
		int y = 4;
		for (String line : lines) {
			graphics.fill(2, y - 2, 6 + font.width(line), y + 9, BACKGROUND);
			graphics.text(font, line, 4, y, WHITE);
			y += 12;
		}

		if (config.mobHealthPanel && mc.crosshairPickEntity instanceof LivingEntity mob && !(mob instanceof ArmorStand) && mob.isAlive()) {
			Component name = mob.getDisplayName();
			float health = mob.getHealth();
			float max = mob.getMaxHealth();
			String numbers = formatHealth(health) + " / " + formatHealth(max);
			int width = Math.max(BAR_WIDTH, Math.max(font.width(name), font.width(numbers))) + 8;
			int top = graphics.guiHeight() / 2 - 20;
			graphics.fill(2, top, 2 + width, top + 34, BACKGROUND);
			graphics.text(font, name, 6, top + 4, WHITE);
			int filled = max <= 0 ? 0 : Math.round(BAR_WIDTH * Math.min(1.0F, health / max));
			graphics.fill(6, top + 15, 6 + BAR_WIDTH, top + 20, BAR_BACK);
			graphics.fill(6, top + 15, 6 + filled, top + 20, BAR_FRONT);
			graphics.text(font, numbers, 6, top + 23, GRAY);
		}
	}

	private static String formatHealth(float value) {
		return value == Math.floor(value) ? Integer.toString((int) value) : String.format("%.1f", value);
	}

	private static String formatTime(int hour, int minute, boolean twentyFour) {
		if (twentyFour) {
			return String.format("%02d:%02d", hour, minute);
		}
		int h = hour % 12 == 0 ? 12 : hour % 12;
		return String.format("%d:%02d %s", h, minute, hour < 12 ? "AM" : "PM");
	}
}
