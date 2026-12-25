package com.zacmods.vanillaplus.deathbox;

import com.mojang.serialization.MapCodec;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The wrapped box a player's items go into when they die. It can't be broken, pushed or blown up.
 * Only its owner can open it (right- or left-click), and then it disappears and the items pop out.
 */
public class DeathBoxBlock extends BaseEntityBlock {
	public static final MapCodec<DeathBoxBlock> CODEC = simpleCodec(DeathBoxBlock::new);

	public DeathBoxBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	/** Older versions leave blocks like this one invisible unless they say otherwise. */
	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DeathBoxBlockEntity(pos, state);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DeathBoxBlockEntity box) {
			box.open(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DeathBoxBlockEntity box) {
			box.open(player);
		}
	}
}
