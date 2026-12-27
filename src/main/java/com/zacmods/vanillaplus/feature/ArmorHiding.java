package com.zacmods.vanillaplus.feature;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Hide My Armor (Display settings): each player picks Off, While Invisible (the Invisibility effect hides their
 * armor too) or Always (their armor is never drawn, but still protects them). Only how the armor looks changes.
 * <p>
 * Each player's game tells the server their choice; the server tells every player's game, so everyone with the
 * mod sees the same thing. Players without the mod see armor as usual. In single player both sides share this map.
 */
public final class ArmorHiding {
	private static final Map<UUID, VanillaPlusConfig.ArmorHiding> CHOICES = new ConcurrentHashMap<>();

	/** Sent by the player's game when they join or change the setting. */
	public record Request(int choice) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Request> TYPE = new CustomPacketPayload.Type<>(VanillaPlus.id("hide_armor"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Request::choice, Request::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Sent by the server to every player: this player's choice. */
	public record State(UUID player, int choice) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<State> TYPE = new CustomPacketPayload.Type<>(VanillaPlus.id("hide_armor_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, State::player, ByteBufCodecs.VAR_INT, State::choice, State::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private ArmorHiding() {
	}

	/** Anything that doesn't name a choice (a bad or newer message) counts as Off. */
	public static VanillaPlusConfig.ArmorHiding choice(int index) {
		VanillaPlusConfig.ArmorHiding[] all = VanillaPlusConfig.ArmorHiding.values();
		return index >= 0 && index < all.length ? all[index] : VanillaPlusConfig.ArmorHiding.OFF;
	}

	/** Client side: whether this player's worn armor piece should be left out when drawing them. */
	public static boolean hides(Player player, ItemStack stack) {
		// Only real armor: elytras, carved pumpkins and mob heads still show.
		return hiding(player) && !stack.isEmpty() && !stack.is(Items.ELYTRA) && !(stack.getItem() instanceof BlockItem);
	}

	/**
	 * Client side: what to draw in place of this worn piece. Usually the piece itself, or nothing if it's
	 * hidden. Armor Brackets keep a real armor piece inside them: a bracket holding one is hidden too,
	 * except an Elytra Bracket, which is drawn as a plain elytra so the wings still show.
	 */
	public static ItemStack shownInstead(Player player, ItemStack stack) {
		if (!hiding(player)) {
			return stack;
		}
		if (holdsBracketArmor(stack)) {
			if (!stack.has(net.minecraft.core.component.DataComponents.GLIDER)) {
				return ItemStack.EMPTY;
			}
			ItemStack wings = new ItemStack(net.minecraft.world.item.Items.ELYTRA);
			wings.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, stack.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS)); // keeps the glint
			return wings;
		}
		if (stack.has(net.minecraft.core.component.DataComponents.GLIDER)) {
			return stack; // an empty Elytra Bracket, or another mod's wings: they show, like an elytra
		}
		return hides(player, stack) ? ItemStack.EMPTY : stack;
	}

	private static boolean hiding(Player player) {
		VanillaPlusConfig.ArmorHiding choice = CHOICES.getOrDefault(player.getUUID(), VanillaPlusConfig.ArmorHiding.OFF);
		return switch (choice) {
			case OFF -> false;
			case WHILE_INVISIBLE -> player.isInvisible();
			case ALWAYS -> true;
		};
	}

	/** Armor fitted in an Armor Brackets bracket (looked up by name, so that mod isn't needed). */
	private static boolean holdsBracketArmor(ItemStack stack) {
		for (net.minecraft.core.component.TypedDataComponent<?> component : stack.getComponents()) {
			var name = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type());
			if (name != null && name.getNamespace().equals("armorbrackets") && name.getPath().equals("stored_armor")) {
				return true;
			}
		}
		return false;
	}

	/** A player's game sent their choice (it only sends when it changes). Everyone is told, the sender too. */
	public static void onRequest(ServerPlayer player, int index) {
		VanillaPlusConfig.ArmorHiding choice = choice(index);
		set(player.getUUID(), choice);
		broadcast(player.level().getServer(), new State(player.getUUID(), choice.ordinal()));
	}

	/** A player joined: tell them everyone's choice. */
	public static void sendAll(ServerPlayer joining) {
		if (!Platform.get().canSend(joining, State.TYPE)) {
			return;
		}
		CHOICES.forEach((id, choice) -> Platform.get().send(joining, new State(id, choice.ordinal())));
	}

	/** A player left: forget them and tell the others. */
	public static void forget(MinecraftServer server, UUID id) {
		if (CHOICES.remove(id) != null) {
			broadcast(server, new State(id, VanillaPlusConfig.ArmorHiding.OFF.ordinal()));
		}
	}

	private static void broadcast(MinecraftServer server, State state) {
		for (ServerPlayer other : server.getPlayerList().getPlayers()) {
			if (Platform.get().canSend(other, State.TYPE)) {
				Platform.get().send(other, state);
			}
		}
	}

	/** Client side: the server says what this player chose. */
	public static void apply(State state) {
		set(state.player(), choice(state.choice()));
	}

	/** Also used by the player's game for their own choice when the server doesn't have the mod. */
	public static void set(UUID player, VanillaPlusConfig.ArmorHiding choice) {
		if (choice == VanillaPlusConfig.ArmorHiding.OFF) {
			CHOICES.remove(player);
		} else {
			CHOICES.put(player, choice);
		}
	}

	/** Client side: left the world. */
	public static void clear() {
		CHOICES.clear();
	}
}
