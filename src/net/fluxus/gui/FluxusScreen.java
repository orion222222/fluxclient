package net.fluxus.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Base of the FluxusXP screens: no blur, the game goes on, and simple input methods. */
abstract class FluxusScreen extends Screen {

	protected final Minecraft mc = Minecraft.getInstance();

	FluxusScreen(String title) {
		super(Component.literal(title));
	}

	protected abstract void drawScreen(Pen pen, int mx, int my);

	protected abstract void mouseClicked(int mx, int my, int button);

	protected abstract void mouseClickMove(int mx, int my);

	protected abstract void mouseReleased();

	/** up is 1 for the wheel turned away from you, otherwise -1 */
	protected abstract void mouseWheel(int mx, int my, int up);

	/** a key press with c = 0, or a typed character with key = 0 */
	protected abstract void keyTyped(char c, int key);

	protected void drawRect(int x1, int y1, int x2, int y2, int color) {
		Pen.get().rect(x1, y1, x2, y2, color);
	}

	@Override
	public final void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float a) {
		drawScreen(Pen.begin(graphics), mx, my);
	}

	@Override
	public final void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float a) {
		// the world stays sharp behind these screens
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		mouseClicked((int) event.x(), (int) event.y(), event.button());
		return true;
	}

	@Override
	public final boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		mouseClickMove((int) event.x(), (int) event.y());
		return true;
	}

	@Override
	public final boolean mouseReleased(MouseButtonEvent event) {
		mouseReleased();
		return true;
	}

	@Override
	public final boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (scrollY != 0.0D) {
			mouseWheel((int) x, (int) y, scrollY > 0.0D ? 1 : -1);
		}
		return true;
	}

	@Override
	public final boolean keyPressed(KeyEvent event) {
		keyTyped((char) 0, event.key());
		return true;
	}

	@Override
	public final boolean charTyped(CharacterEvent event) {
		if (event.isAllowedChatCharacter() && event.codepoint() < 0x10000) {
			keyTyped((char) event.codepoint(), 0);
		}
		return true;
	}

}
