package com.zacmods.vanillaplus.neoforge.test;

import com.zacmods.vanillaplus.test.AllTests;
import com.zacmods.vanillaplus.test.ClientSmokeTest;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.TickEvent;

/** Registers the game tests, and runs the client test when asked to. Development only. */
@Mod(AllTests.MOD_ID)
public final class TestMod {
	public TestMod(IEventBus modBus) {
		modBus.addListener((RegisterGameTestsEvent event) -> event.register(AllTests.class));
		if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
				if (event.phase == TickEvent.Phase.END) {
					ClientSmokeTest.tick(Minecraft.getInstance());
				}
			});
		}
	}
}
