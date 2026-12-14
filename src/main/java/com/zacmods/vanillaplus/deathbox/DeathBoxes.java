package com.zacmods.vanillaplus.deathbox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * Death box: when a player dies (and keepInventory is off), their items and part of their experience go into
 * a wrapped box at the spot they died, with their name floating above it. It never despawns.
 * <p>
 * If they died somewhere a box can't go (in lava, in the void, inside a wall), it goes to the nearest spot
 * with ground under it, up to 48 blocks away. If there's nowhere at all, vanilla drops happen as usual.
 */
public final class DeathBoxes {
	public static final ResourceKey<Block> KEY = ResourceKey.create(Registries.BLOCK, VanillaPlus.id("death_box"));
	public static final Block BLOCK = new DeathBoxBlock(BlockBehaviour.Properties.of()
			.setId(KEY)
			.mapColor(MapColor.COLOR_RED)
			.strength(-1.0F, 3600000.0F)
			.noLootTable()); // unbreakable blocks can't be pushed by pistons either
	public static BlockEntityType<DeathBoxBlockEntity> BLOCK_ENTITY;

	private static final String LABEL_TAG = "zacs_vanillaplus.death_box_label";
	private static final int NEAR_SEARCH = 6;
	private static final int FAR_SEARCH = 48;

	/** Players whose experience just went into a box, so vanilla shouldn't drop orbs too. */
	private static final Set<UUID> XP_STORED = new HashSet<>();

	private DeathBoxes() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.BLOCK, KEY, BLOCK);
		BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, KEY.identifier(),
				FabricBlockEntityTypeBuilder.create(DeathBoxBlockEntity::new, BLOCK).build());
	}

	/**
	 * Packs the dead player's inventory into a box. Returns false (and changes nothing) if the feature is off,
	 * there's nothing to keep, or no spot was found; vanilla then drops everything as usual.
	 */
	public static boolean store(ServerPlayer player) {
		XP_STORED.remove(player.getUUID()); // never carry an old "XP is in a box" over to this death
		VanillaPlusConfig config = VanillaPlusConfig.get();
		if (!config.deathBox || player.isSpectator()) {
			return false;
		}
		Inventory inventory = player.getInventory();
		List<ItemStack> items = new ArrayList<>();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.isEmpty()) {
				items.add(stack.copy());
			}
		}
		int vanillaXp = Math.min(player.experienceLevel * 7, 100);
		int xp = Math.max(vanillaXp, (int) ((long) totalExperience(player) * config.deathBoxXpPercent / 100));
		if (items.isEmpty() && xp == 0) {
			return false;
		}
		ServerLevel level = player.level();
		BlockPos pos = findSpot(level, player.blockPosition());
		if (pos == null) {
			return false;
		}
		if (!level.setBlock(pos, BLOCK.defaultBlockState(), Block.UPDATE_ALL)
				|| !(level.getBlockEntity(pos) instanceof DeathBoxBlockEntity box)) {
			return false;
		}
		Display.TextDisplay label = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
		UUID labelId = null;
		if (label != null) {
			label.setText(Component.literal(player.getGameProfile().name()));
			label.setBillboardConstraints(Display.BillboardConstraints.CENTER);
			label.setPos(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5);
			label.addTag(LABEL_TAG);
			if (level.addFreshEntity(label)) {
				labelId = label.getUUID();
			}
		}
		box.fill(player, items, xp, labelId);
		inventory.clearContent();
		XP_STORED.add(player.getUUID());
		if (config.deathBoxMessage) {
			player.sendSystemMessage(Component.translatable("message.zacs_vanillaplus.death_box.where",
					pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GOLD));
		}
		return true;
	}

	/** True once after {@link #store}: the experience is in the box, so drop no orbs. */
	public static boolean takeXpStored(Player player) {
		return XP_STORED.remove(player.getUUID());
	}

	/** All the experience points the player has, worked out from their level and progress bar. */
	private static int totalExperience(Player player) {
		int level = player.experienceLevel;
		long points;
		if (level <= 16) {
			points = (long) level * level + 6L * level;
		} else if (level <= 31) {
			points = (long) (2.5 * level * level - 40.5 * level + 360);
		} else {
			points = (long) (4.5 * level * level - 162.5 * level + 2220);
		}
		points += (long) (player.experienceProgress * player.getXpNeededForNextLevel());
		return (int) Math.min(Integer.MAX_VALUE, Math.max(0, points));
	}

	/** Where the box goes: where the player died if possible, else the nearest spot with ground under it. */
	static BlockPos findSpot(ServerLevel level, BlockPos died) {
		int minY = level.getMinY();
		int maxY = level.getMaxY();
		BlockPos start = new BlockPos(died.getX(), Math.clamp(died.getY(), minY + 1, maxY - 1), died.getZ());
		if (start.getY() == died.getY() && fits(level, start, false)) {
			return start;
		}
		// Nearby: in a small cube around the spot, nearest first.
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(start.offset(-NEAR_SEARCH, -NEAR_SEARCH, -NEAR_SEARCH), start.offset(NEAR_SEARCH, NEAR_SEARCH, NEAR_SEARCH))) {
			double distance = pos.distSqr(start);
			if (distance < bestDistance && fits(level, pos, true)) {
				best = pos.immutable();
				bestDistance = distance;
			}
		}
		if (best != null) {
			return best;
		}
		// Farther out (fell into the void, or a big lava lake): the top of the ground in rings around the spot.
		for (int r = 0; r <= FAR_SEARCH; r += 2) {
			for (int dx = -r; dx <= r; dx += 2) {
				for (int dz = -r; dz <= r; dz += 2) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue; // only the ring's edge; the inside was already checked
					}
					int x = start.getX() + dx;
					int z = start.getZ() + dz;
					if (!level.isLoaded(new BlockPos(x, start.getY(), z))) {
						continue;
					}
					int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
					if (top > minY && top < maxY) {
						BlockPos pos = new BlockPos(x, top, z);
						if (fits(level, pos, true)) {
							return pos;
						}
					}
				}
			}
		}
		return null;
	}

	private static boolean fits(ServerLevel level, BlockPos pos, boolean needsGround) {
		if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (!(state.isAir() || state.canBeReplaced()) || level.getBlockEntity(pos) != null
				|| state.getFluidState().is(FluidTags.LAVA)) {
			return false;
		}
		BlockState below = level.getBlockState(pos.below());
		if (below.getFluidState().is(FluidTags.LAVA)) {
			return false;
		}
		return !needsGround || below.isFaceSturdy(level, pos.below(), Direction.UP);
	}
}
