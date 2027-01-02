package net.fluxus.util;

import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lines, boxes and text in the world, seen through walls. Colors are ARGB. Only valid during onRender3D. */
public final class Draw {

	private Draw() {
	}

	/** where the entity is drawn in this frame */
	public static Vec3 at(Entity e, float pt) {
		return new Vec3(Mth.lerp((double) pt, e.xOld, e.getX()), Mth.lerp((double) pt, e.yOld, e.getY()),
				Mth.lerp((double) pt, e.zOld, e.getZ()));
	}

	public static AABB boxOf(Entity e, float pt) {
		Vec3 p = at(e, pt);
		return e.getBoundingBox().move(p.x - e.getX(), p.y - e.getY(), p.z - e.getZ());
	}

	/** line or fill 0 leaves that part out */
	public static void box(AABB box, int line, int fill) {
		Gizmos.cuboid(box, new GizmoStyle(line, line == 0 ? 0.0F : 2.0F, fill)).setAlwaysOnTop();
	}

	public static void line(Vec3 from, Vec3 to, int color) {
		Gizmos.line(from, to, color, 2.0F).setAlwaysOnTop();
	}

	public static void text(String s, Vec3 at, int color, float scale) {
		Gizmos.billboardText(s, at, TextGizmo.Style.forColorAndCentered(color).withScale(scale)).setAlwaysOnTop();
	}

}
