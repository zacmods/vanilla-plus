package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import com.mojang.blaze3d.platform.InputConstants;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.XpRepair;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stats;

public class VanillaPlusClient implements ClientModInitializer {
	/** Repair with XP: fixes Mending items in hand and worn. R by default; change it in Controls. */
	private static final KeyMapping XP_REPAIR = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.zacs_vanillaplus.xp_repair", InputConstants.KEY_M, KeyMapping.Category.MISC));
	/** Crawl: press to crawl, press again to stand up. V by default. */
	public static final KeyMapping CRAWL = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.zacs_vanillaplus.crawl", InputConstants.KEY_V, KeyMapping.Category.MISC));
	/** Zoom: hold to look through a spyglass. Z by default. */
	public static final KeyMapping ZOOM = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.zacs_vanillaplus.zoom", InputConstants.KEY_Z, KeyMapping.Category.MISC));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (XP_REPAIR.consumeClick()) {
				if (client.player != null && ClientPlayNetworking.canSend(XpRepair.Request.TYPE)) {
					ClientPlayNetworking.send(XpRepair.Request.INSTANCE);
				}
			}
			while (CRAWL.consumeClick()) {
				// The server decides (it needs this mod too) and answers with a State, which sets the pose.
				if (client.player != null && ClientPlayNetworking.canSend(Crawling.Request.TYPE)) {
					ClientPlayNetworking.send(new Crawling.Request(!Crawling.wantsToCrawl(client.player.getUUID())));
				}
			}
			Zoom.tick(client, ZOOM);
		});
		ClientPlayNetworking.registerGlobalReceiver(Crawling.State.TYPE, (payload, context) -> Crawling.apply(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Crawling.clear());
		HudElementRegistry.addLast(VanillaPlus.id("info"), (graphics, delta) -> InfoHud.extract(graphics));
		TrashSlotWidget.register();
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
