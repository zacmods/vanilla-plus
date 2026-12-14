package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.deathbox.DeathBoxes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

@Mixin(Player.class)
abstract class PlayerMixin {
	/** Death box: just before vanilla spills the inventory on the ground, pack it into a box instead. */
	@Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"), cancellable = true)
	private void zacs_vanillaplus$deathBox(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && DeathBoxes.store(player)) {
			ci.cancel();
		}
	}

	/** Death box: the experience went into the box, so no orbs drop. */
	@Inject(method = "getBaseExperienceReward", at = @At("HEAD"), cancellable = true)
	private void zacs_vanillaplus$noOrbs(ServerLevel level, CallbackInfoReturnable<Integer> cir) {
		if (DeathBoxes.takeXpStored((Player) (Object) this)) {
			cir.setReturnValue(0);
		}
	}
}
