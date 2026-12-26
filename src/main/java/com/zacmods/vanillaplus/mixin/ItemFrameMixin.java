package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.feature.FrameHiding;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.decoration.ItemFrame;

@Mixin(ItemFrame.class)
abstract class ItemFrameMixin {
	/** Shears Hide Frames: a frame hidden with shears shows again once its item is taken out. */
	@Inject(method = "setItem(Lnet/minecraft/world/item/ItemStack;Z)V", at = @At("TAIL"))
	private void zacs_vanillaplus$showWhenEmptied(CallbackInfo ci) {
		FrameHiding.afterSetItem((ItemFrame) (Object) this);
	}
}
