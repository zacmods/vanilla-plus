package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.mixin.DoorBlockAccessor;
import com.zacmods.vanillaplus.mixin.TrapDoorBlockAccessor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Doors, trapdoors and fence gates that touch open and close together. Sneak to move just one.
 * <ul>
 * <li>Doors and trapdoors: any touching neighbor (side by side, back to back or face to face) of the same kind
 * that isn't facing and hinged the same way, so two doors that would swing the same direction stay separate.</li>
 * <li>Fence gates: gates side by side in a line; the partner swings the same way as the one clicked.</li>
 * </ul>
 * It runs on both the client and the server, so both move on the same frame instead of the partner waiting for
 * the server. Iron doors and trapdoors never follow, since they need redstone.
 */
public final class DoubleDoors {
	private DoubleDoors() {
	}

	private static boolean active(Player player) {
		return VanillaPlusConfig.get().doubleDoors && !player.isShiftKeyDown();
	}

	public static void afterDoor(Level level, BlockPos pos, Player player) {
		BlockState door = level.getBlockState(pos);
		if (!active(player) || !(door.getBlock() instanceof DoorBlock block) || !((DoorBlockAccessor) block).zacs_vanillaplus$type().canOpenByHand()) {
			return;
		}
		boolean open = door.getValue(DoorBlock.OPEN);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos otherPos = pos.relative(side);
			BlockState other = level.getBlockState(otherPos);
			if (other.getBlock() instanceof DoorBlock otherBlock && ((DoorBlockAccessor) otherBlock).zacs_vanillaplus$type().canOpenByHand()
					&& other.getValue(DoorBlock.HALF) == door.getValue(DoorBlock.HALF)
					&& !(other.getValue(DoorBlock.FACING) == door.getValue(DoorBlock.FACING) && other.getValue(DoorBlock.HINGE) == door.getValue(DoorBlock.HINGE))
					&& other.getValue(DoorBlock.OPEN) != open) {
				otherBlock.setOpen(player, level, other, otherPos, open);
			}
		}
	}

	public static void afterTrapdoor(Level level, BlockPos pos, Player player) {
		BlockState trapdoor = level.getBlockState(pos);
		if (!active(player) || !(trapdoor.getBlock() instanceof TrapDoorBlock block) || !((TrapDoorBlockAccessor) block).zacs_vanillaplus$type().canOpenByHand()) {
			return;
		}
		boolean open = trapdoor.getValue(TrapDoorBlock.OPEN);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos otherPos = pos.relative(side);
			BlockState other = level.getBlockState(otherPos);
			if (other.getBlock() instanceof TrapDoorBlock otherBlock && ((TrapDoorBlockAccessor) otherBlock).zacs_vanillaplus$type().canOpenByHand()
					&& other.getValue(TrapDoorBlock.HALF) == trapdoor.getValue(TrapDoorBlock.HALF)
					&& other.getValue(TrapDoorBlock.FACING) != trapdoor.getValue(TrapDoorBlock.FACING)
					&& other.getValue(TrapDoorBlock.OPEN) != open) {
				level.setBlock(otherPos, other.setValue(TrapDoorBlock.OPEN, open), 2);
			}
		}
	}

	public static void afterGate(Level level, BlockPos pos, Player player) {
		BlockState gate = level.getBlockState(pos);
		if (!active(player) || !(gate.getBlock() instanceof FenceGateBlock)) {
			return;
		}
		boolean open = gate.getValue(FenceGateBlock.OPEN);
		Direction facing = gate.getValue(FenceGateBlock.FACING);
		for (Direction side : new Direction[] {facing.getClockWise(), facing.getCounterClockWise()}) {
			BlockPos otherPos = pos.relative(side);
			BlockState other = level.getBlockState(otherPos);
			if (other.getBlock() instanceof FenceGateBlock && other.getValue(FenceGateBlock.FACING).getAxis() == facing.getAxis()
					&& (other.getValue(FenceGateBlock.OPEN) != open || other.getValue(FenceGateBlock.FACING) != facing)) {
				level.setBlock(otherPos, other.setValue(FenceGateBlock.OPEN, open).setValue(FenceGateBlock.FACING, facing), 10);
			}
		}
	}
}
