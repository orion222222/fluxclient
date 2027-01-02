package net.fluxus;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.fluxus.gui.ClickGui;
import net.fluxus.gui.Hud;
import net.fluxus.gui.HudEditor;
import net.fluxus.gui.Pen;
import net.fluxus.hacks.BlockHacks;
import net.fluxus.hacks.CombatHacks;
import net.fluxus.hacks.CrystalHacks;
import net.fluxus.hacks.ItemHacks;
import net.fluxus.hacks.MovementHacks;
import net.fluxus.hacks.RenderHacks;
import net.fluxus.hacks.TeamHacks;
import net.fluxus.module.Mod;
import net.fluxus.setting.Setting;
import net.fluxus.util.Keys;
import net.fluxus.util.SelfTest;
import net.fluxus.util.Targeting;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.Vec3;

/**
 * Entry point of FluxusXP on 26.2. The game calls the static hooks below, see build/game_edits.py. Only classes
 * that exist in the client alone may call them: the singleplayer server is a separate program in this version.
 */
public final class FluxusClient {

	public static final String NAME = "FluxusXP";
	public static final String VERSION = "3.0";

	private static final String CONFIG_KEY = "fluxusxp26_config";
	private static final String FRIENDS_KEY = "fluxusxp26_friends";
	private static final String PROFILES_KEY = "fluxusxp26_profiles";
	private static final String PROFILE_PREFIX = "fluxusxp26_profile_";

	public static final List<Mod> modules = new ArrayList<Mod>();

	// direct references for the hooks and for modules that work together
	public static MovementHacks.Glide glide;
	public static MovementHacks.HighJump highJump;
	public static MovementHacks.SafeWalk safeWalk;
	public static MovementHacks.NoSlowdown noSlowdown;
	public static MovementHacks.NoWeb noWeb;
	public static MovementHacks.Step step;
	public static MovementHacks.Jesus jesus;
	public static MovementHacks.AntiPush antiPush;
	public static MovementHacks.ElytraFly elytraFly;
	public static MovementHacks.Goto gotoMod;
	public static ItemHacks.AutoEat autoEat;
	public static ItemHacks.TimerHack timer;
	public static ItemHacks.Console console;
	public static ItemHacks.Rotations rotations;
	public static CombatHacks.Killaura killaura;
	public static CombatHacks.AntiKnockback antiKnockback;
	public static CombatHacks.Reach reach;
	public static CombatHacks.Hitbox hitbox;
	public static CombatHacks.AutoSword autoSword;
	public static TeamHacks.Teams teams;
	public static CrystalHacks.AutoGapple autoGapple;
	public static BlockHacks.FastBreak fastBreak;
	public static BlockHacks.AutoTool autoTool;
	public static RenderHacks.Fullbright fullbright;
	public static RenderHacks.HudMod hud;
	public static RenderHacks.NameTags nameTags;
	public static RenderHacks.HealthTags healthTags;
	public static RenderHacks.Freecam freecam;
	public static RenderHacks.Chams chams;
	public static RenderHacks.ViewModel viewModel;
	public static RenderHacks.Skybox skybox;
	public static RenderHacks.Cape cape;

	// a turn that only the server sees, between onPreMotion and onPostMotion
	private static boolean faking;
	private static boolean wasAiming;
	private static boolean aimed;
	private static boolean swapped;
	private static float fakeStep;
	private static float fakeYaw;
	private static float fakePitch;
	private static float realYaw;
	private static float realPitch;
	private static float curYaw;
	private static float curPitch;
	private static Vec3 cameraPos = Vec3.ZERO;
	private static Vec3 cameraLook = Vec3.ZERO;

	private static boolean ready;
	private static boolean loading;
	private static LocalPlayer lastPlayer;
	/** set by .hud: the chat closes the screen that is open after a command, so the editor has to wait */
	private static boolean openEditor;
	private static final long[] CLICKS = new long[32];
	private static int clickCount;

	private static final int LOG_MAX = 80;
	private static final String[] LOG = new String[LOG_MAX];
	private static int logCount;
	private static final long LOG_START = System.currentTimeMillis();

	private static final Set<String> friends = new TreeSet<String>();
	public static String commandPrefix = ".";

	private FluxusClient() {
	}

	// ----------------------------------------------------------------- lifecycle

	public static void init() {
		if (ready) {
			return;
		}
		loading = true;
		register(teams = new TeamHacks.Teams());
		register(killaura = new CombatHacks.Killaura());
		register(new CombatHacks.MultiAura());
		register(new CombatHacks.ClickAura());
		register(new CombatHacks.TriggerBot());
		register(new CombatHacks.AimAssist());
		register(new CombatHacks.Criticals());
		register(antiKnockback = new CombatHacks.AntiKnockback());
		register(reach = new CombatHacks.Reach());
		register(hitbox = new CombatHacks.Hitbox());
		register(autoSword = new CombatHacks.AutoSword());
		register(new CombatHacks.AutoArmor());
		register(new CombatHacks.AutoTotem());
		register(new CrystalHacks.CrystalAura());
		register(new CrystalHacks.Surround());
		register(new CrystalHacks.HoleFiller());
		register(new CrystalHacks.BedBomber());
		register(autoGapple = new CrystalHacks.AutoGapple());
		register(new CrystalHacks.AutoXP());

		register(new MovementHacks.Flight());
		register(new MovementHacks.CreativeFlight());
		register(new MovementHacks.Jetpack());
		register(glide = new MovementHacks.Glide());
		register(new MovementHacks.SpeedHack());
		register(new MovementHacks.BunnyHop());
		register(new MovementHacks.Strafe());
		register(new MovementHacks.AutoSprint());
		register(new MovementHacks.AutoWalk());
		register(step = new MovementHacks.Step());
		register(new MovementHacks.FastFall());
		register(elytraFly = new MovementHacks.ElytraFly());
		register(new MovementHacks.AirJump());
		register(new MovementHacks.NoJumpDelay());
		register(antiPush = new MovementHacks.AntiPush());
		register(new MovementHacks.NoFall());
		register(jesus = new MovementHacks.Jesus());
		register(new MovementHacks.Dolphin());
		register(new MovementHacks.Spider());
		register(new MovementHacks.FastLadder());
		register(highJump = new MovementHacks.HighJump());
		register(safeWalk = new MovementHacks.SafeWalk());
		register(new MovementHacks.Parkour());
		register(noSlowdown = new MovementHacks.NoSlowdown());
		register(noWeb = new MovementHacks.NoWeb());
		register(new MovementHacks.InvWalk());
		register(new MovementHacks.HoleSnap());
		register(gotoMod = new MovementHacks.Goto());

		register(fullbright = new RenderHacks.Fullbright());
		register(new RenderHacks.PlayerESP());
		register(new RenderHacks.MobESP());
		register(new RenderHacks.ItemESP());
		register(new RenderHacks.ChestESP());
		register(new RenderHacks.OreESP());
		register(new RenderHacks.HoleESP());
		register(new RenderHacks.Tracers());
		register(chams = new RenderHacks.Chams());
		register(nameTags = new RenderHacks.NameTags());
		register(healthTags = new RenderHacks.HealthTags());
		register(new RenderHacks.Trajectories());
		register(new RenderHacks.BlockHighlight());
		register(freecam = new RenderHacks.Freecam());
		register(new RenderHacks.FakePlayer());
		register(viewModel = new RenderHacks.ViewModel());
		register(new RenderHacks.VisualRotations());
		register(new RenderHacks.SmoothCam());
		register(new RenderHacks.Switch("NoFog", "Removes distance fog"));
		register(new RenderHacks.Switch("NoWeather", "Hides rain and snow"));
		register(new RenderHacks.Switch("NoHurtcam", "Stops the camera shake when you get hurt"));
		register(new RenderHacks.Switch("NoFireOverlay", "Hides the flames when you are burning"));
		register(new RenderHacks.Switch("NoPumpkin", "Hides the overlay of a worn pumpkin"));
		register(new RenderHacks.Switch("AntiBlind", "Ignores blindness and darkness"));
		register(new RenderHacks.Switch("CameraNoClip", "Third person camera passes through walls"));
		register(skybox = new RenderHacks.Skybox());
		register(cape = new RenderHacks.Cape());
		register(hud = new RenderHacks.HudMod());

		register(new ItemHacks.FastPlace());
		register(fastBreak = new BlockHacks.FastBreak());
		register(autoTool = new BlockHacks.AutoTool());
		register(new BlockHacks.AutoMine());
		register(new BlockHacks.Nuker());
		register(new BlockHacks.ScaffoldWalk());
		register(autoEat = new ItemHacks.AutoEat());
		register(new ItemHacks.Replenish());
		register(new ItemHacks.AutoSteal());
		register(new ItemHacks.AutoFish());

		register(timer = new ItemHacks.TimerHack());
		register(rotations = new ItemHacks.Rotations());
		register(new ItemHacks.AutoRespawn());
		register(new ItemHacks.AntiAFK());
		register(new ItemHacks.Panic());
		register(console = new ItemHacks.Console());

		ready = true;
		loadConfig();
		loadFriends();
		loading = false;
	}

	private static void register(Mod m) {
		modules.add(m);
		BY_NAME.put(m.name, m);
	}

	public static Mod getModule(String name) {
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.name.equalsIgnoreCase(name)) {
				return m;
			}
		}
		return null;
	}

	/** add a line to the dev console */
	public static void log(String line) {
		long t = System.currentTimeMillis() - LOG_START;
		long tenths = t / 100L;
		LOG[logCount % LOG_MAX] = "[" + (tenths / 10L) + "." + (tenths % 10L) + "] " + line;
		++logCount;
	}

	/** the console lines in order, oldest first */
	public static String[] logLines() {
		int n = Math.min(logCount, LOG_MAX);
		String[] out = new String[n];
		int start = logCount - n;
		for (int i = 0; i < n; ++i) {
			out[i] = LOG[(start + i) % LOG_MAX];
		}
		return out;
	}

	public static boolean isLoading() {
		return loading;
	}

	/** switches a conflicting module off */
	public static void disable(String name) {
		Mod m = getModule(name);
		if (m != null) {
			m.setEnabled(false);
		}
	}

	/** slot numbers of the player's own inventory are only right while no other container is open */
	public static boolean ownInventory() {
		LocalPlayer p = Minecraft.getInstance().player;
		return p.containerMenu == p.inventoryMenu;
	}

	/** click in the player's open container */
	public static void click(int slot, int button, ContainerInput type) {
		Minecraft mc = Minecraft.getInstance();
		mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, type, mc.player);
	}

	// --------------------------------------------------------------------- hooks

	/** once per client tick while the game isn't paused */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (!ready || mc.level == null || mc.player == null) {
			return;
		}
		SelfTest.tick();
		if (openEditor) {
			openEditor = false;
			mc.gui.setScreen(new HudEditor(null));
		}
		if (mc.player != lastPlayer) {
			lastPlayer = mc.player;
			for (int i = 0; i < modules.size(); ++i) {
				Mod m = modules.get(i);
				if (m.isEnabled()) {
					m.runNewPlayer();
				}
			}
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runTick();
			}
		}
	}

	/** right before the local player updates */
	public static void preUpdate() {
		if (!ready) {
			return;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runPreUpdate();
			}
		}
	}

	/** before the movement packet is sent */
	public static void preMotion() {
		if (!ready) {
			return;
		}
		LocalPlayer p = Minecraft.getInstance().player;
		faking = false;
		aimed = false;
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runPreMotion();
			}
		}
		realYaw = p.getYRot();
		realPitch = p.getXRot();
		if (faking) {
			applyFakeRotation(p);
			swapped = true;
		}
		wasAiming = faking;
	}

	/** after the movement packet was sent */
	public static void postMotion() {
		if (!ready) {
			return;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runPostMotion();
			}
		}
		if (swapped) {
			swapped = false;
			LocalPlayer p = Minecraft.getInstance().player;
			p.setYRot(realYaw);
			p.setXRot(realPitch);
		}
		faking = false;
	}

	/**
	 * Looks at a point for the server only, call it from onPreMotion. False if another module already turned you
	 * in this tick.
	 */
	public static boolean faceServerSide(Vec3 point) {
		return faceServerSide(point, 0.0F);
	}

	/** maxStep limits the turn in degrees per tick, 0 for no limit; see aimed() */
	public static boolean faceServerSide(Vec3 point, float maxStep) {
		if (faking) {
			return false;
		}
		float[] r = Targeting.rotationsTo(Minecraft.getInstance().player, point);
		fakeYaw = r[0];
		fakePitch = r[1];
		fakeStep = maxStep;
		faking = true;
		return true;
	}

	public static boolean slowTurns() {
		return on(rotations) && rotations.step() < 180.0F;
	}

	/** in onPostMotion: the turn reached the point */
	public static boolean aimed() {
		return aimed;
	}

	private static void applyFakeRotation(LocalPlayer p) {
		float step = fakeStep > 0.0F ? fakeStep : 360.0F;
		if (on(rotations)) {
			step = Math.min(step, rotations.step());
		}
		if (!wasAiming) {
			curYaw = realYaw;
			curPitch = realPitch;
		}
		curYaw = approach(curYaw, fakeYaw, step);
		curPitch = Math.max(-90.0F, Math.min(90.0F, approach(curPitch, fakePitch, step)));
		aimed = Math.abs(Targeting.wrap(fakeYaw - curYaw)) < 1.0F && Math.abs(fakePitch - curPitch) < 1.0F;
		p.setYRot(curYaw);
		p.setXRot(curPitch);
	}

	private static float approach(float cur, float target, float step) {
		float d = Targeting.wrap(target - cur);
		return cur + Math.max(-step, Math.min(step, d));
	}

	// -------------------------------------------------------------------- combat

	/** before a hit goes out. True stops it */
	public static boolean onAttack(Entity target) {
		if (!ready) {
			return false;
		}
		if (on(teams) && teams.blocksHit(target)) {
			return true;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runAttack(target);
			}
		}
		return false;
	}

	/** never hurt by any module: friends, and teammates while Teams is on */
	public static boolean isProtected(Entity e) {
		return isFriend(e) || on(teams) && teams.isMate(e);
	}

	/** true if the middle click was used up */
	public static boolean middleClick() {
		return ready && on(teams) && Minecraft.getInstance().player != null && teams.middleClick();
	}

	/** false if Teams says that a blast there would hurt a friend or teammate */
	public static boolean blastAllowed(Vec3 c, float size) {
		return !on(teams) || teams.allowsBlast(c, size);
	}

	/** before a block is hit */
	public static void onMine(BlockPos pos) {
		if (ready && autoTool != null) {
			autoTool.equip(pos);
		}
	}

	/** the progress at which a block counts as broken, 1 without FastBreak */
	public static float breakAt() {
		return on(fastBreak) ? fastBreak.threshold() : 1.0F;
	}

	public static double reach(double vanilla) {
		return on(reach) ? reach.apply(vanilla) : vanilla;
	}

	/** extra size of what you can aim at */
	public static float hitbox(Entity e, float vanilla) {
		return on(hitbox) ? vanilla + hitbox.expansion(e) : vanilla;
	}

	/** the server set your speed: a hit. AntiKnockback keeps part of what you had */
	public static Vec3 knockback(Entity e, Vec3 motion) {
		if (!on(antiKnockback) || e != Minecraft.getInstance().player) {
			return motion;
		}
		Vec3 had = e.getDeltaMovement();
		double h = antiKnockback.horizontal();
		double v = antiKnockback.vertical();
		return new Vec3(had.x + (motion.x - had.x) * h, had.y + (motion.y - had.y) * v, had.z + (motion.z - had.z) * h);
	}

	/** an explosion adds to your speed */
	public static Vec3 blast(Vec3 push) {
		return on(antiKnockback) ? new Vec3(push.x * antiKnockback.horizontal(), push.y * antiKnockback.vertical(),
				push.z * antiKnockback.horizontal()) : push;
	}

	// -------------------------------------------------------------------- render

	/** once per frame, while the game collects what it draws into the world */
	public static void render3D(Vec3 camera, float yaw, float pitch, float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		if (!ready || mc.level == null || mc.player == null) {
			return;
		}
		cameraPos = camera;
		cameraLook = Vec3.directionFromRotation(pitch, yaw);
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runRender3D(partialTicks);
			}
		}
	}

	public static Vec3 cameraPos() {
		return cameraPos;
	}

	/** a point straight ahead where lines to things start */
	public static Vec3 crosshair() {
		return cameraPos.add(cameraLook.scale(0.3D));
	}

	public static boolean freecamActive() {
		return freecam != null && freecam.active();
	}

	/** before the camera is placed for this frame */
	public static void followMouse() {
		if (freecamActive()) {
			freecam.followMouse();
		}
	}

	public static boolean glows(Entity e) {
		return on(chams) && chams.glows(e);
	}

	public static boolean hidesNameTag(Entity e) {
		return on(nameTags) && nameTags.replaces(e);
	}

	public static Component nameTag(Entity e, Component name) {
		return on(healthTags) ? healthTags.tag(e, name) : name;
	}

	public static RenderHacks.ViewModel viewModel() {
		return on(viewModel) ? viewModel : null;
	}

	public static RenderHacks.Skybox skybox() {
		return on(skybox) ? skybox : null;
	}

	public static boolean hidesClouds() {
		return skybox != null && skybox.hidesClouds();
	}

	public static PlayerSkin skin(AbstractClientPlayer p, PlayerSkin skin) {
		return on(cape) ? cape.dress(p, skin) : skin;
	}

	/** a press of the attack button */
	public static void onClick() {
		CLICKS[clickCount++ % CLICKS.length] = System.currentTimeMillis();
	}

	public static int clicksPerSecond() {
		long since = System.currentTimeMillis() - 1000L;
		int n = 0;
		for (int i = 0; i < CLICKS.length; ++i) {
			if (CLICKS[i] > since) {
				++n;
			}
		}
		return n;
	}

	/** on top of the game's own overlay */
	public static void renderHud(GuiGraphicsExtractor graphics) {
		if (!ready) {
			return;
		}
		Pen pen = Pen.begin(graphics);
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runRender2D(width, height);
			}
		}
		Hud.render(pen, width, height);
	}

	private static final Map<String, Mod> BY_NAME = new HashMap<String, Mod>();

	/** is the module with exactly this name on */
	public static boolean on(String name) {
		return on(BY_NAME.get(name));
	}

	/** third person shows the turn that only the server sees */
	public static boolean showsServerView(Entity e) {
		return wasAiming && e == Minecraft.getInstance().player && on("VisualRotations");
	}

	public static float serverYaw() {
		return curYaw;
	}

	public static float serverPitch() {
		return curPitch;
	}

	private static boolean on(Mod m) {
		return m != null && m.isEnabled();
	}

	/** multiplier for the game clock, 1 when Timer is off */
	public static float timerSpeed() {
		Minecraft mc = Minecraft.getInstance();
		return on(timer) && mc.level != null && mc.player != null ? timer.speed() : 1.0F;
	}

	public static float gamma(float vanilla) {
		return fullbright != null && fullbright.gamma() ? 16.0F : vanilla;
	}

	public static float jumpPower(float vanilla) {
		return on(highJump) ? highJump.jumpMotion() : vanilla;
	}

	public static float stepHeight(float vanilla) {
		return on(step) ? Math.max(vanilla, step.height()) : vanilla;
	}

	public static float airSpeed(float vanilla) {
		return on(glide) ? glide.airSpeed(vanilla) : vanilla;
	}

	public static boolean safeWalk() {
		return on(safeWalk);
	}

	public static boolean noSlowdown() {
		return on(noSlowdown);
	}

	public static boolean elytraFly() {
		return on(elytraFly);
	}

	public static boolean noWeb() {
		return on(noWeb);
	}

	public static boolean walkOnFluid() {
		return on(jesus) && jesus.solid();
	}

	/** kind: 0 entities, 1 blocks, 2 water */
	public static boolean noPush(int kind) {
		return on(antiPush) && antiPush.blocks(kind);
	}

	// ---------------------------------------------------------------------- keys

	/** every key event the game gets; action 1 is a fresh press. True if the game must not see it */
	public static boolean onKey(int key, int action) {
		Minecraft mc = Minecraft.getInstance();
		if (!ready || action != 1 || key <= 0 || mc.level == null || mc.player == null) {
			return false;
		}
		if (key == Keys.RIGHT_SHIFT) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(new ClickGui());
				return true;
			}
			if (mc.gui.screen() instanceof ClickGui && !((ClickGui) mc.gui.screen()).isTyping()) {
				mc.gui.setScreen(null);
				return true;
			}
			return false;
		}
		if (mc.gui.screen() != null) {
			return false;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.getKey() == key) {
				m.toggle();
				saveConfig();
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ friends

	public static boolean isFriend(Entity e) {
		return e instanceof Player && friends.contains(((Player) e).getGameProfile().name().toLowerCase());
	}

	public static boolean addFriend(String name) {
		boolean added = friends.add(name.toLowerCase());
		if (added) {
			saveFriends();
		}
		return added;
	}

	public static boolean removeFriend(String name) {
		boolean removed = friends.remove(name.toLowerCase());
		if (removed) {
			saveFriends();
		}
		return removed;
	}

	private static void saveFriends() {
		StringBuilder sb = new StringBuilder();
		for (String f : friends) {
			if (sb.length() > 0) {
				sb.append(',');
			}
			sb.append(f);
		}
		EagRuntime.setStorage(FRIENDS_KEY, sb.toString().getBytes(StandardCharsets.UTF_8));
	}

	private static void loadFriends() {
		try {
			byte[] d = EagRuntime.getStorage(FRIENDS_KEY);
			if (d == null || d.length == 0) {
				return;
			}
			String[] parts = new String(d, StandardCharsets.UTF_8).split(",");
			for (int i = 0; i < parts.length; ++i) {
				if (!parts[i].isEmpty()) {
					friends.add(parts[i]);
				}
			}
		} catch (Throwable t) {
			log("friends load FAILED: " + t);
		}
	}

	// ----------------------------------------------------------------- profiles

	private static String serializeConfig() {
		StringBuilder sb = new StringBuilder();
		sb.append("client.prefix=").append(commandPrefix).append('\n');
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			sb.append(m.name).append(".enabled=").append(m.isEnabled() && !m.sessionOnly ? "1" : "0").append('\n');
			sb.append(m.name).append(".key=").append(m.getKey()).append('\n');
			for (int j = 0; j < m.settings.size(); ++j) {
				Setting s = m.settings.get(j);
				sb.append(m.name).append('.').append(s.name).append('=').append(s.serialize()).append('\n');
			}
		}
		return sb.toString();
	}

	private static void applyConfig(String data) {
		String[] lines = data.split("\n");
		// settings first, so that a module starts with its own values
		applyLines(lines, false);
		applyLines(lines, true);
	}

	private static void applyLines(String[] lines, boolean enable) {
		for (int i = 0; i < lines.length; ++i) {
			String line = lines[i];
			int eq = line.lastIndexOf('=');
			int dot = line.indexOf('.');
			if (eq <= 0 || dot <= 0 || dot > eq) {
				continue;
			}
			if (!enable && line.startsWith("client.prefix=") && line.length() > 14) {
				commandPrefix = line.substring(14);
				continue;
			}
			Mod m = getModule(line.substring(0, dot));
			if (m == null) {
				continue;
			}
			String prop = line.substring(dot + 1, eq);
			String value = line.substring(eq + 1).trim();
			if ("enabled".equals(prop)) {
				if (enable) {
					m.setEnabled("1".equals(value));
				}
			} else if (enable) {
				continue;
			} else if ("key".equals(prop)) {
				try {
					m.setKey(Integer.parseInt(value));
				} catch (NumberFormatException e) {
					// keep default
				}
			} else {
				for (int j = 0; j < m.settings.size(); ++j) {
					Setting s = m.settings.get(j);
					if (s.name.equals(prop)) {
						s.deserialize(value);
						m.onSettingChanged(s);
						break;
					}
				}
			}
		}
	}

	public static boolean saveProfile(String name) {
		try {
			EagRuntime.setStorage(PROFILE_PREFIX + name, serializeConfig().getBytes(StandardCharsets.UTF_8));
			if (!profileNames().contains(name)) {
				String list = profileList();
				EagRuntime.setStorage(PROFILES_KEY,
						(list.isEmpty() ? name : list + "," + name).getBytes(StandardCharsets.UTF_8));
			}
			return true;
		} catch (Throwable t) {
			log("profile save FAILED: " + t);
			return false;
		}
	}

	public static boolean loadProfile(String name) {
		byte[] d = EagRuntime.getStorage(PROFILE_PREFIX + name);
		if (d == null || d.length == 0) {
			return false;
		}
		applyConfig(new String(d, StandardCharsets.UTF_8));
		saveConfig();
		return true;
	}

	private static String profileList() {
		byte[] d = EagRuntime.getStorage(PROFILES_KEY);
		return d == null || d.length == 0 ? "" : new String(d, StandardCharsets.UTF_8);
	}

	public static List<String> profileNames() {
		List<String> out = new ArrayList<String>();
		String list = profileList();
		if (!list.isEmpty()) {
			String[] parts = list.split(",");
			for (int i = 0; i < parts.length; ++i) {
				if (!parts[i].isEmpty()) {
					out.add(parts[i]);
				}
			}
		}
		return out;
	}

	// ---------------------------------------------------------------- commands

	public static void chat(String s) {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.hud.getChat().addClientSystemMessage(
				Component.literal("\u00a78[\u00a7fFluxusXP\u00a78]\u00a77 " + s));
	}

	public static boolean onChat(String message) {
		if (!ready || message == null || !message.startsWith(commandPrefix)
				|| message.length() <= commandPrefix.length()) {
			return false;
		}
		// "..." or ".5" is ordinary chat, every command starts with a letter
		if (!Character.isLetter(message.charAt(commandPrefix.length()))) {
			return false;
		}
		String body = message.substring(commandPrefix.length()).trim();
		if (body.isEmpty()) {
			return false;
		}
		String[] a = body.split("\\s+");
		try {
			command(a);
		} catch (Throwable t) {
			chat("error: " + t);
		}
		return true;
	}

	private static void command(String[] a) {
		String c = a[0].toLowerCase();
		if (c.equals("help")) {
			chat("commands: toggle, bind, binds, friend, goto, set, config, hud, prefix, panic");
			chat("e.g. " + commandPrefix + "toggle flight   " + commandPrefix + "friend add Steve   " + commandPrefix
					+ "goto 100 -40");
		} else if (c.equals("prefix") && a.length > 1) {
			if (a[1].length() > 3 || Character.isLetterOrDigit(a[1].charAt(a[1].length() - 1)) || a[1].startsWith("/")) {
				chat("use one to three symbols, not a letter or /");
				return;
			}
			commandPrefix = a[1];
			saveConfig();
			chat("prefix is now " + commandPrefix);
		} else if (c.equals("toggle") || c.equals("t")) {
			if (a.length > 2 && a[1].equalsIgnoreCase("all") && a[2].equalsIgnoreCase("off")) {
				disableAll();
				chat("everything off");
				return;
			}
			Mod m = getModule(a.length > 1 ? a[1] : "");
			if (m == null) {
				chat("no module called " + (a.length > 1 ? a[1] : "?"));
			} else {
				m.toggle();
				saveConfig();
				chat(m.name + " " + (m.isEnabled() ? "on" : "off"));
			}
		} else if (c.equals("bind") && a.length > 2) {
			Mod m = getModule(a[1]);
			int key = Keys.byName(a[2]);
			if (m == null) {
				chat("no module called " + a[1]);
			} else if (a[2].equalsIgnoreCase("none")) {
				m.setKey(0);
				saveConfig();
				chat(m.name + " unbound");
			} else if (key == Keys.RIGHT_SHIFT) {
				chat("Right Shift opens the menu");
			} else if (key <= 0) {
				chat("no key called " + a[2]);
			} else {
				m.setKey(key);
				saveConfig();
				chat(m.name + " bound to " + a[2].toUpperCase());
			}
		} else if (c.equals("binds")) {
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < modules.size(); ++i) {
				Mod m = modules.get(i);
				if (m.getKey() > 0) {
					sb.append(m.name).append("=").append(Keys.name(m.getKey())).append("  ");
				}
			}
			chat(sb.length() == 0 ? "no binds set" : sb.toString());
		} else if (c.equals("friend") && a.length > 1) {
			String sub = a[1].toLowerCase();
			if (a.length > 2 && !plainName(a[2])) {
				chat("player names use letters, digits and _");
			} else if (sub.equals("add") && a.length > 2) {
				addFriend(a[2]);
				chat("added friend " + a[2]);
			} else if ((sub.equals("remove") || sub.equals("del")) && a.length > 2) {
				chat(removeFriend(a[2]) ? "removed friend " + a[2] : a[2] + " is not on your friends list");
			} else if (sub.equals("list")) {
				chat(friends.isEmpty() ? "no friends" : "friends: " + joinFriends());
			} else if (sub.equals("clear")) {
				friends.clear();
				saveFriends();
				chat("friend list cleared");
			} else {
				chat("friend add|remove|list|clear <name>");
			}
		} else if (c.equals("goto")) {
			if (a.length < 2) {
				chat("goto <x> <z>, or goto clear");
			} else if (a[1].equalsIgnoreCase("clear")) {
				gotoMod.clearWaypoint();
				gotoMod.setEnabled(false);
				chat("goto cleared");
			} else if (a.length > 2) {
				try {
					double x = Double.parseDouble(a[1]);
					double z = Double.parseDouble(a[a.length - 1]);
					if (Double.isNaN(x + z) || Double.isInfinite(x + z)) {
						throw new NumberFormatException();
					}
					gotoMod.setWaypoint(x, z);
					gotoMod.setEnabled(true);
					chat("walking to " + (long) x + ", " + (long) z);
				} catch (NumberFormatException e) {
					chat("goto <x> <z>");
				}
			} else {
				chat("goto <x> <z>, or goto clear");
			}
		} else if (c.equals("set") && a.length > 3) {
			Mod m = getModule(a[1]);
			if (m == null) {
				chat("no module called " + a[1]);
				return;
			}
			String target = a[2].toLowerCase();
			String value = "";
			for (int j = 3; j < a.length; ++j) {
				value = value.isEmpty() ? a[j] : value + " " + a[j];
			}
			Setting found = null;
			for (int j = 0; j < m.settings.size(); ++j) {
				String n = m.settings.get(j).name.toLowerCase().replace(" ", "");
				if (n.equals(target)) {
					found = m.settings.get(j);
					break;
				}
				if (found == null && n.startsWith(target)) {
					found = m.settings.get(j);
				}
			}
			if (found != null) {
				if (found.parse(value)) {
					m.onSettingChanged(found);
					saveConfig();
					chat(m.name + " " + found.name + " = " + found.display());
				} else {
					chat(found.name + " can't be \"" + value + "\", it is " + found.display());
				}
				return;
			}
			chat(m.name + " has no setting " + target);
		} else if (c.equals("config") && a.length > 1) {
			String sub = a[1].toLowerCase();
			if (a.length > 2 && !plainName(a[2])) {
				chat("profile names use letters, digits, - and _");
			} else if (sub.equals("save") && a.length > 2) {
				chat(saveProfile(a[2]) ? "saved profile " + a[2] : "could not save");
			} else if (sub.equals("load") && a.length > 2) {
				chat(loadProfile(a[2]) ? "loaded profile " + a[2] : "no profile called " + a[2]);
			} else if (sub.equals("list")) {
				chat(profileNames().isEmpty() ? "no profiles" : "profiles: " + joinList(profileNames()));
			} else {
				chat("config save|load|list <name>");
			}
		} else if (c.equals("selftest") && SelfTest.start()) {
			// only in the browser test
		} else if (c.equals("hud")) {
			openEditor = true;
		} else if (c.equals("panic")) {
			disableAll();
			chat("everything off");
		} else {
			String usage = c.equals("bind") ? "bind <module> <key>, or bind <module> none"
					: (c.equals("friend") ? "friend add|remove|list|clear <name>"
							: (c.equals("set") ? "set <module> <setting> <value>"
									: (c.equals("config") ? "config save|load|list <name>"
											: (c.equals("prefix") ? "prefix <symbol>" : null))));
			chat(usage != null ? usage : "unknown command, try " + commandPrefix + "help");
		}
	}

	private static boolean plainName(String s) {
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (!(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '-' || c == '_')) {
				return false;
			}
		}
		return true;
	}

	public static void disableAll() {
		for (int i = 0; i < modules.size(); ++i) {
			if (!modules.get(i).hidden && !modules.get(i).keep) {
				modules.get(i).setEnabled(false);
			}
		}
		saveConfig();
	}

	private static String joinFriends() {
		StringBuilder sb = new StringBuilder();
		for (String f : friends) {
			if (sb.length() > 0) {
				sb.append(", ");
			}
			sb.append(f);
		}
		return sb.toString();
	}

	private static String joinList(List<String> list) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); ++i) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append(list.get(i));
		}
		return sb.toString();
	}

	public static void saveConfig() {
		if (loading) {
			return;
		}
		try {
			EagRuntime.setStorage(CONFIG_KEY, serializeConfig().getBytes(StandardCharsets.UTF_8));
		} catch (Throwable t) {
			System.err.println("[FluxusXP] could not save the config: " + t);
			log("config save FAILED: " + t);
		}
	}

	private static void loadConfig() {
		try {
			byte[] data = EagRuntime.getStorage(CONFIG_KEY);
			if (data == null || data.length == 0) {
				return;
			}
			applyConfig(new String(data, StandardCharsets.UTF_8));
		} catch (Throwable t) {
			System.err.println("[FluxusXP] could not read the config: " + t);
			log("config load FAILED: " + t);
		}
	}

}
