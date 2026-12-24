package com.zacmods.vanillaplus.neoforge.test;

import com.zacmods.vanillaplus.test.LoaderTests;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the game tests. Development only. */
@Mod(LoaderTests.MOD_ID)
public final class TestMod {
	public TestMod(IEventBus modBus) {
		modBus.addListener((RegisterEvent event) -> {
			if (event.getRegistryKey().equals(Registries.TEST_FUNCTION)) {
				LoaderTests.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, name, () -> test));
			}
		});
	}
}
