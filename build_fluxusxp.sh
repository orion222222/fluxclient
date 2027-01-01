#!/bin/sh
# Builds FluxusXP into one self-contained HTML file: FluxusXP.html
#
# Needs
#   - a JDK 11 to 19 (17 recommended). The bundled Gradle 8.0 cannot run on newer JDKs.
#   - an internet connection on the first run, so Gradle can fetch TeaVM and its
#     dependencies from Maven Central and the Gradle plugin portal.
#
# Steps (the same ones as CompileJS.sh, CompileEPK.sh and MakeOfflineDownload.sh):
#   1. TeaVM compiles the Java sources to javascript/classes.js
#   2. CompileEPK packs desktopRuntime/resources into javascript/assets.epk
#   3. MakeOfflineDownload bundles both into the HTML template
set -e
cd "$(dirname "$0")"

JAVA_BIN=java
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA_BIN="$JAVA_HOME/bin/java"
fi

if [ -z "$FLUXUS_SKIP_JDK_CHECK" ]; then
    JV=$("$JAVA_BIN" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)
    if [ -z "$JV" ]; then
        echo "java was not found. Install a JDK (17 recommended) and run this again."
        exit 1
    fi
    if [ "$JV" -lt 11 ] || [ "$JV" -gt 19 ]; then
        echo "Found JDK $JV. This project builds with Gradle 8.0, which needs a JDK from 11 to 19 (17 recommended)."
        echo "Point JAVA_HOME at a JDK 17 and run this again. FLUXUS_SKIP_JDK_CHECK=1 skips this check."
        exit 1
    fi
fi

MARK=javascript/.fluxus_build_start
touch "$MARK"

echo "[1/3] Compiling the Java sources to JavaScript with TeaVM (this takes a few minutes)..."
chmod +x gradlew
./gradlew generateJavascript

# The repository ships a prebuilt classes.js of the unmodified client. Make sure what we
# are about to bundle is a fresh build that really contains FluxusXP.
if [ -z "$(find javascript/classes.js -newer "$MARK" 2>/dev/null)" ]; then
    echo "TeaVM did not produce a fresh javascript/classes.js, so nothing was bundled."
    rm -f "$MARK"
    exit 1
fi
if ! grep -q "fluxusxp_config_v1" javascript/classes.js; then
    echo "javascript/classes.js was built, but it does not contain the FluxusXP client."
    echo "Make sure the FluxusXP changes are applied to this source tree, then run this again."
    rm -f "$MARK"
    exit 1
fi
rm -f "$MARK"

echo "[2/3] Packing the game assets..."
"$JAVA_BIN" -jar desktopRuntime/CompileEPK.jar desktopRuntime/resources javascript/assets.epk

echo "[3/3] Bundling everything into one HTML file..."
"$JAVA_BIN" -cp "desktopRuntime/MakeOfflineDownload.jar:desktopRuntime/CompileEPK.jar" \
    net.lax1dude.eaglercraft.v1_8.buildtools.workspace.MakeOfflineDownload \
    javascript/OfflineDownloadTemplate.txt javascript/classes.js javascript/assets.epk \
    javascript/Eaglercraft_1.12_Offline_en_US.html javascript/Eaglercraft_1.12_Offline_International.html \
    javascript/lang

# Everything has to be inside the page: no script, image or stylesheet may point to another file or server.
if grep -aqE '<(script|img|iframe|link)[^>]* (src|href)="([^"d]|d[^"a])' javascript/Eaglercraft_1.12_Offline_en_US.html; then
    echo "The page still refers to another file, so it is not a single-file build."
    exit 1
fi

cp javascript/Eaglercraft_1.12_Offline_en_US.html FluxusXP.html
echo
echo "Done: $(pwd)/FluxusXP.html ($(du -h FluxusXP.html | cut -f1))"
echo "Open it in Chrome, Edge or Firefox. It needs no server and no internet."
