package com.zacmods.vanillaplus.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.VanillaPlusConfig.BloodLevel;
import com.zacmods.vanillaplus.VanillaPlusConfig.MobHealthDisplay;
import com.zacmods.vanillaplus.VanillaPlusConfig.WardenDrop;
import com.zacmods.vanillaplus.VanillaPlusConfig.WitherSkullDrop;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The mod's settings, in categories: one button per category, each opening its own page. Enchantments
 * (this mod's and vanilla's) have their own on/off page. New settings go into a category below, so the
 * pages stay short as the mod grows. Numbers (guard radius, vein size...) are in config/zacs_vanillaplus.json.
 */
public class SettingsScreen extends Screen {
	/** One button. values is null for on/off settings. */
	record Setting<T>(String key, boolean gameplay, T[] values, Supplier<T> get, Consumer<T> set) {
	}

	record Category(String key, List<Setting<?>> settings) {
	}

	private static Setting<Boolean> toggle(String key, boolean gameplay, Supplier<Boolean> get, Consumer<Boolean> set) {
		return new Setting<>(key, gameplay, null, get, set);
	}

	static List<Category> categories() {
		VanillaPlusConfig c = VanillaPlusConfig.get();
		return List.of(
				new Category("items", List.of(
						toggle("xp_repair", true, () -> c.xpRepair, v -> c.xpRepair = v),
						toggle("no_too_expensive", true, () -> c.noTooExpensive, v -> c.noTooExpensive = v),
						toggle("blast_furnace_glass", true, () -> c.blastFurnaceGlass, v -> c.blastFurnaceGlass = v),
						toggle("uncrafting", true, () -> c.uncrafting, v -> c.uncrafting = v),
						toggle("stackable_buckets", true, () -> c.stackableBuckets, v -> c.stackableBuckets = v),
						toggle("stackable_soups", true, () -> c.stackableSoups, v -> c.stackableSoups = v),
						toggle("stackable_saddles", true, () -> c.stackableSaddles, v -> c.stackableSaddles = v),
						toggle("stackable_discs", true, () -> c.stackableDiscs, v -> c.stackableDiscs = v),
						toggle("trash_slot", true, () -> c.trashSlot, v -> c.trashSlot = v))),
				new Category("mobs", List.of(
						toggle("pet_commands", true, () -> c.petCommands, v -> c.petCommands = v),
						toggle("pet_regen", true, () -> c.petRegen, v -> c.petRegen = v),
						toggle("wandering_trader", true, () -> c.wanderingTrader, v -> c.wanderingTrader = v),
						toggle("rainbow_sheep", true, () -> c.rainbowSheepPercent > 0, v -> c.rainbowSheepPercent = v ? Math.max(1, c.rainbowSheepPercent) : 0),
						new Setting<>("warden_drop", true, WardenDrop.values(), () -> c.wardenDrop, v -> c.wardenDrop = v),
						new Setting<>("wither_skull_drop", true, WitherSkullDrop.values(), () -> c.witherSkullDrop, v -> c.witherSkullDrop = v),
						new Setting<>("blood", true, BloodLevel.values(), () -> c.blood, v -> c.blood = v))),
				new Category("death", List.of(
						toggle("death_box", true, () -> c.deathBox, v -> c.deathBox = v),
						toggle("death_box_message", true, () -> c.deathBoxMessage, v -> c.deathBoxMessage = v),
						toggle("pause_menu_deaths", false, () -> c.pauseMenuDeathCount, v -> c.pauseMenuDeathCount = v))),
				new Category("world", List.of(
						toggle("fast_leaf_decay", true, () -> c.fastLeafDecay, v -> c.fastLeafDecay = v),
						toggle("double_doors", true, () -> c.doubleDoors, v -> c.doubleDoors = v),
						toggle("sleep_heals", true, () -> c.sleepHeals, v -> c.sleepHeals = v),
						toggle("no_crop_trampling", true, () -> c.noCropTrampling, v -> c.noCropTrampling = v),
						toggle("crawl", true, () -> c.crawl, v -> c.crawl = v),
						toggle("shears_hide_frames", true, () -> c.shearsHideFrames, v -> c.shearsHideFrames = v))),
				new Category("display", List.of(
						toggle("show_clock", false, () -> c.showClock, v -> c.showClock = v),
						toggle("clock_24_hour", false, () -> c.clock24Hour, v -> c.clock24Hour = v),
						toggle("show_game_time", false, () -> c.showGameTime, v -> c.showGameTime = v),
						toggle("show_coordinates", false, () -> c.showCoordinates, v -> c.showCoordinates = v),
						new Setting<>("mob_health", false, MobHealthDisplay.values(), () -> c.mobHealth, v -> c.mobHealth = v),
						toggle("see_through_shield", false, () -> c.seeThroughShield, v -> c.seeThroughShield = v),
						new Setting<>("hide_armor", false, VanillaPlusConfig.ArmorHiding.values(), () -> c.hideArmor, v -> c.hideArmor = v),
						toggle("zoom", false, () -> c.zoom, v -> c.zoom = v))));
	}

	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(Component.translatable("screen.zacs_vanillaplus.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		addRenderableWidget(new StringWidget(width / 2 - font.width(title) / 2, 15, font.width(title), 9, title, font));
		int buttonWidth = 150;
		int left = width / 2 - buttonWidth - 2;
		int top = 36;
		addRenderableWidget(Button.builder(Component.translatable("screen.zacs_vanillaplus.enchantments.button"),
				b -> minecraft.setScreen(new EnchantmentSwitchesScreen(this))).bounds(left, top, buttonWidth, 20).build());
		List<Category> categories = categories();
		for (int i = 0; i < categories.size(); i++) {
			Category category = categories.get(i);
			int slot = i + 1; // the Enchantments button takes the first slot
			addRenderableWidget(Button.builder(Component.translatable("screen.zacs_vanillaplus.category." + category.key()),
					b -> minecraft.setScreen(new SettingsCategoryScreen(this, category)))
					.bounds(left + (slot % 2) * (buttonWidth + 4), top + (slot / 2) * 24, buttonWidth, 20).build());
		}
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 28, 200, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public void onClose() {
		VanillaPlusConfig.save();
		minecraft.setScreen(parent);
	}

	/** An on/off or multiple-choice button for one setting, greyed out where the server decides it. */
	static <T> CycleButton<T> makeButton(Setting<T> setting, int x, int y, int width, boolean remoteServer) {
		Component label = Component.translatable("setting.zacs_vanillaplus." + setting.key());
		CycleButton<T> button;
		if (setting.values() == null) {
			@SuppressWarnings("unchecked")
			Setting<Boolean> toggle = (Setting<Boolean>) setting;
			@SuppressWarnings("unchecked")
			CycleButton<T> onOff = (CycleButton<T>) CycleButton.onOffBuilder(toggle.get().get())
					.create(x, y, width, 20, label, (b, value) -> toggle.set().accept(value));
			button = onOff;
		} else {
			button = CycleButton.<T>builder(value -> Component.translatable("setting.zacs_vanillaplus." + setting.key() + "."
							+ ((Enum<?>) value).name().toLowerCase(Locale.ROOT)))
					.withValues(setting.values())
					.withInitialValue(setting.get().get())
					.create(x, y, width, 20, label, (b, value) -> setting.set().accept(value));
		}
		if (setting.gameplay() && remoteServer) {
			button.active = false;
			button.setTooltip(Tooltip.create(Component.translatable("screen.zacs_vanillaplus.settings.server")));
		} else {
			button.setTooltip(Tooltip.create(Component.translatable("setting.zacs_vanillaplus." + setting.key() + ".tooltip")));
		}
		return button;
	}
}
