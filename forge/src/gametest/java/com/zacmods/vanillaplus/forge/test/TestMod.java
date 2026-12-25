package com.zacmods.vanillaplus.forge.test;

import com.zacmods.vanillaplus.test.AllTests;
import com.zacmods.vanillaplus.test.ClientSmokeTest;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Registers the game tests, and runs the client test when asked to. Development only. */
@Mod(AllTests.MOD_ID)
public final class TestMod {
	public TestMod(FMLJavaModLoadingContext context) {
		context.getModEventBus().addListener((RegisterGameTestsEvent event) -> event.register(AllTests.class));
		if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ClientSmokeTest.tick(Minecraft.getInstance()));
			MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> ClientSmokeTest.screenOpened(Minecraft.getInstance(), event.getScreen(), event.getListenersList()));
		}
	}
}
