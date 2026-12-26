package com.zacmods.vanillaplus.forge;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.deathbox.DeathBoxBlockEntity;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.Crawling;
import com.zacmods.vanillaplus.feature.ArmorHiding;
import com.zacmods.vanillaplus.feature.EnchantmentSwitches;
import com.zacmods.vanillaplus.feature.HelmetLight;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.feature.Stacking;
import com.zacmods.vanillaplus.feature.TrashSlot;
import com.zacmods.vanillaplus.feature.XpRepair;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.GatherComponentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Forge's entry point: hooks the mod up to Forge's events. */
@Mod(VanillaPlus.MOD_ID)
public final class VanillaPlusForge implements Platform {
	/** The player's game only: the pets the server says are lying down. */
	static final Set<Entity> LYING = Collections.newSetFromMap(new WeakHashMap<>());
	/** What the player's game does with these messages; set by VanillaPlusForgeClient. */
	static Consumer<ItemStack> onTrashContents = stack -> { };
	static Consumer<StayPose> onStayPose = pose -> { };

	static Channel<CustomPacketPayload> channel;

	public VanillaPlusForge(FMLJavaModLoadingContext context) {
		VanillaPlus.init(this);
		// Optional: players without the mod can still talk to the server, and the other way round.
		channel = ChannelBuilder.named(VanillaPlus.id("main")).networkProtocolVersion(1).optional().payloadChannel()
				.play()
				.serverbound()
				.addMain(XpRepair.Request.TYPE, XpRepair.Request.CODEC, (payload, from) -> XpRepair.onRequest(from.getSender()))
				.addMain(TrashSlot.Click.TYPE, TrashSlot.Click.CODEC, (payload, from) -> TrashSlot.onClick(from.getSender()))
				.addMain(Crawling.Request.TYPE, Crawling.Request.CODEC, (payload, from) -> Crawling.onRequest(from.getSender(), payload.crawl()))
				.addMain(ArmorHiding.Request.TYPE, ArmorHiding.Request.CODEC, (payload, from) -> ArmorHiding.onRequest(from.getSender(), payload.choice()))
				.clientbound()
				.addMain(TrashSlot.Contents.TYPE, TrashSlot.Contents.CODEC, (payload, from) -> onTrashContents.accept(payload.stack()))
				.addMain(Crawling.State.TYPE, Crawling.State.CODEC, (payload, from) -> Crawling.apply(payload))
				.addMain(ArmorHiding.State.TYPE, ArmorHiding.State.CODEC, (payload, from) -> ArmorHiding.apply(payload))
				.addMain(StayPose.TYPE, StayPose.CODEC, (payload, from) -> onStayPose.accept(payload))
				.build();

		RegisterEvent.getBus(context.getModBusGroup()).addListener(VanillaPlusForge::register);
		GatherComponentsEvent.Item.BUS.addListener(VanillaPlusForge::changeStackSize);
		BuildCreativeModeTabContentsEvent.getBus(context.getModBusGroup()).addListener(VanillaPlusForge::fillCreativeTab);

		ServerStartedEvent.BUS.addListener(event -> VanillaPlus.onServerStarted());
		ServerStoppingEvent.BUS.addListener(event -> HelmetLight.removeAll(event.getServer()));
		TickEvent.ServerTickEvent.Post.BUS.addListener(event -> VanillaPlus.onServerTick(event.getServer()));
		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(VanillaPlusForge::onJoin);
		PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(VanillaPlusForge::onLeave);
		PlayerEvent.StartTracking.BUS.addListener(VanillaPlusForge::onStartTracking);
		// Last, so another mod can still call these off. (Not Forge's "monitor" listeners: builds older than
		// late November 2026 skip those when nothing else listens to the event.)
		LivingDeathEvent.BUS.addListener(Priority.LOWEST, event -> {
			VanillaPlus.onDeath(event.getEntity(), event.getSource());
		});
		EntityJoinLevelEvent.BUS.addListener(Priority.LOWEST, event -> {
			if (event.getLevel() instanceof ServerLevel level) {
				Pets.onLoad(event.getEntity(), level);
			}
		});
		PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(event -> {
			InteractionResult result = VanillaPlus.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
			event.setCancellationResult(result);
			return result != InteractionResult.PASS; // true: the click was ours
		});

		if (FMLEnvironment.dist == Dist.CLIENT) {
			VanillaPlusForgeClient.init(context.getModBusGroup());
		}
	}

	private static void register(RegisterEvent event) {
		event.register(Registries.BLOCK, DeathBoxes.KEY.location(), () -> DeathBoxes.BLOCK);
		event.register(Registries.BLOCK_ENTITY_TYPE, DeathBoxes.KEY.location(), () -> {
			DeathBoxes.BLOCK_ENTITY = new BlockEntityType<>(DeathBoxBlockEntity::new, Set.of(DeathBoxes.BLOCK));
			return DeathBoxes.BLOCK_ENTITY;
		});
		event.register(ForgeRegistries.Keys.CONDITION_SERIALIZERS, VanillaPlus.id("blast_furnace_glass"), () -> SettingCondition.BLAST_FURNACE_GLASS.codec);
		event.register(ForgeRegistries.Keys.CONDITION_SERIALIZERS, VanillaPlus.id("uncrafting"), () -> SettingCondition.UNCRAFTING.codec);
		event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, VanillaPlus.id("drops"), () -> DropsModifier.CODEC);
	}

	/** Forge asks once per item what it is like. */
	private static void changeStackSize(GatherComponentsEvent.Item event) {
		Stacking.forEachItem(item -> {
			if (item == event.getOwner()) {
				event.register(DataComponents.MAX_STACK_SIZE, Stacking.STACK_SIZE);
			}
		});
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

	/** A pet came into a player's view: tell their game if it's lying down. */
	private static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getEntity() instanceof ServerPlayer player && isStaying(event.getTarget()) && Platform.get().canSend(player, StayPose.TYPE)) {
			Platform.get().send(player, new StayPose(event.getTarget().getId(), true));
		}
	}

	private static boolean isStaying(Entity entity) {
		return entity instanceof TamableAnimal pet && Pets.isPet(pet) && Pets.isStaying(pet);
	}

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		Connection connection = player.connection.getConnection();
		return connection.channel() != null && channel.isRemotePresent(connection); // null: another mod's fake player
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		if (canSend(player, payload.type())) {
			channel.send(payload, player.connection.getConnection());
		}
	}

	@Override
	public void setStayPose(Entity pet, boolean lying) {
		channel.send(new StayPose(pet.getId(), lying), PacketDistributor.TRACKING_ENTITY.with(pet));
	}

	@Override
	public boolean hasStayPose(Entity pet) {
		return pet.level().isClientSide() ? LYING.contains(pet) : isStaying(pet);
	}
}
