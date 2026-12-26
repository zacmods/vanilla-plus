package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.client.Zoom;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;

/**
 * Zoom key: the zoom itself. Vanilla only zooms while a spyglass is actually being used, so counting as scoping
 * (PlayerScopingMixin) gives the scope view and slower mouse but not the zoom; this gives the zoom, at the
 * spyglass's own strength and, like the spyglass, only in first person. The game eases into it as usual.
 */
@Mixin(AbstractClientPlayer.class)
abstract class ZoomFovMixin {
	/** What a real spyglass gives in vanilla. */
	private static final float SPYGLASS_ZOOM = 0.1F;

	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void zacs_vanillaplus$zoom(CallbackInfoReturnable<Float> cir) {
		if (Zoom.active() && (Object) this instanceof LocalPlayer && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
			cir.setReturnValue(SPYGLASS_ZOOM);
		}
	}
}
