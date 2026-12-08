#!/bin/bash
# Runs a list of lab measurements and appends one JSON line per run to OUT.
#   tools/run_labs.sh RUNS_FILE OUT.jsonl
# RUNS_FILE: one run per line, "LAB VARIANT THREADS JDK [JVM SWITCHES...]"; # starts a comment.
#   JDK is a number (17, 21, 25): the java of $JDK_17, $JDK_21, $JDK_25 (folders), or "java" on the PATH.
# A 1-thread run is held to one core (taskset, Linux). On Linux a run is measured again (up to 6 tries) when other
# users' programs used more than LIMIT cores (default 1.5) during it; each line records that number as "others".
# Needs: mvn package done (target/classes), python3. Java 25 runs also get target/java25 (tools/build25.sh).
set -uo pipefail
cd "$(dirname "$0")/.."
RUNS=$1; OUT=$2; LIMIT=${LIMIT:-1.5}; CORE=${BENCH_CORE:-2}
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
linux=0; [ -d /proc/self ] && command -v taskset > /dev/null && linux=1

java_of() {  # java_of 21 -> the java program of that JDK
  local home; home=$(eval echo "\${JDK_$1:-}")
  if [ -n "$home" ]; then echo "$home/bin/java"; else echo java; fi
}

wait_quiet() {  # until other users use less than 1.2 cores for 20 seconds
  [ $linux = 1 ] || return 0
  while true; do
    worst=$(python3 tools/others_load.py 10 2 | sort -n | tail -1)
    awk "BEGIN {exit !($worst < 1.2)}" && return 0
    echo "   waiting: others use $worst cores $(date +%T)" >&2
  done
}

grep -v '^\s*#' "$RUNS" | grep -v '^\s*$' | while read -r lab variant threads jdk switches; do
  pin=""; [ $linux = 1 ] && [ "$threads" = 1 ] && pin="taskset -c $CORE"
  java=$(java_of "$jdk")
  cp=target/classes; [ "$jdk" -ge 25 ] 2>/dev/null && [ -d target/java25 ] && cp=target/classes:target/java25
  for try in 1 2 3 4 5 6; do
    wait_quiet
    if [ $linux = 1 ]; then python3 tools/others_load.py 5 > "$TMP/others" & sampler=$!; fi
    # shellcheck disable=SC2086  # the switches are separate words on purpose
    $pin "$java" -Xmx8g $switches --add-modules jdk.incubator.vector -cp "$cp" speed.Main \
      "$lab" "$variant" "$threads" > "$TMP/line" 2> >(grep -v incubator >&2)
    code=$?
    worst=0
    if [ $linux = 1 ]; then kill $sampler; wait $sampler 2>/dev/null; worst=$(sort -n "$TMP/others" | tail -1); fi
    worst=${worst:-0}
    if [ $code != 0 ]; then echo "FAILED ($code): $lab $variant $threads $jdk $switches" >&2; break; fi
    echo "$lab $variant t$threads jdk$jdk $switches: try $try, others ${worst} cores" >&2
    if awk "BEGIN {exit !($worst <= $LIMIT)}"; then
      grep -v '^{' "$TMP/line" >&2  # JVM messages go to the log, not the results
      grep '^{' "$TMP/line" | sed "s/}\$/,\"others\":$worst,\"jdk\":\"$jdk\"}/" >> "$OUT"
      break
    fi
  done
done
echo "RUN LABS DONE $(date +%T)" >&2
