package net.fluxus.util;

import net.lax1dude.eaglercraft.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.opengl.GlStateManager;
import net.lax1dude.eaglercraft.opengl.RealOpenGLEnums;
import net.lax1dude.eaglercraft.opengl.WorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * Small helpers for drawing coloured lines and boxes in world space. Coordinates
 * passed in are relative to the camera.
 */
public final class RenderUtil {

	private static final ResourceLocation LOGO_256 = new ResourceLocation("eagler:fluxus/logo_256.png");
	private static final ResourceLocation LOGO_64 = new ResourceLocation("eagler:fluxus/logo_64.png");

	private RenderUtil() {
	}

	public static void begin3D(boolean depthTest) {
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(RealOpenGLEnums.GL_SRC_ALPHA, RealOpenGLEnums.GL_ONE_MINUS_SRC_ALPHA,
				RealOpenGLEnums.GL_ONE, RealOpenGLEnums.GL_ZERO);
		GlStateManager.disableTexture2D();
		GlStateManager.depthMask(false);
		if (!depthTest) {
			GlStateManager.disableDepth();
		}
		EaglercraftGPU.glLineWidth(2.0F);
	}

	public static void end3D(boolean depthTest) {
		EaglercraftGPU.glLineWidth(1.0F);
		if (!depthTest) {
			GlStateManager.enableDepth();
		}
		GlStateManager.depthMask(true);
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
	}

	/** linear filtering for the bound texture, the logo is a picture and not pixel art */
	public static void smoothTexture() {
		EaglercraftGPU.glTexParameteri(RealOpenGLEnums.GL_TEXTURE_2D, RealOpenGLEnums.GL_TEXTURE_MIN_FILTER,
				RealOpenGLEnums.GL_LINEAR);
		EaglercraftGPU.glTexParameteri(RealOpenGLEnums.GL_TEXTURE_2D, RealOpenGLEnums.GL_TEXTURE_MAG_FILTER,
				RealOpenGLEnums.GL_LINEAR);
	}

	/** the logo on a 2D screen, size pixels wide and high */
	public static void logo(int x, int y, int size) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(size > 32 ? LOGO_256 : LOGO_64);
		smoothTexture();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(RealOpenGLEnums.GL_SRC_ALPHA, RealOpenGLEnums.GL_ONE_MINUS_SRC_ALPHA,
				RealOpenGLEnums.GL_ONE, RealOpenGLEnums.GL_ZERO);
		Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, size, size, (float) size, (float) size);
		GlStateManager.disableBlend();
	}

	/** the twelve edges of a box */
	public static void box(AxisAlignedBB b, float r, float g, float bl, float a) {
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer w = tessellator.getBuffer();
		w.begin(1, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i < 2; ++i) {
			double y = i == 0 ? b.minY : b.maxY;
			double x = i == 0 ? b.minX : b.maxX;
			edge(w, b.minX, y, b.minZ, b.maxX, y, b.minZ, r, g, bl, a);
			edge(w, b.minX, y, b.maxZ, b.maxX, y, b.maxZ, r, g, bl, a);
			edge(w, b.minX, y, b.minZ, b.minX, y, b.maxZ, r, g, bl, a);
			edge(w, b.maxX, y, b.minZ, b.maxX, y, b.maxZ, r, g, bl, a);
			edge(w, x, b.minY, b.minZ, x, b.maxY, b.minZ, r, g, bl, a);
			edge(w, x, b.minY, b.maxZ, x, b.maxY, b.maxZ, r, g, bl, a);
		}
		tessellator.draw();
	}

	private static void edge(WorldRenderer w, double x1, double y1, double z1, double x2, double y2, double z2, float r,
			float g, float bl, float a) {
		w.pos(x1, y1, z1).color(r, g, bl, a).endVertex();
		w.pos(x2, y2, z2).color(r, g, bl, a).endVertex();
	}

	public static void line(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g,
			float b, float a) {
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getBuffer();
		buffer.begin(3, DefaultVertexFormats.POSITION_COLOR);
		buffer.pos(x1, y1, z1).color(r, g, b, a).endVertex();
		buffer.pos(x2, y2, z2).color(r, g, b, a).endVertex();
		tessellator.draw();
	}

	/** a world space box relative to the camera */
	public static AxisAlignedBB toCamera(AxisAlignedBB bb, float pt) {
		Entity v = Minecraft.getMinecraft().getRenderViewEntity();
		return bb.offset(-(v.lastTickPosX + (v.posX - v.lastTickPosX) * (double) pt),
				-(v.lastTickPosY + (v.posY - v.lastTickPosY) * (double) pt),
				-(v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * (double) pt));
	}

	/** the smoothly moving box of an entity, relative to the camera */
	public static AxisAlignedBB boxOf(Entity e, float pt) {
		double k = (double) (1.0F - pt);
		return toCamera(e.getEntityBoundingBox().offset((e.lastTickPosX - e.posX) * k, (e.lastTickPosY - e.posY) * k,
				(e.lastTickPosZ - e.posZ) * k), pt);
	}

	/** solid translucent box, c is the grey level */
	public static void fill(AxisAlignedBB b, float c, float a) {
		GlStateManager.disableCull();
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer w = tessellator.getBuffer();
		w.begin(7, DefaultVertexFormats.POSITION_COLOR);
		quad(w, c, a, b.minX, b.minY, b.minZ, b.maxX, b.minY, b.minZ, b.maxX, b.minY, b.maxZ, b.minX, b.minY, b.maxZ);
		quad(w, c, a, b.minX, b.maxY, b.minZ, b.minX, b.maxY, b.maxZ, b.maxX, b.maxY, b.maxZ, b.maxX, b.maxY, b.minZ);
		quad(w, c, a, b.minX, b.minY, b.minZ, b.minX, b.maxY, b.minZ, b.maxX, b.maxY, b.minZ, b.maxX, b.minY, b.minZ);
		quad(w, c, a, b.minX, b.minY, b.maxZ, b.maxX, b.minY, b.maxZ, b.maxX, b.maxY, b.maxZ, b.minX, b.maxY, b.maxZ);
		quad(w, c, a, b.minX, b.minY, b.minZ, b.minX, b.minY, b.maxZ, b.minX, b.maxY, b.maxZ, b.minX, b.maxY, b.minZ);
		quad(w, c, a, b.maxX, b.minY, b.minZ, b.maxX, b.maxY, b.minZ, b.maxX, b.maxY, b.maxZ, b.maxX, b.minY, b.maxZ);
		tessellator.draw();
		GlStateManager.enableCull();
	}

	private static void quad(WorldRenderer w, float c, float a, double x1, double y1, double z1, double x2, double y2,
			double z2, double x3, double y3, double z3, double x4, double y4, double z4) {
		w.pos(x1, y1, z1).color(c, c, c, a).endVertex();
		w.pos(x2, y2, z2).color(c, c, c, a).endVertex();
		w.pos(x3, y3, z3).color(c, c, c, a).endVertex();
		w.pos(x4, y4, z4).color(c, c, c, a).endVertex();
	}

}
