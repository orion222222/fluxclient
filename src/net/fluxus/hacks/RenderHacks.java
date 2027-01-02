package net.fluxus.hacks;

import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.LayoutSetting;

public final class RenderHacks {

	private RenderHacks() {
	}

	public static final class Fullbright extends Mod {
		public Fullbright() {
			super("Fullbright", "Lets you see in the dark", Category.RENDER);
		}

		public boolean gamma() {
			return isEnabled();
		}
	}

	/** Switches for the on-screen display. The drawing itself lives in gui/Hud. */
	public static final class HudMod extends Mod {
		public final BoolSetting watermark = add(new BoolSetting("Watermark", true));
		public final BoolSetting fps = add(new BoolSetting("FPS", true));
		public final BoolSetting moduleList = add(new BoolSetting("Module list", true));
		public final BoolSetting coords = add(new BoolSetting("Coordinates", true));
		public final BoolSetting stats = add(new BoolSetting("Stats", false)
				.describe("Ping, clicks per second and speed."));
		public final BoolSetting keys = add(new BoolSetting("Keystrokes", false));
		public final BoolSetting armor = add(new BoolSetting("Armor", false)
				.describe("Your armor with the durability left in percent."));
		public final BoolSetting supplies = add(new BoolSetting("Supplies", false)
				.describe("How many totems, golden apples, crystals and experience bottles you carry."));
		public final BoolSetting effects = add(new BoolSetting("Effects", false)
				.describe("Potion effects with the time left."));
		// places: 0 left or top, 1 middle, 2 right or bottom, then the offset from there
		public final LayoutSetting watermarkAt = add(new LayoutSetting("Watermark", 0, 0, 4, 4));
		public final LayoutSetting moduleListAt = add(new LayoutSetting("Module list", 2, 0, 0, 4));
		public final LayoutSetting coordsAt = add(new LayoutSetting("Coordinates", 0, 2, 4, -4));
		public final LayoutSetting targetAt = add(new LayoutSetting("Target", 1, 1, 83, -1));
		public final LayoutSetting consoleAt = add(new LayoutSetting("Console", 0, 0, 2, 22));
		public final LayoutSetting statsAt = add(new LayoutSetting("Stats", 0, 2, 4, -18));
		public final LayoutSetting keysAt = add(new LayoutSetting("Keystrokes", 2, 1, -4, 0));
		public final LayoutSetting armorAt = add(new LayoutSetting("Armor", 2, 2, -4, -4));
		public final LayoutSetting suppliesAt = add(new LayoutSetting("Supplies", 2, 2, -4, -33));
		public final LayoutSetting effectsAt = add(new LayoutSetting("Effects", 2, 2, -4, -62));

		public HudMod() {
			super("HUD", "The overlay. Use Edit HUD at the bottom to move and resize its parts", Category.RENDER);
			hidden = true;
			setEnabled(true);
		}
	}

}
