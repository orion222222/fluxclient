"""Copies FluxusXP into the 26.2 workspace and makes the edits in the game's own files.

Every edit names the exact text it replaces. If the text is missing or there more than once the build stops,
so an edit can never be lost without anybody noticing.
"""
import pathlib
import shutil
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
WORKSPACE = ROOT / "workspace"
JAVA = WORKSPACE / "game/src/main/java"
RESOURCES = WORKSPACE / "game/src/main/resources"


def edit(file, *pairs):
    path = WORKSPACE / file
    text = path.read_text(encoding="utf-8")
    for old, new in pairs:
        found = text.count(old)
        if found != 1:
            sys.exit(f"{file}: expected this text once, found it {found} times:\n{old}")
        text = text.replace(old, new)
    path.write_text(text, encoding="utf-8")


def copy(source, target):
    if source.is_dir():
        shutil.copytree(source, target, dirs_exist_ok=True)


copy(ROOT / "src", JAVA)
copy(ROOT / "resources", RESOURCES)

# music is a separate download in this version, so the page is built without it
edit("wasm-toolchain/build-single-html.js",
     ("if (!fs.existsSync(musicSource)) {", "if (withMusic && !fs.existsSync(musicSource)) {"),
     ("if (withoutMusic && !liteBuild) {\n  const musicPack", "if (withoutMusic && !liteBuild && fs.existsSync(musicSource)) {\n  const musicPack"),
     ("if (withoutMusic && outputBytes > target && !diagnosticBuild && !fastPackage) {",
      "if (false) { // no size limit"))

edits = ROOT / "build/game_edits.py"
if edits.exists():
    exec(compile(edits.read_text(encoding="utf-8"), str(edits), "exec"), {"edit": edit})
print("FluxusXP applied")
