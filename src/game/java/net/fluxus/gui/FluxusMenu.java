package net.fluxus.gui;

import net.fluxus.FluxusClient;
import net.fluxus.util.RenderUtil;
import net.lax1dude.eaglercraft.EaglercraftVersion;
import net.lax1dude.eaglercraft.opengl.GlStateManager;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;

/**
 * Black and white title screen: wordmark and footer. The buttons are still drawn
 * by the vanilla screen on top of this.
 */
public final class FluxusMenu {

	private static final String WORD = "FLUXUS";
	private static final String MARK = "XP";

	private FluxusMenu() {
	}

	/**
	 * @return true when the screen was drawn and the vanilla artwork must be skipped
	 */
	public static boolean draw(FontRenderer fr, int width, int height, int creditsX) {
		if (fr == null) {
			return false;
		}
		Gui.drawRect(0, 0, width, height, Theme.BLACK);

		int scale = width >= 400 ? 5 : 4;
		int wordW = (fr.getStringWidth(WORD) - 1) * scale;
		int markW = (fr.getStringWidth(MARK) - 1) * scale;
		int pad = scale * 2;
		int gap = scale * 2;
		int logo = scale * 12;
		int x = (width - wordW - gap - markW - pad * 2 - logo - gap) / 2 + logo + gap;
		int y = 36;
		RenderUtil.logo(x - gap - logo, y + (7 * scale - logo) / 2, logo);
		int boxX = x + wordW + gap;
		big(fr, WORD, x, y, scale, Theme.WHITE);
		Gui.drawRect(boxX, y - pad, boxX + markW + pad * 2, y + 7 * scale + pad, Theme.WHITE);
		big(fr, MARK, boxX + pad, y, scale, Theme.BLACK);

		fr.drawString(FluxusClient.NAME + " " + FluxusClient.VERSION + " for Minecraft 1.12.2", 4, height - 20,
				Theme.TEXT_DIM);
		fr.drawString("Built on " + EaglercraftVersion.projectOriginName + " (" + EaglercraftVersion.projectOriginVersion
				+ ")", 4, height - 10, Theme.TEXT_DIM);
		fr.drawString("Resources copyright Mojang AB", creditsX, height - 10, Theme.TEXT_DIM);
		return true;
	}

	private static void big(FontRenderer fr, String text, int x, int y, int scale, int color) {
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, 0.0F);
		GlStateManager.scale((float) scale, (float) scale, 1.0F);
		fr.drawString(text, 0, 0, color);
		GlStateManager.popMatrix();
	}

}
