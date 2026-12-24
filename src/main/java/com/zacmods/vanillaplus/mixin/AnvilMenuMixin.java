package com.zacmods.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zacmods.vanillaplus.VanillaPlusConfig;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;

/**
 * No more "Too Expensive!": vanilla refuses any anvil job that costs 40 levels or more (unless you're in
 * creative). With the setting on, survival players get the creative pass for that one check, and the cost is
 * capped (39 levels by default), so items can always be enchanted, combined and repaired.
 * <p>
 * Enchantment levels still stop at their normal max, and enchanting a whole stack of items at once stays
 * blocked, as in vanilla.
 * <p>
 * NeoForge moves vanilla's code from createResult to createResultInternal, so both names are listed; only the
 * ones that exist (and hold the code) are changed.
 */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
	@Shadow
	@Final
	private DataSlot cost;

	/** The hasInfiniteMaterials() call after the number 40 is the "cost >= 40 and not creative" check. (Loaders change how many come before it.) */
	@ModifyExpressionValue(method = {"createResult", "createResultInternal"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;hasInfiniteMaterials()Z"),
			slice = @Slice(from = @At(value = "CONSTANT", args = "intValue=40", ordinal = 0)))
	private boolean zacs_vanillaplus$noTooExpensive(boolean creative) {
		return creative || (VanillaPlusConfig.get().noTooExpensive && !enchantingAStack());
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
