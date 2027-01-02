package net.fluxus;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.fluxus.gui.ClickGui;
import net.fluxus.gui.Hud;
import net.fluxus.gui.HudEditor;
import net.fluxus.hacks.BlockHacks;
import net.fluxus.hacks.CombatHacks;
import net.fluxus.hacks.CrystalHacks;
import net.fluxus.hacks.ItemHacks;
import net.fluxus.hacks.MovementHacks;
import net.fluxus.hacks.RenderHacks;
import net.fluxus.hacks.TeamHacks;
import net.fluxus.module.Mod;
import net.fluxus.setting.Setting;
import net.fluxus.util.RenderUtil;
import net.fluxus.util.Targeting;
import java.util.Set;
import java.util.TreeSet;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.Keyboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;

/**
 * Entry point of the FluxusXP client. The game code calls the static hooks below
 * from a handful of places (see the patches in the repository).
 */
public final class FluxusClient {

	public static final String NAME = "FluxusXP";
	public static final String VERSION = "2.5";

	private static final String CONFIG_KEY = "fluxusxp_config_v1";

	public static final List<Mod> modules = new ArrayList<Mod>();

	// direct references for the hooks and for modules that work together
	public static CombatHacks.AntiKnockback antiKnockback;
	public static CombatHacks.Killaura killaura;
	public static CombatHacks.Reach reach;
	public static CombatHacks.Hitbox hitbox;
	public static CombatHacks.AutoSword autoSword;
	public static MovementHacks.Jesus jesus;
	public static MovementHacks.Glide glide;
	public static MovementHacks.HighJump highJump;
	public static MovementHacks.SafeWalk safeWalk;
	public static MovementHacks.NoSlowdown noSlowdown;
	public static MovementHacks.NoWeb noWeb;
	public static MovementHacks.AutoSprint autoSprint;
	public static RenderHacks.Freecam freecam;
	public static RenderHacks.Fullbright fullbright;
	public static RenderHacks.NameTags nameTags;
	public static RenderHacks.HealthTags healthTags;
	public static RenderHacks.XRay xray;
	public static RenderHacks.HudMod hud;
	public static Mod noHurtcam;
	public static Mod noWeather;
	public static Mod noFog;
	public static Mod noFire;
	public static Mod noPumpkin;
	public static Mod antiBlind;
	public static Mod cameraNoClip;
	public static BlockHacks.FastBreak fastBreak;
	public static BlockHacks.AutoTool autoTool;
	public static BlockHacks.Nuker nuker;
	public static ItemHacks.AutoEat autoEat;
	public static ItemHacks.AutoFish autoFish;
	public static ItemHacks.TimerHack timer;

	/** read by the chunk renderer, set by X-Ray */
	public static boolean xrayActive;
	/** extra nametag scale while one is being drawn */
	public static float plateScale = 1.0F;

	private static boolean ready;
	private static boolean loading;
	private static EntityPlayerSP lastPlayer;
	/** set by .hud: the chat closes the screen that is open after a command, so the editor has to wait */
	private static boolean openEditor;
	/** times of the last attack clicks */
	private static final long[] CLICKS = new long[32];
	private static int clickCount;

	// dev console: a small ring buffer of recent events
	private static final int LOG_MAX = 80;
	private static final String[] LOG = new String[LOG_MAX];
	private static int logCount;
	private static final long LOG_START = System.currentTimeMillis();
	public static ItemHacks.Console console;
	public static ItemHacks.Rotations rotations;
	public static MovementHacks.Goto gotoMod;
	public static MovementHacks.AntiPush antiPush;
	public static MovementHacks.ElytraFly elytraFly;
	public static CrystalHacks.AutoGapple autoGapple;
	public static RenderHacks.VisualRotations visualRotations;
	public static RenderHacks.ViewModel viewModel;
	public static TeamHacks.Teams teams;
	public static RenderHacks.Skybox skybox;
	public static RenderHacks.Cape cape;

	private static final String FRIENDS_KEY = "fluxusxp_friends";
	private static final String PROFILES_KEY = "fluxusxp_profiles";
	private static final String PROFILE_PREFIX = "fluxusxp_profile_";
	private static final Set<String> friends = new TreeSet<String>();
	public static String commandPrefix = ".";
	private static float curYaw;
	private static float curPitch;
	private static boolean wasAiming;

	private static boolean faking;
	private static boolean aimed;
	private static float fakeStep;
	private static boolean swapped;
	private static float fakeYaw;
	private static float fakePitch;
	private static float realYaw;
	private static float realPitch;

	private FluxusClient() {
	}

	// ----------------------------------------------------------------- lifecycle

	public static void init() {
		if (ready) {
			return;
		}

		loading = true;
		register(teams = new TeamHacks.Teams());
		// the first module that asks for a silent rotation gets it, so this order is also the priority
		register(new CrystalHacks.Surround());
		register(new CrystalHacks.CrystalAura());
		register(new CrystalHacks.BedBomber());
		register(new CrystalHacks.HoleFiller());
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
		register(autoGapple = new CrystalHacks.AutoGapple());
		register(new CrystalHacks.AutoXP());

		register(new MovementHacks.Flight());
		register(new MovementHacks.CreativeFlight());
		register(new MovementHacks.Jetpack());
		register(glide = new MovementHacks.Glide());
		register(new MovementHacks.SpeedHack());
		register(new MovementHacks.BunnyHop());
		register(new MovementHacks.Strafe());
		register(autoSprint = new MovementHacks.AutoSprint());
		register(new MovementHacks.AutoWalk());
		register(new MovementHacks.Step());
		register(new MovementHacks.FastFall());
		register(new MovementHacks.HoleSnap());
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
		register(gotoMod = new MovementHacks.Goto());

		// Chams draws over the world, so it has to come before the boxes and lines
		register(new RenderHacks.Chams());
		register(new RenderHacks.PlayerESP());
		register(new RenderHacks.MobESP());
		register(new RenderHacks.ItemESP());
		register(new RenderHacks.ChestESP());
		register(new RenderHacks.HoleESP());
		register(new RenderHacks.Tracers());
		register(skybox = new RenderHacks.Skybox());
		register(cape = new RenderHacks.Cape());
		register(new RenderHacks.BlockHighlight());
		register(new RenderHacks.FakePlayer());
		register(visualRotations = new RenderHacks.VisualRotations());
		register(viewModel = new RenderHacks.ViewModel());
		register(new RenderHacks.SmoothCam());
		register(xray = new RenderHacks.XRay());
		register(fullbright = new RenderHacks.Fullbright());
		register(freecam = new RenderHacks.Freecam());
		register(new RenderHacks.Trajectories());
		register(nameTags = new RenderHacks.NameTags());
		register(healthTags = new RenderHacks.HealthTags());
		register(noFog = new RenderHacks.Switch("NoFog", "Removes distance fog"));
		register(noWeather = new RenderHacks.Switch("NoWeather", "Hides rain and snow"));
		register(noHurtcam = new RenderHacks.Switch("NoHurtcam", "Stops the camera shake when you get hurt"));
		register(noFire = new RenderHacks.Switch("NoFireOverlay", "Hides the flames when you are burning"));
		register(noPumpkin = new RenderHacks.Switch("NoPumpkin", "Hides the overlay of a worn pumpkin"));
		register(antiBlind = new RenderHacks.Switch("AntiBlind", "Ignores the blindness effect"));
		register(cameraNoClip = new RenderHacks.Switch("CameraNoClip", "Third person camera passes through walls"));
		register(hud = new RenderHacks.HudMod());

		register(new BlockHacks.FastPlace());
		register(fastBreak = new BlockHacks.FastBreak());
		register(autoTool = new BlockHacks.AutoTool());
		register(new BlockHacks.AutoMine());
		register(nuker = new BlockHacks.Nuker());
		register(new BlockHacks.ScaffoldWalk());

		register(autoEat = new ItemHacks.AutoEat());
		register(new ItemHacks.Replenish());
		register(new ItemHacks.AutoSteal());
		register(autoFish = new ItemHacks.AutoFish());

		register(timer = new ItemHacks.TimerHack());
		register(new ItemHacks.AutoRespawn());
		register(new ItemHacks.AntiAFK());
		register(new ItemHacks.Panic());
		register(rotations = new ItemHacks.Rotations());
		register(console = new ItemHacks.Console());

		ready = true;
		loadConfig();
		loadFriends();
		loading = false;
	}

	private static void register(Mod m) {
		modules.add(m);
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

	/** call from onPreMotion: the server sees the player look at this point in this tick's movement packet */
	public static boolean faceServerSide(Vec3d point) {
		return faceServerSide(point, 0.0F);
	}

	/**
	 * Only one module can aim per tick. Returns false if another one already does, the caller has to wait then.
	 * maxStep limits the turn in degrees per tick, 0 for no limit; see aimed().
	 */
	public static boolean faceServerSide(Vec3d point, float maxStep) {
		if (faking) {
			return false;
		}
		float[] r = Targeting.rotationsTo(Minecraft.getMinecraft().player, point);
		fakeYaw = r[0];
		fakePitch = r[1];
		fakeStep = maxStep;
		faking = true;
		return true;
	}

	/** silent turns are limited to a few degrees per tick */
	public static boolean slowTurns() {
		return on(rotations) && rotations.step() < 180.0F;
	}

	/** for onPostMotion: the turn is finished, the server really saw the requested direction */
	public static boolean aimed() {
		return aimed;
	}

	/** slot numbers of the player's own inventory are only right while no other container is open */
	public static boolean ownInventory() {
		EntityPlayerSP p = Minecraft.getMinecraft().player;
		return p.openContainer == p.inventoryContainer;
	}

	/** click in the player's open container */
	public static void click(int slot, int button, ClickType type) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.playerController.windowClick(mc.player.openContainer.windowId, slot, button, type, mc.player);
	}

	// --------------------------------------------------------------------- hooks

	/** once per client tick */
	public static void tick() {
		if (!ready) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.world == null || mc.player == null) {
			return;
		}
		if (openEditor) {
			openEditor = false;
			mc.displayGuiScreen(new HudEditor(null));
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
		if (freecam.active()) {
			// the keys steer the camera, the body stands still
			EntityPlayerSP p = Minecraft.getMinecraft().player;
			p.moveStrafing = 0.0F;
			p.field_191988_bg = 0.0F;
			p.setJumping(false);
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
	public static void preMotion(EntityPlayerSP p) {
		if (!ready) {
			return;
		}
		if (freecam.active()) {
			// the mouse turns the camera, the server keeps seeing the body look where it did
			realYaw = p.rotationYaw;
			realPitch = p.rotationPitch;
			curYaw = p.rotationYaw = freecam.bodyYaw();
			curPitch = p.rotationPitch = freecam.bodyPitch();
			swapped = true;
			wasAiming = false;
			return;
		}
		faking = false;
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runPreMotion();
			}
		}
		if (faking) {
			realYaw = p.rotationYaw;
			realPitch = p.rotationPitch;
			applyFakeRotation(p);
			swapped = true;
			wasAiming = true;
		} else {
			aimed = true;
			wasAiming = false;
		}
	}

	/** after the movement packet was sent */
	public static void postMotion(EntityPlayerSP p) {
		if (!ready) {
			return;
		}
		if (swapped) {
			p.rotationYaw = realYaw;
			p.rotationPitch = realPitch;
			swapped = false;
			if (freecam.active() || on(visualRotations)) {
				p.rotationYawHead = curYaw;
				p.renderYawOffset = curYaw;
			}
		}
		if (freecam.active()) {
			return;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runPostMotion();
			}
		}
	}

	/** false if this hit must not go out */
	public static boolean mayAttack(Entity target) {
		// with Freecam you can click your own body; servers kick for that
		if (self(target) || on(teams) && teams.blocksHit(target)) {
			return false;
		}
		// the Freecam camera can be anywhere, the body still has to be close enough
		return !freecamActive() || target == null
				|| Targeting.distanceToHitboxSq(Minecraft.getMinecraft().player, target) <= 36.0D;
	}

	/**
	 * False if the block is too far from the player's body. Servers ignore such a click without an answer, the
	 * game would show a block that isn't really gone. Only Reach and Freecam get that far.
	 */
	public static boolean mayUseBlock(BlockPos pos) {
		if (!on(reach) && !freecamActive()) {
			return true;
		}
		EntityPlayerSP p = Minecraft.getMinecraft().player;
		double x = p.posX - ((double) pos.getX() + 0.5D);
		double y = p.posY - ((double) pos.getY() + 0.5D) + 1.5D;
		double z = p.posZ - ((double) pos.getZ() + 0.5D);
		return x * x + y * y + z * z <= 36.0D;
	}

	/** friend or teammate; no module may pick one as a target */
	public static boolean isProtected(Entity e) {
		return isFriend(e) || on(teams) && teams.isMate(e);
	}

	public static boolean blastAllowed(Vec3d c, float size) {
		return !on(teams) || teams.allowsBlast(c, size);
	}

	public static boolean onMiddleClick() {
		return on(teams) && teams.middleClick();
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

	public static void onAttack(Entity target) {
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runAttack(target);
			}
		}
	}

	/** after the vanilla in-game overlay has been drawn */
	public static void render2D(int width, int height) {
		if (!ready) {
			return;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runRender2D(width, height);
			}
		}
		Hud.render(width, height);
	}

	/** inside the world render pass, coordinates are relative to the camera */
	public static void render3D(float partialTicks) {
		if (!ready) {
			return;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.isEnabled()) {
				m.runRender3D(partialTicks);
			}
		}
	}

	private static boolean on(Mod m) {
		return m != null && m.isEnabled();
	}

	private static boolean self(Entity e) {
		return e != null && e == Minecraft.getMinecraft().player;
	}

	/** true while the FluxusXP overlay is drawn, the stock fps / coordinates readout steps aside then */
	public static boolean hudActive() {
		return on(hud);
	}

	/** multiplier applied to the game clock, 1.0 when Timer is off */
	public static float timerSpeed() {
		Minecraft mc = Minecraft.getMinecraft();
		return on(timer) && mc.world != null && mc.player != null ? timer.speed() : 1.0F;
	}

	public static double velocityH(Entity e) {
		return on(antiKnockback) && self(e) ? antiKnockback.horizontal() : 1.0D;
	}

	public static double velocityV(Entity e) {
		return on(antiKnockback) && self(e) ? antiKnockback.vertical() : 1.0D;
	}

	public static double reachDistance(double vanilla) {
		return on(reach) ? reach.apply(vanilla) : vanilla;
	}

	public static float hitboxExpand(Entity e) {
		return on(hitbox) ? hitbox.expansion(e) : 0.0F;
	}

	public static boolean safeWalk(Entity e) {
		return on(safeWalk) && self(e);
	}

	public static boolean noWeb(Entity e) {
		return on(noWeb) && self(e);
	}

	public static boolean noSlowdown(Entity e) {
		return on(noSlowdown) && self(e);
	}

	public static boolean hungrySprint() {
		return on(autoSprint) && autoSprint.hungry.get();
	}

	public static float jumpMotion(Entity e, float vanilla) {
		return on(highJump) && self(e) ? highJump.jumpMotion() : vanilla;
	}

	public static float airSpeed(Entity e, float vanilla) {
		return on(glide) && self(e) ? glide.airSpeed(vanilla) : vanilla;
	}

	public static boolean solidLiquids() {
		return jesus != null && jesus.solid();
	}

	public static void onBlockBreaking(BlockPos pos) {
		if (on(autoTool)) {
			autoTool.equip(pos);
		}
	}

	/** mining progress at which the client reports a block as finished */
	public static float breakThreshold() {
		return on(fastBreak) ? fastBreak.threshold() : 1.0F;
	}

	/** Nuker is breaking something, so the game must not cancel it because the attack key is up */
	public static boolean keepBreaking() {
		return nuker != null && nuker.isBreaking();
	}

	public static void onSplash(double x, double z) {
		if (on(autoFish)) {
			autoFish.onSplash(x, z);
		}
	}

	/** kind: 0 entities, 1 blocks, 2 water */
	public static boolean noPush(Entity e, int kind) {
		return on(antiPush) && self(e) && antiPush.blocks(kind);
	}

	public static boolean elytraSteering(Entity e) {
		return elytraFly != null && self(e) && elytraFly.steering();
	}

	/** head pitch of a model; for your own one the pitch the server was told */
	public static float modelPitch(Entity e, float pitch) {
		return (wasAiming && on(visualRotations) || freecamActive()) && self(e) ? curPitch : pitch;
	}

	public static boolean skyboxActive() {
		return on(skybox);
	}

	/** draws the sky; false if the game should draw its own */
	public static boolean renderSkybox(float partialTicks) {
		if (!on(skybox)) {
			return false;
		}
		skybox.draw(partialTicks);
		return true;
	}

	public static boolean hideClouds() {
		return on(skybox) && skybox.noClouds.get();
	}

	/** the FluxusXP cape for players that wear it, otherwise null */
	public static ResourceLocation capeFor(Entity e) {
		return on(cape) && cape.wears(e) ? RenderHacks.Cape.TEXTURE : null;
	}

	public static void smoothCape(Entity e) {
		if (capeFor(e) != null) {
			RenderUtil.smoothTexture();
		}
	}

	public static void viewModelMove(boolean right) {
		if (on(viewModel)) {
			viewModel.move(right);
		}
	}

	public static void viewModelScale() {
		if (on(viewModel)) {
			viewModel.scale();
		}
	}

	public static boolean freecamActive() {
		return freecam != null && freecam.active();
	}

	/** draw your own body in first person: Freecam looks at it from outside */
	public static boolean showOwnBody() {
		return freecam != null && freecam.showsBody();
	}

	/** whose hotbar and health the overlay shows: still the player while Freecam moves the camera */
	public static Entity hudEntity() {
		Minecraft mc = Minecraft.getMinecraft();
		return freecamActive() ? mc.player : mc.getRenderViewEntity();
	}

	public static void onCamera() {
		if (freecam != null) {
			freecam.followMouse();
		}
	}

	public static boolean noHurtcam() {
		return on(noHurtcam);
	}

	public static boolean noWeather() {
		return on(noWeather);
	}

	public static boolean noFog() {
		return on(noFog);
	}

	public static boolean noFire() {
		return on(noFire);
	}

	public static boolean noPumpkin() {
		return on(noPumpkin);
	}

	public static boolean antiBlind() {
		return on(antiBlind);
	}

	public static boolean cameraNoClip() {
		return on(cameraNoClip);
	}

	public static float gamma(float vanilla) {
		return xrayActive || fullbright != null && fullbright.gamma() ? 16.0F : vanilla;
	}

	public static boolean unlimitedTags() {
		return on(nameTags) && nameTags.unlimited.get();
	}

	public static float tagScale(double distanceSq) {
		if (!on(nameTags)) {
			return 1.0F;
		}
		float s = nameTags.scale.getF();
		return nameTags.readable.get() ? s * Math.max(1.0F, (float) Math.sqrt(distanceSq) / 10.0F) : s;
	}

	public static String tagText(Entity e, String text) {
		return on(healthTags) && e instanceof EntityPlayer
				? text + " \u00a7f" + (int) Math.ceil((double) ((EntityLivingBase) e).getHealth())
				: text;
	}

	// ---------------------------------------------------------------------- keys

	/**
	 * Every fresh key press the game sees, called from Minecraft.runTickKeyboard. Working from
	 * the event queue instead of polling the key state means a quick tap is never lost, even at
	 * a low frame rate.
	 */
	public static void onKey(int key) {
		if (!ready || key <= 0 || Keyboard.isRepeatEvent()) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.currentScreen != null || mc.world == null || mc.player == null) {
			return;
		}
		if (key == Keyboard.KEY_RSHIFT) {
			// this same press event is still delivered to the screen that opens now
			ClickGui.swallowOpenKey = true;
			mc.displayGuiScreen(new ClickGui());
			return;
		}
		for (int i = 0; i < modules.size(); ++i) {
			Mod m = modules.get(i);
			if (m.getKey() == key) {
				m.toggle();
				saveConfig();
			}
		}
	}

	// ------------------------------------------------------------------ friends

	public static boolean isFriend(Entity e) {
		return e instanceof EntityPlayer && friends.contains(e.getName().toLowerCase());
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

	// --------------------------------------------------------------- rotations

	private static void applyFakeRotation(EntityPlayerSP p) {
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
		p.rotationYaw = curYaw;
		p.rotationPitch = curPitch;
	}

	private static float approach(float cur, float target, float step) {
		float d = Targeting.wrap(target - cur);
		if (d > step) {
			d = step;
		}
		if (d < -step) {
			d = -step;
		}
		return cur + d;
	}

	// ---------------------------------------------------------------- commands

	public static void chat(String s) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI()
					.printChatMessage(new TextComponentString("\u00a78[\u00a7fFluxusXP\u00a78]\u00a77 " + s));
		}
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
			chat("e.g. " + commandPrefix + "toggle killaura   " + commandPrefix + "friend add Steve   " + commandPrefix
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
			int key = keyFromName(a[2]);
			if (m == null) {
				chat("no module called " + a[1]);
			} else if (a[2].equalsIgnoreCase("none")) {
				m.setKey(0);
				saveConfig();
				chat(m.name + " unbound");
			} else if (key == Keyboard.KEY_RSHIFT) {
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
					sb.append(m.name).append("=").append(Keyboard.getKeyName(m.getKey())).append("  ");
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

	private static int keyFromName(String name) {
		for (int i = 1; i < 256; ++i) {
			String n = Keyboard.getKeyName(i);
			if (n != null && n.equalsIgnoreCase(name)) {
				return i;
			}
		}
		return 0;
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
