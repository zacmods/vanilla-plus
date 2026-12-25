package com.zacmods.vanillaplus.fabric;

import java.nio.file.Path;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.deathbox.DeathBoxBlockEntity;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.fabric.mixin.ItemComponentsAccessor;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.MiningEnchantments;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.feature.StayPose;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.platform.Platform;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Fabric's entry point: hooks the mod up to Fabric's events. */
public class VanillaPlusFabric implements ModInitializer, Platform {
	@Override
	public void onInitialize() {
		VanillaPlus.init(this);
		ModEnchantments.ALL.forEach((name, enchantment) -> Registry.register(BuiltInRegistries.ENCHANTMENT, VanillaPlus.id(name), enchantment));
		Registry.register(BuiltInRegistries.BLOCK, DeathBoxes.KEY, DeathBoxes.BLOCK);
		DeathBoxes.BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, DeathBoxes.KEY.location(),
				FabricBlockEntityTypeBuilder.create(DeathBoxBlockEntity::new, DeathBoxes.BLOCK).build());
		BlastFurnaceGlassCondition.register();
		UncraftingCondition.register();
		changeStackSizes();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> changeStackSizes()); // music discs from other mods

		PayloadTypeRegistry.playC2S().register(XpRepair.Request.TYPE, XpRepair.Request.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(XpRepair.Request.TYPE, (payload, context) -> XpRepair.onRequest(context.player()));
		PayloadTypeRegistry.playC2S().register(TrashSlot.Click.TYPE, TrashSlot.Click.CODEC);
		PayloadTypeRegistry.playS2C().register(TrashSlot.Contents.TYPE, TrashSlot.Contents.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TrashSlot.Click.TYPE, (payload, context) -> TrashSlot.onClick(context.player()));
		PayloadTypeRegistry.playC2S().register(Crawling.Request.TYPE, Crawling.Request.CODEC);
		PayloadTypeRegistry.playS2C().register(Crawling.State.TYPE, Crawling.State.CODEC);
		PayloadTypeRegistry.playS2C().register(StayPose.TYPE, StayPose.CODEC);
		EntityTrackingEvents.START_TRACKING.register((entity, player) -> StayPose.onStartTracking(player, entity));
		ServerPlayNetworking.registerGlobalReceiver(Crawling.Request.TYPE, (payload, context) -> Crawling.onRequest(context.player(), payload.crawl()));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Crawling.sendAll(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> VanillaPlus.onLeave(server, handler.getPlayer()));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> VanillaPlus.onServerStarted());
		ServerLifecycleEvents.SERVER_STOPPING.register(HelmetLight::removeAll);
		ServerTickEvents.END_SERVER_TICK.register(VanillaPlus::onServerTick);

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			MiningEnchantments.beforeBreak(level, player, pos);
			return true;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> MiningEnchantments.afterBreak(level, player, pos, state));

		ServerLivingEntityEvents.AFTER_DEATH.register(VanillaPlus::onDeath);
		ItemGroupEvents.MODIFY_ENTRIES_ALL.register((tab, output) -> {
			if (EnchantmentSwitches.anyOff()) {
				output.getDisplayStacks().removeIf(EnchantmentSwitches::onlySwitchedOff);
				output.getSearchTabStacks().removeIf(EnchantmentSwitches::onlySwitchedOff);
			}
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> Pets.onInteract(player, level, hand, entity));
		ServerEntityEvents.ENTITY_LOAD.register(Pets::onLoad);
	}

	/** Fabric API has an event for this too, but not yet on Minecraft 1.20.5. Safe to call again. */
	public static void changeStackSizes() {
		Stacking.forEachItem(item -> ((ItemComponentsAccessor) item).zacs_vanillaplus$setComponents(
				DataComponentMap.builder().addAll(item.components()).set(DataComponents.MAX_STACK_SIZE, Stacking.STACK_SIZE).build()));
	}

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}
}
