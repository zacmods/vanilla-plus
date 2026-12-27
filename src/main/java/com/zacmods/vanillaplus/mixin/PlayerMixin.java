package com.zacmods.vanillaplus.mixin;

import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.deathbox.DeathDrops;
import com.zacmods.vanillaplus.feature.Crawling;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mixin(Player.class)
abstract class PlayerMixin {
	/** Death box: from here on, items other mods drop for this player (Trinkets slots and the like) are held back. */
	@Inject(method = "dropEquipment", at = @At("HEAD"))
	private void zacs_vanillaplus$holdOtherDrops(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && VanillaPlusConfig.get().deathBox) {
			DeathDrops.begin(player);
		}
	}

	/** Death box: just before vanilla spills the inventory on the ground, pack it (and the held-back items) into a box instead. */
	@Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"), cancellable = true)
	private void zacs_vanillaplus$deathBox(ServerLevel level, CallbackInfo ci) {
		List<ItemStack> others = DeathDrops.finish();
		if ((Object) this instanceof ServerPlayer player && DeathBoxes.store(player, others)) {
			DeathDrops.stored();
			ci.cancel();
		} else {
			DeathDrops.release();
		}
	}

	/** Death box: anything still held back (no box this time, or Keep Inventory is on) goes back into the world. */
	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void zacs_vanillaplus$releaseOtherDrops(ServerLevel level, CallbackInfo ci) {
		DeathDrops.release();
	}

	/** Death box: the experience went into the box, so no orbs drop. */
	@Inject(method = "getBaseExperienceReward", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$noOrbs(ServerLevel level, CallbackInfoReturnable<Integer> cir) {
		if (DeathBoxes.takeXpStored((Player) (Object) this)) {
			cir.setReturnValue(0);
		}
	}

	/** Crawl key: hold the crawling pose (vanilla's swimming pose on land). Runs on the server and in every player's game. */
	@Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$crawl(CallbackInfo ci) {
		Player self = (Player) (Object) this;
		if (Crawling.isCrawling(self)) {
			self.setPose(Pose.SWIMMING);
			ci.cancel();
		}
	}
}
