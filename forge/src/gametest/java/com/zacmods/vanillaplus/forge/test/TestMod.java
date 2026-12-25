package com.zacmods.vanillaplus.forge.test;

import com.zacmods.vanillaplus.test.AllTests;
import com.zacmods.vanillaplus.test.ClientSmokeTest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Registers the game tests, and runs the client test when asked to. Development only. */
@Mod(AllTests.MOD_ID)
public final class TestMod {
	private static boolean opened;

	public TestMod() {
		FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterGameTestsEvent event) -> event.register(AllTests.class));
		// The game test server never loads the server settings Forge itself asks for when something goes wrong.
		MinecraftForge.EVENT_BUS.addListener((LevelEvent.Load event) -> {
			if (event.getLevel() instanceof ServerLevel level && level.getServer() instanceof GameTestServer && level.dimension() == Level.OVERWORLD) {
				ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.SERVER, FMLPaths.CONFIGDIR.get());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
				if (event.phase == TickEvent.Phase.END) {
					tick(Minecraft.getInstance());
				}
			});
			MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> ClientSmokeTest.screenOpened(Minecraft.getInstance(), event.getScreen(), event.getListenersList()));
		}
	}

	/** Opens the test world from the title screen. (Forge isn't ready yet when the game is told to go straight into a world.) */
	private static void tick(Minecraft client) {
		if (!opened && client.screen instanceof TitleScreen && client.getOverlay() == null) {
			opened = true;
			client.createWorldOpenFlows().checkForBackupAndLoad("clienttest", () -> { });
		}
		ClientSmokeTest.tick(client);
	}
}
