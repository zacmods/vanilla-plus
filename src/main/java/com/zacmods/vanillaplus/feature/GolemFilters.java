package com.zacmods.vanillaplus.feature;

import java.util.ArrayList;
import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.mixin.CompoundContainerAccessor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Copper golems treat item frames on chests as filters.
 * <ul>
 * <li>A chest with a framed item only takes the framed item(s), even when it's empty.</li>
 * <li>A chest without frames works as in vanilla (empty, or already holding the same item), except that the
 * golem skips plain empty chests when a framed chest for its item is nearby.</li>
 * </ul>
 */
public final class GolemFilters {
	/** How far around the golem to look for a framed chest that wants its item. */
	private static final double NEARBY = 16.0;

	private GolemFilters() {
	}

	/** True or false to decide, or null to leave it to vanilla. */
	public static Boolean mayLeaveItem(PathfinderMob golem, Container container) {
		if (!VanillaPlusConfig.get().copperGolemFilters) {
			return null;
		}
		ItemStack held = golem.getMainHandItem();
		if (held.isEmpty()) {
			return null;
		}
		List<BlockEntity> blocks = new ArrayList<>();
		collect(container, blocks);
		if (blocks.isEmpty()) {
			return null;
		}
		Level level = blocks.getFirst().getLevel();
		if (level == null) {
			return null;
		}
		List<ItemStack> filters = new ArrayList<>();
		for (BlockEntity block : blocks) {
			filters.addAll(framedItems(level, block.getBlockPos()));
		}
		if (!filters.isEmpty()) {
			return filters.stream().anyMatch(f -> ItemStack.isSameItem(f, held));
		}
		// No frames on this chest. If vanilla would only take it because it's empty, check for a better home first.
		if (container.isEmpty() && framedChestNearbyWants(golem, level, held)) {
			return false;
		}
		return null;
	}

	private static void collect(Container container, List<BlockEntity> out) {
		if (container instanceof BlockEntity block) {
			out.add(block);
		} else if (container instanceof CompoundContainer compound) {
			CompoundContainerAccessor parts = (CompoundContainerAccessor) compound;
			collect(parts.zacs_vanillaplus$first(), out);
			collect(parts.zacs_vanillaplus$second(), out);
		}
	}

	/** Items in the item frames hanging on the block at this position. */
	private static List<ItemStack> framedItems(Level level, BlockPos pos) {
		List<ItemStack> items = new ArrayList<>();
		for (ItemFrame frame : level.getEntitiesOfClass(ItemFrame.class, new AABB(pos).inflate(1.0))) {
			if (!frame.getItem().isEmpty() && frame.getPos().relative(frame.getDirection().getOpposite()).equals(pos)) {
				items.add(frame.getItem());
			}
		}
		return items;
	}

	private static boolean framedChestNearbyWants(PathfinderMob golem, Level level, ItemStack held) {
		for (ItemFrame frame : level.getEntitiesOfClass(ItemFrame.class, golem.getBoundingBox().inflate(NEARBY))) {
			if (ItemStack.isSameItem(frame.getItem(), held)) {
				BlockPos support = frame.getPos().relative(frame.getDirection().getOpposite());
				if (level.getBlockEntity(support) instanceof Container) {
					return true;
				}
			}
		}
		return false;
	}
}
