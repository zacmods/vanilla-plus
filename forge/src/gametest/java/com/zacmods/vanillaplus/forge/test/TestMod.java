package com.zacmods.vanillaplus.forge.test;

import com.zacmods.vanillaplus.test.ClientSmokeTest;
import com.zacmods.vanillaplus.test.LoaderTests;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

/** Registers the game tests, and runs the client test when asked to. Development only. */
@Mod(LoaderTests.MOD_ID)
public final class TestMod {
	public TestMod(FMLJavaModLoadingContext context) {
		context.getModEventBus().addListener((RegisterEvent event) -> {
			if (event.getRegistryKey().equals(Registries.TEST_FUNCTION)) {
				LoaderTests.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, name, () -> test));
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ClientSmokeTest.tick(Minecraft.getInstance()));
			MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> ClientSmokeTest.screenOpened(Minecraft.getInstance(), event.getScreen(), event.getListenersList()));
		}
	}
}
