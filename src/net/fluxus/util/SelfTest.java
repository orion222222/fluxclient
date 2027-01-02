package net.fluxus.util;

import java.util.ArrayList;
import java.util.List;

import com.mojang.logging.LogUtils;

import net.fluxus.FluxusClient;
import net.fluxus.module.Mod;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformBootSignal;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Tries the modules in a flat test world and writes what happened to the browser console. Only runs for
 * tools/browser_test.js, which sets window.__eaglerAutoTest before the page starts; otherwise nothing here is used.
 */
public final class SelfTest {

	private static final boolean WANTED = PlatformBootSignal.autoTestSp();
	private static final String OK = "";
	private static final Minecraft mc = Minecraft.getInstance();

	/** looked at every tick: null is not finished yet, OK is passed, anything else says what went wrong */
	private interface Check {
		String look(int ticks);
	}

	private static final class Step {
		final String name;
		final String[] commands;
		final Runnable start;
		final Check check;

		Step(String name, String[] commands, Runnable start, Check check) {
			this.name = name;
			this.commands = commands;
			this.start = start;
			this.check = check;
		}
	}

	private static final List<Step> steps = new ArrayList<Step>();
	private static boolean running;
	private static int index;
	private static int ticks;
	private static long since;
	private static boolean prepared;
	private static boolean started;
	private static int passed;
	private static int failures;
	private static String lastScreen = "";
	// what a check remembers
	private static double a;
	private static double b;

	private SelfTest() {
	}

	private static void say(String s) {
		LogUtils.getLogger().warn("FLUXUSTEST {}", s);
	}

	/** an error inside a module */
	public static void failed(String what) {
		if (WANTED) {
			++failures;
			say("ERROR " + what);
		}
	}

	public static boolean start() {
		if (!WANTED) {
			return false;
		}
		running = true;
		index = 0;
		prepared = started = false;
		if (steps.isEmpty()) {
			fill();
		}
		command("gamerule spawn_mobs false");
		command("gamerule advance_time false");
		command("gamerule natural_health_regeneration false");
		command("gamerule send_command_feedback false");
		command("gamerule random_tick_speed 0");
		command("difficulty normal");
		command("time set day");
		command("weather clear");
		say("start " + steps.size());
		return true;
	}

	/** every client tick while a world is loaded */
	public static void tick() {
		if (!WANTED) {
			return;
		}
		Screen s = mc.gui.screen();
		String name = s == null ? "none" : s.getTitle().getString();
		if (!name.equals(lastScreen)) {
			lastScreen = name;
			say("screen " + name);
		}
		// on the desktop nobody types .selftest
		if (!running && steps.isEmpty() && s == null && Boolean.getBoolean("fluxus.autotest") && ++ticks > 100) {
			start();
		}
		if (!running) {
			return;
		}
		if (index >= steps.size()) {
			running = false;
			say("done " + passed + " of " + steps.size() + " passed, " + failures + " errors");
			return;
		}
		Step step = steps.get(index);
		if (!prepared) {
			prepare(step);
			return;
		}
		if (!started) {
			if (mc.player.experienceLevel != index + 1 || mc.player.isDeadOrDying()) {
				if (System.currentTimeMillis() - since > 30000L) {
					finish(step, "the world was not ready");
					if (index == 2 && passed == 0) {
						running = false;
						say("done: gave up, commands have no effect in this world");
					}
				}
				return;
			}
			if (++ticks < 10) {
				return; // blocks and items arrive with the next packets
			}
			ticks = 0;
			started = true;
			since = System.currentTimeMillis();
			a = b = 0.0D;
			step.start.run();
			return;
		}
		++ticks;
		String result;
		try {
			result = step.check.look(ticks);
		} catch (Throwable t) {
			result = "the check itself failed: " + t;
		}
		if (result == null && System.currentTimeMillis() - since > 45000L) {
			result = "nothing happened in 45 s; you at " + where() + ", holding " + mc.player.getMainHandItem();
		}
		if (result != null) {
			finish(step, result);
		}
	}

	private static String where() {
		LocalPlayer p = mc.player;
		return Math.round(p.getX() * 100.0D) / 100.0D + " " + Math.round(p.getY() * 100.0D) / 100.0D + " "
				+ Math.round(p.getZ() * 100.0D) / 100.0D + ", health " + p.getHealth();
	}

	/** a clean stone floor at y -61, you in the middle looking along +z; the level says when all of it is done */
	private static void prepare(Step step) {
		allOff();
		mc.gui.setScreen(null);
		mc.options.setCameraType(CameraType.FIRST_PERSON);
		if (mc.player.isDeadOrDying()) {
			mc.player.respawn();
		}
		command("gamemode survival @s");
		command("kill @e[type=!player]");
		command("fill -12 -60 -12 12 -45 12 air");
		command("fill -12 -63 -12 12 -61 12 stone");
		command("tp @s 0.5 -60 0.5 0 0");
		command("clear @s");
		command("effect clear @s");
		command("effect give @s instant_health 1 10 true");
		command("effect give @s saturation 1 10 true");
		for (int i = 0; i < step.commands.length; ++i) {
			command(step.commands[i]);
		}
		command("experience set @s 0 points");
		command("experience set @s " + (index + 1) + " levels");
		mc.player.getInventory().setSelectedSlot(0);
		prepared = true;
		started = false;
		ticks = 0;
		since = System.currentTimeMillis();
	}

	private static void finish(Step step, String result) {
		boolean ok = result.equals(OK);
		if (ok) {
			++passed;
		}
		say((ok ? "pass " : "FAIL ") + step.name + (ok ? "" : ": " + result));
		allOff();
		++index;
		prepared = false;
	}

	private static void allOff() {
		KeyMapping[] keys = { mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump,
				mc.options.keyShift, mc.options.keyAttack, mc.options.keyUse };
		for (int i = 0; i < keys.length; ++i) {
			keys[i].setDown(false);
		}
		for (int i = 0; i < FluxusClient.modules.size(); ++i) {
			Mod m = FluxusClient.modules.get(i);
			if (!m.keep && !m.hidden) {
				m.setEnabled(false);
			}
		}
	}

	private static void command(String s) {
		mc.player.connection.sendCommand(s);
	}

	private static String[] c(String... commands) {
		return commands;
	}

	private static Runnable on(String... names) {
		return () -> {
			for (int i = 0; i < names.length; ++i) {
				FluxusClient.getModule(names[i]).setEnabled(true);
			}
		};
	}

	private static Runnable then(Runnable first, Runnable second) {
		return () -> {
			first.run();
			second.run();
		};
	}

	private static Runnable hold(KeyMapping key) {
		return () -> key.setDown(true);
	}

	private static void add(String name, String[] commands, Runnable start, Check check) {
		steps.add(new Step(name, commands, start, check));
	}

	private static LivingEntity zombie() {
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof Zombie && !e.isRemoved()) {
				return (LivingEntity) e;
			}
		}
		return null;
	}

	private static boolean block(int x, int y, int z, Block block) {
		return mc.level.getBlockState(new BlockPos(x, y, z)).getBlock() == block;
	}

	private static boolean has(net.minecraft.world.item.Item item) {
		for (int i = 0; i < 36; ++i) {
			if (mc.player.getInventory().getItem(i).getItem() == item) {
				return true;
			}
		}
		return false;
	}

	private static String bool(boolean done) {
		return done ? OK : null;
	}

	/** keeps the picture on screen long enough for the slow software renderer of the test */
	private static Check picture(String name) {
		return t -> {
			if (a == 0.0D) {
				a = 1.0D;
				b = (double) System.currentTimeMillis();
			}
			if (a == 1.0D && (double) System.currentTimeMillis() - b > 6000.0D) {
				a = 2.0D;
				say("picture " + name);
			}
			return bool((double) System.currentTimeMillis() - b > 36000.0D);
		};
	}

	/** a husk: zombies burn in the daylight, and that would look like a hit */
	private static final String ZOMBIE = "summon husk 0.5 -60 3.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}";

	private static void fill() {
		KeyMapping fwd = mc.options.keyUp;
		KeyMapping jump = mc.options.keyJump;

		// every module on for a second while you walk and jump
		for (int i = 0; i < FluxusClient.modules.size(); ++i) {
			Mod m = FluxusClient.modules.get(i);
			if (m.name.equals("Panic") || m.hidden || m.keep) {
				continue;
			}
			add("run " + m.name, c(ZOMBIE, "give @s stone 8"), () -> {
				a = (double) failures;
				m.setEnabled(true);
				fwd.setDown(true);
				jump.setDown(true);
			}, t -> t < 20 ? null : ((double) failures > a ? "it switched itself off after an error" : OK));
		}

		// movement
		add("Flight climbs", c(), then(on("Flight"), hold(jump)), t -> bool(mc.player.getY() > -54.0D));
		add("Flight hovers", c(), then(on("Flight"), () -> command("tp @s 0.5 -50 0.5")), SelfTest::hovers);
		add("CreativeFlight", c(), then(on("CreativeFlight"), () -> command("tp @s 0.5 -50 0.5")), t -> {
			mc.player.getAbilities().flying = true;
			return hovers(t);
		});
		add("NoFall", c(), then(on("NoFall"), () -> command("tp @s 0.5 -46 0.5")),
				t -> landed() ? (mc.player.getHealth() >= 20.0F ? OK : "hurt: " + where()) : null);
		add("fall without NoFall", c(), () -> command("tp @s 0.5 -46 0.5"),
				t -> landed() ? (mc.player.getHealth() < 20.0F ? OK : "no damage, so the NoFall test proves nothing") : null);
		add("Glide", c(), then(on("Glide"), () -> command("tp @s 0.5 -46 0.5")), t -> {
			if (a == 0.0D) {
				a = mc.player.getY() > -50.0D ? (double) t : 0.0D;
				return null;
			}
			double v = mc.player.getY() - mc.player.yo;
			return (double) t < a + 30.0D ? null : (v < -0.05D && v > -0.15D ? OK : "falls " + v + " per tick at " + where());
		});
		add("SpeedHack", c(), then(on("SpeedHack"), hold(fwd)), t -> {
			b = Math.max(b, mc.player.getZ() - a);
			a = mc.player.getZ();
			return t < 3 ? zero() : (b > 0.45D ? OK : (t > 20 ? "only " + b + " blocks per tick" : null));
		});
		add("Step", c("fill -2 -60 3 2 -60 6 stone"), then(on("Step"), hold(fwd)), t -> {
			b = t == 1 ? -60.0D : Math.max(b, mc.player.getY());
			return mc.player.getZ() > 3.4D ? (b < -58.95D ? OK : "jumped to " + b) : null;
		});
		add("Spider", c("fill -3 -60 3 3 -50 3 stone"), then(on("Spider"), hold(fwd)), t -> bool(mc.player.getY() > -56.0D));
		add("HighJump", c(), then(on("HighJump"), hold(jump)), t -> bool(mc.player.getY() > -55.0D));
		add("AirJump", c("tp @s 0.5 -50 0.5"), on("AirJump"), t -> {
			if (t == 12) {
				a = mc.player.getY();
				jump.setDown(true);
			}
			return t < 15 ? null : (mc.player.getY() > a + 0.5D ? OK : (t > 20 ? "no jump from " + a + ", now " + where() : null));
		});
		add("Jetpack", c(), then(on("Jetpack"), hold(jump)), t -> bool(mc.player.getY() > -54.0D));
		add("Jesus", c("fill -8 -61 2 8 -61 10 water"), then(on("Jesus"), hold(fwd)), t -> mc.player.isInWater() ? "in the water at " + where()
				: bool(mc.player.getZ() > 6.0D));
		add("SafeWalk", c("fill -12 -63 2 12 -61 12 air"), then(on("SafeWalk"), hold(fwd)), t -> mc.player.getY() < -60.5D ? "fell at " + where()
				: bool(t > 50 && mc.player.getZ() > 2.0D));
		add("Parkour", c("fill -12 -63 3 12 -61 4 air"), then(on("Parkour", "AutoSprint"), hold(fwd)), t -> mc.player.getY() < -60.5D ? "fell at " + where()
				: bool(mc.player.getZ() > 5.5D));
		add("NoWeb", c("fill -1 -60 2 1 -59 9 cobweb"), then(on("NoWeb"), hold(fwd)), t -> mc.player.getZ() > 6.0D ? OK
				: (t > 60 ? "stuck at " + where() : null));
		add("NoSlowdown", c("give @s golden_apple 3"), () -> {
			on("NoSlowdown").run();
			fwd.setDown(true);
			mc.options.keyUse.setDown(true);
			mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
		}, t -> {
			double v = mc.player.getZ() - a;
			a = mc.player.getZ();
			return t < 20 ? null : (!mc.player.isUsingItem() ? "not eating" : (v > 0.15D ? OK : "only " + v + " blocks per tick"));
		});
		add("AntiPush", c(), then(on("AntiPush"), () -> command(ZOMBIE.replace("3.5", "0.9"))), t -> zombie() == null || ++a < 30.0D ? null
				: (Math.abs(mc.player.getX() - 0.5D) + Math.abs(mc.player.getZ() - 0.5D) < 0.05D ? OK : "pushed to " + where()));
		add("HoleSnap", c("fill 2 -62 -1 4 -62 1 obsidian", "fill 2 -61 -1 4 -61 1 obsidian", "setblock 3 -61 0 air"), on("HoleSnap"),
				t -> bool(mc.player.getX() > 3.2D && mc.player.getY() < -60.5D));
		add("Goto", c(), () -> FluxusClient.onChat(".goto 0 9"), t -> bool(mc.player.getZ() > 6.0D));
		add("AutoWalk", c(), on("AutoWalk"), t -> bool(mc.player.getZ() > 4.0D));
		add("Freecam", c(), then(on("Freecam"), hold(fwd)), t -> t < 20 ? null
				: (FluxusClient.cameraPos().z > 8.0D && Math.abs(mc.player.getZ() - 0.5D) < 0.05D ? OK
						: (t > 60 ? "camera " + FluxusClient.cameraPos() + ", you " + where() : null)));

		// combat
		add("Killaura", c(ZOMBIE), on("Killaura"), t -> hurt());
		add("Killaura through a wall", c(ZOMBIE, "fill -2 -60 2 2 -57 2 stone"), on("Killaura"), t -> hurt());
		add("MultiAura", c(ZOMBIE), on("MultiAura"), t -> hurt());
		add("ClickAura", c(ZOMBIE), then(on("ClickAura"), hold(mc.options.keyAttack)), t -> hurt());
		add("TriggerBot", c(ZOMBIE), on("TriggerBot"), t -> hurt());
		add("Reach", c(ZOMBIE.replace("3.5", "6.2")), then(on("Reach", "TriggerBot"), () -> FluxusClient.onChat(".set triggerbot range 6")), t -> hurt());
		add("AimAssist", c(ZOMBIE.replace("0.5 -60", "2.5 -60")), on("AimAssist"), t -> bool(mc.player.getYRot() < -20.0F));
		add("Criticals", c(ZOMBIE), on("Killaura", "Criticals"), t -> {
			LivingEntity z = zombie();
			float lost = z == null ? 20.0F : 20.0F - z.getHealth();
			return lost <= 0.0F ? null : (lost > 1.15F ? OK : "a hit took only " + lost);
		});
		add("AutoSword", c(ZOMBIE, "give @s stone 1", "give @s wooden_sword 1", "give @s diamond_sword 1"), on("Killaura", "AutoSword"),
				t -> bool(mc.player.getMainHandItem().getItem() == Items.DIAMOND_SWORD));
		add("AutoArmor", c("give @s iron_chestplate", "give @s diamond_chestplate", "give @s iron_boots"), on("AutoArmor"),
				t -> bool(mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.DIAMOND_CHESTPLATE
						&& mc.player.getItemBySlot(EquipmentSlot.FEET).getItem() == Items.IRON_BOOTS));
		add("AutoTotem", c("give @s totem_of_undying"), on("AutoTotem"),
				t -> bool(mc.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING));
		add("AntiKnockback", c(ZOMBIE), on("AntiKnockback"), t -> {
			if (t == 1) {
				command("damage @s 2 minecraft:mob_attack by @e[type=husk,limit=1]");
			}
			if (mc.player.getHealth() >= 20.0F) {
				return null;
			}
			a += 1.0D;
			return a < 15.0D ? null : (Math.abs(mc.player.getZ() - 0.5D) < 0.05D ? OK : "pushed to " + where());
		});
		add("Surround", c("give @s obsidian 64"), on("Surround"), t -> bool(block(1, -60, 0, Blocks.OBSIDIAN) && block(-1, -60, 0, Blocks.OBSIDIAN)
				&& block(0, -60, 1, Blocks.OBSIDIAN) && block(0, -60, -1, Blocks.OBSIDIAN)));
		add("HoleFiller", c("give @s obsidian 64", "fill 1 -62 1 3 -61 3 obsidian", "setblock 2 -61 2 air"),
				then(() -> FluxusClient.onChat(".set holefiller onlynearenemies false"), on("HoleFiller")), t -> bool(block(2, -61, 2, Blocks.OBSIDIAN)));
		add("CrystalAura", c("fill -4 -61 1 4 -61 8 obsidian", "give @s end_crystal 16", "effect give @s resistance 60 2 true",
				"item replace entity @s armor.head with diamond_helmet[enchantments={protection:4}]",
				"item replace entity @s armor.chest with diamond_chestplate[enchantments={protection:4}]",
				"item replace entity @s armor.legs with diamond_leggings[enchantments={protection:4}]",
				"item replace entity @s armor.feet with diamond_boots[enchantments={protection:4}]",
				ZOMBIE.replace("3.5", "5.5")), then(() -> FluxusClient.onChat(".set crystalaura hostilemobs true"), on("CrystalAura")), t -> {
					for (Entity e : mc.level.entitiesForRendering()) {
						if (e instanceof EndCrystal) {
							a = 1.0D;
						}
					}
					String s = hurt();
					return s == null ? null : (a > 0.0D ? s : "hurt, but no crystal was seen");
				});
		add("AutoGapple", c("give @s stone 1", "give @s golden_apple 3"), then(on("AutoGapple"), () -> command("damage @s 14")),
				t -> bool(mc.player.hasEffect(MobEffects.ABSORPTION)));
		add("AutoXP", c("give @s experience_bottle 8",
				"item replace entity @s armor.chest with diamond_chestplate[damage=400,enchantments={mending:1}]"), on("AutoXP"),
				t -> bool(mc.player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() < 400));

		// player
		add("AutoTool", c("setblock 0 -59 2 stone", "give @s wooden_sword", "give @s diamond_shovel", "give @s diamond_pickaxe"),
				then(on("AutoTool"), hold(mc.options.keyAttack)), t -> {
					// the attack key only counts with the mouse captured, so the block is started by hand
					mc.gameMode.continueDestroyBlock(new BlockPos(0, -59, 2), Direction.NORTH);
					return bool(mc.player.getMainHandItem().getItem() == Items.DIAMOND_PICKAXE);
				});
		add("Nuker", c("fill 1 -60 2 2 -59 3 dirt"), then(() -> FluxusClient.onChat(".set nuker mode flat"), on("Nuker")),
				t -> bool(block(1, -60, 2, Blocks.AIR) || block(2, -60, 2, Blocks.AIR) || block(1, -59, 2, Blocks.AIR)));
		add("ScaffoldWalk", c("fill -12 -63 2 12 -61 12 air", "give @s stone 64"), then(on("ScaffoldWalk"), hold(fwd)),
				t -> mc.player.getY() < -60.5D ? "fell at " + where() : bool(mc.player.getZ() > 6.0D));
		add("AutoEat", c("give @s stone 1", "give @s bread 16", "effect give @s hunger 8 255 true"), on("AutoEat"), t -> {
			int food = mc.player.getFoodData().getFoodLevel();
			if (a == 0.0D || (double) food < a) {
				a = (double) food;
			}
			return bool(a < 15.0D && (double) food > a);
		});
		add("AutoSteal", c("setblock 0 -60 2 chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:3},{Slot:9b,id:\"minecraft:emerald\",count:2}]}"),
				() -> {
					on("AutoSteal").run();
					BlockPos p = new BlockPos(0, -60, 2);
					mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.NORTH, p, false));
				}, t -> bool(has(Items.DIAMOND) && has(Items.EMERALD)));
		add("Replenish", c("item replace entity @s hotbar.0 with stone 5", "item replace entity @s inventory.3 with stone 40"), on("Replenish"),
				t -> bool(mc.player.getInventory().getItem(0).getCount() > 16));
		add("AutoFish", c("fill -3 -62 3 3 -61 8 water", "give @s fishing_rod"), on("AutoFish"), t -> bool(mc.player.fishing != null));
		add("FastBreak", c("setblock 0 -59 2 dirt"), on("FastBreak"), t -> {
			mc.gameMode.continueDestroyBlock(new BlockPos(0, -59, 2), Direction.NORTH);
			if (!block(0, -59, 2, Blocks.AIR)) {
				return t > 60 ? "not broken after 60 ticks" : null;
			}
			if (a == 0.0D) {
				a = (double) t;
			}
			// still gone two seconds later: the server agreed
			return (double) t < a + 40.0D ? null : (a < 14.0D ? OK : "took " + (int) a + " ticks");
		});
		add("FakePlayer", c(), on("FakePlayer"), t -> t < 10 ? null : (mc.level.getEntity(-7331) != null ? OK : "no body in the world"));
		add("Timer", c(), then(on("Timer"), hold(fwd)), t -> t < 40 ? null
				: ((double) (System.currentTimeMillis() - since) < 1800.0D ? OK : "40 ticks took " + (System.currentTimeMillis() - since) + " ms"));
		add("AutoRespawn", c(), then(on("AutoRespawn"), () -> command("kill @s")), t -> {
			if (mc.player.isDeadOrDying()) {
				a = 1.0D;
			}
			return bool(a == 1.0D && !mc.player.isDeadOrDying());
		});

		// pictures
		add("picture sky", c("tp @s 0.5 -60 0.5 0 -25"), () -> {
		}, picture("sky"));
		add("picture esp", c(ZOMBIE.replace("3.5", "7.5"), "summon cow 3.5 -60 7.5 {NoAI:1b,Silent:1b}", "setblock -3 -60 7 chest",
				"fill -6 -60 5 6 -58 5 stone", "summon item -1.5 -60 7.5 {Item:{id:\"minecraft:diamond\",count:1}}"),
				on("MobESP", "ChestESP", "ItemESP", "Tracers"), picture("esp"));
		add("picture oreesp", c("setblock 2 -62 5 diamond_ore", "setblock -2 -62 5 gold_ore", "setblock 0 -62 7 emerald_ore",
				"tp @s 0.5 -60 0.5 0 25"), on("OreESP"), picture("oreesp"));
		add("picture fakeplayer", c(), () -> {
			on("FakePlayer", "NameTags", "PlayerESP").run();
			mc.player.setPos(0.5D, -60.0D, -3.5D);
		}, picture("fakeplayer"));
		add("picture killaura", c(ZOMBIE, "effect give @e[type=husk] resistance 60 4 true"), on("Killaura"), picture("killaura"));
		add("picture chams", c(ZOMBIE.replace("3.5", "7.5"), "fill -6 -60 5 6 -57 5 stone"), then(() -> FluxusClient.onChat(".set chams mobs true"), on("Chams")), picture("chams"));
		add("picture cape", c(), () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), picture("cape"));
		add("picture trajectories", c("give @s bow", "tp @s 0.5 -60 0.5 0 -20", "fill -6 -60 12 6 -50 12 stone"), on("Trajectories", "HoleESP", "BlockHighlight"), picture("trajectories"));
	}

	/** up in the air, then still there 30 ticks later */
	private static String hovers(int t) {
		if (a == 0.0D) {
			if (mc.player.getY() > -56.0D) {
				a = (double) t;
				b = mc.player.getY();
			}
			return null;
		}
		return (double) t < a + 30.0D ? null : (mc.player.getY() > b - 0.5D ? OK : "sank from " + b + " to " + where());
	}

	/** you were up in the air and have been on the floor for a while, so the damage had time to arrive */
	private static boolean landed() {
		if (a == 0.0D) {
			a = mc.player.getY() > -50.0D ? 1.0D : 0.0D;
		} else if (mc.player.onGround() && mc.player.getY() < -59.9D) {
			b += 1.0D;
		}
		return b > 30.0D;
	}

	private static String zero() {
		b = 0.0D;
		return null;
	}

	private static String hurt() {
		LivingEntity z = zombie();
		if (z == null) {
			// it was there when the step began, give a slow server a moment before calling it dead
			return bool(b > 0.0D);
		}
		b = 1.0D;
		return bool(z.getHealth() < 20.0F);
	}

}
