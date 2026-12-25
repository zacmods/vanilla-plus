package com.zacmods.vanillaplus.fabric;

import com.mojang.serialization.MapCodec;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.jetbrains.annotations.Nullable;

import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;

import net.minecraft.resources.RegistryOps;

/**
 * Data condition "zacs_vanillaplus:uncrafting": true when the Uncrafting setting is on. The recipes in
 * data/zacs_vanillaplus/recipe/uncraft/ only load when it is, so switching takes effect after /reload.
 */
public final class UncraftingCondition implements ResourceCondition {
	private static final UncraftingCondition INSTANCE = new UncraftingCondition();
	public static final ResourceConditionType<UncraftingCondition> TYPE =
			ResourceConditionType.create(VanillaPlus.id("uncrafting"), MapCodec.unit(INSTANCE));

	private UncraftingCondition() {
	}

	public static void register() {
		ResourceConditions.register(TYPE);
	}

	@Override
	public ResourceConditionType<?> getType() {
		return TYPE;
	}

	@Override
	public boolean test(RegistryOps.@Nullable RegistryInfoLookup registryInfo) {
		return VanillaPlusConfig.get().uncrafting;
	}
}
