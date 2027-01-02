package net.fluxus.gui;

import java.util.ArrayList;
import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.util.RenderUtil;
import net.fluxus.module.Mod;
import net.fluxus.hacks.RenderHacks.HudMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.potion.PotionEffect;

/**
 * In-game overlay: watermark, module list and coordinates.
 */
public final class Hud {

	/** yaw 0 looks south, then clockwise as seen from above */
	private static final String[] FACING = { "S", "W", "N", "E" };

	private Hud() {
	}

	public static void render(int width, int height) {
		Minecraft mc = Minecraft.getMinecraft();
		HudMod hud = FluxusClient.hud;
		if (mc.player == null || mc.gameSettings.showDebugInfo) {
			return;
		}
		FontRenderer fr = mc.fontRendererObj;
		// the console has its own switch and also works without the rest of the overlay
		if (FluxusClient.console != null && FluxusClient.console.isEnabled()
				&& !(mc.currentScreen instanceof ClickGui)) {
			drawConsole(fr);
		}
		if (hud == null || !hud.isEnabled()) {
			return;
		}
		// the click gui has its own title and hint line in those corners
		boolean gui = mc.currentScreen instanceof ClickGui;
		if (hud.watermark.get() && !gui) {
			drawWatermark(fr, hud);
		}
		if (hud.moduleList.get()) {
			drawModuleList(fr, width, height);
		}
		if (hud.coords.get() && !gui) {
			drawCoords(fr, mc, width, height);
		}
	}

	/** dev console: recent module events and errors, below the watermark where chat never reaches */
	private static void drawConsole(FontRenderer fr) {
		net.fluxus.hacks.ItemHacks.Console con = FluxusClient.console;
		boolean errorsOnly = con.errorsOnly.get();
		String[] all = FluxusClient.logLines();
		java.util.List<String> keep = new ArrayList<String>();
		for (int i = 0; i < all.length; ++i) {
			if (all[i] != null && (!errorsOnly || all[i].indexOf("FAIL") >= 0)) {
				keep.add(all[i]);
			}
		}
		int n = Math.min(con.lines.getI(), keep.size());
		if (n == 0) {
			return;
		}
		int lineH = 10;
		int top = 24;
		int bottom = top + n * lineH;
		int w = 0;
		for (int i = keep.size() - n; i < keep.size(); ++i) {
			w = Math.max(w, fr.getStringWidth(keep.get(i)));
		}
		Gui.drawRect(2, top - 2, w + 10, bottom, Theme.HUD_BG);
		Gui.drawRect(2, top - 2, 3, bottom, Theme.WHITE);
		int y = top;
		for (int i = keep.size() - n; i < keep.size(); ++i) {
			String line = keep.get(i);
			int color = line.indexOf("FAIL") >= 0 ? Theme.WHITE : Theme.TEXT_DIM;
			fr.drawString(line, 6, y, color);
			y += lineH;
		}
	}

	private static void drawWatermark(FontRenderer fr, HudMod hud) {
		String name = "FluxusXP";
		String info = FluxusClient.VERSION;
		if (hud.fps.get()) {
			info = info + "  " + Minecraft.getDebugFPS() + " fps";
		}
		int nameW = fr.getStringWidth(name);
		int w = nameW + 6 + fr.getStringWidth(info) + 10;
		int x = 4 + 16;
		int y = 4;
		Gui.drawRect(4, y, x, y + 14, Theme.BLACK);
		RenderUtil.logo(5, y, 14);
		Gui.drawRect(x, y, x + w, y + 14, Theme.HUD_BG);
		Gui.drawRect(x, y, x + nameW + 9, y + 14, Theme.WHITE);
		fr.drawString(name, x + 5, y + 3, Theme.BLACK);
		fr.drawStringWithShadow(info, (float) (x + 7 + nameW + 6), (float) (y + 3), Theme.TEXT_DIM);
	}

	private static void drawModuleList(FontRenderer fr, int width, int screenHeight) {
		List<Mod> all = FluxusClient.modules;
		List<Mod> shown = new ArrayList<Mod>();
		for (int i = 0; i < all.size(); ++i) {
			Mod m = all.get(i);
			if (m.isEnabled() && !m.hidden) {
				shown.add(m);
			}
		}
		int n = shown.size();
		if (n == 0) {
			return;
		}
		Mod[] order = new Mod[n];
		int[] widths = new int[n];
		for (int i = 0; i < n; ++i) {
			order[i] = shown.get(i);
			widths[i] = rowWidth(fr, order[i]);
		}
		// widest first
		for (int i = 1; i < n; ++i) {
			Mod key = order[i];
			int keyW = widths[i];
			int j = i - 1;
			while (j >= 0 && widths[j] < keyW) {
				order[j + 1] = order[j];
				widths[j + 1] = widths[j];
				--j;
			}
			order[j + 1] = key;
			widths[j + 1] = keyW;
		}
		// the list stops at the bottom of the screen and hides behind the click gui
		int y = effectsOffset();
		int room = Minecraft.getMinecraft().currentScreen instanceof ClickGui ? 0 : screenHeight - 4 - y;
		int fit = Math.max(0, room / 11);
		if (n > fit) {
			n = fit;
		}
		for (int i = 0; i < n; ++i) {
			Mod m = order[i];
			String suffix = m.getSuffix();
			int x = width - widths[i] - 8;
			Gui.drawRect(x - 4, y, width, y + 11, Theme.HUD_BG);
			Gui.drawRect(width - 2, y, width, y + 11, Theme.ACCENT);
			fr.drawStringWithShadow(m.name, (float) x, (float) (y + 2), Theme.TEXT);
			if (suffix != null) {
				fr.drawStringWithShadow(suffix, (float) (x + fr.getStringWidth(m.name) + 4), (float) (y + 2),
						Theme.TEXT_DIM);
			}
			y += 11;
		}
	}

	/** keeps the module list below the vanilla potion icons in the top right corner */
	private static int effectsOffset() {
		boolean good = false;
		boolean bad = false;
		for (PotionEffect effect : Minecraft.getMinecraft().player.getActivePotionEffects()) {
			if (!effect.getPotion().hasStatusIcon() || !effect.doesShowParticles()) {
				continue; // the game draws no icon for it
			}
			if (effect.getPotion().isBeneficial()) {
				good = true;
			} else {
				bad = true;
			}
		}
		return bad ? 54 : (good ? 28 : 4);
	}

	private static int rowWidth(FontRenderer fr, Mod m) {
		String suffix = m.getSuffix();
		int w = fr.getStringWidth(m.name);
		if (suffix != null) {
			w += 4 + fr.getStringWidth(suffix);
		}
		return w;
	}

	private static void drawCoords(FontRenderer fr, Minecraft mc, int width, int height) {
		int idx = (int) Math.floor((double) mc.player.rotationYaw / 90.0D + 0.5D) & 3;
		String face = FACING[idx];
		String label = "XYZ";
		String pos = fmt(mc.player.posX) + "  " + fmt(mc.player.posY) + "  " + fmt(mc.player.posZ);
		// the chat input covers the bottom line while it is open
		int y = height - (mc.currentScreen instanceof GuiChat ? 30 : 16);
		// in a small window the hotbar starts right next to it
		int hotbar = width / 2 - 91 - 3;
		if (4 + coordsWidth(fr, label, pos, face) > hotbar) {
			label = "";
			pos = (long) Math.floor(mc.player.posX) + "  " + (long) Math.floor(mc.player.posY) + "  "
					+ (long) Math.floor(mc.player.posZ);
		}
		if (!mc.player.getHeldItemOffhand().func_190926_b() && y > height - 30
				&& 4 + coordsWidth(fr, label, pos, face) > hotbar - 29) {
			y = height - 38; // above the offhand slot
		}
		int labelW = label.isEmpty() ? 0 : fr.getStringWidth(label) + 6;
		int posW = fr.getStringWidth(pos);
		int w = coordsWidth(fr, label, pos, face);
		int x = 4;
		Gui.drawRect(x, y, x + w, y + 12, Theme.HUD_BG);
		Gui.drawRect(x, y, x + 2, y + 12, Theme.ACCENT);
		fr.drawStringWithShadow(label, (float) (x + 7), (float) (y + 2), Theme.TEXT_DIM);
		fr.drawStringWithShadow(pos, (float) (x + 7 + labelW), (float) (y + 2), Theme.TEXT);
		fr.drawStringWithShadow(face, (float) (x + 7 + labelW + posW + 6), (float) (y + 2), Theme.ACCENT);
	}

	private static int coordsWidth(FontRenderer fr, String label, String pos, String face) {
		return (label.isEmpty() ? 0 : fr.getStringWidth(label) + 6) + fr.getStringWidth(pos) + 6
				+ fr.getStringWidth(face) + 10;
	}

	private static String fmt(double v) {
		return Double.toString((double) Math.round(v * 10.0D) / 10.0D);
	}

}
