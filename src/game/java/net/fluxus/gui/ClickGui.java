package net.fluxus.gui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.LayoutSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.setting.Setting;
import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.Keyboard;
import net.lax1dude.eaglercraft.Mouse;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;

/**
 * One column per category. Left click switches a module, right click unfolds its settings below it. A filled row is
 * switched on. Columns can be dragged by their title, a right click on the title folds them.
 */
public class ClickGui extends GuiScreen {

	private static final int HEAD_H = 14;
	private static final int MOD_H = 13;
	private static final int SET_H = 12;
	private static final int NUM_H = 17;
	private static final int BAR_H = 14;
	private static final int GAP = 4;
	private static final int BAR_W = 236;

	private static final String LAYOUT_KEY = "fluxusxp_gui_v1";
	private static final Category[] CATS = Category.values();

	/**
	 * Set by FluxusClient.onKey when Right Shift opens the gui: that very key press event is
	 * still delivered to the new screen and must not close it again.
	 */
	public static boolean swallowOpenKey;

	/** one line of a column */
	private static final class Row {
		static final int MODULE = 0;
		static final int SETTING = 1;
		static final int KEYBIND = 2;
		static final int RESET = 3;
		final int type;
		final Mod mod;
		final Setting setting;
		final int height;

		Row(int type, Mod mod, Setting setting) {
			this.type = type;
			this.mod = mod;
			this.setting = setting;
			this.height = type == MODULE ? MOD_H : (setting instanceof NumSetting ? NUM_H : SET_H);
		}
	}

	// kept while the game runs, the first three are stored as well
	private static final boolean[] moved = new boolean[CATS.length];
	private static final int[] posX = new int[CATS.length];
	private static final int[] posY = new int[CATS.length];
	private static final boolean[] folded = new boolean[CATS.length];
	private static final int[] scroll = new int[CATS.length];
	/** drawing order, the last column is on top */
	private static final int[] order = new int[CATS.length];
	private static final List<Mod> open = new ArrayList<Mod>();
	private static boolean loaded;

	private int colW;
	private String search = "";
	private boolean typing;
	private Mod bindTarget;
	private int dragging = -1;
	private int dragX;
	private int dragY;
	private NumSetting slider;
	private Mod sliderOwner;
	private int sliderCol;
	private boolean changed;
	private boolean layoutChanged;
	private String tip;

	public ClickGui() {
		if (!loaded) {
			loaded = true;
			for (int i = 0; i < order.length; ++i) {
				order[i] = i;
			}
			loadLayout();
		}
	}

	public boolean isTyping() {
		return typing || bindTarget != null;
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void onGuiClosed() {
		save();
	}

	private void save() {
		if (changed) {
			changed = false;
			FluxusClient.saveConfig();
		}
		if (layoutChanged) {
			layoutChanged = false;
			saveLayout();
		}
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		// the opening press has been delivered by now, a later one closes the gui
		swallowOpenKey = false;
	}

	// ------------------------------------------------------------------- layout

	private static void saveLayout() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < CATS.length; ++i) {
			sb.append(moved[i] ? 1 : 0).append(',').append(posX[i]).append(',').append(posY[i]).append(',')
					.append(folded[i] ? 1 : 0).append(';');
		}
		try {
			EagRuntime.setStorage(LAYOUT_KEY, sb.toString().getBytes(StandardCharsets.UTF_8));
		} catch (Throwable t) {
			FluxusClient.log("menu layout save FAILED: " + t);
		}
	}

	private static void loadLayout() {
		try {
			byte[] d = EagRuntime.getStorage(LAYOUT_KEY);
			if (d == null || d.length == 0) {
				return;
			}
			String[] cols = new String(d, StandardCharsets.UTF_8).split(";");
			for (int i = 0; i < cols.length && i < CATS.length; ++i) {
				String[] v = cols[i].split(",");
				if (v.length == 4) {
					posX[i] = Integer.parseInt(v[1]);
					posY[i] = Integer.parseInt(v[2]);
					moved[i] = "1".equals(v[0]);
					folded[i] = "1".equals(v[3]);
				}
			}
		} catch (Throwable t) {
			FluxusClient.log("menu layout load FAILED: " + t);
		}
	}

	private void layout() {
		int n = CATS.length;
		colW = Math.max(56, Math.min(104, (this.width - GAP * (n + 1)) / n));
		for (int i = 0; i < n; ++i) {
			if (!moved[i]) {
				posX[i] = (this.width - n * (colW + GAP) + GAP) / 2 + i * (colW + GAP);
				posY[i] = GAP;
			}
		}
	}

	/** on-screen position; a small window does not change the stored one */
	private int colX(int c) {
		return clamp(posX[c], 0, Math.max(0, this.width - colW));
	}

	private int colY(int c) {
		return clamp(posY[c], 0, Math.max(0, this.height - BAR_H - HEAD_H - 4));
	}

	private boolean matches(Mod m) {
		return search.isEmpty() || m.name.toLowerCase().contains(search.toLowerCase());
	}

	private List<Row> rows(int c) {
		List<Row> out = new ArrayList<Row>();
		if (folded[c] && search.isEmpty()) {
			return out;
		}
		List<Mod> all = FluxusClient.modules;
		for (int i = 0; i < all.size(); ++i) {
			Mod m = all.get(i);
			if (m.category != CATS[c] || !matches(m)) {
				continue;
			}
			out.add(new Row(Row.MODULE, m, null));
			if (open.contains(m)) {
				out.add(new Row(Row.KEYBIND, m, null));
				for (int j = 0; j < m.settings.size(); ++j) {
					// places are easier to drag than to type, see HudEditor
					if (!(m.settings.get(j) instanceof LayoutSetting)) {
						out.add(new Row(Row.SETTING, m, m.settings.get(j)));
					}
				}
				out.add(new Row(Row.RESET, m, null));
			}
		}
		return out;
	}

	private int room(int c) {
		return this.height - BAR_H - 6 - colY(c) - HEAD_H;
	}

	/** first row that may be at the top so that the last one is still visible */
	private int maxScroll(List<Row> rows, int room) {
		int i = rows.size();
		while (i > 0 && room >= rows.get(i - 1).height) {
			--i;
			room -= rows.get(i).height;
		}
		return i;
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void drawScreen(int mx, int my, float partialTicks) {
		layout();
		tip = null;
		drawRect(0, 0, this.width, this.height, Theme.DIM);
		int over = columnAt(mx, my);
		for (int i = 0; i < order.length; ++i) {
			drawColumn(order[i], mx, my, over == order[i]);
		}
		drawBar(mx, my);
		if (tip != null && dragging < 0 && slider == null) {
			drawTip(mx, my);
		}
	}

	private void drawColumn(int c, int mx, int my, boolean hoverable) {
		FontRenderer fr = this.fontRendererObj;
		List<Row> rows = rows(c);
		if (rows.isEmpty() && !search.isEmpty()) {
			return;
		}
		int x = colX(c);
		int y = colY(c);
		int room = room(c);
		int max = maxScroll(rows, room);
		scroll[c] = clamp(scroll[c], 0, max);
		int total = 0;
		int end = scroll[c];
		while (end < rows.size() && total + rows.get(end).height <= room) {
			total += rows.get(end).height;
			++end;
		}
		drawRect(x - 1, y - 1, x + colW + 1, y + HEAD_H + total + 1, Theme.TEXT_DIM);
		drawRect(x, y, x + colW, y + HEAD_H, Theme.WHITE);
		String title = CATS[c].label;
		fr.drawString(title, x + (colW - fr.getStringWidth(title)) / 2, y + 3, Theme.BLACK);
		if (folded[c]) {
			fr.drawString("+", x + colW - 9, y + 3, Theme.BLACK);
		}
		drawRect(x, y + HEAD_H, x + colW, y + HEAD_H + total, Theme.PANEL);
		int cy = y + HEAD_H;
		for (int i = scroll[c]; i < end; ++i) {
			Row r = rows.get(i);
			drawRow(fr, r, x, cy, hoverable && inside(mx, my, x, cy, colW, r.height));
			cy += r.height;
		}
		if (max > 0) {
			int th = Math.max(8, total * (end - scroll[c]) / rows.size());
			int ty = y + HEAD_H + (total - th) * scroll[c] / max;
			drawRect(x + colW - 2, y + HEAD_H, x + colW, y + HEAD_H + total, Theme.BLACK);
			drawRect(x + colW - 2, ty, x + colW, ty + th, Theme.TEXT_DIM);
		}
	}

	private void drawRow(FontRenderer fr, Row r, int x, int y, boolean hover) {
		int right = x + colW - 2;
		if (r.type == Row.MODULE) {
			boolean on = r.mod.isEnabled();
			drawRect(x, y, right, y + MOD_H - 1,
					on ? (hover ? Theme.WHITE_HOVER : Theme.WHITE) : (hover ? Theme.HOVER : Theme.ROW));
			int color = on ? Theme.BLACK : Theme.WHITE;
			fr.drawString(open.contains(r.mod) ? "-" : "+", x + 3, y + 2, color);
			fr.drawString(fit(r.mod.name, right - x - 13), x + 11, y + 2, color);
			if (hover) {
				tip = r.mod.description;
			}
			return;
		}
		// settings are indented, the line on the left ties them to their module
		int left = x + 4;
		drawRect(x + 1, y, x + 2, y + r.height, Theme.TEXT_DIM);
		if (hover) {
			drawRect(left, y, right, y + r.height - 1, Theme.HOVER);
		}
		if (r.type == Row.KEYBIND) {
			String key = bindTarget == r.mod ? "..."
					: (r.mod.getKey() > 0 ? Keyboard.getKeyName(r.mod.getKey()) : "None");
			pair(fr, "Keybind", key, left + 3, right - 3, y + 2);
			if (hover) {
				tip = "Click, then press a key. Right click clears it.";
			}
			return;
		}
		if (r.type == Row.RESET) {
			fr.drawString(fit("Reset", right - left - 6), left + 3, y + 2, Theme.TEXT_DIM);
			if (hover) {
				tip = "Puts every setting of " + r.mod.name + " and its keybind back to the default.";
			}
			return;
		}
		Setting s = r.setting;
		boolean cut = false;
		if (s instanceof BoolSetting) {
			boolean on = ((BoolSetting) s).get();
			if (on) {
				drawRect(left, y, right, y + SET_H - 1, hover ? Theme.WHITE_HOVER : Theme.WHITE);
			}
			String name = fit(s.name, right - left - 6);
			cut = !name.equals(s.name);
			fr.drawString(name, left + 3, y + 2, on ? Theme.BLACK : Theme.TEXT_DIM);
		} else if (s instanceof ModeSetting) {
			cut = pair(fr, s.name, s.display(), left + 3, right - 10, y + 2);
			for (int i = 0; i < 3; ++i) {
				drawRect(right - 7 + i, y + 4 + i, right - 2 - i, y + 5 + i, Theme.WHITE);
			}
		} else {
			NumSetting n = (NumSetting) s;
			cut = pair(fr, s.name, n.display(), left + 3, right - 3, y + 2);
			int fill = (int) Math.round(n.fraction() * (double) (right - left - 6));
			drawRect(left + 3, y + 12, right - 3, y + 14, Theme.LINE);
			drawRect(left + 3, y + 12, left + 3 + fill, y + 14, Theme.WHITE);
		}
		if (hover) {
			if (!s.description.isEmpty()) {
				tip = cut ? s.name + ": " + s.description : s.description;
			} else if (cut) {
				tip = s.name + ": " + s.display();
			}
		}
	}

	/** name on the left, value on the right; true if one of them had to be shortened */
	private boolean pair(FontRenderer fr, String name, String value, int left, int right, int y) {
		String v = fit(value, (right - left) * 3 / 5);
		int vw = fr.getStringWidth(v);
		String n = fit(name, right - left - vw - 4);
		fr.drawString(n, left, y, Theme.TEXT_DIM);
		fr.drawString(v, right - vw, y, Theme.WHITE);
		return !n.equals(name) || !v.equals(value);
	}

	private String fit(String s, int w) {
		FontRenderer fr = this.fontRendererObj;
		if (fr.getStringWidth(s) <= w) {
			return s;
		}
		return fr.trimStringToWidth(s, Math.max(0, w - fr.getStringWidth(".."))).trim() + "..";
	}

	private int barX() {
		return (this.width - BAR_W) / 2;
	}

	private int barY() {
		return this.height - BAR_H - 2;
	}

	private void drawBar(int mx, int my) {
		FontRenderer fr = this.fontRendererObj;
		int x = barX();
		int y = barY();
		drawRect(x - 1, y - 1, x + BAR_W + 1, y + BAR_H + 1, Theme.TEXT_DIM);
		drawRect(x, y, x + 130, y + BAR_H, Theme.BLACK);
		boolean idle = search.isEmpty() && !typing;
		String text = idle ? "Search" : fr.trimStringToWidth(search, 116, true);
		if (typing && System.currentTimeMillis() / 500L % 2L == 0L) {
			text = text + "_";
		}
		fr.drawString(text, x + 4, y + 3, idle ? Theme.TEXT_DIM : Theme.WHITE);
		boolean over = inside(mx, my, x + 131, y, 49, BAR_H);
		drawRect(x + 131, y, x + 180, y + BAR_H, over ? Theme.WHITE : Theme.BLACK);
		fr.drawString("All off", x + 131 + (49 - fr.getStringWidth("All off")) / 2, y + 3,
				over ? Theme.BLACK : Theme.WHITE);
		over = inside(mx, my, x + 181, y, 55, BAR_H);
		drawRect(x + 181, y, x + BAR_W, y + BAR_H, over ? Theme.WHITE : Theme.BLACK);
		fr.drawString("Edit HUD", x + 181 + (55 - fr.getStringWidth("Edit HUD")) / 2, y + 3,
				over ? Theme.BLACK : Theme.WHITE);
	}

	private void drawTip(int mx, int my) {
		FontRenderer fr = this.fontRendererObj;
		List<String> lines = fr.listFormattedStringToWidth(tip, 150);
		int tw = 0;
		for (int i = 0; i < lines.size(); ++i) {
			tw = Math.max(tw, fr.getStringWidth(lines.get(i)));
		}
		int th = lines.size() * 10;
		int tx = mx + 10 + tw + 4 > this.width ? Math.max(4, mx - tw - 8) : mx + 10;
		int ty = clamp(my + 8, 4, Math.max(4, this.height - th - 4));
		drawRect(tx - 4, ty - 4, tx + tw + 4, ty + th + 2, Theme.WHITE);
		drawRect(tx - 3, ty - 3, tx + tw + 3, ty + th + 1, Theme.BLACK);
		for (int i = 0; i < lines.size(); ++i) {
			fr.drawString(lines.get(i), tx, ty + i * 10, Theme.TEXT);
		}
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// -------------------------------------------------------------------- input

	/** the topmost column under the mouse, or -1 */
	private int columnAt(int mx, int my) {
		if (inside(mx, my, barX() - 1, barY() - 1, BAR_W + 2, BAR_H + 2)) {
			return -1;
		}
		for (int i = order.length - 1; i >= 0; --i) {
			int c = order[i];
			List<Row> rows = rows(c);
			if (rows.isEmpty() && !search.isEmpty()) {
				continue;
			}
			int h = HEAD_H;
			int room = room(c);
			for (int j = clamp(scroll[c], 0, maxScroll(rows, room)); j < rows.size()
					&& h - HEAD_H + rows.get(j).height <= room; ++j) {
				h += rows.get(j).height;
			}
			if (inside(mx, my, colX(c), colY(c), colW, h)) {
				return c;
			}
		}
		return -1;
	}

	private void raise(int c) {
		int i = 0;
		while (order[i] != c) {
			++i;
		}
		for (; i < order.length - 1; ++i) {
			order[i] = order[i + 1];
		}
		order[order.length - 1] = c;
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws IOException {
		if (bindTarget != null) {
			bindTarget = null;
			return;
		}
		typing = false;
		layout();
		if (inside(mx, my, barX(), barY(), BAR_W, BAR_H)) {
			if (mx >= barX() + 181) {
				this.mc.displayGuiScreen(new HudEditor(this));
			} else if (mx >= barX() + 131) {
				FluxusClient.disableAll();
			} else {
				typing = true;
				if (button == 1) {
					search = "";
				}
			}
			return;
		}
		int c = columnAt(mx, my);
		if (c < 0 || button > 1) {
			return;
		}
		raise(c);
		if (my < colY(c) + HEAD_H) {
			if (button == 1) {
				folded[c] = !folded[c];
				layoutChanged = true;
			} else {
				dragging = c;
				dragX = mx - colX(c);
				dragY = my - colY(c);
			}
			return;
		}
		List<Row> rows = rows(c);
		int cy = colY(c) + HEAD_H;
		for (int i = clamp(scroll[c], 0, maxScroll(rows, room(c))); i < rows.size(); ++i) {
			Row r = rows.get(i);
			if (my < cy + r.height) {
				click(r, c, mx, button);
				return;
			}
			cy += r.height;
		}
	}

	private void click(Row r, int c, int mx, int button) {
		if (r.type == Row.MODULE) {
			if (button == 0) {
				r.mod.toggle();
				changed = true;
			} else if (!open.remove(r.mod)) {
				open.add(r.mod);
			}
		} else if (r.type == Row.KEYBIND) {
			if (button == 0) {
				bindTarget = r.mod;
			} else {
				r.mod.setKey(0);
				changed = true;
			}
		} else if (r.type == Row.RESET) {
			if (button == 0) {
				r.mod.resetSettings();
				changed = true;
			}
		} else if (r.setting instanceof NumSetting) {
			slider = (NumSetting) r.setting;
			sliderOwner = r.mod;
			sliderCol = c;
			moveSlider(mx);
		} else {
			if (r.setting instanceof BoolSetting) {
				((BoolSetting) r.setting).toggle();
			} else if (button == 1) {
				((ModeSetting) r.setting).prev();
			} else {
				((ModeSetting) r.setting).next();
			}
			r.mod.onSettingChanged(r.setting);
			changed = true;
		}
	}

	private void moveSlider(int mx) {
		int left = colX(sliderCol) + 7;
		slider.setFraction((double) (mx - left) / (double) (colW - 12));
		sliderOwner.onSettingChanged(slider);
		changed = true;
	}

	@Override
	protected void mouseClickMove(int mx, int my, int button, long time) {
		if (dragging >= 0) {
			int nx = clamp(mx - dragX, 0, Math.max(0, this.width - colW));
			int ny = clamp(my - dragY, 0, Math.max(0, this.height - BAR_H - HEAD_H - 4));
			if (moved[dragging] || nx != posX[dragging] || ny != posY[dragging]) {
				posX[dragging] = nx;
				posY[dragging] = ny;
				moved[dragging] = true;
				layoutChanged = true;
			}
		} else if (slider != null) {
			moveSlider(mx);
		}
	}

	@Override
	protected void mouseReleased(int mx, int my, int state) {
		dragging = -1;
		slider = null;
		sliderOwner = null;
		save();
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && this.mc.displayWidth > 0) {
			int mx = Mouse.getEventX() * this.width / this.mc.displayWidth;
			int my = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
			int c = columnAt(mx, my);
			if (c >= 0) {
				scroll[c] = clamp(scroll[c] + (wheel > 0 ? -2 : 2), 0, maxScroll(rows(c), room(c)));
			}
		}
	}

	@Override
	protected void keyTyped(char c, int keyCode) throws IOException {
		if (bindTarget != null) {
			if (keyCode == Keyboard.KEY_RSHIFT) {
				// reserved for the gui itself, keep waiting for another key
				return;
			}
			if (keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK) {
				bindTarget.setKey(0);
			} else if (keyCode != Keyboard.KEY_ESCAPE) {
				bindTarget.setKey(keyCode);
			}
			bindTarget = null;
			FluxusClient.saveConfig();
			return;
		}
		if (keyCode == Keyboard.KEY_RSHIFT) {
			if (swallowOpenKey) {
				swallowOpenKey = false;
			} else if (!Keyboard.isRepeatEvent()) {
				this.mc.displayGuiScreen(null);
			}
			return;
		}
		if (keyCode == Keyboard.KEY_ESCAPE) {
			if (typing || !search.isEmpty()) {
				typing = false;
				search = "";
			} else {
				this.mc.displayGuiScreen(null);
			}
			return;
		}
		if (!typing) {
			return;
		}
		if (keyCode == Keyboard.KEY_BACK) {
			if (!search.isEmpty()) {
				search = search.substring(0, search.length() - 1);
			}
		} else if (keyCode == Keyboard.KEY_RETURN) {
			typing = false;
		} else if (ChatAllowedCharacters.isAllowedCharacter(c) && search.length() < 24) {
			search += c;
		}
	}

}
