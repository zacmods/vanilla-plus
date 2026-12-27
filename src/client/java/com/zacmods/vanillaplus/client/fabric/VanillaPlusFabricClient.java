package com.zacmods.vanillaplus.client.fabric;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.client.ClientPlatform;
import com.zacmods.vanillaplus.client.InfoHud;
import com.zacmods.vanillaplus.client.TrashSlotWidget;
import com.zacmods.vanillaplus.client.VanillaPlusClient;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.TrashSlot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Fabric's client entry point: hooks the player's side of the mod up to Fabric's events. */
public class VanillaPlusFabricClient implements ClientModInitializer, ClientPlatform {
	@Override
	public void onInitializeClient() {
		ClientPlatform.set(this);
		VanillaPlusClient.KEYS.forEach(KeyBindingHelper::registerKeyBinding);
		ClientTickEvents.END_CLIENT_TICK.register(VanillaPlusClient::onTick);
		ClientPlayNetworking.registerGlobalReceiver(Crawling.State.TYPE, (payload, context) -> Crawling.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(ArmorHiding.State.TYPE, (payload, context) -> ArmorHiding.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(TrashSlot.Contents.TYPE, (payload, context) -> TrashSlotWidget.show(payload.stack()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> VanillaPlusClient.onDisconnect());
		HudElementRegistry.addLast(VanillaPlus.id("info"), (graphics, delta) -> InfoHud.extract(graphics));
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			VanillaPlusClient.onScreenInit(client, screen, Screens.getButtons(screen)::add);
			if (TrashSlotWidget.appliesTo(screen)) {
				ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> TrashSlotWidget.draw(s, graphics));
				ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> !TrashSlotWidget.click(s, mouseX, mouseY));
			}
		});
	}

	@Override
	public boolean canSend(CustomPacketPayload.Type<?> type) {
		return ClientPlayNetworking.canSend(type);
	}

	@Override
	public void send(CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}
}
