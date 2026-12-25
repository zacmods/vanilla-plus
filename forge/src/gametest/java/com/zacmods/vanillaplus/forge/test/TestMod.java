package com.zacmods.vanillaplus.forge.test;

import com.zacmods.vanillaplus.test.ClientSmokeTest;
import com.zacmods.vanillaplus.test.LoaderTests;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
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
	private static boolean opened;

	public TestMod(FMLJavaModLoadingContext context) {
		context.getModEventBus().addListener((RegisterEvent event) -> {
			if (event.getRegistryKey().equals(Registries.TEST_FUNCTION)) {
				LoaderTests.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, name, () -> test));
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
			MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> ClientSmokeTest.screenOpened(Minecraft.getInstance(), event.getScreen(), event.getListenersList()));
		}
	}

	/** Opens the test world from the title screen. (Forge isn't ready yet when the game is told to go straight into a world.) */
	private static void tick(Minecraft client) {
		if (!opened && client.screen instanceof TitleScreen && client.getOverlay() == null) {
			opened = true;
			client.createWorldOpenFlows().openWorld("clienttest", () -> { });
		}
		ClientSmokeTest.tick(client);
	}
}
