package net.fluxus.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Everything FluxusXP draws on a screen goes through here, so the game's drawing code is used in one place only. */
public final class Pen {

	public static final Identifier LOGO_64 = Identifier.withDefaultNamespace("textures/fluxus/logo_64.png");
	public static final Identifier LOGO_256 = Identifier.withDefaultNamespace("textures/fluxus/logo_256.png");
	private static final Pen INSTANCE = new Pen();

	private GuiGraphicsExtractor g;
	private Font font;

	private Pen() {
	}

	/** call once per frame before drawing */
	public static Pen begin(GuiGraphicsExtractor graphics) {
		INSTANCE.g = graphics;
		INSTANCE.font = Minecraft.getInstance().font;
		return INSTANCE;
	}

	public static Pen get() {
		INSTANCE.font = Minecraft.getInstance().font;
		return INSTANCE;
	}

	public void rect(int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y2, color);
	}

	public int getStringWidth(String s) {
		return font.width(s);
	}

	public void drawString(String s, int x, int y, int color) {
		g.text(font, s, x, y, color, false);
	}

	public void drawStringWithShadow(String s, float x, float y, int color) {
		g.text(font, s, (int) x, (int) y, color, true);
	}

	public String trimStringToWidth(String s, int width) {
		return font.plainSubstrByWidth(s, width);
	}

	public String trimStringToWidth(String s, int width, boolean keepEnd) {
		return font.plainSubstrByWidth(s, width, keepEnd);
	}

	public List<String> listFormattedStringToWidth(String s, int width) {
		List<String> out = new ArrayList<String>();
		for (FormattedText line : font.splitIgnoringLanguage(FormattedText.of(s), width)) {
			out.add(line.getString());
		}
		return out;
	}

	public void logo(int x, int y, int size) {
		int t = size > 32 ? 256 : 64;
		g.blit(RenderPipelines.GUI_TEXTURED, size > 32 ? LOGO_256 : LOGO_64, x, y, 0.0F, 0.0F, size, size, t, t, t, t);
	}

	public void item(ItemStack stack, int x, int y) {
		g.fakeItem(stack, x, y);
	}

	/** what follows is drawn at this place and size, until pop */
	public void push(int x, int y, float scale) {
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.pose().scale(scale, scale);
	}

	public void pop() {
		g.pose().popMatrix();
	}

}
