package com.zacmods.vanillaplus;

import java.util.List;

import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.DeathDrops;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.FrameHiding;
import com.zacmods.vanillaplus.feature.FrogLegs;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.NightVision;
import com.zacmods.vanillaplus.feature.PegasusUpgrade;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.platform.Platform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

/**
 * What happens when, the same on every mod loader. Each loader's entry point (VanillaPlusFabric,
 * VanillaPlusNeoForge, VanillaPlusForge) calls these from its own events.
 */
public final class VanillaPlus {
	public static final String MOD_ID = "zacs_vanillaplus";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private VanillaPlus() {
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	/** First thing at startup. */
	public static void init(Platform platform) {
		Platform.set(platform);
		VanillaPlusConfig.load();
	}

	/** Development only (the boot test sets this): apply every mixin once the server runs, so a broken one fails the test. */
	public static void onServerStarted() {
		if (Boolean.getBoolean(MOD_ID + ".audit")) {
			MixinEnvironment.getCurrentEnvironment().audit();
			LOGGER.info("Mixin audit finished");
		}
	}

	public static void onServerTick(MinecraftServer server) {
		boolean lightTick = server.getTickCount() % 4 == 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			FrogLegs.tick(player);
			if (lightTick) {
				HelmetLight.tick(player);
			}
			if (server.getTickCount() % 20 == 0) {
				NightVision.tick(player);
				PegasusUpgrade.tick(player);
			}
		}
	}

	/** A player right-clicked an entity. PASS lets vanilla (and other mods) handle it. */
	public static net.minecraft.world.InteractionResult onEntityInteract(net.minecraft.world.entity.player.Player player,
			net.minecraft.world.level.Level level, net.minecraft.world.InteractionHand hand, net.minecraft.world.entity.Entity entity) {
		net.minecraft.world.InteractionResult result = FrameHiding.onInteract(player, level, hand, entity);
		return result != net.minecraft.world.InteractionResult.PASS ? result : com.zacmods.vanillaplus.feature.Pets.onInteract(player, level, hand, entity);
	}

	public static void onLeave(MinecraftServer server, ServerPlayer player) {
		HelmetLight.remove(server, player.getUUID());
		XpRepair.forget(player.getUUID());
		NightVision.forget(player.getUUID());
		TrashSlot.forget(player.getUUID());
		Crawling.forget(server, player.getUUID());
		ArmorHiding.forget(server, player.getUUID());
	}

	public static void onDeath(LivingEntity entity, DamageSource source) {
		DeathDrops.afterDeath(entity, source);
		if (entity instanceof ServerPlayer player) {
			Crawling.set(player, false);
		}
	}

	/** Wither skull drop chance; enchantment switches keep switched-off enchantments out of all loot. */
	public static void modifyLoot(LootContext context, List<ItemStack> drops) {
		DeathDrops.witherSkull(context, drops);
		if (EnchantmentSwitches.anyOff()) {
			drops.replaceAll(stack -> EnchantmentSwitches.clean(stack, context.getLevel().registryAccess(), context.getRandom(), EnchantmentTags.ON_RANDOM_LOOT));
		}
	}
}
