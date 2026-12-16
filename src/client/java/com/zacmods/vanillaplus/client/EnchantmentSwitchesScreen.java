package com.zacmods.vanillaplus.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

/** One on/off button per enchantment, vanilla and modded, a page at a time. */
public class EnchantmentSwitchesScreen extends Screen {
	private static final int COLUMNS = 3;
	private static final int ROWS = 8;
	private static final int PER_PAGE = COLUMNS * ROWS;

	private final Screen parent;
	private int page;

	public EnchantmentSwitchesScreen(Screen parent) {
		super(Component.translatable("screen.zacs_vanillaplus.enchantments.title"));
		this.parent = parent;
	}

	private record Entry(String id, Component name) {
	}

	private List<Entry> entries() {
		List<Entry> list = new ArrayList<>();
		if (minecraft.level == null) {
			return list;
		}
		minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(holder -> list.add(
				new Entry(holder.key().identifier().toString(), holder.value().description())));
		list.sort(Comparator.comparing(e -> e.name().getString()));
		return list;
	}

	@Override
	protected void init() {
		addRenderableWidget(new StringWidget(width / 2 - font.width(title) / 2, 10, font.width(title), 9, title, font));
		boolean remoteServer = minecraft.level != null && !minecraft.hasSingleplayerServer();
		List<Entry> all = entries();
		int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.clamp(page, 0, pages - 1);
		List<String> off = VanillaPlusConfig.get().disabledEnchantments;
		int buttonWidth = 136;
		int gap = 4;
		int left = width / 2 - (COLUMNS * buttonWidth + (COLUMNS - 1) * gap) / 2;
		for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < all.size(); i++) {
			Entry entry = all.get(page * PER_PAGE + i);
			CycleButton<Boolean> button = CycleButton.onOffBuilder(!off.contains(entry.id()))
					.create(left + (i % COLUMNS) * (buttonWidth + gap), 26 + (i / COLUMNS) * 22, buttonWidth, 20, entry.name(), (b, on) -> {
						off.remove(entry.id());
						if (!on) {
							off.add(entry.id());
						}
					});
			button.setTooltip(Tooltip.create(remoteServer ? Component.translatable("screen.zacs_vanillaplus.settings.server") : Component.literal(entry.id())));
			button.active = !remoteServer;
			addRenderableWidget(button);
		}
		Button previous = Button.builder(Component.literal("<"), b -> {
			page--;
			rebuildWidgets();
		}).bounds(width / 2 - 154, height - 26, 50, 20).build();
		previous.active = page > 0;
		Button next = Button.builder(Component.literal(">"), b -> {
			page++;
			rebuildWidgets();
		}).bounds(width / 2 + 104, height - 26, 50, 20).build();
		next.active = page < pages - 1;
		addRenderableWidget(previous);
		addRenderableWidget(next);
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 26, 200, 20).build());
	}

	@Override
	public void onClose() {
		VanillaPlusConfig.save();
		minecraft.setScreenAndShow(parent);
	}
}
