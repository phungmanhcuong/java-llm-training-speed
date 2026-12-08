# How every number here is measured

## The machine

All numbers come from one machine, unless a table says otherwise:

| | |
|---|---|
| Computer | AWS t4g.2xlarge (Graviton2) |
| Processor | 8 Arm Neoverse-N1 cores at 2.5 GHz |
| Vectors | 128-bit NEON: 4 float32 numbers per instruction; two vector units per core |
| Memory | 30 GB |
| System | Linux (Amazon Linux 2023), aarch64 |
| Java | OpenJDK 17.0.21 (Amazon Corretto); other versions are named in the tables |

On one core, a loop of independent multiply-adds that never touches memory reaches **39.7 GFLOP/s**. That is the
ceiling for any float32 matrix product on this core.

## One run

`tools/run_labs.sh` runs one lab variant in a fresh Java process:

1. **Correct first.** The variant's result is compared with the baseline's. If the largest difference is above the
   lab's tolerance, nothing is timed, the program ends with code 3, and the run is reported as wrong.
2. **Warm-up.** 3 seconds of work, so Java's compiler has compiled the hot loops.
3. **Five runs** of at least 1 second each. Each run gives seconds per pass. The tables show the **median** of the
   five, and the spread (slowest minus fastest, divided by the median).

## Fair runs

- **One thread means one core.** A 1-thread run is pinned to core 2 with `taskset`.
- **Other users.** The machine also runs other people's programs. Before each run the script waits until they use
  less than 1.2 cores. During the run it samples their use every 5 seconds. If they went above 1.5 cores, the run is
  thrown away and measured again, up to 6 times. Each result line records the highest value seen (`others`).
- **8-thread runs are noisier.** They share the machine with whatever else is running. Treat differences under 10%
  between 8-thread results as noise.

## What counts as a win

An idea wins when:

- its median is better than the baseline's by more than both spreads, and
- the result is the same as the baseline's (step 1), and
- it holds at both sizes of the lab where the lab has two.

Ideas that do not win stay in the tables, marked "no gain" or "slower". The point of this repo is to know which
popular advice holds on this machine, and which does not.

## The results files

`results/*.jsonl` holds one JSON line per run:

```json
{"lab":"matmul512","variant":"mtj","threads":1,"java":"17.0.13","flags":"-Xmx8g ...","runs":[0.00915, ...],"others":0.3,"jdk":"17"}
```

`tools/report.py` reads them and writes every table in the README and the guide, so no number is typed by hand.
