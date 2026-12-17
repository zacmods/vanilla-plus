package com.zacmods.vanillaplus.feature;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * The trash slot under inventory screens. Click it while holding an item to delete the item. It keeps the
 * last thing you deleted until you delete something else or leave the game: click it with an empty hand to
 * take it back. The player's game only says "trash slot clicked"; the server does the rest.
 */
public final class TrashSlot {
	private static final Map<UUID, ItemStack> LAST = new HashMap<>();

	/** Player's game to server: the trash slot was clicked. */
	public record Click() implements CustomPacketPayload {
		public static final Click INSTANCE = new Click();
		public static final Type<Click> TYPE = new Type<>(VanillaPlus.id("trash_click"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Click> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server to player's game: what the trash slot now shows. */
	public record Contents(ItemStack stack) implements CustomPacketPayload {
		public static final Type<Contents> TYPE = new Type<>(VanillaPlus.id("trash_contents"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Contents> CODEC = ItemStack.OPTIONAL_STREAM_CODEC.map(Contents::new, Contents::stack);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private TrashSlot() {
	}

	public static void onClick(ServerPlayer player) {
		if (!VanillaPlusConfig.get().trashSlot || player.isSpectator()) {
			return;
		}
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		ItemStack last = LAST.getOrDefault(player.getUUID(), ItemStack.EMPTY);
		if (!carried.isEmpty()) {
			LAST.put(player.getUUID(), carried.copy());
			menu.setCarried(ItemStack.EMPTY);
		} else if (!last.isEmpty()) {
			LAST.remove(player.getUUID());
			menu.setCarried(last);
		} else {
			return;
		}
		menu.broadcastChanges();
		ServerPlayNetworking.send(player, new Contents(LAST.getOrDefault(player.getUUID(), ItemStack.EMPTY).copy()));
	}

	public static void forget(UUID player) {
		LAST.remove(player);
	}
}
