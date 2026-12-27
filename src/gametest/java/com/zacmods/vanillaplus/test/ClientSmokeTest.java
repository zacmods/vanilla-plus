package com.zacmods.vanillaplus.test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;

import com.zacmods.vanillaplus.client.SettingsScreen;
import com.zacmods.vanillaplus.client.mixin.AbstractContainerScreenAccessor;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.Pets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Plays a minute of the real game, to check what the server tests can't: the keys, the
 * mouse, the screens and the messages between the player's game and the server. It asks for key presses, clicks and screenshots by writing "CLIENTTEST ..."
 * lines to the log, which client-test.sh reads and carries out like a person would.
 */
public final class ClientSmokeTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("clienttest");
	private static final int GIVE_UP_AFTER = 20 * 60;

	private record Step(String name, Runnable start, BooleanSupplier done, int minTicks) {
	}

	private static final Deque<Step> STEPS = new ArrayDeque<>();
	private static Step current;
	private static int ticks;
	private static Wolf dog;
	private static InventoryScreen inventory;

	private ClientSmokeTest() {
	}

	/** Every client tick. */
	public static void tick(Minecraft client) {
		if (current == null && STEPS.isEmpty()) {
			if (client.player == null || client.level == null || client.getSingleplayerServer() == null || dog != null) {
				return;
			}
			plan(client);
		}
		if (current == null) {
			current = STEPS.poll();
			ticks = 0;
			current.start().run();
			return;
		}
		ticks++;
		if (ticks >= current.minTicks() && current.done().getAsBoolean()) {
			LOGGER.info("CLIENTTEST PASS {}", current.name());
			current = null;
			if (STEPS.isEmpty()) {
				LOGGER.info("CLIENTTEST DONE");
			}
		} else if (ticks > GIVE_UP_AFTER) {
			LOGGER.error("CLIENTTEST FAIL {}", current.name());
			LOGGER.info("CLIENTTEST DONE");
			STEPS.clear();
			current = null;
		}
	}

	/** Forge asks once per world whether to load one with modded enchantments ("experimental settings"): click yes. */
	public static void screenOpened(Minecraft client, Screen screen, List<? extends GuiEventListener> widgets) {
		if (screen instanceof BackupConfirmScreen) {
			for (GuiEventListener widget : widgets) {
				if (widget instanceof Button button && button.getMessage().getString().equals(Component.translatable("selectWorld.backupJoinSkipButton").getString())) {
					click(client, button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0);
				}
			}
		}
	}

	private static void plan(Minecraft client) {
		MinecraftServer server = client.getSingleplayerServer();
		dog = (Wolf) BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation("wolf"))
				.create(server.getPlayerList().getPlayers().get(0).level());

		step("the world loads", () -> { }, () -> true, 100);
		step("a dog on Stay is shown lying down", () -> server.execute(() -> {
			ServerPlayer player = player(server);
			for (String command : new String[] {"gamemode survival @a", "time set 1000", "execute at @a positioned over motion_blocking run tp @a ~ ~ ~", "execute at @a run fill ~-6 ~-1 ~-3 ~6 ~-1 ~10 minecraft:smooth_stone",
					"execute at @a run fill ~-6 ~ ~-3 ~6 ~5 ~10 minecraft:air"}) {
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
			}
			player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0.0F, 25.0F);
			dog.moveTo(player.getX(), player.getY(), player.getZ() + 3.0, 90.0F, 0.0F);
			dog.tame(player);
			dog.setHealth(5.0F); // hurt, so its health bar shows
			Pets.setStay(dog, true);
			player.level().addFreshEntity(dog);
			player.level().setBlockAndUpdate(player.blockPosition().offset(-2, 0, 4), DeathBoxes.BLOCK.defaultBlockState()); // for the picture
		}), () -> dogLies(client), 20);
		shot("hud_and_dog");
		step("the dog gets up again", () -> server.execute(() -> Pets.setStay(dog, false)), () -> !dogLies(client), 10);

		step("a shield goes up", () -> {
			server.execute(() -> {
				ServerPlayer player = player(server);
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180.0F, 0.0F); // away from the dog, or the click would be for it
				player.getInventory().clearContent(); // it may have picked something up
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
			});
			client.options.keyUse.setDown(true);
		}, () -> client.player.isUsingItem(), 20);
		shot("shield");
		step("the shield goes down", () -> {
			client.options.keyUse.setDown(false);
			server.execute(() -> player(server).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
		}, () -> !client.player.isUsingItem(), 5);

		step("the Crawl key crawls", () -> ask("KEY v"), () -> pose(client, server, Pose.SWIMMING), 5);
		step("the Crawl key stands up", () -> ask("KEY v"), () -> pose(client, server, Pose.STANDING), 5);

		// Zoom: hold the key (from inside the game: the driver script can only tap keys) and check the view zooms in.
		step("holding the Zoom key zooms in", () -> com.zacmods.vanillaplus.client.VanillaPlusClient.ZOOM.setDown(true),
				() -> client.player.isScoping() && zoomedIn(client), 10);
		step("letting go of the Zoom key", () -> com.zacmods.vanillaplus.client.VanillaPlusClient.ZOOM.setDown(false),
				() -> !client.player.isScoping(), 5);

		step("an item in hand on the inventory screen", () -> {
			inventory = new InventoryScreen(client.player);
			client.setScreen(inventory);
			server.execute(() -> {
				player(server).containerMenu.setCarried(new ItemStack(Items.DIAMOND, 3));
				player(server).containerMenu.sendAllDataToRemote();
			});
		}, () -> carried(client, server, 3), 20);
		step("clicking the trash slot deletes it", () -> clickTrash(client), () -> carried(client, server, 0), 20);
		shot("trash_slot");
		step("clicking the trash slot gives it back", () -> clickTrash(client), () -> carried(client, server, 3), 20);

		step("the pause menu opens", () -> client.setScreen(new PauseScreen(true)), () -> true, 20);
		shot("pause_menu");
		step("the settings open", () -> client.setScreen(new SettingsScreen(new PauseScreen(true))), () -> true, 20);
		shot("settings");
	}

	private static void step(String name, Runnable start, BooleanSupplier done, int minTicks) {
		STEPS.add(new Step(name, start, done, minTicks));
	}

	private static void shot(String name) {
		step("screenshot " + name, () -> ask("SHOT " + name), () -> true, 80);
	}

	private static void ask(String what) {
		LOGGER.info("CLIENTTEST {}", what);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().get(0);
	}

	private static boolean dogLies(Minecraft client) {
		return client.level.getEntity(dog.getId()) instanceof Wolf shown && shown != dog && Pets.isStayingForDisplay(shown);
	}

	private static boolean pose(Minecraft client, MinecraftServer server, Pose pose) {
		return client.player.getPose() == pose && player(server).getPose() == pose;
	}

	/** This many diamonds on the mouse, on both sides, and none in the inventory (where a click beside the trash slot would put them). */
	private static boolean carried(Minecraft client, MinecraftServer server, int count) {
		return player(server).getInventory().countItem(Items.DIAMOND) == 0 && client.player.containerMenu.getCarried().getCount() == count && player(server).containerMenu.getCarried().getCount() == count;
	}

	/** Clicks the middle of the trash slot (see TrashSlotWidget). */
	private static void clickTrash(Minecraft client) {
		AbstractContainerScreenAccessor gui = (AbstractContainerScreenAccessor) inventory;
		click(client, gui.zacs_vanillaplus$left() + gui.zacs_vanillaplus$width() + 11, gui.zacs_vanillaplus$top() + gui.zacs_vanillaplus$height() - 16);
	}

	private static void click(Minecraft client, double x, double y) {
		double scale = client.getWindow().getGuiScale();
		ask("CLICK " + (int) (x * scale) + " " + (int) (y * scale));
	}

	/** Whether the game's field of view has eased toward the spyglass's 0.1 (any "fov" number on the renderer under 0.5). */
	private static boolean zoomedIn(Minecraft client) {
		for (java.lang.reflect.Field field : client.gameRenderer.getClass().getDeclaredFields()) {
			if (field.getType() == float.class && field.getName().toLowerCase(java.util.Locale.ROOT).contains("fov")
					&& !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
				try {
					field.setAccessible(true);
					if (field.getFloat(client.gameRenderer) < 0.5F) {
						return true;
					}
				} catch (ReflectiveOperationException e) {
					throw new AssertionError("Couldn't read the field of view", e);
				}
			}
		}
		return false;
	}
}
