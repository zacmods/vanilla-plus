package com.zacmods.vanillaplus.neoforge;

import com.zacmods.vanillaplus.network.Message;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Wraps one of the mod's messages the way NeoForge sends them. */
record Payload<T extends Message>(T message) implements CustomPacketPayload {
	@Override
	public void write(FriendlyByteBuf buffer) {
		message.write(buffer);
	}

	@Override
	public ResourceLocation id() {
		return message.type().id();
	}
}
