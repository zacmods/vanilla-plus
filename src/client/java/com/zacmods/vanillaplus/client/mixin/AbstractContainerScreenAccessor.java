package com.zacmods.vanillaplus.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int zacs_vanillaplus$left();

	@Accessor("topPos")
	int zacs_vanillaplus$top();

	@Accessor("imageWidth")
	int zacs_vanillaplus$width();

	@Accessor("imageHeight")
	int zacs_vanillaplus$height();
}
