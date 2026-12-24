#!/bin/bash
# Plays ClientSmokeTest: starts the game, then does what its "CLIENTTEST ..." log lines ask for (key presses,
# clicks, screenshots) on the virtual display. Usage: client-test.sh <neoforge|forge> <gradle task>
# Needs a display in $DISPLAY with a window manager, xdotool and ImageMagick, and a world in <loader>/run/world (from the server test).
LOADER="$1"; TASK="$2"; LOG=clienttest.log; SHOTS=clienttest-shots
rm -rf "$SHOTS" "$LOADER/run/saves/clienttest"; mkdir -p "$SHOTS" "$LOADER/run/saves"
cp -r "$LOADER/run/world" "$LOADER/run/saves/clienttest"; rm -f "$LOADER/run/saves/clienttest/session.lock"
(timeout -k 30 900 ./gradlew -p "$LOADER" "$TASK" --console=plain > "$LOG" 2>&1; echo "BOOT-TEST EXIT $?" >> "$LOG") &
handled=0
for _ in $(seq 1 420); do
	sleep 1
	mapfile -t lines < <(grep -oE 'CLIENTTEST (KEY|CLICK|SHOT|DONE).*|BOOT-TEST EXIT.*' "$LOG")
	while [ "$handled" -lt "${#lines[@]}" ]; do
		read -r _ what a b <<< "${lines[$handled]}"; handled=$((handled + 1))
		window=$(xdotool search --onlyvisible --name Minecraft | tail -1)
		case "$what" in
			KEY) xdotool windowactivate --sync "$window"; echo "key $a to window $window, focus is on $(xdotool getwindowfocus)"; sleep 0.5; xdotool keydown "$a"; sleep 0.2; xdotool keyup "$a" ;;
			CLICK) sleep 1; xdotool windowactivate --sync "$window"; echo "click $a $b in window $window"; xdotool mousemove --window "$window" "$a" "$b"; sleep 0.5
				xdotool mousedown 1; sleep 0.2; xdotool mouseup 1; sleep 0.3; xdotool mousemove --window "$window" 5 5 ;;
			SHOT) sleep 1.5; import -window root "$SHOTS/$a.png" ;;
			DONE|EXIT) break 2 ;;
		esac
	done
done
import -window root "$SHOTS/last.png"
pkill java; sleep 5
grep -oE 'CLIENTTEST (PASS|FAIL).*' "$LOG"
grep -q 'CLIENTTEST DONE' "$LOG" && ! grep -q 'CLIENTTEST FAIL' "$LOG"
