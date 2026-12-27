package com.zacmods.vanillaplus.feature;

import java.util.Optional;

import com.zacmods.vanillaplus.ModEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Pegasus is shared with Hero's Toolkit (see {@link ModEnchantments#PEGASUS}). Chocolate Box 1.0.1 and older had
 * its own Pegasus under its own ID; this swaps that old one for the shared one, at the same level (the higher one if
 * an item somehow has both), so the item keeps Pegasus whichever of the two mods stays installed.
 * Done once a second for each player's inventory, ender chest and whatever container they have open, and for
 * villager trades when they're read.
 */
public final class PegasusUpgrade {
	private PegasusUpgrade() {
	}

	public static void tick(ServerPlayer player) {
		HolderLookup.Provider registries = player.registryAccess();
		upgradeAll(player.getInventory(), registries);
		upgradeAll(player.getEnderChestInventory(), registries);
		if (player.containerMenu != player.inventoryMenu) {
			for (Slot slot : player.containerMenu.slots) {
				if (upgrade(slot.getItem(), registries)) {
					slot.setChanged();
				}
			}
		}
		upgrade(player.containerMenu.getCarried(), registries);
	}

	private static void upgradeAll(Container container, HolderLookup.Provider registries) {
		boolean changed = false;
		for (int i = 0; i < container.getContainerSize(); i++) {
			changed |= upgrade(container.getItem(i), registries);
		}
		if (changed) {
			container.setChanged();
		}
	}

	/** Swaps the old Pegasus on this stack (in place) for the shared one. Returns whether anything changed. */
	public static boolean upgrade(ItemStack stack, HolderLookup.Provider registries) {
		if (stack.isEmpty() || (!hasOld(stack.get(DataComponents.ENCHANTMENTS)) && !hasOld(stack.get(DataComponents.STORED_ENCHANTMENTS)))) {
			return false;
		}
		HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
		Optional<Holder.Reference<Enchantment>> shared = enchantments.get(ModEnchantments.PEGASUS);
		if (shared.isEmpty()) {
			return false;
		}
		boolean changed = swap(stack, DataComponents.ENCHANTMENTS, shared.get());
		changed |= swap(stack, DataComponents.STORED_ENCHANTMENTS, shared.get());
		return changed;
	}

	private static boolean swap(ItemStack stack, DataComponentType<ItemEnchantments> type, Holder<Enchantment> shared) {
		ItemEnchantments current = stack.get(type);
		if (!hasOld(current)) {
			return false;
		}
		int level = current.keySet().stream().filter(PegasusUpgrade::isOld).mapToInt(current::getLevel).max().orElse(0);
		ItemEnchantments.Mutable updated = new ItemEnchantments.Mutable(current);
		updated.removeIf(PegasusUpgrade::isOld);
		updated.set(shared, Math.max(level, updated.getLevel(shared)));
		stack.set(type, updated.toImmutable());
		return true;
	}

	private static boolean hasOld(ItemEnchantments enchantments) {
		return enchantments != null && enchantments.keySet().stream().anyMatch(PegasusUpgrade::isOld);
	}

	private static boolean isOld(Holder<Enchantment> enchantment) {
		return enchantment.is(ModEnchantments.OLD_PEGASUS);
	}
}
