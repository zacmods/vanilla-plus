package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Shears Hide Frames (World settings): use shears on an item frame (glow frames too) to hide or show the frame.
 * The item in it stays visible. Sneak to put shears in a frame as usual. An empty frame can't be hidden (you'd
 * never find it again), and a frame hidden this way shows again as soon as it's emptied.
 */
public final class FrameHiding {
	/** Marks frames hidden with shears, so only those show again when emptied (ones hidden by commands are left alone). */
	public static final String HIDDEN_TAG = VanillaPlus.MOD_ID + ".hidden_frame";

	private FrameHiding() {
	}

	public static InteractionResult onInteract(Player player, Level level, InteractionHand hand, Entity entity) {
		if (!(entity instanceof ItemFrame frame) || player.isShiftKeyDown() || player.isSpectator()
				|| !player.getItemInHand(hand).is(Items.SHEARS)) {
			return InteractionResult.PASS;
		}
		// The server decides (its setting counts), and the frame's look reaches every player from there.
		if (!(level instanceof ServerLevel serverLevel) || !VanillaPlusConfig.get().shearsHideFrames
				|| !player.mayBuild() || !serverLevel.mayInteract(player, frame.blockPosition())) {
			return InteractionResult.PASS;
		}
		if (frame.getItem().isEmpty() && !frame.isInvisible()) {
			player.displayClientMessage(Component.translatable("message.zacs_vanillaplus.frame.empty"), true);
			return InteractionResult.SUCCESS;
		}
		boolean hide = !frame.isInvisible();
		frame.setInvisible(hide);
		if (hide) {
			frame.addTag(HIDDEN_TAG);
		} else {
			frame.removeTag(HIDDEN_TAG);
		}
		level.playSound(null, frame.getX(), frame.getY(), frame.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	/** After a frame's item changes: a frame hidden with shears shows again once it's empty. */
	public static void afterSetItem(ItemFrame frame) {
		if (!frame.level().isClientSide() && frame.getItem().isEmpty() && frame.isInvisible() && frame.removeTag(HIDDEN_TAG)) {
			frame.setInvisible(false);
		}
	}
}
