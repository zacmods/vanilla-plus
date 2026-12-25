package com.zacmods.vanillaplus.fabric.mixin;

import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.zacmods.vanillaplus.VanillaPlus;

import org.spongepowered.asm.mixin.Mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** Runs on everything any loot table gives. (Fabric API only has an event for this from Minecraft 1.21.6; NeoForge and Forge have loot modifiers.) */
@Mixin(LootTable.class)
abstract class LootTableMixin {
	@WrapMethod(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V")
	private void zacs_vanillaplus$modifyLoot(LootContext context, Consumer<ItemStack> output, Operation<Void> original) {
		ObjectArrayList<ItemStack> drops = new ObjectArrayList<>();
		original.call(context, (Consumer<ItemStack>) drops::add);
		VanillaPlus.modifyLoot(context, drops);
		drops.forEach(output);
	}
}
