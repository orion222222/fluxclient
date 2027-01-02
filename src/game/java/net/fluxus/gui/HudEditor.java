package net.fluxus.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.setting.LayoutSetting;
import net.lax1dude.eaglercraft.Keyboard;
import net.lax1dude.eaglercraft.Mouse;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;

/** Moves, resizes and switches the parts of the overlay. Everything is stored with the other settings. */
public class HudEditor extends GuiScreen {

	private static final int SNAP = 5;
	private static final int MARGIN = 4;
	private static final int BUTTON_W = 62;
	private static final int BUTTON_H = 14;
	private static final String[] HELP = { "Drag to move, right click for on and off, scroll to resize",
			"Arrow keys move by 1, with Shift by 10. Hold Shift while dragging to place freely" };

	private final GuiScreen parent;
	private HudElement selected;
	private boolean dragging;
	private int grabX;
	private int grabY;
	/** lines shown while something is snapped to them, -1 for none */
	private int guideX = -1;
	private int guideY = -1;
	private boolean changed;
	private boolean sureReset;

	public HudEditor(GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
		save();
	}

	private void save() {
		if (changed) {
			changed = false;
			FluxusClient.saveConfig();
		}
	}

	private static boolean shift() {
		return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void drawScreen(int mx, int my, float partialTicks) {
		FontRenderer fr = this.fontRendererObj;
		drawRect(0, 0, this.width, this.height, 0x60000000);
		if (dragging) {
			// the thirds decide which edge an element sticks to when the window changes
			for (int i = 1; i < 3; ++i) {
				drawRect(this.width * i / 3, 0, this.width * i / 3 + 1, this.height, 0x28FFFFFF);
				drawRect(0, this.height * i / 3, this.width, this.height * i / 3 + 1, 0x28FFFFFF);
			}
		}
		drawBar(fr);

		List<HudElement> all = Hud.elements();
		HudElement over = dragging ? selected : elementAt(mx, my);
		for (int i = 0; i < all.size(); ++i) {
			HudElement e = all.get(i);
			e.update(fr, this.width, this.height, true);
			Hud.paint(e, fr);
			boolean on = e.isOn();
			if (!on) {
				drawRect(e.left, e.top, e.left + e.width, e.top + e.height, 0xB0000000);
			}
			frame(e, e == selected || e == over ? Theme.WHITE : (on ? 0xFF8C8C8C : 0xFF3A3A3A));
		}
		if (!dragging) {
			// on top, or an element dropped here would hide them
			button(fr, this.width / 2 - BUTTON_W - 2, sureReset ? "Sure?" : "Reset all", mx, my);
			button(fr, this.width / 2 + 2, "Done", mx, my);
		}
		if (guideX >= 0) {
			drawRect(guideX, 0, guideX + 1, this.height, 0xC0FFFFFF);
		}
		if (guideY >= 0) {
			drawRect(0, guideY, this.width, guideY + 1, 0xC0FFFFFF);
		}
		if (over != null) {
			label(fr, over);
		}
	}

	private static void frame(HudElement e, int color) {
		int x1 = e.left - 1;
		int y1 = e.top - 1;
		int x2 = e.left + e.width + 1;
		int y2 = e.top + e.height + 1;
		drawRect(x1, y1, x2, y1 + 1, color);
		drawRect(x1, y2 - 1, x2, y2, color);
		drawRect(x1, y1, x1 + 1, y2, color);
		drawRect(x2 - 1, y1, x2, y2, color);
	}

	private void label(FontRenderer fr, HudElement e) {
		String a = e.name + (e.isOn() ? "" : " (off)") + "  " + e.layout.scale + "%";
		int w = fr.getStringWidth(a);
		if (!dragging) {
			w = Math.max(w, fr.getStringWidth(e.description));
		}
		int h = dragging ? 12 : 22;
		int x = Math.max(2, Math.min(this.width - w - 8, e.left));
		int y = e.top - h - 3;
		if (y < 2) {
			y = Math.min(this.height - h - 2, e.top + e.height + 3);
		}
		drawRect(x - 1, y - 1, x + w + 7, y + h + 1, Theme.WHITE);
		drawRect(x, y, x + w + 6, y + h, Theme.BLACK);
		fr.drawString(a, x + 3, y + 2, Theme.WHITE);
		if (!dragging) {
			fr.drawString(e.description, x + 3, y + 12, Theme.TEXT_DIM);
		}
	}

	private int barY() {
		return this.height * 2 / 3 + 4;
	}

	private void drawBar(FontRenderer fr) {
		List<String> lines = new ArrayList<String>();
		int w = BUTTON_W * 2 + 4;
		for (int i = 0; i < HELP.length; ++i) {
			lines.addAll(fr.listFormattedStringToWidth(HELP[i], this.width - 24));
		}
		for (int i = 0; i < lines.size(); ++i) {
			w = Math.max(w, fr.getStringWidth(lines.get(i)));
		}
		int y = barY() - lines.size() * 11;
		int x = (this.width - w) / 2 - 5;
		drawRect(x - 1, y - 5, x + w + 11, barY() + BUTTON_H + 7, Theme.LINE);
		drawRect(x, y - 4, x + w + 10, barY() + BUTTON_H + 6, 0xE0000000);
		for (int i = 0; i < lines.size(); ++i) {
			fr.drawString(lines.get(i), (this.width - fr.getStringWidth(lines.get(i))) / 2, y + i * 11, Theme.TEXT_DIM);
		}
	}

	private void button(FontRenderer fr, int x, String text, int mx, int my) {
		int y = barY() + 2;
		boolean over = overButton(x, mx, my) && !dragging;
		drawRect(x, y, x + BUTTON_W, y + BUTTON_H, Theme.TEXT_DIM);
		drawRect(x + 1, y + 1, x + BUTTON_W - 1, y + BUTTON_H - 1, over ? Theme.WHITE : Theme.BLACK);
		fr.drawString(text, x + (BUTTON_W - fr.getStringWidth(text)) / 2, y + 3, over ? Theme.BLACK : Theme.WHITE);
	}

	private boolean overButton(int x, int mx, int my) {
		int y = barY() + 2;
		return mx >= x && mx < x + BUTTON_W && my >= y && my < y + BUTTON_H;
	}

	// -------------------------------------------------------------------- input

	/** the smallest element under the mouse, so that a big one can't hide another */
	private HudElement elementAt(int mx, int my) {
		HudElement best = null;
		List<HudElement> all = Hud.elements();
		for (int i = 0; i < all.size(); ++i) {
			HudElement e = all.get(i);
			if (e.contains(mx, my) && (best == null || e.width * e.height <= best.width * best.height)) {
				best = e;
			}
		}
		return best;
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws IOException {
		boolean reset = overButton(this.width / 2 - BUTTON_W - 2, mx, my);
		if (button == 0 && reset && sureReset) {
			List<HudElement> all = Hud.elements();
			for (int i = 0; i < all.size(); ++i) {
				all.get(i).layout.reset();
			}
			changed = true;
			sureReset = false;
			selected = null;
			save();
			return;
		}
		sureReset = button == 0 && reset;
		if (reset) {
			return;
		}
		if (button == 0 && overButton(this.width / 2 + 2, mx, my)) {
			close();
			return;
		}
		HudElement e = elementAt(mx, my);
		if (button == 1) {
			if (e != null) {
				e.setOn(!e.isOn());
				selected = e;
				changed = true;
				save();
			}
		} else if (button == 0) {
			selected = e;
			if (e != null) {
				dragging = true;
				grabX = mx - e.left;
				grabY = my - e.top;
			}
		}
	}

	@Override
	protected void mouseClickMove(int mx, int my, int button, long time) {
		if (!dragging || selected == null) {
			return;
		}
		int x = mx - grabX;
		int y = my - grabY;
		guideX = guideY = -1;
		if (x == selected.left && y == selected.top) {
			return;
		}
		if (!shift()) {
			x = snap(x, selected.width, this.width, true);
			y = snap(y, selected.height, this.height, false);
		}
		move(selected, x, y);
	}

	private void move(HudElement e, int x, int y) {
		e.layout.moveTo(x, y, e.width, e.height, this.width, this.height);
		e.place(this.width, this.height);
		changed = true;
	}

	/** nearest useful position: screen edges, the middle and the edges of the other elements */
	private int snap(int pos, int size, int screen, boolean horizontal) {
		int[] best = { SNAP + 1, pos, -1 };
		near(best, pos, MARGIN, MARGIN);
		near(best, pos, 0, 0);
		near(best, pos, screen - size - MARGIN, screen - MARGIN);
		near(best, pos, screen - size, screen - 1);
		near(best, pos, (screen - size) / 2, screen / 2);
		List<HudElement> all = Hud.elements();
		for (int i = 0; i < all.size(); ++i) {
			HudElement o = all.get(i);
			if (o == selected || !o.isOn()) {
				continue;
			}
			int a = horizontal ? o.left : o.top;
			int b = a + (horizontal ? o.width : o.height);
			near(best, pos, a, a); // same start
			near(best, pos, b - size, b); // same end
			near(best, pos, b + 2, b); // right behind it
			near(best, pos, a - 2 - size, a); // right before it
		}
		if (horizontal) {
			guideX = best[2];
		} else {
			guideY = best[2];
		}
		return best[1];
	}

	private static void near(int[] best, int pos, int candidate, int guide) {
		int d = Math.abs(pos - candidate);
		if (d < best[0]) {
			best[0] = d;
			best[1] = candidate;
			best[2] = Math.max(0, guide);
		}
	}

	@Override
	protected void mouseReleased(int mx, int my, int state) {
		dragging = false;
		guideX = guideY = -1;
		save();
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && this.mc.displayWidth > 0) {
			int mx = Mouse.getEventX() * this.width / this.mc.displayWidth;
			int my = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
			HudElement e = dragging ? selected : elementAt(mx, my);
			if (e != null) {
				selected = e;
				resize(e, wheel > 0 ? 10 : -10);
			}
		}
	}

	private void resize(HudElement e, int by) {
		LayoutSetting l = e.layout;
		l.setScale(l.scale + by);
		e.place(this.width, this.height);
		changed = true;
	}

	@Override
	protected void keyTyped(char c, int key) throws IOException {
		if (key == Keyboard.KEY_ESCAPE) {
			close();
			return;
		}
		if (selected == null) {
			return;
		}
		int step = shift() ? 10 : 1;
		int dx = key == Keyboard.KEY_LEFT ? -step : (key == Keyboard.KEY_RIGHT ? step : 0);
		int dy = key == Keyboard.KEY_UP ? -step : (key == Keyboard.KEY_DOWN ? step : 0);
		if (dx != 0 || dy != 0) {
			move(selected, selected.left + dx, selected.top + dy);
		} else if (c == '+' || c == '=') {
			resize(selected, 10);
		} else if (c == '-') {
			resize(selected, -10);
		}
	}

	private void close() {
		this.mc.displayGuiScreen(parent);
	}

}
