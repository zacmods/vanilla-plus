package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.client.Zoom;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

/** Zoom key: your own player counts as looking through a spyglass while the key is held. */
@Mixin(Player.class)
abstract class PlayerScopingMixin {
	@Inject(method = "isScoping", at = @At("RETURN"), cancellable = true)
	private void zacs_vanillaplus$zoom(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && Zoom.active() && (Object) this instanceof LocalPlayer) {
			cir.setReturnValue(true);
		}
	}
}
