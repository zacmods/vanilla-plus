package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Double doors open and close together: when a player opens or closes a door, the matching door next to it
 * (same kind, facing the same way, hinged on the other side) follows. Sneak to move just one door.
 */
public final class DoubleDoors {
	private DoubleDoors() {
	}

	public static void afterToggle(Level level, BlockPos pos, Player player) {
		if (!VanillaPlusConfig.get().doubleDoors || level.isClientSide() || player.isShiftKeyDown()) {
			return;
		}
		BlockState door = level.getBlockState(pos);
		if (!(door.getBlock() instanceof DoorBlock)) {
			return;
		}
		Direction facing = door.getValue(DoorBlock.FACING);
		for (Direction side : new Direction[] {facing.getClockWise(), facing.getCounterClockWise()}) {
			BlockPos otherPos = pos.relative(side);
			BlockState other = level.getBlockState(otherPos);
			if (other.is(door.getBlock()) && other.getValue(DoorBlock.FACING) == facing
					&& other.getValue(DoorBlock.HALF) == door.getValue(DoorBlock.HALF)
					&& other.getValue(DoorBlock.HINGE) != door.getValue(DoorBlock.HINGE)) {
				boolean open = door.getValue(DoorBlock.OPEN);
				if (other.getValue(DoorBlock.OPEN) != open) {
					((DoorBlock) other.getBlock()).setOpen(player, level, other, otherPos, open);
				}
				return;
			}
		}
	}
}
