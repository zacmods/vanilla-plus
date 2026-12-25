package com.zacmods.vanillaplus.network;

import java.util.function.Function;

import com.zacmods.vanillaplus.VanillaPlus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** One kind of message: its name, its class, and how to read one. */
public record MessageType<T extends Message>(ResourceLocation id, Class<T> messageClass, Function<FriendlyByteBuf, T> reader) {
	public MessageType(String name, Class<T> messageClass, Function<FriendlyByteBuf, T> reader) {
		this(VanillaPlus.id(name), messageClass, reader);
	}
}
