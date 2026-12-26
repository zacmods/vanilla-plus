package com.zacmods.vanillaplus.client;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;
import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.StayPose;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.network.Messages;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;

/** The player's side of the mod, the same on every mod loader. Each loader's client entry point calls these. */
public final class VanillaPlusClient {
	/** Repair with XP: fixes Mending items in hand and worn. M by default; change it in Controls. */
	/** Hide My Armor: the choice last sent to this server, or null if none yet. */
	private static VanillaPlusConfig.ArmorHiding sentArmorChoice;

	private static final KeyMapping XP_REPAIR = new KeyMapping("key.zacs_vanillaplus.xp_repair", InputConstants.KEY_M, KeyMapping.CATEGORY_MISC);
	/** Crawl: press to crawl, press again to stand up. V by default. */
	public static final KeyMapping CRAWL = new KeyMapping("key.zacs_vanillaplus.crawl", InputConstants.KEY_V, KeyMapping.CATEGORY_MISC);
	/** Zoom: hold to look through a spyglass. Z by default. */
	public static final KeyMapping ZOOM = new KeyMapping("key.zacs_vanillaplus.zoom", InputConstants.KEY_Z, KeyMapping.CATEGORY_MISC);
	/** For the loader to register. */
	public static final List<KeyMapping> KEYS = List.of(XP_REPAIR, CRAWL, ZOOM);

	/** The death count on the pause menu that was opened last, kept up to date by the tick. */
	private static StringWidget deaths;

	private VanillaPlusClient() {
	}

	/** First thing at startup, on the player's side. */
	public static void init(ClientPlatform platform) {
		ClientPlatform.set(platform);
		Messages.onTrashContents = message -> TrashSlotWidget.show(message.stack());
		Messages.onStayPose = VanillaPlusClient::applyStayPose;
	}

	public static void onTick(Minecraft client) {
		ClientPlatform network = ClientPlatform.get();
		while (XP_REPAIR.consumeClick()) {
			if (client.player != null && network.canSend(XpRepair.Request.TYPE)) {
				network.send(XpRepair.Request.INSTANCE);
			}
		}
		while (CRAWL.consumeClick()) {
			// The server decides (it needs this mod too) and answers with a State, which sets the pose.
			if (client.player != null && network.canSend(Crawling.Request.TYPE)) {
				network.send(new Crawling.Request(!Crawling.wantsToCrawl(client.player.getUUID())));
			}
		}
		if (client.player != null) {
			VanillaPlusConfig.ArmorHiding choice = VanillaPlusConfig.get().hideArmor;
			if (network.canSend(ArmorHiding.Request.TYPE)) {
				// The server tells everyone, us too.
				if (choice != sentArmorChoice) {
					network.send(new ArmorHiding.Request(choice.ordinal()));
					sentArmorChoice = choice;
				}
			} else {
				ArmorHiding.set(client.player.getUUID(), choice); // the server doesn't have the mod: you still see it yourself
			}
		}
		Zoom.tick(client, ZOOM);
		if (deaths != null) {
			deaths.setMessage(deathText(client));
		}
	}

	/** The server says a pet lies down or got up. */
	public static void applyStayPose(StayPose pose) {
		var level = Minecraft.getInstance().level;
		Entity pet = level == null ? null : level.getEntity(pose.entity());
		if (pet != null) {
			StayPose.apply(pet, pose.lying());
		}
	}

	/** Left the world. */
	public static void onDisconnect() {
		Crawling.clear();
		ArmorHiding.clear();
		sentArmorChoice = null;
		TrashSlotWidget.show(net.minecraft.world.item.ItemStack.EMPTY);
		deaths = null;
	}

	/** A screen opened or was resized. Pause menu: how many times you've died (top left) and a button to this mod's settings (bottom left). */
	public static void onScreenInit(Minecraft client, Screen screen, Consumer<AbstractWidget> add) {
		if (!(screen instanceof PauseScreen)) {
			return;
		}
		if (VanillaPlusConfig.get().pauseMenuDeathCount && client.player != null && client.getConnection() != null) {
			// Vanilla only sends statistics when asked; the count fills in a moment later.
			client.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
			deaths = new StringWidget(6, 6, 200, 9, deathText(client), client.font).alignLeft();
			add.accept(deaths);
		}
		add.accept(Button.builder(Component.translatable("screen.zacs_vanillaplus.settings.button"),
				b -> client.setScreen(new SettingsScreen(screen))).bounds(6, screen.height - 26, 98, 20).build());
	}

	private static Component deathText(Minecraft client) {
		int count = client.player == null ? 0 : client.player.getStats().getValue(Stats.CUSTOM, Stats.DEATHS);
		return Component.translatable("screen.zacs_vanillaplus.deaths", count);
	}
}
