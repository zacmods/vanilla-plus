package com.zacmods.vanillaplus.neoforge;

import com.mojang.serialization.MapCodec;
import com.zacmods.vanillaplus.VanillaPlus;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

/** Runs on everything any loot table gives. Switched on by data/neoforge/loot_modifiers/global_loot_modifiers.json. */
final class DropsModifier implements IGlobalLootModifier {
	static final MapCodec<DropsModifier> CODEC = MapCodec.unit(new DropsModifier());

	private DropsModifier() {
	}

	@Override
	public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> drops, LootContext context) {
		VanillaPlus.modifyLoot(context, drops);
		return drops;
	}

	@Override
	public MapCodec<? extends IGlobalLootModifier> codec() {
		return CODEC;
	}

	@Override
	public int priority() {
		return DEFAULT_PRIORITY;
	}
}
