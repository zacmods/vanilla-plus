package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Things that happen when a mob dies: the Warden's Nether Star and blood particles. */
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
		if (config.wardenNetherStar && entity.getType() == EntityTypes.WARDEN) {
			entity.spawnAtLocation(level, Items.NETHER_STAR);
		}
		if (config.bloodParticles && (entity instanceof Mob || entity instanceof Player) && !entity.getType().builtInRegistryHolder().is(NO_BLOOD)) {
			double w = entity.getBbWidth() / 3.0;
			double h = entity.getBbHeight() / 3.0;
			int count = Math.clamp((int) (entity.getBbWidth() * entity.getBbHeight() * 25), 12, 60);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
					entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(), count, w, h, w, 0.15);
		}
	}
}
