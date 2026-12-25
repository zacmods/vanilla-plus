package com.zacmods.vanillaplus.forge;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.client.ClientPlatform;
import com.zacmods.vanillaplus.client.InfoHud;
import com.zacmods.vanillaplus.client.TrashSlotWidget;
import com.zacmods.vanillaplus.client.VanillaPlusClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;

/** Hooks the player's side of the mod up to Forge's events. Only loaded in the player's game, never on a server. */
final class VanillaPlusForgeClient implements ClientPlatform {
	private VanillaPlusForgeClient() {
	}

	static void init(BusGroup modBus) {
		ClientPlatform.set(new VanillaPlusForgeClient());
		VanillaPlusForge.onTrashContents = TrashSlotWidget::show;
		VanillaPlusForge.onStayPose = VanillaPlusForgeClient::applyStayPose;

		RegisterKeyMappingsEvent.getBus(modBus).addListener(event -> VanillaPlusClient.KEYS.forEach(event::register));
		AddGuiOverlayLayersEvent.getBus(modBus).addListener(event -> event.getLayeredDraw().add(ForgeLayeredDraw.POST_SLEEP_STACK,
				VanillaPlus.id("info"), (graphics, delta) -> InfoHud.extract(graphics)));
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> VanillaPlusClient.onTick(Minecraft.getInstance()));
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> VanillaPlusClient.onDisconnect());
		ScreenEvent.Init.Post.BUS.addListener(event -> VanillaPlusClient.onScreenInit(Minecraft.getInstance(), event.getScreen(), event::addListener));
		ScreenEvent.Render.Post.BUS.addListener(event -> {
			if (TrashSlotWidget.appliesTo(event.getScreen())) {
				TrashSlotWidget.draw(event.getScreen(), event.getGuiGraphics());
			}
		});
		ScreenEvent.MouseButtonPressed.Pre.BUS.addListener(event -> {
			// true: the click was ours
			return TrashSlotWidget.appliesTo(event.getScreen()) && TrashSlotWidget.click(event.getScreen(), event.getMouseX(), event.getMouseY());
		});
	}

	private static void applyStayPose(StayPose pose) {
		var level = Minecraft.getInstance().level;
		Entity pet = level == null ? null : level.getEntity(pose.entity());
		if (pet == null) {
			return;
		}
		if (pose.lying()) {
			VanillaPlusForge.LYING.add(pet);
		} else {
			VanillaPlusForge.LYING.remove(pet);
		}
	}

	@Override
	public boolean canSend(CustomPacketPayload.Type<?> type) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection != null && VanillaPlusForge.channel.isRemotePresent(connection.getConnection());
	}

	@Override
	public void send(CustomPacketPayload payload) {
		VanillaPlusForge.channel.send(payload, Minecraft.getInstance().getConnection().getConnection());
	}
}
