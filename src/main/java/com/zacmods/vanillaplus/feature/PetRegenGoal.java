package com.zacmods.vanillaplus.feature;

import java.util.EnumSet;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Pets slowly heal on their own: half a heart every 5 seconds, or every 2 seconds while lying down on Stay.
 * Any tamed animal with an owner counts (dogs, cats, parrots, horses, donkeys, llamas...). It uses no movement
 * or looking, so it runs alongside whatever else the pet is doing.
 */
public class PetRegenGoal extends Goal {
	private static final int TICKS_NORMAL = 20 * 5;
	private static final int TICKS_ON_STAY = 20 * 2;
	private static final float HEAL = 1.0F; // half a heart

	private final Mob pet;
	private int timer;

	public PetRegenGoal(Mob pet) {
		this.pet = pet;
		setFlags(EnumSet.noneOf(Flag.class));
	}

	@Override
	public boolean canUse() {
		return VanillaPlusConfig.get().petRegen && pet.isAlive() && pet.getHealth() < pet.getMaxHealth()
				&& pet instanceof OwnableEntity ownable && ownable.getOwnerReference() != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		boolean onStay = pet instanceof TamableAnimal tamable && Pets.isStaying(tamable);
		if (++timer >= (onStay ? TICKS_ON_STAY : TICKS_NORMAL)) {
			timer = 0;
			pet.heal(HEAL);
		}
	}
}
