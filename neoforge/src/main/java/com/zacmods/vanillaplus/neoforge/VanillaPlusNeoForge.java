package com.zacmods.vanillaplus.neoforge;

import java.nio.file.Path;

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
import com.zacmods.vanillaplus.network.Message;
import com.zacmods.vanillaplus.network.MessageType;
import com.zacmods.vanillaplus.network.Messages;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.NetworkRegistry;
import net.neoforged.neoforge.network.PlayNetworkDirection;
import net.neoforged.neoforge.network.simple.SimpleChannel;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge's entry point: hooks the mod up to NeoForge's events. */
@Mod(VanillaPlus.MOD_ID)
public final class VanillaPlusNeoForge implements Platform {
	// Optional: players without the mod can still talk to the server, and the other way round.
	static final SimpleChannel channel = NetworkRegistry.newSimpleChannel(VanillaPlus.id("main"), () -> "1", version -> true, version -> true);
	private static int messageCount;

	public VanillaPlusNeoForge() {
		VanillaPlus.init(this);
		Messages.TO_SERVER.forEach(VanillaPlusNeoForge::toServer);
		Messages.TO_PLAYER.forEach(VanillaPlusNeoForge::toPlayer);

		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		modBus.addListener(VanillaPlusNeoForge::register);
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(Stacking::apply));
		modBus.addListener(VanillaPlusNeoForge::fillCreativeTab);

		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener((ServerStartedEvent event) -> VanillaPlus.onServerStarted());
		game.addListener((ServerStoppingEvent event) -> HelmetLight.removeAll(event.getServer()));
		game.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				VanillaPlus.onServerTick(event.getServer());
			}
		});
		game.addListener(VanillaPlusNeoForge::onJoin);
		game.addListener(VanillaPlusNeoForge::onLeave);
		game.addListener(VanillaPlusNeoForge::onStartTracking);
		// Last, so another mod can still call the death off.
		game.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> VanillaPlus.onDeath(event.getEntity(), event.getSource()));
		game.addListener(VanillaPlusNeoForge::onEntityLoad);
		game.addListener(VanillaPlusNeoForge::onEntityClick);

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

	private static <T extends Message> void toServer(Messages.ToServer<T> message) {
		channel.messageBuilder(message.type().messageClass(), messageCount++, PlayNetworkDirection.PLAY_TO_SERVER).encoder(Message::write).decoder(message.type().reader()::apply)
				.consumerMainThread((received, context) -> message.handler().accept(received, context.getSender())).add();
	}

	private static <T extends Message> void toPlayer(Messages.ToPlayer<T> message) {
		channel.messageBuilder(message.type().messageClass(), messageCount++, PlayNetworkDirection.PLAY_TO_CLIENT).encoder(Message::write).decoder(message.type().reader()::apply)
				.consumerMainThread((received, context) -> message.handler().accept(received)).add();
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

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean canSend(ServerPlayer player, MessageType<?> type) {
		Connection connection = player.connection.connection;
		return connection.channel() != null && channel.isRemotePresent(connection); // null: another mod's fake player
	}

	@Override
	public void send(ServerPlayer player, Message message) {
		channel.sendTo(message, player.connection.connection, PlayNetworkDirection.PLAY_TO_CLIENT);
	}
}
