package com.zacmods.vanillaplus.fabric;

import java.nio.file.Path;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.deathbox.DeathBoxBlockEntity;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.MiningEnchantments;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.feature.StayPose;
import com.zacmods.vanillaplus.network.Message;
import com.zacmods.vanillaplus.network.MessageType;
import com.zacmods.vanillaplus.network.Messages;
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
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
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
		// The recipes that use these only load while the setting is on, so switching takes effect after /reload.
		ResourceConditions.register(VanillaPlus.id("blast_furnace_glass"), json -> VanillaPlusConfig.get().blastFurnaceGlass);
		ResourceConditions.register(VanillaPlus.id("uncrafting"), json -> VanillaPlusConfig.get().uncrafting);
		Stacking.apply();

		Messages.TO_SERVER.forEach(VanillaPlusFabric::receive);
		EntityTrackingEvents.START_TRACKING.register((entity, player) -> StayPose.onStartTracking(player, entity));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Crawling.sendAll(handler.getPlayer());
			ArmorHiding.sendAll(handler.getPlayer());
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> VanillaPlus.onLeave(server, handler.getPlayer()));
		ServerLifecycleEvents.SERVER_STARTING.register(server -> Stacking.apply()); // music discs from other mods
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

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> VanillaPlus.onEntityInteract(player, level, hand, entity));
		ServerEntityEvents.ENTITY_LOAD.register(Pets::onLoad);
	}

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	private static <T extends Message> void receive(Messages.ToServer<T> message) {
		ServerPlayNetworking.registerGlobalReceiver(message.type().id(), (server, player, handler, buffer, sender) -> {
			T received = message.type().reader().apply(buffer);
			server.execute(() -> message.handler().accept(received, player));
		});
	}

	@Override
	public boolean canSend(ServerPlayer player, MessageType<?> type) {
		return ServerPlayNetworking.canSend(player, type.id());
	}

	@Override
	public void send(ServerPlayer player, Message message) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		message.write(buffer);
		ServerPlayNetworking.send(player, message.type().id(), buffer);
	}
}
