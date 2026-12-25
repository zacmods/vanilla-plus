package com.zacmods.vanillaplus.feature;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.zacmods.vanillaplus.Experience;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Repair with XP: press the key (R by default) to fix your Mending items with experience, on demand.
 * Same rate as Mending itself: 1 experience point fixes 2 durability. Fixes the item in your main hand
 * first, then your off hand, then the armor you're wearing, for as long as your experience lasts.
 * The key only sends "repair please"; the server checks everything itself.
 */
public final class XpRepair {
	private static final int DURABILITY_PER_POINT = 2;
	private static final int COOLDOWN_TICKS = 10;
	private static final EquipmentSlot[] ORDER = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
			EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Map<UUID, Integer> LAST_USE = new HashMap<>();

	/** Sent by the player's game when they press the key. It carries no data. */
	public record Request() implements CustomPacketPayload {
		public static final Request INSTANCE = new Request();
		public static final CustomPacketPayload.Type<Request> TYPE = new CustomPacketPayload.Type<>(VanillaPlus.id("xp_repair"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private XpRepair() {
	}

	/** The key was pressed: repair what can be repaired and tell the player what it cost. */
	public static void onRequest(ServerPlayer player) {
		if (!VanillaPlusConfig.get().xpRepair || !player.isAlive() || player.isSpectator()) {
			return;
		}
		int now = player.level().getServer().getTickCount();
		Integer last = LAST_USE.get(player.getUUID());
		if (last != null && now - last < COOLDOWN_TICKS) {
			return;
		}
		LAST_USE.put(player.getUUID(), now);
		int spent = repair(player);
		if (spent > 0) {
			player.displayClientMessage(Component.translatable("message.zacs_vanillaplus.xp_repair.done", spent), true);
			player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.0F);
		} else if (Experience.total(player) == 0) {
			player.displayClientMessage(Component.translatable("message.zacs_vanillaplus.xp_repair.no_xp"), true);
		} else {
			player.displayClientMessage(Component.translatable("message.zacs_vanillaplus.xp_repair.nothing"), true);
		}
	}

	/** Repairs Mending items in hand and worn, paying with experience. Returns the points spent. */
	public static int repair(ServerPlayer player) {
		var mending = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.MENDING);
		if (mending.isEmpty()) {
			return 0;
		}
		int spent = 0;
		for (EquipmentSlot slot : ORDER) {
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.isEmpty() || !stack.isDamaged() || EnchantmentHelper.getItemEnchantmentLevel(mending.get(), stack) <= 0) {
				continue;
			}
			int available = Experience.total(player);
			if (available <= 0) {
				break;
			}
			int damage = stack.getDamageValue();
			int points = Math.min(available, (damage + DURABILITY_PER_POINT - 1) / DURABILITY_PER_POINT);
			stack.setDamageValue(Math.max(0, damage - points * DURABILITY_PER_POINT));
			player.giveExperiencePoints(-points);
			spent += points;
		}
		return spent;
	}

	public static void forget(UUID player) {
		LAST_USE.remove(player);
	}
}
