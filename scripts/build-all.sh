#!/usr/bin/env bash
# Builds one Minecraft version at a time and keeps going when one fails.
# scripts/build-all.sh "1.20.1,26.4.1" true   builds those two and starts a test server for each loader.
set -u
cd "$(dirname "$0")/.."
versions="${1:-}"
server_test="${2:-false}"
[ -n "$versions" ] || versions=$(python3 -c 'import json; print(",".join(json.load(open("versions.json"))))')
mkdir -p build/logs build/jars
failed=()

try_server() {
	local node="$1" log="build/logs/$1-server.log" run="versions/$1/run"
	mkdir -p "$run"
	echo "eula=true" > "$run/eula.txt"
	printf 'online-mode=false\nlevel-type=minecraft\\:flat\nwhite-list=false\n' > "$run/server.properties"
	# Forge and NeoForge don't pass typed commands on to a dev server, so it gets stopped from outside.
	./gradlew ":$node:runServer" --console=plain > "$log" 2>&1 < /dev/null &
	local gradle=$!
	for _ in $(seq 100); do
		sleep 3
		if grep -q 'For help, type' "$log" || ! kill -0 "$gradle" 2>/dev/null; then break; fi
	done
	sleep 3
	./gradlew --stop > /dev/null
	pkill -f "$PWD/$run" || true
	wait "$gradle" 2>/dev/null
	grep -q 'For help, type' "$log" && ! grep -qi 'mixin apply.*failed' "$log"
}

IFS=, read -ra list <<< "$versions"
for mc in "${list[@]}"; do
	mc="${mc// /}"
	export MC="$mc"
	for loader in fabric forge neoforge; do
		python3 - "$mc" "$loader" <<-'PY' || continue
			import json, sys
			info = json.load(open("versions.json"))[sys.argv[1]]
			sys.exit(0 if sys.argv[2] in info else 1)
		PY
		node="$mc-$loader"
		echo "::group::$node"
		if ./gradlew ":$node:collect" --console=plain --stacktrace > "build/logs/$node.log" 2>&1; then
			echo "built $node"
			if [ "$server_test" = true ]; then
				if try_server "$node"; then echo "server ok $node"; else failed+=("$node-server"); tail -n 60 "build/logs/$node-server.log"; fi
			fi
		else
			failed+=("$node")
grep -E ' error: |What went wrong' -A5 "build/logs/$node.log" | awk '!seen[$0]++' | head -70
		fi
		echo "::endgroup::"
	done
done
ls -l build/jars
if [ ${#failed[@]} -gt 0 ]; then
	echo "FAILED: ${failed[*]}"
	exit 1
fi
