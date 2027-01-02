/*
 * Part of FluxusXP, licensed under the GNU General Public License, version 3:
 * https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Explosions;
import net.fluxus.util.Targeting;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public final class TeamHacks {

	private TeamHacks() {
	}

	/**
	 * Keeps teammates and friends out of every fight. Modules never pick a friend as a target, this one adds
	 * teammates and also covers your own clicks and the blast of crystals and beds.
	 */
	public static final class Teams extends Mod {
		private static final double PICK_RANGE = 64.0D;
		private final BoolSetting scoreboard = add(new BoolSetting("Scoreboard team", true)
				.describe("Players on your scoreboard team. Switch it off on servers that put everybody in one team."));
		private final BoolSetting nameColor = add(new BoolSetting("Same name color", false)
				.describe("Players whose name has the color of yours, in the tag or the tab list. White doesn't count."));
		private final BoolSetting armorColor = add(new BoolSetting("Same armor color", false)
				.describe("Players wearing leather armor dyed like yours, as in BedWars."));
		private final BoolSetting ownHits = add(new BoolSetting("Block my own hits", true)
				.describe("Your own clicks don't hurt friends and teammates either."));
		private final BoolSetting blasts = add(new BoolSetting("Protect from blasts", true)
				.describe("CrystalAura and BedBomber hold back when the blast would hurt a friend or teammate."));
		private final NumSetting maxBlast = add(new NumSetting("Max blast damage", 2.0D, 0.0D, 20.0D, 0.5D)
				.describe("How much a friend or teammate may take from such a blast."));
		private final BoolSetting middle = add(new BoolSetting("Middle click friends", true)
				.describe("Look at a player and middle click to add or remove a friend."));

		public Teams() {
			super("Teams", "Never targets or hurts your teammates and friends", Category.COMBAT);
			// "All off" and Panic leave it on, or the next fight would start without it
			keep = true;
			setEnabled(true);
		}

		public boolean isMate(Entity e) {
			if (!(e instanceof EntityPlayer) || e == mc.player || mc.player == null
					|| e instanceof RenderHacks.FakeBody) {
				return false;
			}
			EntityPlayer p = (EntityPlayer) e;
			if (scoreboard.get() && mc.player.isOnSameTeam(p)) {
				return true;
			}
			if (nameColor.get()) {
				char mine = color(mc.player);
				if (mine != 0 && mine == color(p)) {
					return true;
				}
			}
			return armorColor.get() && sameArmor(p);
		}

		/** color code in front of the name, 0 for none or white */
		private char color(EntityPlayer p) {
			char c = colorBefore(p.getDisplayName().getFormattedText(), p.getName());
			if (c == 0 && mc.getConnection() != null) {
				NetworkPlayerInfo info = mc.getConnection().getPlayerInfo(p.getUniqueID());
				if (info != null && info.getDisplayName() != null) {
					c = colorBefore(info.getDisplayName().getFormattedText(), p.getName());
				}
			}
			return c;
		}

		private static char colorBefore(String text, String name) {
			int end = text.indexOf(name);
			for (int i = (end < 0 ? text.length() : end) - 2; i >= 0; --i) {
				if (text.charAt(i) == '\u00a7') {
					char c = Character.toLowerCase(text.charAt(i + 1));
					if (c == 'f' || c == 'r') {
						return 0;
					}
					if (c >= '0' && c <= '9' || c >= 'a' && c <= 'e') {
						return c;
					}
				}
			}
			return 0;
		}

		private boolean sameArmor(EntityPlayer p) {
			for (int i = 0; i < 4; ++i) {
				ItemStack a = mc.player.inventory.armorItemInSlot(i);
				ItemStack b = p.inventory.armorItemInSlot(i);
				if (a.getItem() instanceof ItemArmor && a.getItem() == b.getItem()) {
					ItemArmor item = (ItemArmor) a.getItem();
					if (item.hasColor(a) && item.hasColor(b) && item.getColor(a) == item.getColor(b)) {
						return true;
					}
				}
			}
			return false;
		}

		public boolean blocksHit(Entity e) {
			return ownHits.get() && FluxusClient.isProtected(e);
		}

		/** false if a blast at c would hurt a friend or teammate too much */
		public boolean allowsBlast(Vec3d c, float size) {
			if (!blasts.get()) {
				return true;
			}
			List<EntityPlayer> list = mc.world.playerEntities;
			for (int i = 0; i < list.size(); ++i) {
				EntityPlayer p = list.get(i);
				// the cheap upper bound first; 1.5 is the hard difficulty factor
				if (Explosions.raw(c, size, p, 0.0D, 0.0D) * 1.5D > maxBlast.get() && FluxusClient.isProtected(p)
						&& Targeting.isAttackable(mc.player, p)
						&& Explosions.damage(c, size, p, 0.0D, 0.0D) > maxBlast.get()) {
					return false;
				}
			}
			return true;
		}

		/** true if the click was used up */
		public boolean middleClick() {
			if (!middle.get() || FluxusClient.freecamActive()) {
				return false;
			}
			Vec3d eyes = mc.player.getPositionEyes(1.0F);
			Vec3d look = mc.player.getLook(1.0F);
			Vec3d end = eyes.addVector(look.xCoord * PICK_RANGE, look.yCoord * PICK_RANGE, look.zCoord * PICK_RANGE);
			EntityPlayer best = null;
			double bestDist = Double.MAX_VALUE;
			List<EntityPlayer> list = mc.world.playerEntities;
			for (int i = 0; i < list.size(); ++i) {
				EntityPlayer p = list.get(i);
				if (!Targeting.isAttackable(mc.player, p) || p instanceof RenderHacks.FakeBody) {
					continue;
				}
				AxisAlignedBB bb = p.getEntityBoundingBox().expandXyz(0.1D);
				RayTraceResult hit = bb.calculateIntercept(eyes, end);
				double d = bb.isVecInside(eyes) ? 0.0D : (hit == null ? -1.0D : eyes.squareDistanceTo(hit.hitVec));
				if (d >= 0.0D && d < bestDist && mc.player.canEntityBeSeen(p)) {
					bestDist = d;
					best = p;
				}
			}
			if (best == null) {
				return false;
			}
			String name = best.getName();
			if (FluxusClient.removeFriend(name)) {
				FluxusClient.chat("removed friend " + name);
			} else {
				FluxusClient.addFriend(name);
				FluxusClient.chat("added friend " + name);
			}
			return true;
		}

		/** how many players nearby are covered right now */
		@Override
		public String getSuffix() {
			int n = 0;
			List<EntityPlayer> list = mc.world.playerEntities;
			for (int i = 0; i < list.size(); ++i) {
				if (list.get(i) != mc.player && FluxusClient.isProtected(list.get(i))) {
					++n;
				}
			}
			return n == 0 ? null : Integer.toString(n);
		}
	}

}
