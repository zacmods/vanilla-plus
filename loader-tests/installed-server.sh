#!/bin/bash
# Installs real dedicated servers the way players do, puts the finished jar in their mods folder and starts them.
# The other tests run the mod from its source folders; this one checks the jar itself.
# Usage: installed-server.sh <forge|fabric>. The versions come from installed_test_versions in
# <loader>/gradle.properties; Fabric's are in the main gradle.properties, as Fabric API versions.
LOADER="$1"; ROOT="$PWD"; FAILED=0; FOLDER="$ROOT/$LOADER"; [ "$LOADER" = fabric ] && FOLDER="$ROOT"
[ -n "$GAME_JAVA" ] && export JAVA_HOME="$GAME_JAVA" PATH="$GAME_JAVA/bin:$PATH" # the Java this Minecraft version runs on
JAR=$(ls "$FOLDER"/build/libs/*.jar | grep -vE "sources|unobfuscated" | head -1)
for version in $(sed -n 's/^installed_test_versions=//p' "$FOLDER/gradle.properties" | tr ',' ' '); do
	dir="$ROOT/installed/$version"; rm -rf "$dir"; mkdir -p "$dir/mods"; cd "$dir" || exit 1
	if [[ "$version" = 1.20.1-47.1.1* ]]; then # NeoForge: for 1.20.1 it was still a copy of Forge under the same name
		url="https://maven.neoforged.net/releases/net/neoforged/forge/$version/forge-$version-installer.jar"
	elif [ "$LOADER" = fabric ]; then
		fabricloader=$(sed -n 's/^loader_version=//p' "$ROOT/gradle.properties")
		url="https://meta.fabricmc.net/v2/versions/loader/${version#*+}/$fabricloader/1.0.1/server/jar"
	else
		url="https://maven.minecraftforge.net/net/minecraftforge/forge/$version/forge-$version-installer.jar"
	fi
	if [ "$LOADER" = fabric ]; then
		curl -fsSL --retry 3 -o server.jar "$url" && curl -fsSL --retry 3 -o mods/fabric-api.jar "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$version/fabric-api-$version.jar"
		echo 'java @user_jvm_args.txt -jar server.jar "$@"' > run.sh
	else
		curl -fsSL --retry 3 -o installer.jar "$url" && java -jar installer.jar --installServer > install.log 2>&1
	fi || { echo "FAIL $version: couldn't install the server"; [ -f install.log ] && tail -20 install.log; FAILED=1; continue; }
	# The first Forge versions for 1.20.3 come without a run.sh
	[ -f run.sh ] || echo "java @user_jvm_args.txt -jar $(ls forge-*.jar | head -1) \"\$@\"" > run.sh
	cp "$JAR" mods/; echo "eula=true" > eula.txt; printf 'online-mode=false\nserver-port=25599\n' > server.properties
	printf '\n-Dzacs_vanillaplus.audit=true\n' >> user_jvm_args.txt # the file may not end in a new line
	(timeout -k 20 300 bash run.sh nogui > server.log 2>&1 < /dev/null; echo "SERVER EXIT $?" >> server.log) &
	for _ in $(seq 1 150); do sleep 2; grep -qE 'Mixin audit finished|SERVER EXIT' server.log && break; done
	pkill -f 'nogui'; sleep 4
	[ -f config/zacs_vanillaplus.json ] || echo "The mod didn't load: it never wrote its settings file"
	if [ -f config/zacs_vanillaplus.json ] && grep -q 'Mixin audit finished' server.log && ! grep -qE 'InvalidInjection|InvalidMixin|MixinApplyError|MixinTransformerError|Crash Report' server.log \
		&& ! grep -E '/(ERROR|WARN)\]' server.log | grep zacs_vanillaplus | grep -qiE "fail|couldn|invalid|unknown|missing"; then
		echo "PASS $(basename "$JAR") on $LOADER $version"
	else
		echo "FAIL $(basename "$JAR") on $LOADER $version"; grep -E '/(ERROR|WARN)\]|Invalid(Injection|Mixin)|Crash Report' server.log | cut -c1-600 | head -30; grep -vE '^\s+at ' server.log | tail -40; FAILED=1
	fi
	cd "$ROOT" || exit 1
done
exit $FAILED
