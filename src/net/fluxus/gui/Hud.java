package net.fluxus.gui;

import java.util.ArrayList;
import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.hacks.RenderHacks.HudMod;
import net.fluxus.module.Mod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * In-game overlay. Every part is a HudElement that can be moved, resized and switched off in the HUD editor.
 */
public final class Hud {

	/** yaw 0 looks south, then clockwise as seen from above */
	private static final String[] FACING = { "S", "W", "N", "E" };

	private static List<HudElement> elements;

	private Hud() {
	}

	/** in drawing order, the last one is on top */
	public static List<HudElement> elements() {
		if (elements == null) {
			HudMod hud = FluxusClient.hud;
			List<HudElement> l = new ArrayList<HudElement>();
			l.add(new Console(hud));
			l.add(new Coordinates(hud));
			l.add(new Stats(hud));
			l.add(new Keystrokes(hud));
			l.add(new Armor(hud));
			l.add(new Supplies(hud));
			l.add(new Effects(hud));
			l.add(new ModuleList(hud));
			l.add(new Watermark(hud));
			l.add(new Target(hud));
			elements = l;
		}
		return elements;
	}

	public static void render(Pen fr, int width, int height) {
		Minecraft mc = Minecraft.getInstance();
		HudMod hud = FluxusClient.hud;
		// the click gui needs the whole screen, the editor draws the elements itself
		if (hud == null || mc.player == null || mc.getDebugOverlay().showDebugScreen() || mc.gui.screen() instanceof ClickGui
				|| mc.gui.screen() instanceof HudEditor) {
			return;
		}
				List<HudElement> all = elements();
		for (int i = 0; i < all.size(); ++i) {
			HudElement e = all.get(i);
			// the console belongs to another module and also works without the overlay
			if (!e.isOn() || !hud.isEnabled() && !(e instanceof Console)
					|| !e.update(fr, width, height, false)) {
				continue;
			}
			avoidGame(e, mc, width, height);
			paint(e, fr);
		}
	}

	static void paint(HudElement e, Pen fr) {
		fr.push(e.left, e.top, (float) e.layout.factor());
		e.draw(fr);
		fr.pop();
	}

	/** some parts of the game's own overlay come and go: make room while they are there */
	private static void avoidGame(HudElement e, Minecraft mc, int width, int height) {
		if (e.layout.anchorX == 2 && e.layout.anchorY == 0) {
			int icons = effectsBottom();
			if (e.top < icons && e.left + e.width > width - 130) {
				e.top = icons;
			}
		}
		if (e.layout.anchorY == 2) {
			if (mc.gui.screen() instanceof ChatScreen && e.top + e.height > height - 15) {
				e.top = height - 18 - e.height;
			} else if (!mc.player.getOffhandItem().isEmpty() && e.top + e.height > height - 24
					&& e.left < width / 2 - 91 && e.left + e.width > width / 2 - 91 - 29) {
				e.top = height - 26 - e.height;
			}
		}
	}

	/** lower edge of the vanilla potion icons in the top right corner */
	private static int effectsBottom() {
		boolean good = false;
		boolean bad = false;
		for (MobEffectInstance effect : Minecraft.getInstance().player.getActiveEffects()) {
			if (!effect.showIcon()) {
				continue; // the game draws no icon for it
			}
			if (effect.getEffect().value().isBeneficial()) {
				good = true;
			} else {
				bad = true;
			}
		}
		return bad ? 54 : (good ? 28 : 0);
	}

	private static String tenth(double v) {
		return Double.toString((double) Math.round(v * 10.0D) / 10.0D);
	}

	// ----------------------------------------------------------------- elements

	private static final class Watermark extends HudElement {
		private final HudMod hud;
		private String info;
		private int nameW;

		Watermark(HudMod hud) {
			super("Watermark", "Logo, version and frames per second", hud.watermarkAt, hud.watermark);
			this.hud = hud;
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			info = FluxusClient.VERSION + (hud.fps.get() ? "  " + mc.getFps() + " fps" : "");
			nameW = fr.getStringWidth(FluxusClient.NAME);
			w = 16 + nameW + 16 + fr.getStringWidth(info);
			h = 14;
			return true;
		}

		@Override
		protected void draw(Pen fr) {
			fr.rect(0, 0, 16, 14, Theme.BLACK);
			fr.logo(1, 0, 14);
			fr.rect(16, 0, w, 14, Theme.HUD_BG);
			fr.rect(16, 0, 16 + nameW + 9, 14, Theme.WHITE);
			fr.drawString(FluxusClient.NAME, 21, 3, Theme.BLACK);
			fr.drawStringWithShadow(info, (float) (16 + nameW + 13), 3.0F, Theme.TEXT_DIM);
		}
	}

	private static final class ModuleList extends HudElement {
		private static final String[][] SAMPLE = { { "CrystalAura", "8.4" }, { "Killaura", "5.0" }, { "AutoTotem", "3" },
				{ "Surround", null }, { "Teams", null } };
		private final List<String> names = new ArrayList<String>();
		private final List<String> suffixes = new ArrayList<String>();
		private final List<Integer> widths = new ArrayList<Integer>();

		ModuleList(HudMod hud) {
			super("Module list", "The modules that are on", hud.moduleListAt, hud.moduleList);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			names.clear();
			suffixes.clear();
			widths.clear();
			List<Mod> all = FluxusClient.modules;
			for (int i = 0; i < all.size(); ++i) {
				Mod m = all.get(i);
				if (m.isEnabled() && !m.hidden) {
					insert(fr, m.name, m.getSuffix());
				}
			}
			if (preview && names.size() < 3) {
				for (int i = 0; i < SAMPLE.length; ++i) {
					if (!names.contains(SAMPLE[i][0])) {
						insert(fr, SAMPLE[i][0], SAMPLE[i][1]);
					}
				}
			}
			if (names.isEmpty()) {
				return false;
			}
			// the list ends where the screen does
			int room = layout.anchorY == 0 ? screenH - 4 - layout.y
					: (layout.anchorY == 2 ? screenH - 4 + layout.y : screenH - 8);
			int fit = Math.max(1, (int) ((double) room / layout.factor()) / 11);
			while (names.size() > fit) {
				int last = names.size() - 1;
				names.remove(last);
				suffixes.remove(last);
				widths.remove(last);
			}
			w = widths.get(0) + 12;
			h = names.size() * 11;
			return true;
		}

		/** widest first */
		private void insert(Pen fr, String name, String suffix) {
			int width = fr.getStringWidth(name) + (suffix == null ? 0 : 4 + fr.getStringWidth(suffix));
			int at = 0;
			while (at < widths.size() && widths.get(at) >= width) {
				++at;
			}
			names.add(at, name);
			suffixes.add(at, suffix);
			widths.add(at, width);
		}

		@Override
		protected void draw(Pen fr) {
			int n = names.size();
			for (int i = 0; i < n; ++i) {
				// at the bottom of the screen the widest row is the lowest one
				int y = (layout.anchorY == 2 ? n - 1 - i : i) * 11;
				int row = widths.get(i) + 12;
				int x = layout.anchorX == 0 ? 0 : (layout.anchorX == 1 ? (w - row) / 2 : w - row);
				fr.rect(x, y, x + row, y + 11, Theme.HUD_BG);
				if (layout.anchorX == 0) {
					fr.rect(x, y, x + 2, y + 11, Theme.ACCENT);
				} else if (layout.anchorX == 2) {
					fr.rect(x + row - 2, y, x + row, y + 11, Theme.ACCENT);
				}
				int tx = x + (layout.anchorX == 0 ? 7 : (layout.anchorX == 1 ? 6 : 4));
				fr.drawStringWithShadow(names.get(i), (float) tx, (float) (y + 2), Theme.TEXT);
				if (suffixes.get(i) != null) {
					fr.drawStringWithShadow(suffixes.get(i), (float) (tx + fr.getStringWidth(names.get(i)) + 4),
							(float) (y + 2), Theme.TEXT_DIM);
				}
			}
		}
	}

	private static final class Coordinates extends HudElement {
		private String label;
		private String pos;
		private String face;

		Coordinates(HudMod hud) {
			super("Coordinates", "Your position and the direction you look in", hud.coordsAt, hud.coords);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			face = FACING[(int) Math.floor((double) mc.player.getYRot() / 90.0D + 0.5D) & 3];
			label = "XYZ";
			pos = tenth(mc.player.getX()) + "  " + tenth(mc.player.getY()) + "  " + tenth(mc.player.getZ());
			size(fr);
			// in a small window the hotbar starts right next to it
			if (layout.anchorX == 0 && layout.anchorY == 2 && layout.y > -24
					&& layout.x + (int) ((double) w * layout.factor()) > screenW / 2 - 94) {
				label = "";
				pos = (long) Math.floor(mc.player.getX()) + "  " + (long) Math.floor(mc.player.getY()) + "  "
						+ (long) Math.floor(mc.player.getZ());
				size(fr);
			}
			return true;
		}

		private void size(Pen fr) {
			w = (label.isEmpty() ? 0 : fr.getStringWidth(label) + 6) + fr.getStringWidth(pos) + 6
					+ fr.getStringWidth(face) + 10;
			h = 12;
		}

		@Override
		protected void draw(Pen fr) {
			int labelW = label.isEmpty() ? 0 : fr.getStringWidth(label) + 6;
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			fr.rect(0, 0, 2, h, Theme.ACCENT);
			fr.drawStringWithShadow(label, 7.0F, 2.0F, Theme.TEXT_DIM);
			fr.drawStringWithShadow(pos, (float) (7 + labelW), 2.0F, Theme.TEXT);
			fr.drawStringWithShadow(face, (float) (7 + labelW + fr.getStringWidth(pos) + 6), 2.0F, Theme.ACCENT);
		}
	}

	/** dev console: recent module events and errors */
	private static final class Console extends HudElement {
		private final List<String> lines = new ArrayList<String>();

		Console(HudMod hud) {
			super("Console", "Module events and errors", hud.consoleAt, null);
		}

		@Override
		public boolean isOn() {
			return FluxusClient.console.isEnabled();
		}

		@Override
		public void setOn(boolean on) {
			FluxusClient.console.setEnabled(on);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			lines.clear();
			boolean errorsOnly = FluxusClient.console.errorsOnly.get();
			String[] all = FluxusClient.logLines();
			int max = FluxusClient.console.lines.getI();
			for (int i = all.length - 1; i >= 0 && lines.size() < max; --i) {
				if (all[i] != null && (!errorsOnly || all[i].indexOf("FAIL") >= 0)) {
					lines.add(0, all[i]);
				}
			}
			if (preview && lines.isEmpty()) {
				lines.add("[1.0] Killaura enabled");
				lines.add("[2.5] Console enabled");
			}
			if (lines.isEmpty()) {
				return false;
			}
			w = 0;
			for (int i = 0; i < lines.size(); ++i) {
				w = Math.max(w, fr.getStringWidth(lines.get(i)) + 8);
			}
			h = lines.size() * 10 + 2;
			return true;
		}

		@Override
		protected void draw(Pen fr) {
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			fr.rect(0, 0, 1, h, Theme.WHITE);
			for (int i = 0; i < lines.size(); ++i) {
				String line = lines.get(i);
				fr.drawString(line, 4, 2 + i * 10, line.indexOf("FAIL") >= 0 ? Theme.WHITE : Theme.TEXT_DIM);
			}
		}
	}

	private static final class Stats extends HudElement {
		private String text;

		Stats(HudMod hud) {
			super("Stats", "Ping, clicks per second and speed in blocks per second", hud.statsAt, hud.stats);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			PlayerInfo me = mc.getConnection() == null ? null
					: mc.getConnection().getPlayerInfo(mc.player.getUUID());
			double dx = mc.player.getX() - mc.player.xo;
			double dz = mc.player.getZ() - mc.player.zo;
			double speed = Math.sqrt(dx * dx + dz * dz) * 20.0D * (double) FluxusClient.timerSpeed();
			text = (me == null ? 0 : Math.max(0, me.getLatency())) + " ms   " + FluxusClient.clicksPerSecond()
					+ " cps   " + tenth(speed) + " b/s";
			w = fr.getStringWidth(text) + 11;
			h = 12;
			return true;
		}

		@Override
		protected void draw(Pen fr) {
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			fr.rect(0, 0, 2, h, Theme.ACCENT);
			fr.drawStringWithShadow(text, 7.0F, 2.0F, Theme.TEXT);
		}
	}

	private static final class Keystrokes extends HudElement {
		private static final int KEY = 18;

		Keystrokes(HudMod hud) {
			super("Keystrokes", "The movement keys and mouse buttons you hold", hud.keysAt, hud.keys);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			w = KEY * 3 + 4;
			h = KEY * 3 + 4 + 12;
			return true;
		}

		@Override
		protected void draw(Pen fr) {
			int step = KEY + 2;
			key(fr, mc.options.keyUp, null, step, 0, KEY, KEY);
			key(fr, mc.options.keyLeft, null, 0, step, KEY, KEY);
			key(fr, mc.options.keyDown, null, step, step, KEY, KEY);
			key(fr, mc.options.keyRight, null, step * 2, step, KEY, KEY);
			key(fr, mc.options.keyAttack, "LMB", 0, step * 2, KEY + 10, KEY - 4);
			key(fr, mc.options.keyUse, "RMB", KEY + 12, step * 2, KEY + 10, KEY - 4);
			key(fr, mc.options.keyJump, "", 0, step * 2 + KEY - 2, w, 12);
		}

		private void key(Pen fr, KeyMapping k, String label, int x, int y, int kw, int kh) {
			boolean down = k.isDown();
			fr.rect(x, y, x + kw, y + kh, down ? Theme.WHITE : Theme.HUD_BG);
			int color = down ? Theme.BLACK : Theme.WHITE;
			if (label == null) {
				label = k.getTranslatedKeyMessage().getString();
				if (label == null || label.length() > 3) {
					label = "?";
				}
			}
			if (label.isEmpty()) {
				fr.rect(x + kw / 2 - 9, y + kh / 2, x + kw / 2 + 9, y + kh / 2 + 1, color);
			} else {
				fr.drawString(label, x + (kw - fr.getStringWidth(label) + 1) / 2, y + (kh - 7) / 2, color);
			}
		}
	}

	private static final class Armor extends HudElement {
		private final ItemStack[] sample = new ItemStack[4];
		private final List<ItemStack> worn = new ArrayList<ItemStack>();

		Armor(HudMod hud) {
			super("Armor", "What you wear and how much durability is left", hud.armorAt, hud.armor);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			worn.clear();
			EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
			for (int i = 0; i < slots.length; ++i) {
				ItemStack s = mc.player.getItemBySlot(slots[i]);
				if (!s.isEmpty()) {
					worn.add(s);
				}
			}
			if (worn.isEmpty()) {
				if (!preview) {
					return false;
				}
				if (sample[0] == null) {
					sample[0] = new ItemStack(Items.DIAMOND_HELMET);
					sample[1] = new ItemStack(Items.DIAMOND_CHESTPLATE);
					sample[2] = new ItemStack(Items.DIAMOND_LEGGINGS);
					sample[3] = new ItemStack(Items.DIAMOND_BOOTS);
				}
				for (int i = 0; i < 4; ++i) {
					worn.add(sample[i]);
				}
			}
			w = worn.size() * 24;
			h = 27;
			return true;
		}

		@Override
		protected void draw(Pen fr) {
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			for (int i = 0; i < worn.size(); ++i) {
				fr.item(worn.get(i), i * 24 + 4, 1);
			}
			for (int i = 0; i < worn.size(); ++i) {
				ItemStack s = worn.get(i);
				if (!s.isDamageableItem()) {
					continue;
				}
				int left = 100 - 100 * s.getDamageValue() / Math.max(1, s.getMaxDamage());
				String t = Integer.toString(left);
				// white with a black text is the alarm of a black and white display
				int x = i * 24 + (24 - fr.getStringWidth(t) + 1) / 2;
				if (left <= 20) {
					fr.rect(i * 24 + 2, 17, i * 24 + 22, 26, Theme.WHITE);
				}
				fr.drawString(t, x, 18, left <= 20 ? Theme.BLACK : Theme.TEXT);
			}
		}
	}

	private static final class Supplies extends HudElement {
		private final List<ItemStack> icons = new ArrayList<ItemStack>();
		private final List<String> counts = new ArrayList<String>();
		private ItemStack[] kinds;

		Supplies(HudMod hud) {
			super("Supplies", "Totems, golden apples, crystals and experience bottles you carry", hud.suppliesAt,
					hud.supplies);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			if (kinds == null) {
				kinds = new ItemStack[] { new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.GOLDEN_APPLE),
						new ItemStack(Items.END_CRYSTAL), new ItemStack(Items.EXPERIENCE_BOTTLE) };
			}
			icons.clear();
			counts.clear();
			for (int i = 0; i < kinds.length; ++i) {
				int n = count(kinds[i].getItem());
				if (n > 0 || preview) {
					icons.add(kinds[i]);
					counts.add(Integer.toString(n));
				}
			}
			w = icons.size() * 24;
			h = 27;
			return !icons.isEmpty();
		}

		private int count(Item item) {
			int n = 0;
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); ++i) {
				ItemStack s = inv.getItem(i);
				if (s.is(item)) {
					n += s.getCount();
				}
			}
			return n;
		}

		@Override
		protected void draw(Pen fr) {
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			for (int i = 0; i < icons.size(); ++i) {
				fr.item(icons.get(i), i * 24 + 4, 1);
			}
			for (int i = 0; i < icons.size(); ++i) {
				fr.drawString(counts.get(i), i * 24 + (24 - fr.getStringWidth(counts.get(i)) + 1) / 2, 18, Theme.TEXT);
			}
		}
	}

	private static final class Effects extends HudElement {
		private final List<String> names = new ArrayList<String>();
		private final List<String> times = new ArrayList<String>();

		Effects(HudMod hud) {
			super("Effects", "Potion effects with the time left", hud.effectsAt, hud.effects);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			names.clear();
			times.clear();
			for (MobEffectInstance p : mc.player.getActiveEffects()) {
				add(p);
			}
			if (preview && names.isEmpty()) {
				add(new MobEffectInstance(MobEffects.STRENGTH, 1800, 1));
				add(new MobEffectInstance(MobEffects.SPEED, 3600, 0));
			}
			w = 0;
			for (int i = 0; i < names.size(); ++i) {
				w = Math.max(w, fr.getStringWidth(names.get(i)) + 8 + fr.getStringWidth(times.get(i)) + 9);
			}
			h = names.size() * 11;
			return !names.isEmpty();
		}

		private void add(MobEffectInstance p) {
			names.add(p.getEffect().value().getDisplayName().getString() + (p.getAmplifier() > 0 ? " " + (p.getAmplifier() + 1) : ""));
			times.add(MobEffectUtil.formatDuration(p, 1.0F, 20.0F).getString());
		}

		@Override
		protected void draw(Pen fr) {
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			for (int i = 0; i < names.size(); ++i) {
				fr.drawStringWithShadow(names.get(i), 4.0F, (float) (i * 11 + 2), Theme.TEXT);
				fr.drawStringWithShadow(times.get(i), (float) (w - 5 - fr.getStringWidth(times.get(i))),
						(float) (i * 11 + 2), Theme.TEXT_DIM);
			}
		}
	}

	private static final class Target extends HudElement {
		private LivingEntity e;
		private String info;

		Target(HudMod hud) {
			super("Target", "Name, health and distance of Killaura's target", hud.targetAt, FluxusClient.killaura.targetHud);
		}

		@Override
		protected boolean measure(Pen fr, int screenW, int screenH, boolean preview) {
			e = FluxusClient.killaura.shownTarget();
			if (e == null) {
				if (!preview) {
					return false;
				}
				e = mc.player;
			}
			info = (int) Math.ceil((double) Math.max(0.0F, e.getHealth())) + " / "
					+ (int) Math.ceil((double) e.getMaxHealth()) + "   "
					+ tenth(e == mc.player ? 3.0D : (double) mc.player.distanceTo(e))
					+ " m";
			w = Math.max(110, Math.max(fr.getStringWidth(e.getName().getString()), fr.getStringWidth(info)) + 14);
			h = 34;
			return true;
		}

		@Override
		protected void draw(Pen fr) {
			float frac = Math.max(0.0F, Math.min(1.0F, e.getHealth() / e.getMaxHealth()));
			fr.rect(0, 0, w, h, Theme.HUD_BG);
			fr.rect(0, 0, 2, h, Theme.WHITE);
			fr.drawStringWithShadow(e.getName().getString(), 7.0F, 4.0F, Theme.TEXT);
			fr.drawString(info, 7, 15, Theme.TEXT_DIM);
			fr.rect(7, 27, w - 6, 29, Theme.LINE);
			fr.rect(7, 27, 7 + (int) ((float) (w - 13) * frac), 29, Theme.WHITE);
		}
	}

}
