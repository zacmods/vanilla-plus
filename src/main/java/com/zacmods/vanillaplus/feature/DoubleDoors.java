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
import net.minecraft.world.level.block.state.properties.DoorHingeSide;

/**
 * Doors, trapdoors and fence gates that make a proper pair open and close together. Sneak to move just one.
 * Only mirror-image pairs count, so each door or trapdoor has at most one partner:
 * <ul>
 * <li>Doors: side by side in one line, facing the same way, hinged on opposite sides so they meet in the middle
 * (the classic double door). Back-to-back doors, doors at a corner and doors hinged on the same side stay separate.</li>
 * <li>Trapdoors: side by side at the same height, hinged on the outer edges so they meet in the middle (cellar doors).</li>
 * <li>Fence gates: end to end in a line; the partner swings the same way as the one clicked.</li>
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
		BlockPos otherPos = pos.relative(doorPartnerSide(door));
		BlockState other = level.getBlockState(otherPos);
		if (other.getBlock() instanceof DoorBlock otherBlock && ((DoorBlockAccessor) otherBlock).zacs_vanillaplus$type().canOpenByHand()
				&& other.getValue(DoorBlock.HALF) == door.getValue(DoorBlock.HALF)
				&& other.getValue(DoorBlock.FACING) == door.getValue(DoorBlock.FACING)
				&& other.getValue(DoorBlock.HINGE) != door.getValue(DoorBlock.HINGE)
				&& other.getValue(DoorBlock.OPEN) != open) {
			otherBlock.setOpen(player, level, other, otherPos, open);
		}
	}

	/**
	 * Where a door's partner stands: next to it in the same line, on the side away from its hinge. A left-hinged
	 * door's hinge is on the left as you face the way it faces, so its partner is on the right, and the other way round.
	 */
	public static Direction doorPartnerSide(BlockState door) {
		Direction facing = door.getValue(DoorBlock.FACING);
		return door.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
	}

	public static void afterTrapdoor(Level level, BlockPos pos, Player player) {
		BlockState trapdoor = level.getBlockState(pos);
		if (!active(player) || !(trapdoor.getBlock() instanceof TrapDoorBlock block) || !((TrapDoorBlockAccessor) block).zacs_vanillaplus$type().canOpenByHand()) {
			return;
		}
		boolean open = trapdoor.getValue(TrapDoorBlock.OPEN);
		// A trapdoor's hinge is on the edge opposite the way it faces, so its partner is the one in front of it,
		// facing back at it: the two hinges end up on the outer edges and the panels meet in the middle.
		Direction facing = trapdoor.getValue(TrapDoorBlock.FACING);
		BlockPos otherPos = pos.relative(facing);
		BlockState other = level.getBlockState(otherPos);
		if (other.getBlock() instanceof TrapDoorBlock otherBlock && ((TrapDoorBlockAccessor) otherBlock).zacs_vanillaplus$type().canOpenByHand()
				&& other.getValue(TrapDoorBlock.HALF) == trapdoor.getValue(TrapDoorBlock.HALF)
				&& other.getValue(TrapDoorBlock.FACING) == facing.getOpposite()
				&& other.getValue(TrapDoorBlock.OPEN) != open) {
			level.setBlock(otherPos, other.setValue(TrapDoorBlock.OPEN, open), 2);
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
