package com.example.cursedshenanigans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A domain built out of real blocks: a one block thick hollow sphere that replaces whatever is there (air, ground,
 * walls) and puts everything back when the domain ends. Blocks with inventories or other block entities are left
 * alone, as are unbreakable blocks. A block is only restored if it is still the block the domain placed, so anything
 * the players changed in the meantime is not overwritten.
 *
 * The original blocks are kept in memory only. If the server crashes while a domain is up, the shell stays.
 */
final class BlockDomain {
	private static final List<BlockDomain> ACTIVE = new ArrayList<>();

	private final ServerLevel level;
	private final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
	private final Map<BlockPos, BlockState> placed = new HashMap<>();
	private boolean restored = false;

	/** The block the dome and its floor are made of: black concrete (looked up by name; coal block if that ever fails). */
	private static final Block SHELL_BLOCK = findShellBlock();

	private static Block findShellBlock() {
		Block block = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("black_concrete"));
		return block == Blocks.AIR ? Blocks.COAL_BLOCK : block;
	}

	private BlockDomain(ServerLevel level) {
		this.level = level;
	}

	/**
	 * Plans the shell around {@code center} and starts placing it from the ground up over {@code buildTicks}.
	 * The shell occupies distances from {@code radius} to {@code radius + 1} so everyone inside it stays clear.
	 */
	static BlockDomain build(ServerLevel level, Vec3 center, double radius, int buildTicks) {
		BlockDomain domain = new BlockDomain(level);
		ACTIVE.add(domain);

		List<BlockPos> shell = new ArrayList<>();
		BlockPos origin = BlockPos.containing(center);
		int reach = (int) Math.ceil(radius + 2);
		double inner = radius * radius;
		double outer = (radius + 1.0) * (radius + 1.0);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dy = -reach; dy <= reach; dy++) {
				for (int dz = -reach; dz <= reach; dz++) {
					double d = dx * dx + dy * dy + dz * dz;
					if (d >= inner && d < outer) {
						shell.add(origin.offset(dx, dy, dz));
					}
				}
			}
		}
		// The floor is black as well, so from the inside there is no visible edge: black ground, black walls, nothing
		// to judge distance by. Every column out to the wall gets its top solid block replaced (following hills and
		// drops from one block above the caster down to twelve below), and loose plants lying on it are cleared.
		List<BlockPos> plants = new ArrayList<>();
		int floorReach = (int) Math.ceil(radius + 1);
		for (int dx = -floorReach; dx <= floorReach; dx++) {
			for (int dz = -floorReach; dz <= floorReach; dz++) {
				if (dx * dx + dz * dz >= outer) {
					continue;
				}
				for (int k = 1; k >= -12; k--) { // from just above the caster down to the first solid block
					if (dx * dx + k * k + dz * dz >= outer) {
						continue; // outside the sphere
					}
					BlockPos pos = origin.offset(dx, k, dz);
					BlockState state = level.getBlockState(pos);
					if (!state.getCollisionShape(level, pos).isEmpty()) {
						shell.add(pos);
						BlockPos above = pos.above();
						BlockState aboveState = level.getBlockState(above);
						if (!aboveState.isAir() && aboveState.getCollisionShape(level, above).isEmpty()
								&& aboveState.getFluidState().isEmpty() && aboveState.getDestroySpeed(level, above) == 0) {
							plants.add(above);
						}
						break;
					}
				}
			}
		}
		shell.sort((a, b) -> Long.compare(a.getY(), b.getY()));

		int batches = Math.max(1, buildTicks);
		int perBatch = (int) Math.ceil(shell.size() / (double) batches);
		for (int b = 0; b < batches; b++) {
			final int from = b * perBatch;
			final int to = Math.min(shell.size(), from + perBatch);
			final boolean first = b == 0;
			Scheduler.later(b, () -> {
				if (domain.restored) {
					return;
				}
				if (first) {
					for (BlockPos plant : plants) {
						domain.clearPlant(plant);
					}
				}
				for (int i = from; i < to; i++) {
					domain.place(shell.get(i));
				}
			});
		}
		return domain;
	}

	private void place(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getDestroySpeed(level, pos) < 0 || Combat.blastResistant(state) || level.getBlockEntity(pos) != null) {
			return;
		}
		BlockState shell = SHELL_BLOCK.defaultBlockState();
		if (state == shell) {
			return;
		}
		original.put(pos.immutable(), state);
		placed.put(pos.immutable(), shell);
		level.setBlock(pos, shell, Block.UPDATE_CLIENTS);
	}

	/** Removes grass, flowers and the like so nothing sticks up out of the black floor; restored with everything else. */
	private void clearPlant(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || level.getBlockEntity(pos) != null) {
			return;
		}
		BlockState air = Blocks.AIR.defaultBlockState();
		original.put(pos.immutable(), state);
		placed.put(pos.immutable(), air);
		level.setBlock(pos, air, Block.UPDATE_CLIENTS);
	}

	/** Puts every block back, from the top down, over {@code ticks}. */
	void restore(int ticks) {
		if (restored) {
			return;
		}
		restored = true;
		List<BlockPos> positions = new ArrayList<>(original.keySet());
		positions.sort((a, b) -> Long.compare(b.getY(), a.getY()));
		int batches = Math.max(1, ticks);
		int perBatch = (int) Math.ceil(positions.size() / (double) batches);
		for (int b = 0; b < batches; b++) {
			final int from = b * perBatch;
			final int to = Math.min(positions.size(), from + perBatch);
			final boolean last = b == batches - 1;
			Scheduler.later(b, () -> {
				for (int i = from; i < to; i++) {
					putBack(positions.get(i));
				}
				if (last) {
					ACTIVE.remove(this);
				}
			});
		}
	}

	private void putBack(BlockPos pos) {
		BlockState expected = placed.get(pos);
		if (expected != null && level.getBlockState(pos) == expected) {
			level.setBlock(pos, original.get(pos), Block.UPDATE_CLIENTS);
		}
	}

	/** True if {@code pos} is currently part of a domain shell (it cannot be broken by players or Purple). */
	static boolean isShell(ServerLevel level, BlockPos pos) {
		for (BlockDomain domain : ACTIVE) {
			if (domain.level == level && domain.placed.containsKey(pos)) {
				return true;
			}
		}
		return false;
	}

	/** Immediately restores every domain (server stopping, world unloading). */
	static void restoreAllNow() {
		for (BlockDomain domain : new ArrayList<>(ACTIVE)) {
			domain.restored = true;
			for (BlockPos pos : domain.original.keySet()) {
				domain.putBack(pos);
			}
		}
		ACTIVE.clear();
	}
}
