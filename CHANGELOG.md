# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [Semantic Versioning](https://semver.org/).

## [0.2.3] - 2026-12-09

### Added
- The one-pass gate of SmolLM2 (silu(gate) * up), measured on mini-torch-java (main against pull request 16, in
  turns): forward and backward about 1.25x faster on one core, forward alone no gain; load 26-35 on 8 cores.
- `results/mtj/`: the A/B runs on mini-torch-java (silu and the gate), and a section in `docs/results.md` that
  `tools/report.py` writes from them.

## [0.2.2] - 2026-12-09

### Added
- The `silu` result, measured on mini-torch-java (main against pull request 15, in turns): about 8x faster forward
  and 7x with backward on one core. The machine was busy (load 25-36 on 8 cores), which the guide states with the
  numbers; the raw runs are in `results/evidence/silu-before-after.txt`.

## [0.2.1] - 2026-12-09

### Fixed
- The guide and README after a hostile review: they now say which results were run in turns and which were single
  runs, quote the quiet pairs where other programs loaded one side of a pair, and correct five ranges (broadcast,
  GraalVM, buffer reuse, the two switches, block shapes). A "limits" section lists what the method cannot show.
- `results/evidence/`: the profile, the full training-step timings and the compiled-loop counts the guide quotes.

## [0.2.0] - 2026-12-09

### Added
- `docs/guide.md`: what held up and what did not, where a SmolLM2 training step spends its time, how to measure.
- A lab for merged products (`qkv512`, `gateup512`) and three kernels (4x5, 5x4, and positions that grow by a
  constant). Results of batch 4 (these) and batch 5 (GraalVM 25 against Corretto 25 and 17).
- `tools/report.py` shows runs done in turns as pairs; `tools/jfr_ops.py` groups a profile by your own code.

## [0.1.0] - 2026-12-09

### Added
- The lab harness: a lab checks each idea's answer against the baseline before it times it (`speed.Main`), and
  `tools/run_labs.sh` runs a list of labs pinned to one core, repeating a run when other programs were busy.
- Labs: matrix product (mini-torch-java's kernel, 10 other block shapes, and switches for buffer reuse, zero start,
  depth, group and thread grain), softmax, AdamW step, a chain of elementwise steps, and a thread-pool test. A
  softmax lab that needs Java 25 (`java25/`, the vector API's own e^x).
- Results of three batches on an AWS Graviton2 server (Java 17, 21 and 25), and `tools/report.py` for the tables.
- `tools/gen_kernels.py` writes the kernels; `tools/loop_asm.py` counts the instructions of a compiled loop
  without hsdis.
