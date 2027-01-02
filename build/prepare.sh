#!/usr/bin/env bash
# Fetches the 26.2 workspace into ./workspace and puts FluxusXP on top of it.
# Needs git, curl, python3 and an internet connection.
set -euo pipefail
cd "$(dirname "$0")/.."
. build/versions.sh

if [ ! -d workspace/.git ]; then
	git init -q workspace
	git -C workspace remote add origin "$WORKSPACE_REPO"
fi
git -C workspace fetch -q --no-tags --depth 1 origin "$WORKSPACE_COMMIT"
git -C workspace checkout -q --force --detach "$WORKSPACE_COMMIT"
git -C workspace clean -q -fd
chmod +x workspace/gradlew

mkdir -p cache
if ! echo "$SOUNDS_SHA256  cache/sounds.epk" | sha256sum --check --status 2>/dev/null; then
	curl --fail --silent --show-error --location --retry 3 "$KIT_URL" -o cache/kit.jar
	echo "$KIT_SHA256  cache/kit.jar" | sha256sum --check
	python3 -I build/extract_sounds.py cache/kit.jar cache/sounds.epk
	rm cache/kit.jar
	echo "$SOUNDS_SHA256  cache/sounds.epk" | sha256sum --check
fi
mkdir -p workspace/target_teavm/build/web
cp cache/sounds.epk workspace/target_teavm/build/web/sounds.epk

python3 -I build/apply.py
echo "workspace is ready"
