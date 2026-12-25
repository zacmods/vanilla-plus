package com.zacmods.vanillaplus.fabric.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;

@Mixin(Item.class)
public interface ItemComponentsAccessor {
	@Mutable
	@Final
	@Accessor("components")
	void zacs_vanillaplus$setComponents(DataComponentMap components);
}
