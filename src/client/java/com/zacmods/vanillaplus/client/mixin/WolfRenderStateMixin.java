package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.client.StayPoseRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.entity.state.WolfRenderState;

@Mixin(WolfRenderState.class)
abstract class WolfRenderStateMixin implements StayPoseRenderState {
	@Unique
	private boolean zacs_vanillaplus$lying;

	@Override
	public boolean zacs_vanillaplus$isLying() {
		return zacs_vanillaplus$lying;
	}

	@Override
	public void zacs_vanillaplus$setLying(boolean lying) {
		zacs_vanillaplus$lying = lying;
	}
}
