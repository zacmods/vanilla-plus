package com.zacmods.vanillaplus.deathbox;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.zacmods.vanillaplus.VanillaPlus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What a death box holds: the items, some experience, whose box it is, and the floating name tag above it. */
public class DeathBoxBlockEntity extends BlockEntity {
	private List<ItemStack> items = new ArrayList<>();
	private int experience;
	private UUID owner;
	private String ownerName = "";
	private UUID label;

	public DeathBoxBlockEntity(BlockPos pos, BlockState state) {
		super(DeathBoxes.BLOCK_ENTITY, pos, state);
	}

	void fill(Player player, List<ItemStack> items, int experience, UUID label) {
		this.items = new ArrayList<>(items);
		this.experience = experience;
		this.owner = player.getUUID();
		this.ownerName = player.getGameProfile().getName();
		this.label = label;
		setChanged();
	}

	/** The owner opens the box: it disappears and everything pops out. Anyone else is told whose it is. */
	void open(Player player) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (owner != null && !owner.equals(player.getUUID())) {
			player.displayClientMessage(Component.translatable("message.zacs_vanillaplus.death_box.not_yours", ownerName), true);
			return;
		}
		// Empty the box before anything drops, so nothing can be taken twice.
		List<ItemStack> contents = items;
		int xp = experience;
		items = new ArrayList<>();
		experience = 0;
		setChanged();
		BlockPos pos = getBlockPos();
		removeLabel(serverLevel);
		serverLevel.removeBlock(pos, false);
		for (ItemStack stack : contents) {
			Containers.dropItemStack(serverLevel, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, stack);
		}
		if (xp > 0) {
			ExperienceOrb.award(serverLevel, Vec3.atCenterOf(pos), xp);
		}
		serverLevel.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0F, 0.6F);
	}

	private void removeLabel(ServerLevel level) {
		if (label != null) {
			Entity entity = level.getEntity(label);
			if (entity != null) {
				entity.discard();
			}
			label = null;
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
		write(tag, ops, "Items", ItemStack.CODEC.listOf(), items.stream().filter(s -> !s.isEmpty()).toList());
		write(tag, ops, "Experience", Codec.INT, experience);
		write(tag, ops, "Owner", UUIDUtil.CODEC, owner);
		write(tag, ops, "OwnerName", Codec.STRING, ownerName);
		write(tag, ops, "Label", UUIDUtil.CODEC, label);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
		items = new ArrayList<>(read(tag, ops, "Items", ItemStack.CODEC.listOf(), List.of()));
		experience = read(tag, ops, "Experience", Codec.INT, 0);
		owner = read(tag, ops, "Owner", UUIDUtil.CODEC, null);
		ownerName = read(tag, ops, "OwnerName", Codec.STRING, "");
		label = read(tag, ops, "Label", UUIDUtil.CODEC, null);
	}

	private static <T> void write(CompoundTag tag, DynamicOps<Tag> ops, String key, Codec<T> codec, T value) {
		if (value != null) {
			codec.encodeStart(ops, value).resultOrPartial(VanillaPlus.LOGGER::error).ifPresent(saved -> tag.put(key, saved));
		}
	}

	private static <T> T read(CompoundTag tag, DynamicOps<Tag> ops, String key, Codec<T> codec, T otherwise) {
		Tag saved = tag.get(key);
		return saved == null ? otherwise : codec.parse(ops, saved).resultOrPartial(VanillaPlus.LOGGER::error).orElse(otherwise);
	}
}
