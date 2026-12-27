package com.zacmods.vanillaplus.forge;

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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Forge's entry point: hooks the mod up to Forge's events. */
@Mod(VanillaPlus.MOD_ID)
public final class VanillaPlusForge implements Platform {
	// Optional: players without the mod can still talk to the server, and the other way round.
	static final SimpleChannel channel = NetworkRegistry.newSimpleChannel(VanillaPlus.id("main"), () -> "1", version -> true, version -> true);
	private static int messageCount;

	public VanillaPlusForge() {
		VanillaPlus.init(this);
		Messages.TO_SERVER.forEach(VanillaPlusForge::toServer);
		Messages.TO_PLAYER.forEach(VanillaPlusForge::toPlayer);

		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		modBus.addListener(VanillaPlusForge::register);
		modBus.addListener(VanillaPlusForge::fillCreativeTab);
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(Stacking::apply));
		CraftingHelper.register(new SettingCondition.Serializer(SettingCondition.BLAST_FURNACE_GLASS));
		CraftingHelper.register(new SettingCondition.Serializer(SettingCondition.UNCRAFTING));

		IEventBus game = MinecraftForge.EVENT_BUS;
		game.addListener((ServerStartedEvent event) -> VanillaPlus.onServerStarted());
		game.addListener((ServerStoppingEvent event) -> HelmetLight.removeAll(event.getServer()));
		game.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				VanillaPlus.onServerTick(event.getServer());
			}
		});
		game.addListener(VanillaPlusForge::onJoin);
		game.addListener(VanillaPlusForge::onLeave);
		game.addListener(VanillaPlusForge::onStartTracking);
		// Last, so another mod can still call these off.
		game.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> VanillaPlus.onDeath(event.getEntity(), event.getSource()));
		game.addListener(EventPriority.LOWEST, (EntityJoinLevelEvent event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				Pets.onLoad(event.getEntity(), level);
			}
		});
		game.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
			InteractionResult result = VanillaPlus.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
			if (result != InteractionResult.PASS) { // the click was ours
				event.setCancellationResult(result);
				event.setCanceled(true);
			}
		});

		if (FMLEnvironment.dist == Dist.CLIENT) {
			VanillaPlusForgeClient.init(modBus);
		}
	}

	private static void register(RegisterEvent event) {
		ModEnchantments.ALL.forEach((name, enchantment) -> event.register(Registries.ENCHANTMENT, VanillaPlus.id(name), () -> enchantment));
		event.register(Registries.BLOCK, DeathBoxes.KEY.location(), () -> DeathBoxes.BLOCK);
		event.register(Registries.BLOCK_ENTITY_TYPE, DeathBoxes.KEY.location(), () -> {
			DeathBoxes.BLOCK_ENTITY = BlockEntityType.Builder.of(DeathBoxBlockEntity::new, DeathBoxes.BLOCK).build(null);
			return DeathBoxes.BLOCK_ENTITY;
		});
		event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, VanillaPlus.id("drops"), () -> DropsModifier.CODEC);
	}

	private static <T extends Message> void toServer(Messages.ToServer<T> message) {
		channel.messageBuilder(message.type().messageClass(), messageCount++, NetworkDirection.PLAY_TO_SERVER).encoder(Message::write).decoder(message.type().reader())
				.consumerMainThread((received, context) -> message.handler().accept(received, context.get().getSender())).add();
	}

	private static <T extends Message> void toPlayer(Messages.ToPlayer<T> message) {
		channel.messageBuilder(message.type().messageClass(), messageCount++, NetworkDirection.PLAY_TO_CLIENT).encoder(Message::write).decoder(message.type().reader())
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
		if (canSend(player, message.type())) {
			channel.sendTo(message, player.connection.connection, NetworkDirection.PLAY_TO_CLIENT);
		}
	}
}
