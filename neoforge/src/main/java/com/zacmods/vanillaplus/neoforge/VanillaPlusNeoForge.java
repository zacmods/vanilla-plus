package com.zacmods.vanillaplus.neoforge;

import java.nio.file.Path;
import java.util.function.Consumer;

import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.deathbox.DeathBoxBlockEntity;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.feature.StayPose;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge's entry point: hooks the mod up to NeoForge's events. */
@Mod(VanillaPlus.MOD_ID)
public final class VanillaPlusNeoForge implements Platform {
	/** What the player's game does with these messages; set by VanillaPlusNeoForgeClient. */
	static Consumer<ItemStack> onTrashContents = stack -> { };
	static Consumer<StayPose> onStayPose = pose -> { };

	public VanillaPlusNeoForge(IEventBus modBus) {
		VanillaPlus.init(this);

		modBus.addListener(VanillaPlusNeoForge::register);
		modBus.addListener(VanillaPlusNeoForge::registerMessages);
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(Stacking::apply));
		modBus.addListener(VanillaPlusNeoForge::fillCreativeTab);

		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener((ServerStartedEvent event) -> VanillaPlus.onServerStarted());
		game.addListener((ServerStoppingEvent event) -> HelmetLight.removeAll(event.getServer()));
		game.addListener((ServerTickEvent.Post event) -> VanillaPlus.onServerTick(event.getServer()));
		game.addListener(VanillaPlusNeoForge::onJoin);
		game.addListener(VanillaPlusNeoForge::onLeave);
		game.addListener(VanillaPlusNeoForge::onStartTracking);
		// Last, so another mod can still call the death off.
		game.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> VanillaPlus.onDeath(event.getEntity(), event.getSource()));
		game.addListener(VanillaPlusNeoForge::onEntityLoad);
		game.addListener(VanillaPlusNeoForge::onEntityClick);
		game.addListener(VanillaPlusNeoForge::onEnchantmentLevel);

		if (FMLEnvironment.dist == Dist.CLIENT) {
			VanillaPlusNeoForgeClient.init(modBus);
		}
	}

	private static void register(RegisterEvent event) {
		ModEnchantments.ALL.forEach((name, enchantment) -> event.register(Registries.ENCHANTMENT, VanillaPlus.id(name), () -> enchantment));
		event.register(Registries.BLOCK, DeathBoxes.KEY.location(), () -> DeathBoxes.BLOCK);
		event.register(Registries.BLOCK_ENTITY_TYPE, DeathBoxes.KEY.location(), () -> {
			DeathBoxes.BLOCK_ENTITY = BlockEntityType.Builder.of(DeathBoxBlockEntity::new, DeathBoxes.BLOCK).build(null);
			return DeathBoxes.BLOCK_ENTITY;
		});
		event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, VanillaPlus.id("blast_furnace_glass"), () -> SettingCondition.BLAST_FURNACE_GLASS.codec);
		event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, VanillaPlus.id("uncrafting"), () -> SettingCondition.UNCRAFTING.codec);
		event.register(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, VanillaPlus.id("drops"), () -> DropsModifier.CODEC);
	}

	private static void registerMessages(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar messages = event.registrar("1").optional();
		messages.playToServer(XpRepair.Request.TYPE, XpRepair.Request.CODEC, (payload, context) -> XpRepair.onRequest((ServerPlayer) context.player()));
		messages.playToServer(TrashSlot.Click.TYPE, TrashSlot.Click.CODEC, (payload, context) -> TrashSlot.onClick((ServerPlayer) context.player()));
		messages.playToServer(Crawling.Request.TYPE, Crawling.Request.CODEC, (payload, context) -> Crawling.onRequest((ServerPlayer) context.player(), payload.crawl()));
		messages.playToServer(ArmorHiding.Request.TYPE, ArmorHiding.Request.CODEC, (payload, context) -> ArmorHiding.onRequest((ServerPlayer) context.player(), payload.choice()));
		messages.playToClient(TrashSlot.Contents.TYPE, TrashSlot.Contents.CODEC, (payload, context) -> onTrashContents.accept(payload.stack()));
		messages.playToClient(Crawling.State.TYPE, Crawling.State.CODEC, (payload, context) -> Crawling.apply(payload));
		messages.playToClient(ArmorHiding.State.TYPE, ArmorHiding.State.CODEC, (payload, context) -> ArmorHiding.apply(payload));
		messages.playToClient(StayPose.TYPE, StayPose.CODEC, (payload, context) -> onStayPose.accept(payload));
	}

	/** Enchantment switches: hides books whose enchantments are all switched off. */
	private static void fillCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (EnchantmentSwitches.anyOff()) {
			for (var entries = event.getEntries().iterator(); entries.hasNext();) {
				if (EnchantmentSwitches.onlySwitchedOff(entries.next().getKey())) {
					entries.remove();
				}
			}
		}
	}

	private static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			Crawling.sendAll(player);
			ArmorHiding.sendAll(player);
		}
	}

	private static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			VanillaPlus.onLeave(player.level().getServer(), player);
		}
	}

	private static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			StayPose.onStartTracking(player, event.getTarget());
		}
	}

	private static void onEntityLoad(EntityJoinLevelEvent event) {
		if (event.getLevel() instanceof ServerLevel level) {
			Pets.onLoad(event.getEntity(), level);
		}
	}

	private static void onEntityClick(PlayerInteractEvent.EntityInteract event) {
		InteractionResult result = VanillaPlus.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
		if (result != InteractionResult.PASS) {
			event.setCancellationResult(result);
			event.setCanceled(true);
		}
	}

	/** Enchantment switches: NeoForge asks items for their enchantments directly in places, skipping the method EnchantmentHelperMixin changes. */
	private static void onEnchantmentLevel(GetEnchantmentLevelEvent event) {
		if (EnchantmentSwitches.anyOff()) {
			event.getEnchantments().removeIf(EnchantmentSwitches::isOff);
		}
	}

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		// No channel: another mod's fake player
		return player.connection.getConnection().channel() != null && player.connection.hasChannel(type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		PacketDistributor.sendToPlayer(player, payload);
	}
}
