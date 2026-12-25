package com.zacmods.vanillaplus.neoforge;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.client.ClientPlatform;
import com.zacmods.vanillaplus.client.InfoHud;
import com.zacmods.vanillaplus.client.TrashSlotWidget;
import com.zacmods.vanillaplus.client.VanillaPlusClient;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.TrashSlot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge's client entry point: hooks the player's side of the mod up to NeoForge's events. */
@Mod(value = VanillaPlus.MOD_ID, dist = Dist.CLIENT)
public final class VanillaPlusNeoForgeClient implements ClientPlatform {
	public VanillaPlusNeoForgeClient(IEventBus modBus) {
		ClientPlatform.set(this);
		modBus.addListener((RegisterKeyMappingsEvent event) -> VanillaPlusClient.KEYS.forEach(event::register));
		modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(VanillaPlus.id("info"), (graphics, delta) -> InfoHud.extract(graphics)));
		modBus.addListener((RegisterClientPayloadHandlersEvent event) -> {
			event.register(Crawling.State.TYPE, (payload, context) -> Crawling.apply(payload));
			event.register(TrashSlot.Contents.TYPE, (payload, context) -> TrashSlotWidget.show(payload.stack()));
			event.register(StayPose.TYPE, (payload, context) -> applyStayPose(payload));
		});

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

	private static void applyStayPose(StayPose pose) {
		var level = Minecraft.getInstance().level;
		Entity pet = level == null ? null : level.getEntity(pose.entity());
		if (pet == null) {
			return;
		}
		if (pose.lying()) {
			VanillaPlusNeoForge.LYING.add(pet);
		} else {
			VanillaPlusNeoForge.LYING.remove(pet);
		}
	}

	@Override
	public boolean canSend(CustomPacketPayload.Type<?> type) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection != null && connection.hasChannel(type);
	}

	@Override
	public void send(CustomPacketPayload payload) {
		ClientPacketDistributor.sendToServer(payload);
	}
}
