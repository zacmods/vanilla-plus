package com.zacmods.vanillaplus.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

public class CreeperTrials {
	private static final int TRIALS = 250;
	private static final int LONGEST = 1200;

	private final int catCount = Integer.parseInt(System.getenv().getOrDefault("CATS", "3"));
	private final List<Cat> cats = new ArrayList<>();
	private Creeper creeper;
	private Vec3 home;
	private double start;
	private double closest;
	private int trial;
	private int tick;
	private final StringBuilder trace = new StringBuilder();

	@GameTest(structure = "zacs_vanillaplus_test:arena", maxTicks = TRIALS * (LONGEST + 5))
	public void trials(GameTestHelper helper) {
		int walls = 0;
		for (int x = -3; x <= 14; x++) {
			for (int y = -2; y <= 12; y++) {
				for (int z = -3; z <= 14; z++) {
					BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
					if (helper.getLevel().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.BARRIER)) {
						helper.getLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
						walls++;
					}
				}
			}
		}
		System.out.println("WALLS removed " + walls);
		if ("true".equals(System.getenv("LOADED"))) {
			BlockPos middle = helper.absolutePos(new BlockPos(6, 1, 6));
			for (int x = -4; x <= 4; x++) {
				for (int z = -4; z <= 4; z++) {
					helper.getLevel().setChunkForced((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z, true);
				}
			}
		}
		begin(helper);
		helper.onEachTick(() -> {
			if (trial >= TRIALS) {
				return;
			}
			tick++;
			double distance = creeper.position().distanceTo(home);
			closest = Math.min(closest, distance);
			if (tick % 10 == 0) {
				trace.append("\nTRACE ").append(trial).append(" t").append(tick).append(" d").append(f(distance)).append(" creeper ").append(where(creeper))
						.append(" cats ").append(cats.stream().map(this::where).collect(Collectors.joining(" ")));
			}
			boolean away = distance > start + 4.0;
			if (away || tick >= LONGEST || !creeper.isAlive()) {
				System.out.println("TRIAL " + trial + " cats " + catCount + " away " + away + " tick " + tick + " closest " + f(closest) + " last " + f(distance)
						+ " alive " + creeper.isAlive());
				if (!away) {
					System.out.println("STUCK trial " + trial + " lived " + tick + " ticks, creeper ran " + creeper.tickCount + ", area running "
							+ helper.getLevel().isPositionEntityTicking(creeper.blockPosition()));
				}
				if (tick > 200) {
					System.out.println(trace);
				}
				creeper.discard();
				cats.forEach(Mob::discard);
				trial++;
				if (trial >= TRIALS) {
					helper.succeed();
				} else {
					begin(helper);
				}
			}
		});
	}

	private void begin(GameTestHelper helper) {
		cats.clear();
		tick = 0;
		trace.setLength(0);
		BlockPos spot = new BlockPos(2, 1, 2);
		for (int i = 0; i < catCount; i++) {
			Cat cat = helper.spawn(EntityTypes.CAT, spot.east(i));
			cat.tame(FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CatsTest" + i)));
			cat.setOrderedToSit(true);
			cat.setInSittingPose(true);
			cats.add(cat);
		}
		creeper = helper.spawn(EntityTypes.CREEPER, new BlockPos(7, 1, 7));
		home = Vec3.atCenterOf(helper.absolutePos(spot));
		start = creeper.position().distanceTo(home);
		closest = start;
	}

	private String where(Mob mob) {
		var goals = ((com.zacmods.vanillaplus.mixin.MobAccessor) mob).zacs_vanillaplus$goalSelector();
		String running = goals.getAvailableGoals().stream().filter(goal -> goal.isRunning()).map(goal -> goal.getGoal().getClass().getSimpleName().replace("Goal", ""))
				.filter(name -> !name.equals("PetRegen")).collect(Collectors.joining("+"));
		Vec3 at = mob.position().subtract(home);
		return "(" + f(at.x) + "," + f(at.y) + "," + f(at.z) + " " + running + (mob.getNavigation().isDone() ? "" : "*") + ")";
	}

	private static String f(double value) {
		return String.format(java.util.Locale.ROOT, "%.1f", value);
	}
}
