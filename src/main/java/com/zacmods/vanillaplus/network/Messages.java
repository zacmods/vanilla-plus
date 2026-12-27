package com.zacmods.vanillaplus.network;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.StayPose;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.XpRepair;

import net.minecraft.server.level.ServerPlayer;

/** Every message the mod sends, and what happens when one arrives. Each mod loader's entry point registers these. */
public final class Messages {
	public record ToServer<T extends Message>(MessageType<T> type, BiConsumer<T, ServerPlayer> handler) {
	}

	public record ToPlayer<T extends Message>(MessageType<T> type, Consumer<T> handler) {
	}

	/** What the player's game does with these messages; set by VanillaPlusClient. */
	public static Consumer<TrashSlot.Contents> onTrashContents = message -> { };
	public static Consumer<StayPose> onStayPose = message -> { };

	public static final List<ToServer<?>> TO_SERVER = List.of(
			new ToServer<>(XpRepair.Request.TYPE, (message, player) -> XpRepair.onRequest(player)),
			new ToServer<>(TrashSlot.Click.TYPE, (message, player) -> TrashSlot.onClick(player)),
			new ToServer<>(Crawling.Request.TYPE, (message, player) -> Crawling.onRequest(player, message.crawl())),
			new ToServer<>(ArmorHiding.Request.TYPE, (message, player) -> ArmorHiding.onRequest(player, message.choice())));
	public static final List<ToPlayer<?>> TO_PLAYER = List.of(
			new ToPlayer<>(TrashSlot.Contents.TYPE, message -> onTrashContents.accept(message)),
			new ToPlayer<>(Crawling.State.TYPE, Crawling::apply),
			new ToPlayer<>(ArmorHiding.State.TYPE, ArmorHiding::apply),
			new ToPlayer<>(StayPose.TYPE, message -> onStayPose.accept(message)));

	private Messages() {
	}
}
