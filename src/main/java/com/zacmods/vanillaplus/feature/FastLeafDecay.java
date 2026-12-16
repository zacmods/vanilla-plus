package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fast leaf decay: once leaves are cut off from any log, they fall within a couple of seconds instead of
 * vanilla's minutes. Each leaf goes at a slightly random moment, so the tree crumbles rather than vanishing
 * in one go. Leaves placed by players never decay, as in vanilla. Drops (saplings, sticks, apples) are the same.
 */
public final class FastLeafDecay {
	private FastLeafDecay() {
	}

	/** Called after vanilla's leaf update, which works out how far the leaf is from a log. */
	public static void afterUpdate(ServerLevel level, BlockPos pos, RandomSource random) {
		if (!VanillaPlusConfig.get().fastLeafDecay) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof LeavesBlock) || state.getValue(LeavesBlock.PERSISTENT)
				|| state.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE) {
			return;
		}
		if (random.nextInt(3) == 0) {
			Block.dropResources(state, level, pos);
			level.removeBlock(pos, false);
		} else {
			// Not yet: check again in a moment (vanilla's leaf update runs again then).
			level.scheduleTick(pos, state.getBlock(), 4 + random.nextInt(16));
		}
	}
}
