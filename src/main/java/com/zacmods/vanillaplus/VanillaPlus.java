package com.zacmods.vanillaplus;

import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.DeathDrops;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.FrogLegs;
import com.zacmods.vanillaplus.feature.NightVision;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.MiningEnchantments;
import com.zacmods.vanillaplus.feature.Pegasus;
import com.zacmods.vanillaplus.feature.Pets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.tags.EnchantmentTags;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public class VanillaPlus implements ModInitializer {
	public static final String MOD_ID = "zacs_vanillaplus";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		VanillaPlusConfig.load();
		DeathBoxes.register();
		BlastFurnaceGlassCondition.register();
		UncraftingCondition.register();
		Pets.register();
		Stacking.register();
		PayloadTypeRegistry.serverboundPlay().register(XpRepair.Request.TYPE, XpRepair.Request.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(XpRepair.Request.TYPE, (payload, context) -> XpRepair.onRequest(context.player()));
		PayloadTypeRegistry.serverboundPlay().register(TrashSlot.Click.TYPE, TrashSlot.Click.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TrashSlot.Contents.TYPE, TrashSlot.Contents.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TrashSlot.Click.TYPE, (payload, context) -> TrashSlot.onClick(context.player()));
		PayloadTypeRegistry.serverboundPlay().register(Crawling.Request.TYPE, Crawling.Request.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Crawling.State.TYPE, Crawling.State.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Crawling.Request.TYPE, (payload, context) -> Crawling.onRequest(context.player(), payload.crawl()));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Crawling.sendAll(handler.getPlayer()));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			boolean lightTick = server.getTickCount() % 4 == 0;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Pegasus.tick(player);
				FrogLegs.tick(player);
				if (lightTick) {
					HelmetLight.tick(player);
				}
				if (server.getTickCount() % 20 == 0) {
					NightVision.tick(player);
				}
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			HelmetLight.remove(server, handler.getPlayer().getUUID());
			XpRepair.forget(handler.getPlayer().getUUID());
			NightVision.forget(handler.getPlayer().getUUID());
			TrashSlot.forget(handler.getPlayer().getUUID());
			Crawling.forget(server, handler.getPlayer().getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(HelmetLight::removeAll);

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			MiningEnchantments.beforeBreak(level, player, pos);
			return true;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> MiningEnchantments.afterBreak(level, player, pos, state));

		ServerLivingEntityEvents.AFTER_DEATH.register(DeathDrops::afterDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				Crawling.set(player, false);
			}
		});

		// Wither skull drop chance; enchantment switches keep switched-off enchantments out of all loot (and out of the creative menu).
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			DeathDrops.witherSkull(context, drops);
			if (EnchantmentSwitches.anyOff()) {
				drops.replaceAll(stack -> EnchantmentSwitches.clean(stack, context.getLevel().registryAccess(), context.getRandom(), EnchantmentTags.ON_RANDOM_LOOT));
			}
		});
		CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab, output) -> {
			if (EnchantmentSwitches.anyOff()) {
				output.getDisplayStacks().removeIf(EnchantmentSwitches::onlySwitchedOff);
				output.getSearchTabStacks().removeIf(EnchantmentSwitches::onlySwitchedOff);
			}
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> Pets.onInteract(player, level, hand, entity));
		ServerEntityEvents.ENTITY_LOAD.register(Pets::onLoad);

		if (Boolean.getBoolean(MOD_ID + ".audit")) {
			// Development only (the boot test sets this): apply every mixin now, so a broken one fails the test.
			ServerLifecycleEvents.SERVER_STARTED.register(server -> {
				MixinEnvironment.getCurrentEnvironment().audit();
				LOGGER.info("Mixin audit finished");
			});
		}
	}
}
