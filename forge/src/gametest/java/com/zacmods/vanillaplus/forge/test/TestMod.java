package com.zacmods.vanillaplus.forge.test;

import com.zacmods.vanillaplus.test.ClientSmokeTest;
import com.zacmods.vanillaplus.test.LoaderTests;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

/** Registers the game tests, and runs the client test when asked to. Development only. */
@Mod(LoaderTests.MOD_ID)
public final class TestMod {
	public TestMod(FMLJavaModLoadingContext context) {
		RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
			if (event.getRegistryKey().equals(Registries.TEST_FUNCTION)) {
				LoaderTests.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, name, () -> test));
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ClientSmokeTest.tick(Minecraft.getInstance()));
			ScreenEvent.Init.Post.BUS.addListener(event -> ClientSmokeTest.screenOpened(Minecraft.getInstance(), event.getScreen(), event.getListenersList()));
		}
	}
}
