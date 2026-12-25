package io.github.crystalbound.worldgen.arena;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Notes what an arena would build in a finished world and leaves the world as it is. */
final class Plan {
	final Map<BlockPos, BlockState> blocks = new HashMap<>();
	final WorldGenLevel level;

	Plan(WorldGenLevel world) {
		level = (WorldGenLevel) Proxy.newProxyInstance(Plan.class.getClassLoader(), new Class<?>[] {WorldGenLevel.class}, (proxy, method, args) -> {
			if (method.getName().equals("setBlock")) {
				blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
				return true;
			}
			if (method.getName().equals("getBlockState")) {
				BlockState planned = blocks.get(args[0]);
				if (planned != null) {
					return planned;
				}
			}
			try {
				return method.invoke(world, args);
			} catch (InvocationTargetException e) {
				throw e.getCause();
			}
		});
	}
}
