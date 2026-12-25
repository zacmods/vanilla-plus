package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.network.Message;
import com.zacmods.vanillaplus.network.MessageType;


/** Sending messages from the player's game to the server, which each mod loader does its own way. */
public interface ClientPlatform {
	/** Whether the server has the mod, and so understands this message. */
	boolean canSend(MessageType<?> type);

	void send(Message message);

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
