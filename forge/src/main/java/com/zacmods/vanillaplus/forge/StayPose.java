package com.zacmods.vanillaplus.forge;

import com.zacmods.vanillaplus.VanillaPlus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to player's game: this pet lies down (or no longer does). Fabric and NeoForge can attach this to the pet itself; Forge can't. */
record StayPose(int entity, boolean lying) implements CustomPacketPayload {
	static final Type<StayPose> TYPE = new Type<>(VanillaPlus.id("stay_pose"));
	static final StreamCodec<RegistryFriendlyByteBuf, StayPose> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StayPose::entity, ByteBufCodecs.BOOL, StayPose::lying, StayPose::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
