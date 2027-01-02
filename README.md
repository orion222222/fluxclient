# FluxusXP for Eaglercraft 26.2

One HTML file with 91 modules, the menu (Right Shift), the HUD editor, the logo sky and the cape. The 1.12.2 client is on the branch `fluxusxp-build`.

Get the page: open the newest green run of "Build FluxusXP 26.2" under Actions and download the artifact `FluxusXP-26.2`.

- `build/versions.sh` names the exact 26.2 workspace this is built from.
- `build/prepare.sh` fetches it and applies FluxusXP. The workflow then builds one HTML file, which takes about 45 minutes.
- `src` holds the FluxusXP code, `build/game_edits.py` the edits in the game's own files.
- `src/net/fluxus/util/SelfTest.java` tries every module in a flat world. `tools/desktop_test.sh` runs it on the desktop in about 15 minutes, `tools/browser_test.js` in Chrome with the finished page.

Not in this version: X-Ray. 26.2 builds its chunks in a separate program that modules can't reach, so OreESP marks the ores instead.
