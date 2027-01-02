# What FluxusXP changes in the game's own files. apply.py runs this and provides edit(file, (old, new), ...).
J = "game/src/main/java/"
MC = J + "net/minecraft/"
F = "net.fluxus.FluxusClient."

# ------------------------------------------------------------------ start, tick, keys, chat
edit(MC + "client/Minecraft.java",
     ("      Runnable showScreen = this.gui.buildInitialScreens(cookie);\n",
      f"      {F}init();\n      Runnable showScreen = this.gui.buildInitialScreens(cookie);\n"),
     ("      this.pick(1.0F);\n",
      f"      this.pick(1.0F);\n      if (!this.pause) {{\n         {F}tick();\n      }}\n\n"),
     ("   private boolean startAttack() {\n",
      f"   private boolean startAttack() {{\n      {F}onClick();\n"),
     ("   private int rightClickDelay;", "   public int rightClickDelay;"))

edit(MC + "client/KeyboardHandler.java",
     ("      if (handle == window.handle()) {\n         this.minecraft.getFramerateLimitTracker().onInputReceived();\n         Options options",
      f"      if (handle == window.handle()) {{\n         if ({F}onKey(event.key(), action)) {{\n            return;\n         }}\n\n"
      "         this.minecraft.getFramerateLimitTracker().onInputReceived();\n         Options options"))

edit(MC + "client/gui/screens/ChatScreen.java",
     ("         if (msg.startsWith(\"/\")) {\n            this.minecraft.player.connection.sendCommand(msg.substring(1));",
      f"         if ({F}onChat(msg)) {{\n            return;\n         }}\n\n"
      "         if (msg.startsWith(\"/\")) {\n            this.minecraft.player.connection.sendCommand(msg.substring(1));"))

# ------------------------------------------------------------------ drawing
edit(MC + "client/gui/Hud.java",
     ("            this.extractTabList(graphics, deltaTracker);\n",
      f"            this.extractTabList(graphics, deltaTracker);\n            {F}renderHud(graphics);\n"))

edit(MC + "client/renderer/LightmapRenderStateExtractor.java",
     ("this.minecraft.options.gamma().get().floatValue()",
      f"{F}gamma(this.minecraft.options.gamma().get().floatValue())"))

edit(MC + "client/DeltaTracker.java",
     ("/ this.targetMsptProvider.apply(this.msPerTick);",
      f"/ this.targetMsptProvider.apply(this.msPerTick) * {F}timerSpeed();"))

# ------------------------------------------------------------------ the local player
edit(MC + "client/player/LocalPlayer.java",
     ("         this.dropSpamThrottler.tick();\n         super.tick();\n",
      f"         this.dropSpamThrottler.tick();\n         {F}preUpdate();\n         super.tick();\n         {F}preMotion();\n"),
     ("            eaglerSentMovePacket = this.sendPosition();\n         }\n",
      f"            eaglerSentMovePacket = this.sendPosition();\n         }}\n\n         {F}postMotion();\n"),
     ("   private void moveTowardsClosestSpace(final double x, final double z) {\n",
      "   private void moveTowardsClosestSpace(final double x, final double z) {\n"
      f"      if ({F}noPush(1)) {{\n         return;\n      }}\n\n"),
     ("      return this.isUsingItem() && !this.useItem",
      f"      return this.isUsingItem() && !{F}noSlowdown() && !this.useItem"),
     ("      if (this.isUsingItem() && !this.isPassenger()) {\n         newInput",
      f"      if (this.isUsingItem() && !this.isPassenger() && !{F}noSlowdown()) {{\n         newInput"),
     ("   private boolean isSlowDueToUsingItem() {\n", f"""   // FluxusXP: the modules that change how the local player moves

   public void fluxusClearJumpDelay() {{
      this.noJumpDelay = 0;
   }}

   @Override
   protected float getJumpPower() {{
      return {F}jumpPower(super.getJumpPower());
   }}

   @Override
   public float maxUpStep() {{
      return {F}stepHeight(super.maxUpStep());
   }}

   @Override
   protected float getFlyingSpeed() {{
      return {F}airSpeed(super.getFlyingSpeed());
   }}

   @Override
   protected float getBlockSpeedFactor() {{
      return {F}noSlowdown() ? Math.max(1.0F, super.getBlockSpeedFactor()) : super.getBlockSpeedFactor();
   }}

   @Override
   protected boolean isStayingOnGroundSurface() {{
      return super.isStayingOnGroundSurface() || {F}safeWalk();
   }}

   @Override
   public boolean isPushable() {{
      return super.isPushable() && !{F}noPush(0);
   }}

   @Override
   public boolean isPushedByFluid() {{
      return super.isPushedByFluid() && !{F}noPush(2);
   }}

   @Override
   public boolean canStandOnFluid(final net.minecraft.world.level.material.FluidState fluid) {{
      return {F}walkOnFluid() || super.canStandOnFluid(fluid);
   }}

   @Override
   public net.minecraft.world.phys.shapes.VoxelShape getLiquidCollisionShape() {{
      return {F}walkOnFluid() ? net.minecraft.world.phys.shapes.Shapes.block() : super.getLiquidCollisionShape();
   }}

   @Override
   public void makeStuckInBlock(final net.minecraft.world.level.block.state.BlockState blockState, final Vec3 speedMultiplier) {{
      if (!{F}noWeb()) {{
         super.makeStuckInBlock(blockState, speedMultiplier);
      }}
   }}

   @Override
   protected boolean fluxusSteersElytra() {{
      return {F}elytraFly();
   }}

   private boolean isSlowDueToUsingItem() {{
"""))

edit(MC + "world/entity/LivingEntity.java",
     ("   private int noJumpDelay;", "   protected int noJumpDelay;"),
     ("   private void travelFallFlying(final Vec3 input) {\n",
      "   /** true only for the local player while ElytraFly is on */\n"
      "   protected boolean fluxusSteersElytra() {\n      return false;\n   }\n\n"
      "   private void travelFallFlying(final Vec3 input) {\n"
      "      if (this.fluxusSteersElytra()) {\n         this.move(MoverType.SELF, this.getDeltaMovement());\n         return;\n      }\n\n"))

# Step must not let sneaking and SafeWalk drop you from ten blocks
edit(MC + "world/entity/player/Player.java",
     ("      float maxDownStep = this.maxUpStep();\n", "      float maxDownStep = super.maxUpStep();\n"))

edit(MC + "world/entity/projectile/FishingHook.java",
     ("   private void setHookedEntity(",
      "   /** something is biting or hangs on the hook */\n"
      "   public boolean fluxusCaught() {\n      return this.biting || this.hookedIn != null;\n   }\n\n"
      "   private void setHookedEntity("))

# ------------------------------------------------------------------ title screen and names
edit(MC + "client/gui/screens/Screen.java",
     ("      this.minecraft.gameRenderer.panorama().extractRenderState(graphics, this.width, this.height);",
      "      graphics.fill(0, 0, this.width, this.height, 0xFF000000);"))

edit(MC + "client/gui/screens/TitleScreen.java",
     ("      if (this.splash != null && !this.minecraft.options.hideSplashTexts().get()) {\n"
      "         this.splash.extractRenderState(graphics, this.width, this.font, widgetFade);\n      }\n\n", ""),
     ('"eagler.menu.brand", "Eaglercraft %s",\n                  net.lax1dude.eaglercraft.v1_8.EaglercraftVersion.projectForkVersion)',
      f'"fluxus.menu.brand", "FluxusXP %s, Eaglercraft 26.2",\n                  {F}VERSION)'))

edit(MC + "client/gui/components/LogoRenderer.java",
     ("      int logoX = width / 2 - 128;\n", "      int size = 72;\n"),
     ("      graphics.blit(\n"
      "         RenderPipelines.GUI_TEXTURED, this.showEasterEgg ? EASTER_EGG_LOGO : MINECRAFT_LOGO, logoX, heightOffset, 0.0F, 0.0F, 256, 44, 256, 64, color\n"
      "      );\n"
      "      int editionX = width / 2 - 64;\n"
      "      int y = heightOffset + 44 - 7;\n"
      "      graphics.blit(RenderPipelines.GUI_TEXTURED, MINECRAFT_EDITION, editionX, y, 0.0F, 0.0F, 128, 14, 128, 16, color);\n",
      "      graphics.blit(\n"
      "         RenderPipelines.GUI_TEXTURED, net.fluxus.gui.Pen.LOGO_256, (width - size) / 2, heightOffset, 0.0F, 0.0F, size, size, 256, 256, 256, 256, color\n"
      "      );\n"))

edit(J + "net/lax1dude/eaglercraft/v1_8/profile/EaglerProfile.java",
     ('username = HString.format("%s%s%04d", defaultNames[rand.nextInt(defaultNames.length)], defaultNames[rand.nextInt(defaultNames.length)], rand.nextInt(10000));',
      'username = "FluxusXP_User" + (100 + rand.nextInt(900));'))

# ------------------------------------------------------------------ the page, and the world the browser test makes
for page in ("target_teavm/src/web/index.html", "target_teavm_wasm_gc/src/web/index.html"):
    edit(page, ("<title>Eaglercraft 26.2 u2</title>", "<title>FluxusXP 26.2</title>"))
edit(MC + "client/gui/screens/worldselection/CreateWorldScreen.java",
     ("         autoTestCreated = true;\n         this.onCreate();",
      "         autoTestCreated = true;\n         this.uiState.setAllowCommands(true);\n         this.onCreate();"))
