/*
 * Part of FluxusXP, licensed under the GNU General Public License, version 3:
 * https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.Optional;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Explosions;
import net.fluxus.util.Targeting;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TeamHacks {

	private TeamHacks() {
	}

	/**
	 * Keeps teammates and friends out of every fight. Modules never pick a friend as a target, this one adds
	 * teammates and also covers your own clicks.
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
			if (!(e instanceof Player) || e == mc.player || mc.player == null
					|| e instanceof RenderHacks.FakeBody) {
				return false;
			}
			Player p = (Player) e;
			if (scoreboard.get() && mc.player.isAlliedTo(p)) {
				return true;
			}
			if (nameColor.get()) {
				int mine = color(mc.player);
				if (mine != 0 && mine == color(p)) {
					return true;
				}
			}
			return armorColor.get() && sameArmor(p);
		}

		/** color of the name in the tag or the tab list, 0 for none or white */
		private int color(Player p) {
			int c = colorOf(p.getDisplayName(), p.getGameProfile().name());
			if (c == 0 && mc.getConnection() != null) {
				PlayerInfo info = mc.getConnection().getPlayerInfo(p.getUUID());
				if (info != null && info.getTabListDisplayName() != null) {
					c = colorOf(info.getTabListDisplayName(), p.getGameProfile().name());
				}
			}
			return c;
		}

		private static int colorOf(Component text, String name) {
			int[] found = new int[1];
			text.visit((style, part) -> {
				if (!part.contains(name) || style.getColor() == null) {
					return Optional.empty();
				}
				int c = style.getColor().getValue();
				found[0] = c == 0xFFFFFF ? 0 : c | 0xFF000000;
				return Optional.of(Boolean.TRUE);
			}, Style.EMPTY);
			return found[0];
		}

		private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
				EquipmentSlot.FEET };

		private boolean sameArmor(Player p) {
			for (int i = 0; i < ARMOR.length; ++i) {
				ItemStack a = mc.player.getItemBySlot(ARMOR[i]);
				ItemStack b = p.getItemBySlot(ARMOR[i]);
				DyedItemColor mine = a.get(DataComponents.DYED_COLOR);
				DyedItemColor theirs = b.get(DataComponents.DYED_COLOR);
				if (mine != null && theirs != null && a.getItem() == b.getItem() && mine.rgb() == theirs.rgb()) {
					return true;
				}
			}
			return false;
		}

		public boolean blocksHit(Entity e) {
			return ownHits.get() && FluxusClient.isProtected(e);
		}

		/** false if a blast at c would hurt a friend or teammate too much */
		public boolean allowsBlast(Vec3 c, float size) {
			if (!blasts.get()) {
				return true;
			}
			for (Player p : mc.level.players()) {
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
			Vec3 eyes = mc.player.getEyePosition();
			Vec3 look = mc.player.getLookAngle();
			Vec3 end = eyes.add(look.scale(PICK_RANGE));
			Player best = null;
			double bestDist = Double.MAX_VALUE;
			for (Player p : mc.level.players()) {
				if (!Targeting.isAttackable(mc.player, p) || p instanceof RenderHacks.FakeBody) {
					continue;
				}
				AABB bb = p.getBoundingBox().inflate(0.1D);
				Vec3 hit = bb.clip(eyes, end).orElse(null);
				double d = bb.contains(eyes) ? 0.0D : (hit == null ? -1.0D : eyes.distanceToSqr(hit));
				if (d >= 0.0D && d < bestDist && mc.player.hasLineOfSight(p)) {
					bestDist = d;
					best = p;
				}
			}
			if (best == null) {
				return false;
			}
			String name = best.getGameProfile().name();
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
			for (Player p : mc.level.players()) {
				if (p != mc.player && FluxusClient.isProtected(p)) {
					++n;
				}
			}
			return n == 0 ? null : Integer.toString(n);
		}
	}

}
