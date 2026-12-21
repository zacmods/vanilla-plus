package com.zacmods.vanillaplus.client;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.client.mixin.AbstractContainerScreenAccessor;
import com.zacmods.vanillaplus.feature.TrashSlot;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;

/**
 * The trash slot: a slot just right of inventory screens, level with the hotbar row (not creative, which has
 * its own). It shows a little bin, or the last item you deleted (which you can take back).
 */
public final class TrashSlotWidget {
	private static final int SIZE = 18;
	/** What the trash slot shows; the server keeps the real thing. */
	private static ItemStack shown = ItemStack.EMPTY;

	private TrashSlotWidget() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(TrashSlot.Contents.TYPE, (payload, context) -> shown = payload.stack());
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AbstractContainerScreen<?>) || screen instanceof CreativeModeInventoryScreen) {
				return;
			}
			ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> draw(s, graphics));
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
				if (active() && inside(s, event.x(), event.y())) {
					ClientPlayNetworking.send(TrashSlot.Click.INSTANCE);
					return false; // the click was ours
				}
				return true;
			});
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> shown = ItemStack.EMPTY);
	}

	private static boolean active() {
		return VanillaPlusConfig.get().trashSlot && ClientPlayNetworking.canSend(TrashSlot.Click.TYPE);
	}

	private static int x(Screen screen) {
		AbstractContainerScreenAccessor gui = (AbstractContainerScreenAccessor) screen;
		return gui.zacs_vanillaplus$left() + gui.zacs_vanillaplus$width() + 2;
	}

	private static int y(Screen screen) {
		AbstractContainerScreenAccessor gui = (AbstractContainerScreenAccessor) screen;
		return gui.zacs_vanillaplus$top() + gui.zacs_vanillaplus$height() - 25; // level with the inventory's hotbar row
	}

	private static boolean inside(Screen screen, double mouseX, double mouseY) {
		int x = x(screen);
		int y = y(screen);
		return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
	}

	private static void draw(Screen screen, GuiGraphicsExtractor graphics) {
		if (!active()) {
			return;
		}
		int x = x(screen);
		int y = y(screen);
		graphics.nextStratum(); // above the screen's own items
		// A slot like vanilla's: dark top-left edge, light bottom-right edge, grey inside.
		graphics.fill(x, y, x + SIZE, y + SIZE, 0xFFC6C6C6);
		graphics.fill(x, y, x + SIZE - 1, y + SIZE - 1, 0xFF373737);
		graphics.fill(x + 1, y + 1, x + SIZE, y + SIZE, 0xFFFFFFFF);
		graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0xFF8B8B8B);
		if (!shown.isEmpty()) {
			graphics.nextStratum(); // the item goes on a layer above the slot background, or the background is lost
			graphics.item(shown, x + 1, y + 1);
			graphics.itemDecorations(Minecraft.getInstance().font, shown, x + 1, y + 1);
		} else {
			// A little bin: lid, handle and body with stripes.
			int c = 0xFF4A4A4A;
			graphics.fill(x + 5, y + 3, x + 13, y + 4, c);
			graphics.fill(x + 4, y + 4, x + 14, y + 5, c);
			graphics.fill(x + 5, y + 6, x + 13, y + 15, c);
			graphics.fill(x + 7, y + 7, x + 8, y + 14, 0xFF8B8B8B);
			graphics.fill(x + 10, y + 7, x + 11, y + 14, 0xFF8B8B8B);
		}
	}
}
