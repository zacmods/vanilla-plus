package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.VanillaPlusConfig.WitherSkullDrop;

import java.util.List;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.block.Blocks;

/** Things that happen when a mob dies: the Warden's extra drop, the wither skull chance and blood particles. */
public final class DeathDrops {
	/** Mobs that don't bleed (skeletons, golems, slimes, blazes...). data/zacs_vanillaplus/tags/entity_type/no_blood.json */
	public static final TagKey<EntityType<?>> NO_BLOOD = TagKey.create(Registries.ENTITY_TYPE, VanillaPlus.id("no_blood"));

	private DeathDrops() {
	}

	public static void afterDeath(LivingEntity entity, DamageSource source) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		VanillaPlusConfig config = VanillaPlusConfig.get();
		if (entity.getType() == EntityTypes.WARDEN) {
			switch (config.wardenDrop) {
				case NETHER_STAR -> entity.spawnAtLocation(level, Items.NETHER_STAR);
				case NETHERITE_UPGRADE -> entity.spawnAtLocation(level, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
				case NONE -> {
				}
			}
		}
		int multiplier = config.blood.multiplier;
		if (multiplier > 0 && (entity instanceof Mob || entity instanceof Player) && !entity.getType().builtInRegistryHolder().is(NO_BLOOD)) {
			double w = entity.getBbWidth() / 3.0;
			double h = entity.getBbHeight() / 3.0;
			// Low is the original amount; Medium doubles it, High quadruples it.
			int count = Math.clamp((int) (entity.getBbWidth() * entity.getBbHeight() * 25), 12, 60) * multiplier;
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
					entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(), count, w, h, w, 0.15);
		}
	}

	/**
	 * Wither Skull Drop at 50% or 100%: replaces vanilla's skull roll. As in vanilla, only a wither skeleton
	 * killed by a player drops one, and never more than one.
	 */
	public static void witherSkull(LootContext context, List<ItemStack> drops) {
		WitherSkullDrop setting = VanillaPlusConfig.get().witherSkullDrop;
		if (setting == WitherSkullDrop.REGULAR) {
			return;
		}
		Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
		if (entity == null || entity.getType() != EntityTypes.WITHER_SKELETON || !context.hasParameter(LootContextParams.LAST_DAMAGE_PLAYER)) {
			return;
		}
		drops.removeIf(stack -> stack.is(Items.WITHER_SKELETON_SKULL));
		if (context.getRandom().nextFloat() < setting.chance) {
			drops.add(new ItemStack(Items.WITHER_SKELETON_SKULL));
		}
	}
}
