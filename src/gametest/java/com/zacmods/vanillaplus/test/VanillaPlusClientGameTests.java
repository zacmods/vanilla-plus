package com.zacmods.vanillaplus.test;

import com.zacmods.vanillaplus.client.SettingsScreen;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;

/**
 * Opens a world in a real client and takes screenshots of the mod's on-screen parts, so they can be looked at:
 * the clock and mob health panel, the pause menu additions, the settings screen and a death box.
 * Screenshots land in the run folder's screenshots/ and the build pushes them to the ci/screens branch.
 */
public class VanillaPlusClientGameTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL)).create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 1000");
			world.getServer().runCommand("gamerule doDaylightCycle false");

			// A pig to look at, for the mob health panel.
			BlockPos pigPos = context.computeOnClient(client -> BlockPos.containing(client.player.position()).south(2));
			world.getServer().runOnServer(_ -> {
				ServerLevel level = world.getConnection().getServerLevel();
				Pig pig = new Pig(EntityTypes.PIG, level);
				pig.snapTo(pigPos.getX() + 0.5, pigPos.getY(), pigPos.getZ() + 0.5, 0, 0);
				pig.setNoAi(true);
				pig.setHealth(7.0F);
				level.addFreshEntity(pig);
			});
			world.getConnection().waitForClientboundEntityUpdates(EntityTypes.PIG);
			context.getInput().lookAt(pigPos.above());
			context.waitTicks(10);
			context.takeScreenshot("vanillaplus_hud");

			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(10);
			context.takeScreenshot("vanillaplus_pause_menu");
			context.clickScreenButton("screen.zacs_vanillaplus.settings.button");
			context.waitForScreen(SettingsScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("vanillaplus_settings");
			context.setScreen(() -> null);

			// Death box: die with some items, respawn, and look at the box.
			BlockPos deathPos = context.computeOnClient(client -> BlockPos.containing(client.player.position()).east(3));
			world.getServer().runCommand("tp @a %d %d %d".formatted(deathPos.getX(), deathPos.getY() + 1, deathPos.getZ()));
			context.waitTicks(10);
			world.getServer().runCommand("give @a minecraft:diamond 5");
			world.getServer().runCommand("give @a minecraft:iron_sword");
			world.getServer().runCommand("xp add @a 12 levels");
			world.getServer().runCommand("kill @a");
			context.waitForScreen(DeathScreen.class);
			context.waitTicks(25);
			context.takeScreenshot("vanillaplus_death_screen");
			context.clickScreenButton("deathScreen.respawn");
			context.waitForScreen(null);
			BlockPos box = world.getServer().computeOnServer(_ -> {
				ServerLevel level = world.getConnection().getServerLevel();
				for (BlockPos pos : BlockPos.betweenClosed(deathPos.offset(-8, -8, -8), deathPos.offset(8, 8, 8))) {
					if (level.getBlockState(pos).is(DeathBoxes.BLOCK)) {
						return pos.immutable();
					}
				}
				return null;
			});
			if (box == null) {
				throw new AssertionError("No death box near " + deathPos);
			}
			world.getServer().runCommand("tp @a %d %d %d".formatted(box.getX(), box.getY(), box.getZ() - 3));
			context.waitTicks(20);
			context.getInput().lookAt(box);
			context.waitTicks(10);
			context.takeScreenshot("vanillaplus_death_box");
		}
	}
}
