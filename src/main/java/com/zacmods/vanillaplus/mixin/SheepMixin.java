package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.ServerLevelAccessor;

@Mixin(Sheep.class)
abstract class SheepMixin {
	/**
	 * Rainbow sheep: now and then a sheep spawns already named "jeb_", which makes it cycle through every
	 * wool color (vanilla's own easter egg). Its wool drops in its base color, as in vanilla.
	 */
	@Inject(method = "finalizeSpawn", at = @At("TAIL"))
	private void zacs_vanillaplus$rainbow(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
			SpawnGroupData data, CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> cir) {
		VanillaPlusConfig config = VanillaPlusConfig.get();
		Sheep sheep = (Sheep) (Object) this;
		if (config.rainbowSheepPercent > 0 && !sheep.hasCustomName() && level.getRandom().nextInt(100) < config.rainbowSheepPercent) {
			sheep.setCustomName(Component.literal("jeb_"));
		}
	}
}
