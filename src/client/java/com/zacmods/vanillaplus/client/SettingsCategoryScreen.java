package com.zacmods.vanillaplus.client;

import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** One category of settings: its buttons in two columns, and Done to go back. */
public class SettingsCategoryScreen extends Screen {
	private final Screen parent;
	private final SettingsScreen.Category category;

	public SettingsCategoryScreen(Screen parent, SettingsScreen.Category category) {
		super(Component.translatable("screen.zacs_vanillaplus.category." + category.key()));
		this.parent = parent;
		this.category = category;
	}

	@Override
	protected void init() {
		addRenderableWidget(new StringWidget(width / 2 - font.width(title) / 2, 15, font.width(title), 9, title, font));
		boolean remoteServer = minecraft.level != null && !minecraft.hasSingleplayerServer();
		List<SettingsScreen.Setting<?>> settings = category.settings();
		int buttonWidth = 150;
		int left = width / 2 - buttonWidth - 2;
		for (int i = 0; i < settings.size(); i++) {
			addRenderableWidget(SettingsScreen.makeButton(settings.get(i), left + (i % 2) * (buttonWidth + 4), 36 + (i / 2) * 24, buttonWidth, remoteServer));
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
}
