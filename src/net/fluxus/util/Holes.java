package net.fluxus.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;

/** One block wide holes walled and floored with obsidian or bedrock. */
public final class Holes {

	public static final int NONE = 0;
	public static final int BEDROCK = 1;
	public static final int OBSIDIAN = 2;

	private Holes() {
	}

	/** what kind of hole starts at pos; OBSIDIAN also stands for mixed walls */
	public static int kind(BlockPos pos) {
		Minecraft mc = Minecraft.getInstance();
		// the floor is checked first because it rules out nearly every position
		int floor = wall(mc, pos.below());
		if (floor == NONE || !mc.level.isEmptyBlock(pos) || !mc.level.isEmptyBlock(pos.above())
				|| !mc.level.isEmptyBlock(pos.above(2))) {
			return NONE;
		}
		int n = wall(mc, pos.north());
		int e = wall(mc, pos.east());
		int s = wall(mc, pos.south());
		int w = wall(mc, pos.west());
		if (n == NONE || e == NONE || s == NONE || w == NONE) {
			return NONE;
		}
		return floor + n + e + s + w == 5 * BEDROCK ? BEDROCK : OBSIDIAN;
	}

	private static int wall(Minecraft mc, BlockPos pos) {
		Block b = mc.level.getBlockState(pos).getBlock();
		return b == Blocks.BEDROCK ? BEDROCK : (b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN ? OBSIDIAN : NONE);
	}

	public static List<BlockPos> around(BlockPos center, int range, int down, int up) {
		List<BlockPos> out = new ArrayList<BlockPos>();
		for (int y = -down; y <= up; ++y) {
			for (int x = -range; x <= range; ++x) {
				for (int z = -range; z <= range; ++z) {
					BlockPos pos = center.offset(x, y, z);
					if (kind(pos) != NONE) {
						out.add(pos);
					}
				}
			}
		}
		return out;
	}

}
