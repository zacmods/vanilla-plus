package com.zacmods.vanillaplus.network;

import net.minecraft.network.FriendlyByteBuf;

/** A message between the player's game and the server. How it travels is up to each mod loader. */
public interface Message {
	MessageType<?> type();

	void write(FriendlyByteBuf buffer);
}
