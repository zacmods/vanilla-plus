package com.zacmods.vanillaplus.client;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The mod's settings: an on/off button for each feature. Numbers (guard radius, vein size...) are in
 * config/zacs_vanillaplus.json. On a multiplayer server, gameplay settings come from the server and are
 * greyed out here; display settings always work.
 */
public class SettingsScreen extends Screen {
	private record Toggle(String key, boolean gameplay, Supplier<Boolean> get, Consumer<Boolean> set) {
	}

	private static List<Toggle> toggles() {
		VanillaPlusConfig c = VanillaPlusConfig.get();
		return List.of(
				new Toggle("pegasus", true, () -> c.pegasus, v -> c.pegasus = v),
				new Toggle("helmet_light", true, () -> c.helmetLight, v -> c.helmetLight = v),
				new Toggle("boom_shield", true, () -> c.boomShield, v -> c.boomShield = v),
				new Toggle("vein_miner", true, () -> c.veinMiner, v -> c.veinMiner = v),
				new Toggle("lumberjack", true, () -> c.lumberjack, v -> c.lumberjack = v),
				new Toggle("area_miner", true, () -> c.areaMiner, v -> c.areaMiner = v),
				new Toggle("no_too_expensive", true, () -> c.noTooExpensive, v -> c.noTooExpensive = v),
				new Toggle("blast_furnace_glass", true, () -> c.blastFurnaceGlass, v -> c.blastFurnaceGlass = v),
				new Toggle("golem_filters", true, () -> c.copperGolemFilters, v -> c.copperGolemFilters = v),
				new Toggle("pet_commands", true, () -> c.petCommands, v -> c.petCommands = v),
				new Toggle("death_box", true, () -> c.deathBox, v -> c.deathBox = v),
				new Toggle("death_box_message", true, () -> c.deathBoxMessage, v -> c.deathBoxMessage = v),
				new Toggle("warden_nether_star", true, () -> c.wardenNetherStar, v -> c.wardenNetherStar = v),
				new Toggle("blood_particles", true, () -> c.bloodParticles, v -> c.bloodParticles = v),
				new Toggle("show_clock", false, () -> c.showClock, v -> c.showClock = v),
				new Toggle("clock_24_hour", false, () -> c.clock24Hour, v -> c.clock24Hour = v),
				new Toggle("show_game_time", false, () -> c.showGameTime, v -> c.showGameTime = v),
				new Toggle("mob_health_panel", false, () -> c.mobHealthPanel, v -> c.mobHealthPanel = v),
				new Toggle("pause_menu_deaths", false, () -> c.pauseMenuDeathCount, v -> c.pauseMenuDeathCount = v));
	}

	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(Component.translatable("screen.zacs_vanillaplus.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		addRenderableWidget(new StringWidget(width / 2 - font.width(title) / 2, 12, font.width(title), 9, title, font));
		boolean remoteServer = minecraft.level != null && !minecraft.hasSingleplayerServer();
		List<Toggle> list = toggles();
		int columns = 3;
		int buttonWidth = 130;
		int gap = 6;
		int left = width / 2 - (columns * buttonWidth + (columns - 1) * gap) / 2;
		int top = 32;
		for (int i = 0; i < list.size(); i++) {
			Toggle toggle = list.get(i);
			int x = left + (i % columns) * (buttonWidth + gap);
			int y = top + (i / columns) * 24;
			CycleButton<Boolean> button = CycleButton.onOffBuilder(toggle.get().get())
					.create(x, y, buttonWidth, 20, Component.translatable("setting.zacs_vanillaplus." + toggle.key()),
							(b, value) -> toggle.set().accept(value));
			if (toggle.gameplay() && remoteServer) {
				button.active = false;
				button.setTooltip(Tooltip.create(Component.translatable("screen.zacs_vanillaplus.settings.server")));
			} else {
				button.setTooltip(Tooltip.create(Component.translatable("setting.zacs_vanillaplus." + toggle.key() + ".tooltip")));
			}
			addRenderableWidget(button);
		}
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 28, 200, 20).build());
	}

	@Override
	public void onClose() {
		VanillaPlusConfig.save();
		minecraft.setScreenAndShow(parent);
	}
}
