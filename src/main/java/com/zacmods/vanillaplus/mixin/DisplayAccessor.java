package com.zacmods.vanillaplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.entity.Display;

@Mixin(Display.class)
public interface DisplayAccessor {
	@Invoker("setBillboardConstraints")
	void zacs_vanillaplus$setBillboardConstraints(Display.BillboardConstraints constraints);
}
