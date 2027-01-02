package net.fluxus.setting;

/**
 * Place and size of one HUD element. The offset counts from the left, middle or right (and top, middle or
 * bottom) of the screen, so an element keeps its corner when the window changes. Edited in the HUD editor.
 */
public final class LayoutSetting extends Setting {

	public static final int MIN_SCALE = 50;
	public static final int MAX_SCALE = 300;
	private static final int LIMIT = 10000;

	/** 0 left or top, 1 middle, 2 right or bottom */
	public int anchorX;
	public int anchorY;
	public int x;
	public int y;
	/** percent */
	public int scale;
	private final int[] def;

	public LayoutSetting(String element, int anchorX, int anchorY, int x, int y) {
		super(element + " layout");
		def = new int[] { anchorX, anchorY, x, y, 100 };
		reset();
	}

	@Override
	public void reset() {
		apply(def);
	}

	private void apply(int[] v) {
		anchorX = v[0];
		anchorY = v[1];
		x = v[2];
		y = v[3];
		scale = v[4];
	}

	public boolean isDefault() {
		return anchorX == def[0] && anchorY == def[1] && x == def[2] && y == def[3] && scale == def[4];
	}

	public double factor() {
		return (double) scale / 100.0D;
	}

	public void setScale(int percent) {
		scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, percent));
	}

	/** left edge on a screen this wide for an element this wide, never outside the screen */
	public int left(int screen, int size) {
		return place(anchorX, x, screen, size);
	}

	public int top(int screen, int size) {
		return place(anchorY, y, screen, size);
	}

	private static int place(int anchor, int offset, int screen, int size) {
		int p = anchor == 0 ? offset : (anchor == 1 ? (screen - size) / 2 + offset : screen - size + offset);
		return Math.max(0, Math.min(Math.max(0, screen - size), p));
	}

	/** puts the element at a screen position and picks the anchors from where it ended up */
	public void moveTo(int left, int top, int width, int height, int screenW, int screenH) {
		left = Math.max(0, Math.min(Math.max(0, screenW - width), left));
		top = Math.max(0, Math.min(Math.max(0, screenH - height), top));
		anchorX = anchor(left, width, screenW);
		anchorY = anchor(top, height, screenH);
		x = offset(anchorX, left, width, screenW);
		y = offset(anchorY, top, height, screenH);
	}

	private static int anchor(int pos, int size, int screen) {
		// touching an edge settles it, otherwise the third of the screen the middle is in
		if (pos <= 6) {
			return 0;
		}
		if (pos + size >= screen - 6) {
			return 2;
		}
		int mid = (pos + size / 2) * 3;
		return mid < screen ? 0 : (mid > screen * 2 ? 2 : 1);
	}

	private static int offset(int anchor, int pos, int size, int screen) {
		return anchor == 0 ? pos : (anchor == 1 ? pos - (screen - size) / 2 : pos - (screen - size));
	}

	@Override
	public String serialize() {
		return anchorX + "," + anchorY + "," + x + "," + y + "," + scale;
	}

	@Override
	public void deserialize(String s) {
		parse(s);
	}

	@Override
	public boolean parse(String s) {
		if (s.equalsIgnoreCase("reset")) {
			reset();
			return true;
		}
		String[] p = s.split(",");
		if (p.length != 5) {
			return false;
		}
		int[] v = new int[5];
		try {
			for (int i = 0; i < 5; ++i) {
				v[i] = Integer.parseInt(p[i].trim());
			}
		} catch (NumberFormatException e) {
			return false;
		}
		if (v[0] < 0 || v[0] > 2 || v[1] < 0 || v[1] > 2 || v[2] < -LIMIT || v[2] > LIMIT || v[3] < -LIMIT
				|| v[3] > LIMIT || v[4] < MIN_SCALE || v[4] > MAX_SCALE) {
			return false;
		}
		apply(v);
		return true;
	}

	@Override
	public String display() {
		return isDefault() ? "default" : serialize();
	}

}
