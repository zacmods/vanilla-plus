package com.zacmods.vanillaplus.forge;

import java.util.function.Predicate;

import com.mojang.serialization.Codec;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraftforge.common.crafting.conditions.ICondition;

/** A data condition that's true while a setting is on. The recipes that use it only load then, so switching takes effect after /reload. */
final class SettingCondition implements ICondition {
	static final SettingCondition BLAST_FURNACE_GLASS = new SettingCondition(config -> config.blastFurnaceGlass);
	static final SettingCondition UNCRAFTING = new SettingCondition(config -> config.uncrafting);

	final Codec<SettingCondition> codec = Codec.unit(this);
	private final Predicate<VanillaPlusConfig> setting;

	private SettingCondition(Predicate<VanillaPlusConfig> setting) {
		this.setting = setting;
	}

	@Override
	public boolean test(IContext context) {
		return setting.test(VanillaPlusConfig.get());
	}

	@Override
	public Codec<? extends ICondition> codec() {
		return codec;
	}
}
