package com.zacmods.vanillaplus.fabric;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;

/** Server to player's game: this pet lies down (or no longer does), so the dog can be drawn that way. */
public record StayPose(int entity, boolean lying) implements CustomPacketPayload {
	public static final Type<StayPose> TYPE = new Type<>(VanillaPlus.id("stay_pose"));
	public static final StreamCodec<RegistryFriendlyByteBuf, StayPose> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StayPose::entity, ByteBufCodecs.BOOL, StayPose::lying, StayPose::new);

	/** The player's game only: the pets the server says are lying down. */
	private static final Set<Entity> LYING = Collections.newSetFromMap(new WeakHashMap<>());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Tells the players around that a pet lies down or gets up. */
	public static void tell(Entity pet, boolean lying) {
		if (pet.level() instanceof ServerLevel level) {
			for (ServerPlayer player : level.players()) {
				tell(player, pet, lying);
			}
		}
	}

	private static void tell(ServerPlayer player, Entity pet, boolean lying) {
		if (Platform.get().canSend(player, TYPE)) {
			Platform.get().send(player, new StayPose(pet.getId(), lying));
		}
	}

	/** A pet came into a player's view: tell their game if it's lying down. */
	public static void onStartTracking(ServerPlayer player, Entity entity) {
		if (isStaying(entity)) {
			tell(player, entity, true);
		}
	}

	private static boolean isStaying(Entity entity) {
		return entity instanceof TamableAnimal pet && Pets.isPet(pet) && Pets.isStaying(pet);
	}

	/** Whether the pet is lying down. Works on both the server and the player's game. */
	public static boolean isLying(Entity pet) {
		return pet.level().isClientSide() ? LYING.contains(pet) : isStaying(pet);
	}

	/** Client side: the server says this pet lies down or got up. */
	public static void apply(Entity pet, boolean lying) {
		if (lying) {
			LYING.add(pet);
		} else {
			LYING.remove(pet);
		}
	}
}
