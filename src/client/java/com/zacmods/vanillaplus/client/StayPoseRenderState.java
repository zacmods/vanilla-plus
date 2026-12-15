package com.zacmods.vanillaplus.client;

/** Added to the dog's render state: whether to draw it lying down (on Stay). */
public interface StayPoseRenderState {
	boolean zacs_vanillaplus$isLying();

	void zacs_vanillaplus$setLying(boolean lying);
}
