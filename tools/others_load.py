"""How many cores other users' programs use: prints one number per interval.   python3 foreign.py SECONDS [COUNT]
"Other" = every process not owned by the user who runs this (the benchmark runs as that user)."""
import os
import sys
import time

interval, count = float(sys.argv[1]), int(sys.argv[2]) if len(sys.argv) > 2 else 10 ** 9
me, ticks = os.getuid(), os.sysconf("SC_CLK_TCK")


def snapshot():
    used = {}
    for pid in os.listdir("/proc"):
        if not pid.isdigit():
            continue
        try:
            if os.stat(f"/proc/{pid}").st_uid == me:
                continue
            fields = open(f"/proc/{pid}/stat").read().rsplit(")", 1)[1].split()
            used[pid] = int(fields[11]) + int(fields[12])  # utime + stime
        except (OSError, IndexError):
            pass
    return used


before, at = snapshot(), time.time()
for _ in range(count):
    time.sleep(interval)
    now, t = snapshot(), time.time()
    cores = sum(now[p] - before.get(p, now[p]) for p in now) / ticks / (t - at)
    print(f"{cores:.2f}", flush=True)
    before, at = now, t
