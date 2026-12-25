package com.zacmods.vanillaplus.feature;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Vein Miner (pickaxe: the whole ore vein), Lumberjack (axe: the whole tree) and Area Miner (pickaxe and
 * shovel: a block of the wall or floor around the one you mine: 3x3 at level I, 3 tall by 5 wide at level II,
 * 5x5 at level III).
 * <p>
 * Extra blocks are broken as if the player broke each one: drops, Fortune and Silk Touch, tool wear,
 * hunger and other mods' protection all apply. Mining stops before the tool would break.
 * Sneak to mine a single block.
 */
public final class MiningEnchantments {
	/** Every ore, vanilla or modded. Fabric and NeoForge call the tag "c:ores"; Forge calls it "forge:ores". */
	private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, new ResourceLocation("c", "ores"));
	private static final TagKey<Block> FORGE_ORES = TagKey.create(Registries.BLOCK, new ResourceLocation("forge", "ores"));
	/** A little farther than anyone can reach. */
	private static final double REACH = 6.0;
	/** True while this class is breaking the extra blocks, so they don't set off more mining. */
	private static boolean breaking = false;
	/** The face of the block each player is mining, remembered from just before the block broke. */
	private static final Map<UUID, Direction> FACE = new HashMap<>();

	private MiningEnchantments() {
	}

	/** Called just before a block breaks: remembers which face the player was mining. */
	public static void beforeBreak(Level level, Player player, BlockPos pos) {
		if (breaking || level.isClientSide() || !(player instanceof ServerPlayer)) {
			return;
		}
		Direction face = null;
		HitResult hit = player.pick(REACH, 1.0F, false);
		if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK && blockHit.getBlockPos().equals(pos)) {
			face = blockHit.getDirection();
		}
		if (face == null) {
			face = Direction.orderedByNearest(player)[0].getOpposite();
		}
		FACE.put(player.getUUID(), face);
	}

	/** Called after a block broke. */
	public static void afterBreak(Level level, Player player, BlockPos pos, BlockState state) {
		if (breaking || !(level instanceof ServerLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		Direction face = FACE.remove(player.getUUID());
		if (player.isShiftKeyDown() || player.isCreative()) {
			return;
		}
		ItemStack tool = player.getMainHandItem();
		if (tool.isEmpty()) {
			return;
		}
		VanillaPlusConfig config = VanillaPlusConfig.get();
		List<BlockPos> extra = List.of();
		if ((state.is(ORES) || state.is(FORGE_ORES)) && ModEnchantments.level(tool, ModEnchantments.VEIN_MINER) > 0) {
			extra = vein(level, pos, state.getBlock(), config.veinMinerMaxBlocks - 1);
		} else if (state.is(BlockTags.LOGS) && ModEnchantments.level(tool, ModEnchantments.LUMBERJACK) > 0) {
			extra = vein(level, pos, state.getBlock(), config.lumberjackMaxBlocks - 1);
		}
		if (extra.isEmpty() && face != null) {
			int areaLevel = ModEnchantments.level(tool, ModEnchantments.AREA_MINER);
			if (areaLevel > 0) {
				extra = area(level, pos, state, face, player.getDirection(), Math.min(areaLevel, 3), tool);
			}
		}
		if (extra.isEmpty()) {
			return;
		}
		breaking = true;
		try {
			for (BlockPos next : extra) {
				ItemStack held = player.getMainHandItem();
				if (held != tool || held.isEmpty() || (held.isDamageableItem() && held.getDamageValue() >= held.getMaxDamage() - 1)) {
					break; // tool switched, gone, or about to break
				}
				serverPlayer.gameMode.destroyBlock(next);
			}
		} finally {
			breaking = false;
		}
	}

	/** Connected blocks of the same kind (touching on any side, edge or corner), nearest first. */
	private static List<BlockPos> vein(Level level, BlockPos start, Block block, int max) {
		List<BlockPos> found = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		seen.add(start);
		queue.add(start);
		while (!queue.isEmpty() && found.size() < max) {
			BlockPos here = queue.poll();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						BlockPos next = here.offset(dx, dy, dz);
						if (found.size() >= max || !seen.add(next) || !level.isLoaded(next)) {
							continue;
						}
						if (level.getBlockState(next).is(block)) {
							found.add(next);
							queue.add(next);
						}
					}
				}
			}
		}
		return found;
	}

	/**
	 * The area around the mined block, flat against the face that was mined. Level I: 3x3. Level II: 3 tall,
	 * 5 wide. Level III: 5x5. On a wall, "wide" runs along the wall. On a floor or ceiling, "wide" runs to the
	 * player's left and right, and "tall" runs the way they're facing.
	 */
	private static List<BlockPos> area(Level level, BlockPos center, BlockState centerState, Direction face, Direction facing, int areaLevel, ItemStack tool) {
		int halfWide = areaLevel >= 2 ? 2 : 1;
		int halfTall = areaLevel >= 3 ? 2 : 1;
		boolean pickaxe = tool.is(ItemTags.PICKAXES);
		boolean shovel = tool.is(ItemTags.SHOVELS);
		if (!pickaxe && !shovel) {
			return List.of();
		}
		float centerHardness = centerState.getDestroySpeed(level, center);
		List<BlockPos> found = new ArrayList<>();
		boolean facingAlongX = facing.getAxis() == Direction.Axis.X;
		for (int w = -halfWide; w <= halfWide; w++) {
			for (int t = -halfTall; t <= halfTall; t++) {
				if (w == 0 && t == 0) {
					continue;
				}
				BlockPos pos = switch (face.getAxis()) {
					case X -> center.offset(0, t, w); // wall facing east or west: wide along Z
					case Z -> center.offset(w, t, 0); // wall facing north or south: wide along X
					case Y -> facingAlongX ? center.offset(t, 0, w) : center.offset(w, 0, t); // floor or ceiling
				};
				if (!level.isLoaded(pos)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (state.isAir() || level.getBlockEntity(pos) instanceof BlockEntity) {
					continue;
				}
				boolean right = pickaxe ? state.is(BlockTags.MINEABLE_WITH_PICKAXE) : state.is(BlockTags.MINEABLE_WITH_SHOVEL);
				float hardness = state.getDestroySpeed(level, pos);
				// Skip much harder blocks (obsidian next to stone) and unbreakable ones (bedrock).
				if (right && hardness >= 0.0F && hardness <= centerHardness + 2.0F && (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state))) {
					found.add(pos);
				}
			}
		}
		return found;
	}
}
