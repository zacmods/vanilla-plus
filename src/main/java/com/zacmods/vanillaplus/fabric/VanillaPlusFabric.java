package com.zacmods.vanillaplus.fabric;

import java.nio.file.Path;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.deathbox.DeathBoxBlockEntity;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.MiningEnchantments;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.platform.Platform;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Fabric's entry point: hooks the mod up to Fabric's events. */
public class VanillaPlusFabric implements ModInitializer, Platform {
	/** Sent to players so the dog can be drawn lying down on Stay. Not saved. */
	private static final AttachmentType<Boolean> STAY_POSE = AttachmentRegistry.create(VanillaPlus.id("stay_pose"),
			builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	@Override
	public void onInitialize() {
		VanillaPlus.init(this);
		Registry.register(BuiltInRegistries.BLOCK, DeathBoxes.KEY, DeathBoxes.BLOCK);
		DeathBoxes.BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, DeathBoxes.KEY.identifier(),
				FabricBlockEntityTypeBuilder.create(DeathBoxBlockEntity::new, DeathBoxes.BLOCK).build());
		BlastFurnaceGlassCondition.register();
		UncraftingCondition.register();
		DefaultItemComponentEvents.MODIFY.register(context -> Stacking.forEachItem(
				item -> context.modify(item, builder -> builder.set(DataComponents.MAX_STACK_SIZE, Stacking.STACK_SIZE))));

		PayloadTypeRegistry.serverboundPlay().register(XpRepair.Request.TYPE, XpRepair.Request.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(XpRepair.Request.TYPE, (payload, context) -> XpRepair.onRequest(context.player()));
		PayloadTypeRegistry.serverboundPlay().register(TrashSlot.Click.TYPE, TrashSlot.Click.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TrashSlot.Contents.TYPE, TrashSlot.Contents.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TrashSlot.Click.TYPE, (payload, context) -> TrashSlot.onClick(context.player()));
		PayloadTypeRegistry.serverboundPlay().register(Crawling.Request.TYPE, Crawling.Request.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Crawling.State.TYPE, Crawling.State.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Crawling.Request.TYPE, (payload, context) -> Crawling.onRequest(context.player(), payload.crawl()));
		PayloadTypeRegistry.serverboundPlay().register(ArmorHiding.Request.TYPE, ArmorHiding.Request.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArmorHiding.State.TYPE, ArmorHiding.State.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ArmorHiding.Request.TYPE, (payload, context) -> ArmorHiding.onRequest(context.player(), payload.choice()));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Crawling.sendAll(handler.getPlayer());
			ArmorHiding.sendAll(handler.getPlayer());
		});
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
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> VanillaPlus.modifyLoot(context, drops));
		CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab, output) -> {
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

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}

	@Override
	public void setStayPose(Entity pet, boolean lying) {
		if (lying) {
			pet.setAttached(STAY_POSE, true);
		} else {
			pet.removeAttached(STAY_POSE);
		}
	}

	@Override
	public boolean hasStayPose(Entity pet) {
		return Boolean.TRUE.equals(pet.getAttached(STAY_POSE));
	}
}
