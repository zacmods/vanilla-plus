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
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.feline.Cat;
import com.zacmods.vanillaplus.feature.Pets;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.EntityType;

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
			world.getClientWorld().waitForChunksRender();
			world.getServer().runCommand("time set 1000");
			world.getServer().runCommand("gamerule doDaylightCycle false");

			// A pig to look at, for the mob health panel.
			BlockPos pigPos = context.computeOnClient(client -> BlockPos.containing(client.player.position()).south(3));
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Pig pig = new Pig(EntityType.PIG, level);
				pig.snapTo(pigPos.getX() + 0.5, pigPos.getY(), pigPos.getZ() + 0.5, 0, 0);
				pig.setNoAi(true);
				pig.setHealth(7.0F);
				level.addFreshEntity(pig);
			});
			context.waitTicks(20); // let the new entities reach the client
			lookAt(context, pigPos);
			context.waitTicks(10);
			context.takeScreenshot("vanillaplus_hud");

			// See-through shield: block with a shield and look at the pig.
			world.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:shield");
			context.waitTicks(5);
			net.minecraft.client.KeyMapping useKey = context.computeOnClient(client -> client.options.keyUse);
			context.getInput().holdKey(useKey);
			context.waitTicks(15);
			context.takeScreenshot("vanillaplus_shield_blocking");
			context.getInput().releaseKey(useKey);
			world.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:air");
			context.waitTicks(5);

			// Zoom: hold the key and look at the pig through the spyglass.
			context.getInput().holdKey(com.zacmods.vanillaplus.client.VanillaPlusClient.ZOOM);
			context.waitTicks(15);
			if (!context.computeOnClient(client -> client.player.isScoping())) {
				throw new AssertionError("Holding the Zoom key should look through a spyglass");
			}
			// And actually zoom in: the game eases its field of view toward the spyglass's 0.1. Where it keeps that
			// moves between versions (the renderer, then the camera), so look for a field-of-view number in both.
			String fovModifiers = context.computeOnClient(client -> fovModifiers(client.gameRenderer));
			if (!fovModifiers.matches(".*=0\\.[0-4].*")) {
				throw new AssertionError("Holding the Zoom key should zoom in; field of view: " + fovModifiers);
			}
			context.takeScreenshot("vanillaplus_zoom");
			context.getInput().releaseKey(com.zacmods.vanillaplus.client.VanillaPlusClient.ZOOM);
			context.waitTicks(5);

			// Crawl: press the key to crawl (on both sides), press it again to stand up.
			context.getInput().pressKey(com.zacmods.vanillaplus.client.VanillaPlusClient.CRAWL);
			context.waitTicks(10);
			net.minecraft.world.entity.Pose clientPose = context.computeOnClient(client -> client.player.getPose());
			net.minecraft.world.entity.Pose serverPose = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getPose());
			if (clientPose != net.minecraft.world.entity.Pose.SWIMMING || serverPose != net.minecraft.world.entity.Pose.SWIMMING) {
				throw new AssertionError("The Crawl key should crawl; pose is " + clientPose + " (client), " + serverPose + " (server)");
			}
			context.getInput().pressKey(com.zacmods.vanillaplus.client.VanillaPlusClient.CRAWL);
			context.waitTicks(10);
			clientPose = context.computeOnClient(client -> client.player.getPose());
			if (clientPose != net.minecraft.world.entity.Pose.STANDING) {
				throw new AssertionError("Pressing Crawl again should stand up; pose is " + clientPose);
			}

			// Trash slot: open the inventory, delete a held item, screenshot the slot showing it.
			world.getServer().runCommand("give @a minecraft:oak_log 20");
			context.waitTicks(5);
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(5);
			context.takeScreenshot("vanillaplus_inventory_trash_empty");
			world.getServer().runOnServer(server -> {
				var p = server.getPlayerList().getPlayers().getFirst();
				p.containerMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 20));
				com.zacmods.vanillaplus.feature.TrashSlot.onClick(p);
			});
			context.waitTicks(5);
			context.takeScreenshot("vanillaplus_inventory_trash_full");
			context.setScreen(() -> null);

			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(10);
			context.takeScreenshot("vanillaplus_pause_menu");
			context.clickScreenButton("screen.zacs_vanillaplus.settings.button");
			context.waitForScreen(SettingsScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("vanillaplus_settings");
			context.clickScreenButton("screen.zacs_vanillaplus.category.display");
			context.waitForScreen(com.zacmods.vanillaplus.client.SettingsCategoryScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("vanillaplus_settings_display");
			context.setScreen(() -> new com.zacmods.vanillaplus.client.SettingsScreen(new PauseScreen(true)));
			context.waitTicks(2);
			context.clickScreenButton("screen.zacs_vanillaplus.enchantments.button");
			context.waitForScreen(com.zacmods.vanillaplus.client.EnchantmentSwitchesScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("vanillaplus_enchantment_switches");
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
			BlockPos box = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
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
			lookAt(context, box);
			context.waitTicks(10);
			context.takeScreenshot("vanillaplus_death_box");

			// Pets: a dog on Sit, a dog on Stay (lying down) and a cat on Stay, side by side.
			BlockPos petRow = box.east(8);
			world.getServer().runCommand("tp @a %d %d %d 0 25".formatted(petRow.getX(), petRow.getY(), petRow.getZ() - 4));
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				spawnPet(level, EntityType.WOLF, petRow.west(2), server.getPlayerList().getPlayers().getFirst(), false);
				spawnPet(level, EntityType.WOLF, petRow, server.getPlayerList().getPlayers().getFirst(), true);
				spawnPet(level, EntityType.CAT, petRow.east(2), server.getPlayerList().getPlayers().getFirst(), true);
			});
			context.waitTicks(20); // let the new entities reach the client
			context.waitTicks(30);
			context.takeScreenshot("vanillaplus_pets_sit_stay");

			// Side view of a dog on Stay next to a dog on Sit.
			BlockPos sideRow = petRow.south(8);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				spawnPet(level, EntityType.WOLF, sideRow, server.getPlayerList().getPlayers().getFirst(), true);
				spawnPet(level, EntityType.WOLF, sideRow.south(2), server.getPlayerList().getPlayers().getFirst(), false);
			});
			world.getServer().runCommand("tp @a %d %d %d -90 20".formatted(sideRow.getX() - 3, sideRow.getY(), sideRow.getZ() + 1));
			context.waitTicks(30);
			context.takeScreenshot("vanillaplus_pets_side_view");
		}
	}

	private static void lookAt(ClientGameTestContext context, BlockPos pos) {
		context.runOnClient(client -> client.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(pos)));
	}

	private static <T extends TamableAnimal> void spawnPet(ServerLevel level, EntityType<T> type, BlockPos pos, net.minecraft.world.entity.player.Player owner, boolean stay) {
		T pet = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		pet.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
		pet.setYHeadRot(180.0F);
		pet.setYBodyRot(180.0F);
		pet.tame(owner);
		level.addFreshEntity(pet);
		pet.setOrderedToSit(true);
		pet.setInSittingPose(true);
		if (stay) {
			Pets.setStay(pet, true);
		}
	}

	/** Every field-of-view number ("fov" in its name) on the renderer and its camera, as name=value. */
	private static String fovModifiers(Object renderer) {
		StringBuilder found = new StringBuilder();
		java.util.List<Object> places = new java.util.ArrayList<>(java.util.List.of(renderer));
		for (java.lang.reflect.Field field : renderer.getClass().getDeclaredFields()) {
			if (field.getType() == net.minecraft.client.Camera.class) {
				try {
					field.setAccessible(true);
					places.add(field.get(renderer));
				} catch (ReflectiveOperationException e) {
					throw new AssertionError("Couldn't read the camera", e);
				}
			}
		}
		for (Object place : places) {
			for (java.lang.reflect.Field field : place.getClass().getDeclaredFields()) {
				if (field.getType() == float.class && field.getName().toLowerCase(java.util.Locale.ROOT).contains("fov")
						&& !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
					try {
						field.setAccessible(true);
						found.append(place.getClass().getSimpleName()).append('.').append(field.getName()).append('=').append(field.getFloat(place)).append(' ');
					} catch (ReflectiveOperationException e) {
						throw new AssertionError("Couldn't read the field of view", e);
					}
				}
			}
		}
		return found.toString().trim();
	}
}
