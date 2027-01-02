package net.fluxus.gui;

import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.LayoutSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

/** One movable part of the overlay. It draws itself at 0, 0; Hud puts it in place. */
public abstract class HudElement {

	protected final Minecraft mc = Minecraft.getMinecraft();
	public final String name;
	public final String description;
	public final LayoutSetting layout;
	protected final BoolSetting toggle;
	/** unscaled size, set by measure */
	protected int w;
	protected int h;
	/** where it was drawn last, in screen pixels */
	int left;
	int top;
	int width;
	int height;

	protected HudElement(String name, String description, LayoutSetting layout, BoolSetting toggle) {
		this.name = name;
		this.description = description;
		this.layout = layout;
		this.toggle = toggle;
	}

	public boolean isOn() {
		return toggle.get();
	}

	public void setOn(boolean on) {
		toggle.set(on);
	}

	/**
	 * Works out what to show and sets w and h; false if there is nothing to show right now. In the editor
	 * (preview) there always is, made up if necessary.
	 */
	protected abstract boolean measure(FontRenderer fr, int screenW, int screenH, boolean preview);

	protected abstract void draw(FontRenderer fr);

	final boolean update(FontRenderer fr, int screenW, int screenH, boolean preview) {
		if (!measure(fr, screenW, screenH, preview)) {
			return false;
		}
		place(screenW, screenH);
		return true;
	}

	final void place(int screenW, int screenH) {
		width = (int) Math.ceil((double) w * layout.factor());
		height = (int) Math.ceil((double) h * layout.factor());
		left = layout.left(screenW, width);
		top = layout.top(screenH, height);
	}

	final boolean contains(int mx, int my) {
		return mx >= left && mx < left + width && my >= top && my < top + height;
	}

}
