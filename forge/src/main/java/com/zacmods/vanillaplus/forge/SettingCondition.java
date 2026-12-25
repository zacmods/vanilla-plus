package com.zacmods.vanillaplus.forge;

import java.util.function.Predicate;

import com.google.gson.JsonObject;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/** A data condition that's true while a setting is on. The recipes that use it only load then, so switching takes effect after /reload. */
final class SettingCondition implements ICondition {
	static final SettingCondition BLAST_FURNACE_GLASS = new SettingCondition("blast_furnace_glass", config -> config.blastFurnaceGlass);
	static final SettingCondition UNCRAFTING = new SettingCondition("uncrafting", config -> config.uncrafting);

	private final ResourceLocation id;
	private final Predicate<VanillaPlusConfig> setting;

	private SettingCondition(String name, Predicate<VanillaPlusConfig> setting) {
		this.id = VanillaPlus.id(name);
		this.setting = setting;
	}

	@Override
	public ResourceLocation getID() {
		return id;
	}

	@Override
	public boolean test(IContext context) {
		return setting.test(VanillaPlusConfig.get());
	}

	/** Reads one of the conditions above from a recipe's file. */
	record Serializer(SettingCondition condition) implements IConditionSerializer<SettingCondition> {
		@Override
		public void write(JsonObject json, SettingCondition value) {
		}

		@Override
		public SettingCondition read(JsonObject json) {
			return condition;
		}

		@Override
		public ResourceLocation getID() {
			return condition.getID();
		}
	}
}
