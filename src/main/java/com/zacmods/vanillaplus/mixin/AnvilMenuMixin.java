package com.zacmods.vanillaplus.mixin;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;

/**
 * No more "Too Expensive!": vanilla refuses any anvil job that costs 40 levels or more. With the setting on,
 * the limit is gone and the cost is capped (39 levels by default), so items can always be enchanted,
 * combined and repaired. Enchantment levels still stop at their normal max.
 */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
	@Shadow
	@Final
	private DataSlot cost;

	@ModifyConstant(method = "createResult", constant = @Constant(intValue = 40))
	private int zacs_vanillaplus$noTooExpensive(int limit) {
		return VanillaPlusConfig.get().noTooExpensive ? Integer.MAX_VALUE : limit;
	}

	@Inject(method = "createResult", at = @At("TAIL"))
	private void zacs_vanillaplus$capCost(CallbackInfo ci) {
		VanillaPlusConfig config = VanillaPlusConfig.get();
		if (config.noTooExpensive && cost.get() > config.anvilMaxCost) {
			cost.set(config.anvilMaxCost);
		}
	}
}
