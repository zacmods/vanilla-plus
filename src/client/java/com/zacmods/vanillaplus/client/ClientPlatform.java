package com.zacmods.vanillaplus.client;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sending messages from the player's game to the server, which each mod loader does its own way. */
public interface ClientPlatform {
	/** Whether the server has the mod, and so understands this message. */
	boolean canSend(CustomPacketPayload.Type<?> type);

	void send(CustomPacketPayload payload);

	static ClientPlatform get() {
		return Holder.instance;
	}

	static void set(ClientPlatform platform) {
		Holder.instance = platform;
	}

	final class Holder {
		private static ClientPlatform instance;

		private Holder() {
		}
	}
}
