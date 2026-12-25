package com.zacmods.vanillaplus.platform;

import java.nio.file.Path;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * The few things each mod loader does its own way. The rest of the mod only talks to this, so the same code
 * runs on Fabric, NeoForge and Forge. Each loader's entry point calls {@link #set} before anything else.
 */
public interface Platform {
	/** The game's config folder. */
	Path configDir();

	/** Whether this player's game has the mod, and so understands this message. */
	boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

	void send(ServerPlayer player, CustomPacketPayload payload);

	static Platform get() {
		return Holder.instance;
	}

	static void set(Platform platform) {
		Holder.instance = platform;
	}

	final class Holder {
		private static Platform instance;

		private Holder() {
		}
	}
}
