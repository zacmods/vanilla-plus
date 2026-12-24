package com.zacmods.vanillaplus.neoforge;

import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.neoforged.neoforge.common.conditions.ICondition;

/** A data condition that's true while a setting is on. The recipes that use it only load then, so switching takes effect after /reload. */
final class SettingCondition implements ICondition {
	static final SettingCondition BLAST_FURNACE_GLASS = new SettingCondition(config -> config.blastFurnaceGlass);
	static final SettingCondition UNCRAFTING = new SettingCondition(config -> config.uncrafting);

	final MapCodec<SettingCondition> codec = MapCodec.unit(this);
	private final Predicate<VanillaPlusConfig> setting;

	private SettingCondition(Predicate<VanillaPlusConfig> setting) {
		this.setting = setting;
	}

	@Override
	public boolean test(IContext context) {
		return setting.test(VanillaPlusConfig.get());
	}

	@Override
	public MapCodec<? extends ICondition> codec() {
		return codec;
	}
}
