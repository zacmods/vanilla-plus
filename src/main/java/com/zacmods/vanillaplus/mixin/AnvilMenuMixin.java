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
 * No more "Too Expensive!": vanilla refuses any anvil job that costs 40 levels or more (unless you're in
 * creative). With the setting on, survival players never reach that limit, and the cost is capped (39 levels by
 * default), so items can always be enchanted, combined and repaired.
 * <p>
 * Enchantment levels still stop at their normal max, and enchanting a whole stack of items at once stays
 * blocked, as in vanilla.
 * <p>
 * Newer NeoForge versions move vanilla's code from createResult to createResultInternal, so both names are listed;
 * only the ones that exist (and hold the code) are changed.
 */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
	@Shadow
	@Final
	private DataSlot cost;

	/** Both places vanilla compares the cost with 40: with the setting on, no cost is ever that high. */
	@ModifyConstant(method = {"createResult", "createResultInternal"}, constant = @Constant(intValue = 40))
	private int zacs_vanillaplus$noTooExpensive(int limit) {
		return VanillaPlusConfig.get().noTooExpensive && !enchantingAStack() ? Integer.MAX_VALUE : limit;
	}

	@Inject(method = {"createResult", "createResultInternal"}, at = @At("TAIL"))
	private void zacs_vanillaplus$capCost(CallbackInfo ci) {
		VanillaPlusConfig config = VanillaPlusConfig.get();
		AnvilMenu self = (AnvilMenu) (Object) this;
		if (config.noTooExpensive && !self.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty() && cost.get() > config.anvilMaxCost) {
			cost.set(config.anvilMaxCost);
		}
	}

	/** Vanilla makes enchanting a stack of more than one item "too expensive" on purpose; keep that. */
	private boolean enchantingAStack() {
		return ((AnvilMenu) (Object) this).getSlot(AnvilMenu.INPUT_SLOT).getItem().getCount() > 1;
	}
}
