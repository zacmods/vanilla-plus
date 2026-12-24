package com.zacmods.vanillaplus.neoforge.test;

import com.zacmods.vanillaplus.test.ClientSmokeTest;
import com.zacmods.vanillaplus.test.LoaderTests;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the game tests, and runs the client test when asked to. Development only. */
@Mod(LoaderTests.MOD_ID)
public final class TestMod {
	public TestMod(IEventBus modBus) {
		modBus.addListener((RegisterEvent event) -> {
			if (event.getRegistryKey().equals(Registries.TEST_FUNCTION)) {
				LoaderTests.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, name, () -> test));
			}
		});
		if (FMLEnvironment.getDist() == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientSmokeTest.tick(Minecraft.getInstance()));
		}
	}
}
