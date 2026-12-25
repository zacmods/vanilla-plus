package com.zacmods.vanillaplus.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Blocks;

/** Finds the tests in VanillaPlusGameTests and gives them to the game, the same way on every mod loader. */
public class AllTests {
	public static final String MOD_ID = "zacs_vanillaplus_test";

	@GameTestGenerator
	public Collection<TestFunction> tests() {
		VanillaPlusGameTests tests = new VanillaPlusGameTests();
		List<TestFunction> found = new ArrayList<>();
		for (Method method : VanillaPlusGameTests.class.getMethods()) {
			GameTest test = method.getAnnotation(GameTest.class);
			if (test != null) {
				found.add(new TestFunction("defaultBatch", MOD_ID + "." + method.getName().toLowerCase(Locale.ROOT), test.structure(),
						test.maxTicks(), 0L, true, helper -> run(tests, method, helper)));
			}
		}
		return found;
	}

	private static void run(VanillaPlusGameTests tests, Method method, GameTestHelper helper) {
		// The area starts one block above the game's own structure block, which is at 0, 0, 0: lay the floor around that.
		for (int x = 0; x < 12; x++) {
			for (int z = 0; z < 12; z++) {
				if (x > 0 || z > 0) {
					helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				}
			}
		}
		try {
			method.invoke(tests, helper);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException failure) {
				throw failure; // the game reads the reason from this
			}
			throw new RuntimeException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}
}
