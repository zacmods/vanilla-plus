package com.zacmods.vanillaplus.neoforge;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.client.ClientPlatform;
import com.zacmods.vanillaplus.client.InfoHud;
import com.zacmods.vanillaplus.client.TrashSlotWidget;
import com.zacmods.vanillaplus.client.VanillaPlusClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Hooks the player's side of the mod up to NeoForge's events. Only loaded in the player's game, never on a server. */
final class VanillaPlusNeoForgeClient implements ClientPlatform {
	private VanillaPlusNeoForgeClient() {
	}

	static void init(IEventBus modBus) {
		ClientPlatform.set(new VanillaPlusNeoForgeClient());
		modBus.addListener((RegisterKeyMappingsEvent event) -> VanillaPlusClient.KEYS.forEach(event::register));
		modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(VanillaPlus.id("info"), (graphics, delta) -> InfoHud.extract(graphics)));
		VanillaPlusNeoForge.onTrashContents = TrashSlotWidget::show;
		VanillaPlusNeoForge.onStayPose = VanillaPlusClient::applyStayPose;

		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener((ClientTickEvent.Post event) -> VanillaPlusClient.onTick(Minecraft.getInstance()));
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
	public boolean canSend(CustomPacketPayload.Type<?> type) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection != null && connection.hasChannel(type);
	}

	@Override
	public void send(CustomPacketPayload payload) {
		PacketDistributor.sendToServer(payload);
	}
}
