package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.opengl.GlStateManager;
import net.minecraft.client.Minecraft;

public class GuiButtonLanguage extends GuiButton {
	public GuiButtonLanguage(int buttonID, int xPos, int yPos) {
		super(buttonID, xPos, yPos, 20, 20, "");
	}

	public void func_191745_a(Minecraft p_191745_1_, int p_191745_2_, int p_191745_3_, float p_191745_4_) {
		if (this.visible) {
			p_191745_1_.getTextureManager().bindTexture(GuiButton.BUTTON_TEXTURES);
			boolean flag = p_191745_2_ >= this.xPosition && p_191745_3_ >= this.yPosition
					&& p_191745_2_ < this.xPosition + this.width && p_191745_3_ < this.yPosition + this.height;
			int i = 106;

			if (flag) {
				i += this.height;
			}

			// darken the stock icon so it sits on the black theme, bright on hover
			if (flag) {
				GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			} else {
				GlStateManager.color(0.4F, 0.4F, 0.4F, 1.0F);
			}
			this.drawTexturedModalRect(this.xPosition, this.yPosition, 0, i, this.width, this.height);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		}
	}
}
