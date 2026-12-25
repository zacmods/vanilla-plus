package com.zacmods.vanillaplus.forge;

import com.zacmods.vanillaplus.client.ClientPlatform;
import com.zacmods.vanillaplus.client.InfoHud;
import com.zacmods.vanillaplus.client.TrashSlotWidget;
import com.zacmods.vanillaplus.client.VanillaPlusClient;
import com.zacmods.vanillaplus.network.Message;
import com.zacmods.vanillaplus.network.MessageType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** Hooks the player's side of the mod up to Forge's events. Only loaded in the player's game, never on a server. */
final class VanillaPlusForgeClient implements ClientPlatform {
	private VanillaPlusForgeClient() {
	}

	static void init(IEventBus modBus) {
		VanillaPlusClient.init(new VanillaPlusForgeClient());

		modBus.addListener((RegisterKeyMappingsEvent event) -> VanillaPlusClient.KEYS.forEach(event::register));
		modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerAboveAll("info", (gui, graphics, partialTick, width, height) -> InfoHud.extract(graphics)));

		IEventBus game = MinecraftForge.EVENT_BUS;
		game.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				VanillaPlusClient.onTick(Minecraft.getInstance());
			}
		});
		game.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> VanillaPlusClient.onDisconnect());
		game.addListener((ScreenEvent.Init.Post event) -> VanillaPlusClient.onScreenInit(Minecraft.getInstance(), event.getScreen(), event::addListener));
		game.addListener((ScreenEvent.Render.Post event) -> {
			if (TrashSlotWidget.appliesTo(event.getScreen())) {
				TrashSlotWidget.draw(event.getScreen(), event.getGuiGraphics());
			}
		});
		game.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
			if (TrashSlotWidget.appliesTo(event.getScreen()) && TrashSlotWidget.click(event.getScreen(), event.getMouseX(), event.getMouseY())) {
				event.setCanceled(true); // the click was ours
			}
		});
	}

	@Override
	public boolean canSend(MessageType<?> type) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection != null && VanillaPlusForge.channel.isRemotePresent(connection.getConnection());
	}

	@Override
	public void send(Message message) {
		VanillaPlusForge.channel.send(message, Minecraft.getInstance().getConnection().getConnection());
	}
}
