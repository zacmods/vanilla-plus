package com.zacmods.vanillaplus.feature;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A dog on Sit guards the area around its spot: it gets up to fight hostile mobs that come within the guard
 * radius, chases them a little past it at most, then walks back to its spot and sits again.
 * It leaves creepers alone (vanilla dogs do too) and doesn't start fights with neutral mobs like endermen.
 * A badly hurt dog breaks off, goes back to its spot and doesn't guard again until it's healed to half health.
 */
public class PetGuardGoal extends Goal {
	private static final int LEASH_EXTRA = 6;
	private static final int MAX_TICKS = 20 * 30;
	/** Badly hurt at a quarter of full health (but at least one whole heart), and fit to guard again at half. */
	private static final float WEAK_BELOW = 0.25F;
	private static final float WEAK_AT_LEAST = 2.0F;
	private static final float BETTER_ABOVE = 0.5F;
	/** This far past the guard radius, the dog didn't walk there: it fell, or something teleported it. */
	private static final int LOST_EXTRA = 32;

	private final Wolf dog;
	private LivingEntity enemy;
	private BlockPos home;
	private boolean returning;
	private boolean weak;
	/** The goal ended by itself, rather than being cut short by a more important one. */
	private boolean finished;
	private int cooldown;
	private int ticks;
	private int scanDelay;

	public PetGuardGoal(Wolf dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (!dog.isTame() || Pets.isStaying(dog)) {
			return false;
		}
		Pets.keepPose(dog);
		if (!dog.isOrderedToSit()) {
			if (Pets.getHome(dog) != null) {
				Pets.clearHome(dog); // back to Follow: forget the old spot
			}
			return false;
		}
		BlockPos spot = Pets.getHome(dog);
		if (spot == null) {
			spot = dog.blockPosition();
			Pets.setHome(dog, spot);
		}
		if (!VanillaPlusConfig.get().petCommands || --scanDelay > 0) {
			return false;
		}
		scanDelay = reducedTickDelay(10);
		if (isTooHurt()) {
			return false;
		}
		int radius = VanillaPlusConfig.get().petGuardRadius;
		Vec3 center = Vec3.atCenterOf(spot);
		List<LivingEntity> threats = dog.level().getEntitiesOfClass(LivingEntity.class, new AABB(spot).inflate(radius),
				e -> e instanceof Enemy && !(e instanceof Creeper) && !(e instanceof NeutralMob) && e.isAlive()
						&& e.position().distanceToSqr(center) <= (double) radius * radius && dog.canAttack(e) && dog.hasLineOfSight(e));
		if (threats.isEmpty()) {
			return false;
		}
		enemy = threats.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(dog))).orElse(null);
		home = spot;
		return enemy != null;
	}

	@Override
	public boolean canContinueToUse() {
		if (home != null && dog.position().distanceTo(Vec3.atCenterOf(home)) > VanillaPlusConfig.get().petGuardRadius + LOST_EXTRA) {
			return false;
		}
		finished = home == null || ticks >= MAX_TICKS || Pets.isStaying(dog) || !dog.isAlive();
		return !finished;
	}

	private boolean isTooHurt() {
		float health = dog.getHealth();
		if (health <= Math.max(WEAK_AT_LEAST, dog.getMaxHealth() * WEAK_BELOW)) {
			weak = true;
		} else if (health >= dog.getMaxHealth() * BETTER_ABOVE) {
			weak = false;
		}
		return weak;
	}

	@Override
	public void start() {
		returning = false;
		finished = false;
		ticks = 0;
		cooldown = 0;
		dog.setInSittingPose(false);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (home == null) {
			return; // already back; the game stops this goal on its next check
		}
		ticks++;
		if (cooldown > 0) {
			cooldown--;
		}
		int radius = VanillaPlusConfig.get().petGuardRadius;
		Vec3 center = Vec3.atCenterOf(home);
		if (!returning && (enemy == null || !enemy.isAlive() || enemy.position().distanceToSqr(center) > (double) (radius + LEASH_EXTRA) * (radius + LEASH_EXTRA))) {
			returning = true;
		}
		if (!returning && isTooHurt()) {
			returning = true;
			dog.getNavigation().stop(); // it was on its way to the enemy
		}
		if (!returning) {
			dog.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
			dog.getNavigation().moveTo(enemy, 1.2);
			double reach = dog.getBbWidth() * 2.0 + enemy.getBbWidth();
			if (cooldown == 0 && dog.distanceToSqr(enemy) <= reach * reach && dog.level() instanceof ServerLevel level) {
				dog.doHurtTarget(level, enemy);
				cooldown = 20;
			}
			return;
		}
		if (dog.position().distanceToSqr(center) <= 2.25) {
			home = null; // back home: canContinueToUse ends the goal
			return;
		}
		if (dog.getNavigation().isDone()) {
			dog.getNavigation().moveTo(center.x, home.getY(), center.z, 1.0);
		}
	}

	@Override
	public void stop() {
		dog.getNavigation().stop();
		enemy = null;
		home = null;
		if (Pets.isStaying(dog)) {
			return;
		}
		// A hit stands a dog up. If a more important goal then cuts this one short (Immortal Pet Collar's, which
		// brings a badly hurt pet to its owner), sitting the dog down again would stop that goal too.
		if (!finished && !dog.isOrderedToSit()) {
			Pets.clearHome(dog);
			return;
		}
		dog.setOrderedToSit(true);
		dog.setInSittingPose(true);
	}
}
