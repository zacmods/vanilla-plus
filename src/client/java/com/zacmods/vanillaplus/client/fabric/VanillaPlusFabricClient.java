package com.zacmods.vanillaplus.client.fabric;

import com.zacmods.vanillaplus.client.ClientPlatform;
import com.zacmods.vanillaplus.client.InfoHud;
import com.zacmods.vanillaplus.client.TrashSlotWidget;
import com.zacmods.vanillaplus.client.VanillaPlusClient;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.network.Message;
import com.zacmods.vanillaplus.network.MessageType;
import com.zacmods.vanillaplus.network.Messages;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

import net.minecraft.network.FriendlyByteBuf;


/** Fabric's client entry point: hooks the player's side of the mod up to Fabric's events. */
public class VanillaPlusFabricClient implements ClientModInitializer, ClientPlatform {
	@Override
	public void onInitializeClient() {
		VanillaPlusClient.init(this);
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> Stacking.apply()); // music discs from other mods
		VanillaPlusClient.KEYS.forEach(KeyBindingHelper::registerKeyBinding);
		ClientTickEvents.END_CLIENT_TICK.register(VanillaPlusClient::onTick);
		Messages.TO_PLAYER.forEach(VanillaPlusFabricClient::receive);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> VanillaPlusClient.onDisconnect());
		HudRenderCallback.EVENT.register((graphics, delta) -> InfoHud.extract(graphics));
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			VanillaPlusClient.onScreenInit(client, screen, Screens.getButtons(screen)::add);
			if (TrashSlotWidget.appliesTo(screen)) {
				ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> TrashSlotWidget.draw(s, graphics));
				ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> !TrashSlotWidget.click(s, mouseX, mouseY));
			}
		});
	}

	private static <T extends Message> void receive(Messages.ToPlayer<T> message) {
		ClientPlayNetworking.registerGlobalReceiver(message.type().id(), (client, handler, buffer, sender) -> {
			T received = message.type().reader().apply(buffer);
			client.execute(() -> message.handler().accept(received));
		});
	}

	@Override
	public boolean canSend(MessageType<?> type) {
		return ClientPlayNetworking.canSend(type.id());
	}

	@Override
	public void send(Message message) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		message.write(buffer);
		ClientPlayNetworking.send(message.type().id(), buffer);
	}
}
