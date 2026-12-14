package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stats;

public class VanillaPlusClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HudElementRegistry.addLast(VanillaPlus.id("info"), InfoHud::extract);
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof PauseScreen) {
				addToPauseMenu(client, screen);
			}
		});
	}

	/** Pause menu: how many times you've died (top left) and a button to this mod's settings (bottom left). */
	private static void addToPauseMenu(Minecraft client, Screen screen) {
		if (VanillaPlusConfig.get().pauseMenuDeathCount && client.player != null && client.getConnection() != null) {
			// Vanilla only sends statistics when asked; the count fills in a moment later.
			client.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
			StringWidget deaths = new StringWidget(6, 6, 200, 9, deathText(client), client.font);
			Screens.getWidgets(screen).add(deaths);
			ScreenEvents.afterTick(screen).register(s -> deaths.setMessage(deathText(client)));
		}
		Button settings = Button.builder(Component.translatable("screen.zacs_vanillaplus.settings.button"),
				b -> client.setScreenAndShow(new SettingsScreen(screen))).bounds(6, screen.height - 26, 98, 20).build();
		Screens.getWidgets(screen).add(settings);
	}

	private static Component deathText(Minecraft client) {
		int count = client.player == null ? 0 : client.player.getStats().getValue(Stats.CUSTOM, Stats.DEATHS);
		return Component.translatable("screen.zacs_vanillaplus.deaths", count);
	}
}
