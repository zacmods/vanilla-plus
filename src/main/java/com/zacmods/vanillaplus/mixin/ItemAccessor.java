package com.zacmods.vanillaplus.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.item.Item;

@Mixin(Item.class)
public interface ItemAccessor {
	@Mutable
	@Final
	@Accessor("maxStackSize")
	void zacs_vanillaplus$setMaxStackSize(int size);
}
