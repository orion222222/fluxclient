# FluxusXP for Eaglercraft 1.12.2

A black and white utility client, built on [Hackerboy-old/eagler12](https://github.com/Hackerboy-old/eagler12)
(commit `5b5dd85`). It builds to one self-contained file, `FluxusXP.html`.

## Build it on GitHub (nothing to install)

1. Fork `Hackerboy-old/eagler12`, or use your own copy, at commit `5b5dd85`.
2. Apply `fluxusxp.patch` and push, or upload everything inside `overlay/` over the repository
   (include the hidden `.github` folder).
3. Open the **Actions** tab, allow workflows if asked, and pick the **Build FluxusXP** run.
4. When it is done, download the **FluxusXP** artifact. `FluxusXP.html` is inside.

## Build it on your computer

You need git, internet access and a **JDK 11 to 19 (17 recommended)**. JDK 20 and newer do not work.

```sh
git clone https://github.com/Hackerboy-old/eagler12
cd eagler12
git checkout 5b5dd85
git apply /path/to/fluxusxp.patch
./build_fluxusxp.sh
```

On Windows run it in Git Bash.

## Using it

- **Right Shift** opens the menu, Right Shift or Esc closes it. There is one column per category; a filled row is on.
- Left click switches a module, right click unfolds its settings. The mouse wheel scrolls a long column.
- Drag a column by its title, right click the title to fold it. The layout is saved in the browser.
- Click **Keybind**, then press a key. Delete, Backspace or a right click clears it.
- **Search** at the bottom finds modules by name, **All off** switches everything off. Hover anything for an explanation.
- **Console** (Misc) shows a live log of module toggles and of any module that throws an error (marked FAILED).
- **Goto** (Movement) walks with normal movement. It does not teleport.
- **BedBomber** (Combat) only works in the Nether and the End, where beds explode.
- The ESP modules tell things apart without color: white fill for players, items and chests,
  black fill for hostile mobs and ender chests, outline only for the rest.

## Commands

Type these in chat. The prefix is `.` by default (change it with `.prefix`).

| Command | What it does |
| --- | --- |
| `.help` | List the commands |
| `.toggle <module>` | Turn a module on or off (`.toggle all off` turns everything off) |
| `.bind <module> <key>` | Bind a module to a key (`.bind killaura R`, `none` to clear) |
| `.binds` | List current keybinds |
| `.friend add\|remove\|list\|clear <name>` | Manage the friends list |
| `.goto <x> <z>` | Walk to coordinates (`.goto clear` to stop) |
| `.set <module> <setting> <value>` | Change a setting (`.set reach range 3.4`, `.set killaura weapononly on`, `.set killaura aim nearest`) |
| `.config save\|load\|list <name>` | Save or load a named config profile |
| `.panic` | Turn everything off |

## Modules

| Category | Modules |
| --- | --- |
| Combat | Teams, Surround, CrystalAura, BedBomber, HoleFiller, Killaura, MultiAura, ClickAura, TriggerBot, AimAssist, Criticals, AntiKnockback, Reach, Hitbox, AutoSword, AutoArmor, AutoTotem, AutoGapple, AutoXP |
| Movement | Flight, CreativeFlight, Jetpack, Glide, SpeedHack, BunnyHop, Strafe, AutoSprint, AutoWalk, Step, FastFall, HoleSnap, ElytraFly, AirJump, NoJumpDelay, AntiPush, NoFall, Jesus, Dolphin, Spider, FastLadder, HighJump, SafeWalk, Parkour, NoSlowdown, NoWeb, InvWalk, Goto |
| Render | Skybox, Cape, Chams, PlayerESP, MobESP, ItemESP, ChestESP, HoleESP, Tracers, BlockHighlight, FakePlayer, VisualRotations, ViewModel, SmoothCam, X-Ray, Fullbright, Freecam, Trajectories, NameTags, HealthTags, NoFog, NoWeather, NoHurtcam, NoFireOverlay, NoPumpkin, AntiBlind, CameraNoClip, HUD |
| Player | FastPlace, FastBreak, AutoTool, AutoMine, Nuker, ScaffoldWalk, AutoEat, Replenish, AutoSteal, AutoFish |
| Misc | Timer, AutoRespawn, AntiAFK, Panic, Rotations, Console |

### Teams and friends

Teams is on by default, and **All off** and Panic leave it on. No module targets a friend or teammate, your own clicks
don't hit them, and CrystalAura and BedBomber hold back when the blast would hurt them. The number next to Teams in the
module list is how many players nearby are covered.

- Friends: look at a player and middle click, or use `.friend add <name>`.
- Teammates: by scoreboard team (on), by name color (off) or by dyed leather armor as in BedWars (off).
- Some servers put everybody in one scoreboard team. If Killaura ignores everyone, switch **Scoreboard team** off and use
  one of the color options.
- Friends stay safe from the modules even with Teams off. A sword's sweep can still touch a teammate next to your target.

### HUD editor

Open it with **Edit HUD** at the bottom of the menu or with `.hud`.

- Drag a part to move it. It snaps to the screen edges, the middle and the other parts; hold Shift to place it freely.
- Right click switches a part on or off, the scroll wheel resizes it from 50% to 300%.
- Arrow keys move the selected part by 1 pixel, with Shift by 10. `+` and `-` resize it.
- **Reset all** puts every part back. Press it twice.
- Parts: Watermark, Module list, Coordinates, Target, Console, and off by default Stats (ping, clicks per second, speed),
  Keystrokes, Armor, Supplies (totems, golden apples, crystals, experience bottles) and Effects.
- A part keeps its corner when the window changes. The layout is saved with the other settings and with `.config save`.

### Skybox, cape and logo

Skybox and Cape are on by default. They are decoration, so they are not in the on-screen module list and **All off**
leaves them alone; switch them in the Render column. Skybox has settings for size, height, brightness, turning and clouds.

Cape shows the full resolution cape on your own screen. A new profile also starts with a small version of it as its
Eaglercraft cape, which is what other players see on servers that support capes. An existing profile keeps its cape.

New profiles are called `FluxusXP_User` plus three digits. Minecraft names can't contain spaces and end at 16 characters.
An existing profile keeps its name; change it under Edit Profile.

The pictures are in `desktopRuntime/resources/assets/eagler/fluxus`.

### CrystalAura

Damage is worked out like the 1.12.2 server does it: distance, cover, difficulty, armor, toughness, protection and
resistance. In the open a crystal four blocks away deals about 47 damage before armor, so with the default limit of
8 self damage the module mostly waits until you stand in a hole or use Surround. The module list shows `too risky`
when only the self damage limit keeps it from placing. FakePlayer gives you a target to try settings on.

Only one module can turn your silent rotation per tick. Combat modules earlier in the list win, the others wait.

### The four main modules

| Module | Options worth knowing |
| --- | --- |
| Killaura | Target mode (Single / Switch), Sticky target, Aim point (Center / Eyes / Nearest), Predict ticks, Crit timing (Off / Falling only / Auto jump), Weapon only, Target HUD. Crit timing needs the hit to happen while falling, so "Falling only" does nothing on flat ground; "Auto jump" jumps for you. |
| Criticals | Packet / Mini Jump / Full Jump, Only on full charge, Stop sprinting, Delay. Packet mode crits on the hit itself. The jump modes only help on hits made while already airborne. A sprinting hit is never a critical in 1.12, so sprint is cancelled for the hit. |
| Flight | Vanilla or Smooth (acceleration and glide), Horizontal and Vertical speed, Sprint boost, Void guard. No anti-kick: a server that kicks for flying still will. |
| ScaffoldWalk | Tower (hold jump), Keep height, Rotate (silent), Block choice, Delay, Swing, Block counter. It only places against faces you could actually see, so it cannot build blocks "ahead" of the edge you stand on. |

Names, defaults and behaviour follow Wurst7 where 1.12.2 allows it. Wurst's server crashers, its
anti-cheat bypass options and Anti-Kick are not included, and nothing here tries to evade a server’s anti-cheat, so a server that kicks for flying will still
do that. Many servers ban cheat clients: use this in singleplayer or where it is allowed.

## License

The modules are adapted from [Wurst7](https://github.com/Wurst-Imperium/Wurst7), which is under the
GNU General Public License v3. The code in `src/game/java/net/fluxus` is therefore under GPLv3 too
(see `LICENSE-GPL3.txt` in that folder). If you share the client, share its source as well.
FluxusXP is not made or endorsed by the Wurst team.

## Status

- All 3,577 source files checked (everything except `src/teavm`) compile with `javac`.
- The client was run in the repository's desktop runtime, which uses the same game code on a normal JVM, in a
  singleplayer world. Checked there for version 2.1: the column menu (toggling, settings, keybinds, dragging, folding,
  scrolling, search, layout after a restart), CrystalAura in Single and MultiPlace mode, Surround, BedBomber in the End,
  HoleFiller, HoleSnap, HoleESP, AutoGapple, AutoXP, Replenish, AutoSteal on a shulker box, ElytraFly, Strafe, AirJump,
  FastFall, AntiPush, Chams, Tracers, BlockHighlight, ViewModel, VisualRotations, PlayerESP and HealthTags on a
  FakePlayer, Criticals while sprinting, Rotations with Killaura, and every module switched on at the same time.
- Checked for version 2.5: moving, snapping, resizing, switching and resetting in the HUD editor, the layout after a restart, the wall range of Killaura and
  CrystalAura, neutral mobs. Not checked: placing with Shift, the + and - keys,
  Prefer in AutoArmor and Finish below in CrystalAura.
- Checked for version 2.4: the auras against the ender dragon, AutoMine after the menu, AutoSword while eating,
  AutoSteal on server menus, armor color teams, dying, changing dimension and rejoining with modules on.
- The GitHub build also plays the finished page in Chrome (`tools/browser_test.js`): title screen, new world, every
  module on, saving, reloading the page and rejoining. Pictures are in the `browser-test` download of each run.
- Checked for version 2.3: Teams by scoreboard, name color and friends list, blocked hits, middle click, Killaura and
  MultiAura next to a teammate, CrystalAura with a teammate beside the target. The other players were client-side
  stand-ins, not real connections. The armor color option was not checked.
- Checked for version 2.2: Skybox on and off and under water, Cape, the small profile cape, an elytra with the cape on,
  the title screen, the generated name on a new profile.
- The packaging was checked with the repository's old `classes.js`: the result is one HTML file that starts from an
  empty folder in Chromium and loads nothing else. That shows the page format works, not that FluxusXP compiles.
- Checked for earlier versions only: most of the other modules.
- Not checked in play: FastPlace, NoHurtcam, CameraNoClip, SmoothCam, NoJumpDelay on its own, pushing by blocks and water.
- Not checked at all: multiplayer.
