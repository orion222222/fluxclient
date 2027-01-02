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
      "         autoTestCreated = true;\n         this.uiState.setAllowCommands(true);\n"
      "         for (WorldCreationUiState.WorldTypeEntry type : this.uiState.getNormalPresetList()) {\n"
      "            if (type.preset() != null && type.preset().is(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT)) {\n"
      "               this.uiState.setWorldType(type);\n               break;\n            }\n         }\n\n         this.onCreate();"))

# ------------------------------------------------------------------ combat
edit(MC + "client/multiplayer/MultiPlayerGameMode.java",
     ("   public void attack(final Player player, final Entity entity) {\n",
      f"   public void attack(final Player player, final Entity entity) {{\n      if ({F}onAttack(entity)) {{\n         return;\n      }}\n\n"))
edit(MC + "client/player/LocalPlayer.java",
     ("   public void fluxusClearJumpDelay() {", f"""   @Override
   public double blockInteractionRange() {{
      return {F}reach(super.blockInteractionRange());
   }}

   @Override
   public double entityInteractionRange() {{
      return {F}reach(super.entityInteractionRange());
   }}

   public void fluxusClearJumpDelay() {{"""))
edit(MC + "world/entity/projectile/ProjectileUtil.java",
     ("         AABB bb = entity.getBoundingBox().inflate(entity.getPickRadius());\n         Optional<Vec3> clipPoint = bb.clip(from, to);\n         if (bb.contains(from)) {\n            if (nearest",
      "         AABB bb = entity.getBoundingBox().inflate(except.fluxusPickRadius(entity));\n         Optional<Vec3> clipPoint = bb.clip(from, to);\n         if (bb.contains(from)) {\n            if (nearest"))
edit(MC + "world/entity/Entity.java",
     ("   public float getPickRadius() {",
      "   /** how much bigger the other entity is for this one's crosshair, see Hitbox */\n"
      "   public float fluxusPickRadius(final Entity other) {\n      return other.getPickRadius();\n   }\n\n"
      "   public float getPickRadius() {"))
edit(MC + "client/player/LocalPlayer.java",
     ("   public void fluxusClearJumpDelay() {", f"""   @Override
   public float fluxusPickRadius(final Entity other) {{
      return {F}hitbox(other, super.fluxusPickRadius(other));
   }}

   public void fluxusClearJumpDelay() {{"""))
edit(MC + "client/multiplayer/ClientPacketListener.java",
     ("         entity.lerpMotion(packet.movement());", f"         entity.lerpMotion({F}knockback(entity, packet.movement()));"),
     ("packet.playerKnockback().ifPresent(this.minecraft.player::addDeltaMovement);",
      f"packet.playerKnockback().ifPresent(push -> this.minecraft.player.addDeltaMovement({F}blast(push)));"))
edit(MC + "client/Minecraft.java",
     ("   private void pickBlockOrEntity() {\n",
      f"   private void pickBlockOrEntity() {{\n      if ({F}middleClick()) {{\n         return;\n      }}\n\n"),
     ("      return entity.isCurrentlyGlowing()\n", f"      return entity.isCurrentlyGlowing() || {F}glows(entity)\n"))

# ------------------------------------------------------------------ things in the world
edit(MC + "client/renderer/extract/LevelExtractor.java",
     ("      this.gameTestBlockHighlightRenderer.emitGizmos();\n",
      f"      this.gameTestBlockHighlightRenderer.emitGizmos();\n      {F}render3D(cameraPos, camera.yRot(), camera.xRot(), deltaPartialTick);\n"),
     ("      if (ARGB.alpha(this.levelRenderState.cloudColor) > 0) {\n",
      f"      if ({F}hidesClouds()) {{\n         this.levelRenderState.cloudColor = 0;\n      }}\n\n"
      "      if (ARGB.alpha(this.levelRenderState.cloudColor) > 0) {\n"))
edit(MC + "client/Camera.java",
     ("         float partialTicks = this.getCameraEntityPartialTicks(deltaTracker);\n         this.alignWithEntity(partialTicks);",
      f"         {F}followMouse();\n         float partialTicks = this.getCameraEntityPartialTicks(deltaTracker);\n         this.alignWithEntity(partialTicks);"))
edit(MC + "client/renderer/entity/EntityRenderer.java",
     ("this.shouldShowName(entity, state.distanceToCameraSq);", f"this.shouldShowName(entity, state.distanceToCameraSq) && !{F}hidesNameTag(entity);"),
     ("state.nameTag = this.getNameTag(entity);", f"state.nameTag = {F}nameTag(entity, this.getNameTag(entity));"))
edit(MC + "client/player/AbstractClientPlayer.java",
     ("      return info == null ? DefaultPlayerSkin.get(this.getUUID()) : info.getSkin();",
      f"      return {F}skin(this, info == null ? DefaultPlayerSkin.get(this.getUUID()) : info.getSkin());"))
edit(MC + "client/renderer/ItemInHandRenderer.java",
     ("      if (!itemStack.isEmpty()) {\n         ItemStackRenderState renderState",
      "      if (!itemStack.isEmpty()) {\n"
      f"         if (type.firstPerson() && {F}viewModel() != null) {{\n"
      f"            {F}viewModel().apply(poseStack, type == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);\n         }}\n\n"
      "         ItemStackRenderState renderState"))

# the sky: black, with the logo on four sides
edit(MC + "client/renderer/LevelRenderer.java",
     ("                  } else {\n                     PoseStack poseStack = new PoseStack();\n                     this.skyRenderer.renderSkyDisc(state.skyColor);",
      f"                  }} else if ({F}skybox() != null) {{\n                     this.skyRenderer.renderFluxusSky({F}skybox());\n"
      "                  } else {\n                     PoseStack poseStack = new PoseStack();\n                     this.skyRenderer.renderSkyDisc(state.skyColor);"))
edit(MC + "client/renderer/fog/FogRenderer.java",
     ("      int color = colorSourceEnvironment.getBaseColor(level, camera, renderDistance, partialTicks);\n",
      "      int color = colorSourceEnvironment.getBaseColor(level, camera, renderDistance, partialTicks);\n"
      f"      if (fogType == FogType.ATMOSPHERIC && {F}skybox() != null) {{\n         color = 0xFF000000;\n      }}\n\n"))
edit(MC + "client/renderer/SkyRenderer.java",
     ("   private int starIndexCount;\n",
      "   private int starIndexCount;\n   private final GpuBuffer fluxusBuffer = buildFluxusQuad();\n   private final AbstractTexture fluxusTexture;\n"),
     ("      this.endSkyTexture = this.getTexture(textureManager, END_SKY_LOCATION);\n",
      "      this.endSkyTexture = this.getTexture(textureManager, END_SKY_LOCATION);\n"
      "      this.fluxusTexture = this.getTexture(textureManager, net.fluxus.gui.Pen.LOGO_256);\n"),
     ("   private void renderSun(final float rainBrightness, final PoseStack poseStack) {\n", """   private static GpuBuffer buildFluxusQuad() {
      VertexFormat format = DefaultVertexFormat.POSITION_TEX;

      try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(4 * format.getVertexSize())) {
         BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS, format);
         // seen from below, so left and right are swapped
         bufferBuilder.addVertex(-1.0F, 0.0F, -1.0F).setUv(1.0F, 0.0F);
         bufferBuilder.addVertex(1.0F, 0.0F, -1.0F).setUv(0.0F, 0.0F);
         bufferBuilder.addVertex(1.0F, 0.0F, 1.0F).setUv(0.0F, 1.0F);
         bufferBuilder.addVertex(-1.0F, 0.0F, 1.0F).setUv(1.0F, 1.0F);

         try (MeshData mesh = bufferBuilder.buildOrThrow()) {
            return RenderSystem.getDevice().createBuffer(() -> "FluxusXP sky quad", 32, mesh.vertexBuffer());
         }
      }
   }

   public void renderFluxusSky(final net.fluxus.hacks.RenderHacks.Skybox sky) {
      this.renderSkyDisc(0xFF000000);
      this.renderDarkDisc();
      GpuTextureView color = this.renderTarget.getColorTextureView();
      GpuTextureView depth = this.renderTarget.getDepthTextureView();
      GpuBuffer indexBuffer = this.quadIndices.getBuffer(6);

      for (int side = 0; side < 4; side++) {
         Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
         modelViewStack.pushMatrix();
         modelViewStack.rotateY((side * 90.0F + sky.turned()) * (float) (Math.PI / 180.0));
         modelViewStack.rotateX((90.0F - sky.height()) * (float) (Math.PI / 180.0));
         modelViewStack.translate(0.0F, 100.0F, 0.0F);
         modelViewStack.scale(sky.size(), 1.0F, sky.size());
         GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
            .writeTransform(new Matrix4f(modelViewStack), new Vector4f(1.0F, 1.0F, 1.0F, sky.light()));

         try (RenderPass renderPass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(() -> "FluxusXP sky", color, Optional.empty(), depth, OptionalDouble.empty())) {
            renderPass.setPipeline(RenderPipelines.CELESTIAL);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.bindTexture("Sampler0", this.fluxusTexture.getTextureView(), this.fluxusTexture.getSampler());
            renderPass.setVertexBuffer(0, this.fluxusBuffer.slice());
            renderPass.setIndexBuffer(indexBuffer, this.quadIndices.type());
            renderPass.drawIndexed(6, 1, 0, 0, 0);
         }

         modelViewStack.popMatrix();
      }
   }

   private void renderSun(final float rainBrightness, final PoseStack poseStack) {
"""),
     ("   public void close() {\n", "   public void close() {\n      this.fluxusBuffer.close();\n"))

# ------------------------------------------------------------------ breaking blocks
edit(MC + "client/multiplayer/MultiPlayerGameMode.java",
     ("   private int destroyDelay;", "   public int destroyDelay;"),
     ("   public boolean startDestroyBlock(final BlockPos pos, final Direction direction) {\n",
      f"   public boolean startDestroyBlock(final BlockPos pos, final Direction direction) {{\n      {F}onMine(pos);\n"),
     ("   public boolean continueDestroyBlock(final BlockPos pos, final Direction direction) {\n",
      f"   public boolean continueDestroyBlock(final BlockPos pos, final Direction direction) {{\n      {F}onMine(pos);\n"),
     ("         if (this.destroyProgress >= 1.0F) {", f"         if (this.destroyProgress >= {F}breakAt()) {{"))

# ------------------------------------------------------------------ things that are only left out
edit(MC + "client/renderer/GameRenderer.java",
     ("   private void bobHurt(final CameraRenderState cameraState, final PoseStack poseStack) {\n      if (cameraState",
      f"   private void bobHurt(final CameraRenderState cameraState, final PoseStack poseStack) {{\n      if (!{F}on(\"NoHurtcam\") && cameraState"))
edit(MC + "client/renderer/ScreenEffectRenderer.java",
     ("            if (this.minecraft.player.isOnFire()) {", f"            if (this.minecraft.player.isOnFire() && !{F}on(\"NoFireOverlay\")) {{"))
edit(MC + "client/renderer/WeatherEffectRenderer.java",
     ("      renderState.intensity = level.getRainLevel(partialTicks);\n      if (!",
      f"      renderState.intensity = {F}on(\"NoWeather\") ? 0.0F : level.getRainLevel(partialTicks);\n      if (!"))
edit(MC + "client/renderer/fog/environment/MobEffectFogEnvironment.java",
     ("      return entity instanceof LivingEntity livingEntity && livingEntity.hasEffect",
      f"      return !{F}on(\"AntiBlind\") && entity instanceof LivingEntity livingEntity && livingEntity.hasEffect"))
edit(MC + "client/Camera.java",
     ("doesMobEffectBlockSky = livingEntity.hasEffect(MobEffects.BLINDNESS) || livingEntity.hasEffect(MobEffects.DARKNESS);",
      f"doesMobEffectBlockSky = !{F}on(\"AntiBlind\")\n            && (livingEntity.hasEffect(MobEffects.BLINDNESS) || livingEntity.hasEffect(MobEffects.DARKNESS));"),
     ("   private float getMaxZoom(float cameraDist) {\n",
      f"   private float getMaxZoom(float cameraDist) {{\n      if ({F}on(\"CameraNoClip\")) {{\n         return cameraDist;\n      }}\n\n"))
edit(MC + "client/gui/Hud.java",
     ("equippable.slot() == slot && equippable.cameraOverlay().isPresent()) {",
      f"equippable.slot() == slot && equippable.cameraOverlay().isPresent()\n                  && !{F}on(\"NoPumpkin\")) {{"))
edit(MC + "client/renderer/fog/FogRenderer.java",
     ("      fog.renderDistanceEnd = renderDistanceInBlocks;\n",
      "      fog.renderDistanceEnd = renderDistanceInBlocks;\n"
      f"      if (fogType == FogType.ATMOSPHERIC && {F}on(\"NoFog\")) {{\n"
      "         fog.environmentalStart = fog.renderDistanceStart = 100000.0F;\n"
      "         fog.environmentalEnd = fog.renderDistanceEnd = 200000.0F;\n      }\n"))
edit(MC + "client/renderer/entity/LivingEntityRenderer.java",
     ("      state.xRot = entity.getXRot(partialTicks);\n",
      "      state.xRot = entity.getXRot(partialTicks);\n"
      f"      if ({F}showsServerView(entity)) {{\n"
      f"         state.yRot = Mth.wrapDegrees({F}serverYaw() - state.bodyRot);\n"
      f"         state.xRot = {F}serverPitch();\n      }}\n\n"))

# our own HUD shows the frames per second already
edit(MC + "client/gui/components/DebugScreenOverlay.java",
     ("	private void extractCompactPerformance(final GuiGraphicsExtractor graphics) {\n",
      f"	private void extractCompactPerformance(final GuiGraphicsExtractor graphics) {{\n		if ({F}on(\"HUD\")) {{\n			return;\n		}}\n\n"))

# the desktop test, see tools/desktop_test.sh: a system property takes the place of window.__eaglerAutoTest
edit("platform/src/main/java/net/lax1dude/eaglercraft/v1_8/internal/PlatformBootSignal.java",
     ("	public static boolean autoTestSp() {\n		return false;", "	public static boolean autoTestSp() {\n		return Boolean.getBoolean(\"fluxus.autotest\");"))
edit("target_lwjgl_desktop/build.gradle.kts",
     ('"-Xmx4G", "-Xms1G", "-Deagler.hosted=true",', '"-Xmx4G", "-Xms1G", "-Deagler.hosted=true", "-Dfluxus.autotest=true",'))
# there the world belongs to another name than the one you join with, and the test needs commands
edit(MC + "client/server/IntegratedServer.java",
     ("      return this.getSingleplayerProfile() != null && nameAndId.name()",
      "      return Boolean.getBoolean(\"fluxus.autotest\") || this.getSingleplayerProfile() != null && nameAndId.name()"))
# the tutorial notes would cover the module list in every new browser
edit(MC + "client/Options.java",
     ("public TutorialSteps tutorialStep = TutorialSteps.MOVEMENT;", "public TutorialSteps tutorialStep = TutorialSteps.NONE;"))
