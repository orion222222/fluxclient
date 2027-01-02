package net.fluxus.util;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;

/** Key codes of this version and their names. */
public final class Keys {

	public static final int ESCAPE = 256;
	public static final int ENTER = 257;
	public static final int BACKSPACE = 259;
	public static final int DELETE = 261;
	public static final int RIGHT = 262;
	public static final int LEFT = 263;
	public static final int DOWN = 264;
	public static final int UP = 265;
	public static final int LEFT_SHIFT = 340;
	public static final int RIGHT_SHIFT = 344;
	private static final int LAST = 348;

	private Keys() {
	}

	public static boolean isDown(int key) {
		return key > 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
	}

	public static boolean shift() {
		return isDown(LEFT_SHIFT) || isDown(RIGHT_SHIFT);
	}

	public static String name(int key) {
		return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
	}

	/** 0 if there is no such key; spaces don't matter */
	public static int byName(String name) {
		String want = name.replace(" ", "").replace("_", "");
		for (int i = 32; i <= LAST; ++i) {
			if (name(i).replace(" ", "").equalsIgnoreCase(want)) {
				return i;
			}
		}
		return 0;
	}

}
