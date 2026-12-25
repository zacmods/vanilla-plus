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
 * Data condition "zacs_vanillaplus:blast_furnace_glass": true when the Blast Glass setting is on. The blast
 * furnace glass recipe only loads when it is, so switching the setting takes effect after /reload.
 */
public final class BlastFurnaceGlassCondition implements ResourceCondition {
	private static final BlastFurnaceGlassCondition INSTANCE = new BlastFurnaceGlassCondition();
	public static final ResourceConditionType<BlastFurnaceGlassCondition> TYPE =
			ResourceConditionType.create(VanillaPlus.id("blast_furnace_glass"), MapCodec.unit(INSTANCE));

	private BlastFurnaceGlassCondition() {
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
		return VanillaPlusConfig.get().blastFurnaceGlass;
	}
}
