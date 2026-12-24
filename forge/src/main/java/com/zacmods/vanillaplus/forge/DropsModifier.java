package com.zacmods.vanillaplus.forge;

import com.mojang.serialization.MapCodec;
import com.zacmods.vanillaplus.VanillaPlus;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.common.loot.IGlobalLootModifier;

/** Runs on everything any loot table gives. Switched on by data/forge/loot_modifiers/global_loot_modifiers.json. */
final class DropsModifier implements IGlobalLootModifier {
	static final MapCodec<DropsModifier> CODEC = MapCodec.unit(new DropsModifier());

	private DropsModifier() {
	}

	@Override
	public ObjectArrayList<ItemStack> apply(LootTable table, ObjectArrayList<ItemStack> drops, LootContext context) {
		VanillaPlus.modifyLoot(context, drops);
		return drops;
	}

	@Override
	public MapCodec<? extends IGlobalLootModifier> codec() {
		return CODEC;
	}
}
