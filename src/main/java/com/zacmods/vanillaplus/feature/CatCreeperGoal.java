package com.zacmods.vanillaplus.feature;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import com.zacmods.vanillaplus.VanillaPlusConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

/**
 * A tamed cat always chases nearby creepers off, then goes back to where it was. Creepers run from cats within
 * 6 blocks, but only if they have somewhere to run to, so the cat doesn't go right up to the creeper (cats
 * piled around it would box it in). It stops about 3.5 blocks away, on its own home side, which scares the
 * creeper off in the opposite direction.
 * It drops whatever it was doing, whether it's following, sitting or lounging on a bed. Only Stay stops it.
 */
public class CatCreeperGoal extends Goal {
	private static final int CHASE_PAST_RADIUS = 6;
	private static final int MAX_CHASE_TICKS = 20 * 12;
	private static final int MAX_TICKS = 20 * 30;
	/** How far from the creeper the cat stands: close enough to scare it (6), far enough to leave it a way out. */
	private static final double KEEP_AWAY = 3.5;

	private final Cat cat;
	private Creeper creeper;
	private BlockPos origin;
	private boolean wasSitting;
	private boolean returning;
	private int ticks;
	private int scanDelay;

	public CatCreeperGoal(Cat cat) {
		this.cat = cat;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (!cat.isTame() || Pets.isStaying(cat)) {
			Pets.keepPose(cat);
			return false;
		}
		if (!cat.isOrderedToSit() && Pets.getHome(cat) != null) {
			Pets.clearHome(cat);
		}
		if (!VanillaPlusConfig.get().petCommands || --scanDelay > 0) {
			return false;
		}
		scanDelay = reducedTickDelay(10);
		int radius = VanillaPlusConfig.get().petGuardRadius;
		List<Creeper> creepers = cat.level().getEntitiesOfClass(Creeper.class, cat.getBoundingBox().inflate(radius),
				c -> c.isAlive() && c.distanceToSqr(cat) <= (double) radius * radius);
		if (creepers.isEmpty()) {
			return false;
		}
		creeper = creepers.stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(cat))).orElse(null);
		return creeper != null;
	}

	@Override
	public boolean canContinueToUse() {
		return origin != null && ticks < MAX_TICKS && !Pets.isStaying(cat) && cat.isAlive();
	}

	@Override
	public void start() {
		wasSitting = cat.isOrderedToSit();
		BlockPos home = wasSitting ? Pets.getHome(cat) : null;
		origin = home != null ? home : cat.blockPosition();
		returning = false;
		ticks = 0;
		cat.setLying(false);
		cat.setInSittingPose(false);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (origin == null) {
			return; // already back; the game stops this goal on its next check
		}
		ticks++;
		int radius = VanillaPlusConfig.get().petGuardRadius;
		Vec3 center = Vec3.atCenterOf(origin);
		if (!returning && (creeper == null || !creeper.isAlive() || ticks > MAX_CHASE_TICKS
				|| creeper.position().distanceToSqr(center) > (double) (radius + CHASE_PAST_RADIUS) * (radius + CHASE_PAST_RADIUS))) {
			returning = true;
		}
		if (!returning) {
			cat.getLookControl().setLookAt(creeper, 30.0F, 30.0F);
			if (ticks % 10 == 1) {
				// A spot KEEP_AWAY blocks from the creeper, on the side facing the cat's home.
				Vec3 fromCreeper = new Vec3(center.x - creeper.getX(), 0, center.z - creeper.getZ());
				if (fromCreeper.lengthSqr() < 0.01) {
					fromCreeper = new Vec3(cat.getX() - creeper.getX(), 0, cat.getZ() - creeper.getZ());
				}
				if (fromCreeper.lengthSqr() < 0.01) {
					fromCreeper = new Vec3(1, 0, 0);
				}
				Vec3 spot = creeper.position().add(fromCreeper.normalize().scale(KEEP_AWAY));
				cat.getNavigation().moveTo(spot.x, creeper.getY(), spot.z, 1.33);
			}
			return;
		}
		if (cat.position().distanceToSqr(center) <= 2.25) {
			origin = null; // back: canContinueToUse ends the goal
			return;
		}
		if (cat.getNavigation().isDone()) {
			cat.getNavigation().moveTo(center.x, origin.getY(), center.z, 1.0);
		}
	}

	@Override
	public void stop() {
		cat.getNavigation().stop();
		creeper = null;
		origin = null;
		if (wasSitting && !Pets.isStaying(cat)) {
			cat.setOrderedToSit(true);
			cat.setInSittingPose(true);
		}
	}
}
