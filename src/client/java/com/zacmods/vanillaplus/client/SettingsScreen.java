package com.zacmods.vanillaplus.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.VanillaPlusConfig.BloodLevel;
import com.zacmods.vanillaplus.VanillaPlusConfig.WardenDrop;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The mod's settings: a button for each feature (on/off, or a choice such as the blood level). Numbers
 * (guard radius, vein size...) are in config/zacs_vanillaplus.json. On a multiplayer server, gameplay
 * settings come from the server and are greyed out here; display settings always work.
 */
public class SettingsScreen extends Screen {
	/** One button. values is null for on/off settings. */
	private record Setting<T>(String key, boolean gameplay, T[] values, Supplier<T> get, Consumer<T> set) {
	}

	private static Setting<Boolean> toggle(String key, boolean gameplay, Supplier<Boolean> get, Consumer<Boolean> set) {
		return new Setting<>(key, gameplay, null, get, set);
	}

	private static List<Setting<?>> settings() {
		VanillaPlusConfig c = VanillaPlusConfig.get();
		return List.of(
				toggle("pegasus", true, () -> c.pegasus, v -> c.pegasus = v),
				toggle("frog_legs", true, () -> c.frogLegs, v -> c.frogLegs = v),
				toggle("helmet_light", true, () -> c.helmetLight, v -> c.helmetLight = v),
				toggle("boom_shield", true, () -> c.boomShield, v -> c.boomShield = v),
				toggle("vein_miner", true, () -> c.veinMiner, v -> c.veinMiner = v),
				toggle("lumberjack", true, () -> c.lumberjack, v -> c.lumberjack = v),
				toggle("area_miner", true, () -> c.areaMiner, v -> c.areaMiner = v),
				toggle("xp_repair", true, () -> c.xpRepair, v -> c.xpRepair = v),
				toggle("no_too_expensive", true, () -> c.noTooExpensive, v -> c.noTooExpensive = v),
				toggle("blast_furnace_glass", true, () -> c.blastFurnaceGlass, v -> c.blastFurnaceGlass = v),
				toggle("stackable_buckets", true, () -> c.stackableBuckets, v -> c.stackableBuckets = v),
				toggle("stackable_soups", true, () -> c.stackableSoups, v -> c.stackableSoups = v),
				toggle("fast_leaf_decay", true, () -> c.fastLeafDecay, v -> c.fastLeafDecay = v),
				toggle("golem_filters", true, () -> c.copperGolemFilters, v -> c.copperGolemFilters = v),
				toggle("pet_commands", true, () -> c.petCommands, v -> c.petCommands = v),
				toggle("death_box", true, () -> c.deathBox, v -> c.deathBox = v),
				toggle("death_box_message", true, () -> c.deathBoxMessage, v -> c.deathBoxMessage = v),
				new Setting<>("warden_drop", true, WardenDrop.values(), () -> c.wardenDrop, v -> c.wardenDrop = v),
				new Setting<>("blood", true, BloodLevel.values(), () -> c.blood, v -> c.blood = v),
				toggle("see_through_shield", false, () -> c.seeThroughShield, v -> c.seeThroughShield = v),
				toggle("show_clock", false, () -> c.showClock, v -> c.showClock = v),
				toggle("clock_24_hour", false, () -> c.clock24Hour, v -> c.clock24Hour = v),
				toggle("show_game_time", false, () -> c.showGameTime, v -> c.showGameTime = v),
				new Setting<>("mob_health", false, VanillaPlusConfig.MobHealthDisplay.values(), () -> c.mobHealth, v -> c.mobHealth = v),
				toggle("pause_menu_deaths", false, () -> c.pauseMenuDeathCount, v -> c.pauseMenuDeathCount = v));
	}

	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(Component.translatable("screen.zacs_vanillaplus.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		addRenderableWidget(new StringWidget(width / 2 - font.width(title) / 2, 8, font.width(title), 9, title, font));
		boolean remoteServer = minecraft.level != null && !minecraft.hasSingleplayerServer();
		List<Setting<?>> list = settings();
		int columns = 3;
		int buttonWidth = 136;
		int gap = 4;
		int left = width / 2 - (columns * buttonWidth + (columns - 1) * gap) / 2;
		int top = 21;
		for (int i = 0; i < list.size(); i++) {
			Setting<?> setting = list.get(i);
			int x = left + (i % columns) * (buttonWidth + gap);
			int y = top + (i / columns) * 21;
			CycleButton<?> button = makeButton(setting, x, y, buttonWidth);
			if (setting.gameplay() && remoteServer) {
				button.active = false;
				button.setTooltip(Tooltip.create(Component.translatable("screen.zacs_vanillaplus.settings.server")));
			} else {
				button.setTooltip(Tooltip.create(Component.translatable("setting.zacs_vanillaplus." + setting.key() + ".tooltip")));
			}
			addRenderableWidget(button);
		}
		Button enchantments = Button.builder(Component.translatable("screen.zacs_vanillaplus.enchantments.button"),
				b -> minecraft.setScreenAndShow(new EnchantmentSwitchesScreen(this))).bounds(width / 2 - 100 - 4 - 104, height - 23, 104, 20).build();
		addRenderableWidget(enchantments);
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 23, 200, 20).build());
	}

	private static <T> CycleButton<T> makeButton(Setting<T> setting, int x, int y, int width) {
		Component label = Component.translatable("setting.zacs_vanillaplus." + setting.key());
		if (setting.values() == null) {
			@SuppressWarnings("unchecked")
			Setting<Boolean> toggle = (Setting<Boolean>) setting;
			@SuppressWarnings("unchecked")
			CycleButton<T> button = (CycleButton<T>) CycleButton.onOffBuilder(toggle.get().get())
					.create(x, y, width, 20, label, (b, value) -> toggle.set().accept(value));
			return button;
		}
		return CycleButton.<T>builder(value -> Component.translatable("setting.zacs_vanillaplus." + setting.key() + "."
						+ ((Enum<?>) value).name().toLowerCase(Locale.ROOT)), setting.get().get())
				.withValues(setting.values())
				.create(x, y, width, 20, label, (b, value) -> setting.set().accept(value));
	}

	@Override
	public void onClose() {
		VanillaPlusConfig.save();
		minecraft.setScreenAndShow(parent);
	}
}
