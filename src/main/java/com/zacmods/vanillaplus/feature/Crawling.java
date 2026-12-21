package com.zacmods.vanillaplus.feature;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Crawl on demand: press the Crawl key (V by default) to drop into the crawling pose, the one vanilla uses
 * under a 1-block gap, and press it again to stand up. Standing up waits until there's room, as in vanilla.
 * <p>
 * The key only asks the server. The server keeps the list of crawling players and tells every player's game,
 * so everyone sees the same pose. PlayerMixin forces the pose on both sides. In single player both sides share
 * this list.
 */
public final class Crawling {
	private static final Set<UUID> CRAWLING = ConcurrentHashMap.newKeySet();

	/** Sent by the player's game when they press the key: start (true) or stop (false) crawling. */
	public record Request(boolean crawl) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Request> TYPE = new CustomPacketPayload.Type<>(VanillaPlus.id("crawl"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Request::crawl, Request::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Sent by the server to every player: this player started or stopped crawling. */
	public record State(UUID player, boolean crawling) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<State> TYPE = new CustomPacketPayload.Type<>(VanillaPlus.id("crawl_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, State::player, ByteBufCodecs.BOOL, State::crawling, State::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private Crawling() {
	}

	/** True if this player should be in the crawling pose right now. Read on both sides, every tick. */
	public static boolean isCrawling(Player player) {
		return CRAWLING.contains(player.getUUID()) && canCrawl(player);
	}

	/** True if the player has asked to crawl (even if, say, they're riding something right now). */
	public static boolean wantsToCrawl(UUID player) {
		return CRAWLING.contains(player);
	}

	/** Swimming, sleeping, riding, gliding and flying keep their own pose. */
	private static boolean canCrawl(Player player) {
		return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isSleeping()
				&& !player.isFallFlying() && !player.getAbilities().flying;
	}

	/** The key was pressed. */
	public static void onRequest(ServerPlayer player, boolean crawl) {
		set(player, crawl && VanillaPlusConfig.get().crawl && canCrawl(player));
	}

	/** Starts or stops crawling and tells everyone. The player is always told, so their game never disagrees. */
	public static void set(ServerPlayer player, boolean crawl) {
		UUID id = player.getUUID();
		boolean changed = crawl ? CRAWLING.add(id) : CRAWLING.remove(id);
		State state = new State(id, crawl);
		for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
			if ((changed || other == player) && ServerPlayNetworking.canSend(other, State.TYPE)) {
				ServerPlayNetworking.send(other, state);
			}
		}
	}

	/** A player joined: tell them who is already crawling. */
	public static void sendAll(ServerPlayer joining) {
		if (!ServerPlayNetworking.canSend(joining, State.TYPE)) {
			return;
		}
		for (UUID id : CRAWLING) {
			ServerPlayNetworking.send(joining, new State(id, true));
		}
	}

	/** A player left: forget them and tell the others. */
	public static void forget(MinecraftServer server, UUID id) {
		if (!CRAWLING.remove(id)) {
			return;
		}
		State state = new State(id, false);
		for (ServerPlayer other : server.getPlayerList().getPlayers()) {
			if (!other.getUUID().equals(id) && ServerPlayNetworking.canSend(other, State.TYPE)) {
				ServerPlayNetworking.send(other, state);
			}
		}
	}

	/** Client side: the server says this player started or stopped crawling. */
	public static void apply(State state) {
		if (state.crawling()) {
			CRAWLING.add(state.player());
		} else {
			CRAWLING.remove(state.player());
		}
	}

	/** Client side: left the world. */
	public static void clear() {
		CRAWLING.clear();
	}
}
