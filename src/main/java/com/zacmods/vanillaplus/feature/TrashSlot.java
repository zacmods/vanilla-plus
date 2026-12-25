package com.zacmods.vanillaplus.feature;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.network.Message;
import com.zacmods.vanillaplus.network.MessageType;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.network.FriendlyByteBuf;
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
	public record Click() implements Message {
		public static final Click INSTANCE = new Click();
		public static final MessageType<Click> TYPE = new MessageType<>("trash_click", Click.class, buffer -> INSTANCE);

		@Override
		public MessageType<?> type() {
			return TYPE;
		}

		@Override
		public void write(FriendlyByteBuf buffer) {
		}
	}

	/** Server to player's game: what the trash slot now shows. */
	public record Contents(ItemStack stack) implements Message {
		public static final MessageType<Contents> TYPE = new MessageType<>("trash_contents", Contents.class, buffer -> new Contents(buffer.readItem()));

		@Override
		public MessageType<?> type() {
			return TYPE;
		}

		@Override
		public void write(FriendlyByteBuf buffer) {
			buffer.writeItem(stack);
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
		Platform.get().send(player, new Contents(LAST.getOrDefault(player.getUUID(), ItemStack.EMPTY).copy()));
	}

	public static void forget(UUID player) {
		LAST.remove(player);
	}
}
