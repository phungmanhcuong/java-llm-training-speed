# Results

Written by `tools/report.py` from `results/*.jsonl`: do not edit by hand. How each number is measured:
[method.md](method.md).

- **median ms**: the middle of 5 runs of at least 1 second each, after 3 seconds of warm-up.
- **spread**: slowest run minus fastest run, divided by the median.
- **vs baseline**: the lab's first variant on Java 17 at the same thread count (the first such run in the file),
  divided by this run. Above 1.00x is faster. Within a batch, runs of the same variant can differ by 5-10%, so
  small differences here are noise; batch 3 runs each idea in turns with the baseline for that reason.
- **others**: the most cores other users' programs took during the run.
- **switches**: JVM switches beyond `-Xmx8g`. S2 means `-XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=400`.


## desk-2026-12-09-batch1



### matmul512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 9.525 | 4.2% | 1.00x | 0.18 |
| k4x6rep | 1 | 17 | S2 | 10.832 | 1.2% | 0.88x | 0.4 |
| k4x6bc | 1 | 17 | S2 | 15.709 | 1.0% | 0.61x | 0.2 |
| k6x4rep | 1 | 17 | S2 | 12.692 | 1.9% | 0.75x | 0.45 |
| k6x4bc | 1 | 17 | S2 | 14.856 | 0.8% | 0.64x | 0.09 |
| k6x4bcpre | 1 | 17 | S2 | 15.140 | 1.7% | 0.63x | 0.22 |
| k5x4bc | 1 | 17 | S2 | 14.692 | 2.2% | 0.65x | 0.27 |
| k5x4bcpre | 1 | 17 | S2 | 14.262 | 2.9% | 0.67x | 0.33 |
| k8x3bc | 1 | 17 | S2 | 22.013 | 1.2% | 0.43x | 0.21 |
| k4x4bcpre | 1 | 17 | S2 | 14.583 | 1.8% | 0.65x | 0.51 |
| k4x6rep-zero | 1 | 17 | S2 | 10.595 | 0.6% | 0.90x | 0.22 |
| k4x6rep-reuse | 1 | 17 | S2 | 11.005 | 3.0% | 0.87x | 0.5 |
| k4x6rep-d512 | 1 | 17 | S2 | 11.094 | 1.1% | 0.86x | 0.1 |
| k4x6bc-d512 | 1 | 17 | S2 | 15.414 | 0.8% | 0.62x | 0.53 |
| mtj | 8 | 17 | S2 | 1.340 | 5.6% | 1.00x | 0.35 |
| k4x6rep | 8 | 17 | S2 | 1.543 | 12.8% | 0.87x | 1.03 |
| k4x6rep-g1 | 8 | 17 | S2 | 1.741 | 11.2% | 0.77x | 0.45 |
| k4x6rep-reuse | 8 | 17 | S2 | 1.620 | 28.0% | 0.83x | 1.06 |
| k6x4bc | 8 | 17 | S2 | 2.590 | 1.8% | 0.52x | 0.11 |
| mtj | 1 | 17 | S2 -Xms8g -XX:+AlwaysPreTouch -XX:+UseTransparentHugePages | 8.601 | 1.7% | 1.11x | 0.3 |
| mtj | 1 | 17 | S2 -XX:+UseParallelGC | 8.755 | 4.5% | 1.09x | 0.49 |
| mtj | 1 | 17 | S2 -XX:+UnlockDiagnosticVMOptions -XX:SoftwarePrefetchHintDistance=0 | 8.599 | 2.6% | 1.11x | 0.2 |
| mtj | 1 | 17 | S2 -XX:LoopMaxUnroll=32 | 8.631 | 0.5% | 1.10x | 0.96 |
| mtj (note 1) | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:CompileCommand=option,speed.mtj.VectorMatMul::*,intx,LoopUnrollLimit,400 | 9.203 | 1.1% | 1.04x | 0.08 |
| mtj | 8 | 17 | S2 -XX:+UnlockDiagnosticVMOptions -XX:OnSpinWaitInst=isb | 1.255 | 26.7% | 1.07x | 1.08 |
| mtj | 8 | 17 | S2 -Xms8g -XX:+AlwaysPreTouch -XX:+UseTransparentHugePages | 1.201 | 3.8% | 1.12x | 0.21 |

Note 1: Java 17 rejected this per-method option, so the run used the default unroll limit (60).

### matmul2048x576

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 42.610 | 0.5% | 1.00x | 0.16 |
| k4x6rep | 1 | 17 | S2 | 50.482 | 0.7% | 0.84x | 0.58 |
| k4x6bc | 1 | 17 | S2 | 76.351 | 0.2% | 0.56x | 0.11 |
| k6x4rep | 1 | 17 | S2 | 59.070 | 0.4% | 0.72x | 0.74 |
| k6x4bc | 1 | 17 | S2 | 78.770 | 1.7% | 0.54x | 0.3 |
| k6x4bcpre | 1 | 17 | S2 | 74.967 | 0.5% | 0.57x | 0.85 |
| k5x4bc | 1 | 17 | S2 | 74.731 | 0.5% | 0.57x | 0.48 |
| k5x4bcpre | 1 | 17 | S2 | 71.487 | 0.5% | 0.60x | 0.89 |
| k8x3bc | 1 | 17 | S2 | 111.268 | 1.4% | 0.38x | 0.35 |
| k4x4bcpre | 1 | 17 | S2 | 72.393 | 0.2% | 0.59x | 0.78 |
| k4x6rep-zero | 1 | 17 | S2 | 50.991 | 0.6% | 0.84x | 0.46 |
| k4x6rep-reuse | 1 | 17 | S2 | 50.540 | 0.3% | 0.84x | 0.76 |
| k4x6rep-d512 | 1 | 17 | S2 | 52.504 | 0.8% | 0.81x | 0.49 |
| k4x6bc-d512 | 1 | 17 | S2 | 75.045 | 0.2% | 0.57x | 0.71 |
| mtj | 8 | 17 | S2 | 7.024 | 7.7% | 1.00x | 1.15 |
| k4x6rep | 8 | 17 | S2 | 7.800 | 7.4% | 0.90x | 0.2 |
| k4x6rep-g1 | 8 | 17 | S2 | 8.542 | 7.8% | 0.82x | 1.08 |
| k4x6rep-reuse | 8 | 17 | S2 | 6.716 | 6.8% | 1.05x | 0.21 |
| k6x4bc | 8 | 17 | S2 | 12.361 | 4.7% | 0.57x | 1.07 |
| mtj | 1 | 17 | S2 -Xms8g -XX:+AlwaysPreTouch -XX:+UseTransparentHugePages | 42.167 | 0.3% | 1.01x | 1.06 |
| mtj | 1 | 17 | S2 -XX:+UseParallelGC | 43.686 | 1.7% | 0.98x | 0.34 |
| mtj | 1 | 17 | S2 -XX:+UnlockDiagnosticVMOptions -XX:SoftwarePrefetchHintDistance=0 | 42.578 | 1.2% | 1.00x | 0.12 |
| mtj | 1 | 17 | S2 -XX:LoopMaxUnroll=32 | 43.577 | 1.2% | 0.98x | 0.2 |
| mtj (note 1) | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:CompileCommand=option,speed.mtj.VectorMatMul::*,intx,LoopUnrollLimit,400 | 44.602 | 0.4% | 0.96x | 0.17 |
| mtj | 8 | 17 | S2 -XX:+UnlockDiagnosticVMOptions -XX:OnSpinWaitInst=isb | 5.775 | 13.8% | 1.22x | 0.12 |
| mtj | 8 | 17 | S2 -Xms8g -XX:+AlwaysPreTouch -XX:+UseTransparentHugePages | 7.392 | 9.7% | 0.95x | 1.38 |

Note 1: Java 17 rejected this per-method option, so the run used the default unroll limit (60).

## desk-2026-12-09-batch2



### matmul512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 8.592 | 0.8% | 1.00x | 0.17 |
| k4x6rep | 1 | 17 | S2 | 10.802 | 1.3% | 0.80x | 1.08 |
| k4x6bc | 1 | 17 | S2 | 15.649 | 0.9% | 0.55x | 0.19 |
| k6x4bc | 1 | 17 | S2 | 15.547 | 1.8% | 0.55x | 1.15 |
| mtj | 1 | 17 |  | 9.472 | 1.9% | 0.91x | 0.2 |
| mtj | 8 | 17 | S2 | 1.543 | 14.6% | 1.00x | 1.07 |
| mtj | 1 | 21 | S2 | 9.055 | 0.9% | 0.95x | 0.18 |
| k4x6rep | 1 | 21 | S2 | 11.619 | 12.3% | 0.74x | 1.2 |
| k4x6bc | 1 | 21 | S2 | 11.997 | 1.2% | 0.72x | 0.11 |
| k6x4bc | 1 | 21 | S2 | 12.735 | 3.6% | 0.67x | 1.07 |
| mtj | 1 | 21 |  | 9.789 | 2.0% | 0.88x | 0.25 |
| mtj | 8 | 21 | S2 | 1.667 | 9.5% | 0.93x | 0.66 |
| mtj | 1 | 25 | S2 | 9.385 | 0.2% | 0.92x | 0.45 |
| k4x6rep | 1 | 25 | S2 | 10.840 | 0.7% | 0.79x | 0.78 |
| k4x6bc | 1 | 25 | S2 | 12.278 | 0.7% | 0.70x | 0.33 |
| k6x4bc | 1 | 25 | S2 | 12.833 | 1.3% | 0.67x | 0.78 |
| mtj | 1 | 25 |  | 10.136 | 2.3% | 0.85x | 0.33 |
| mtj | 8 | 25 | S2 | 1.321 | 28.1% | 1.17x | 0.1 |

### matmul2048x576

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 42.561 | 0.4% | 1.00x | 0.19 |
| k4x6rep | 1 | 17 | S2 | 50.745 | 0.3% | 0.84x | 1.18 |
| k4x6bc | 1 | 17 | S2 | 76.632 | 0.1% | 0.56x | 0.18 |
| k6x4bc | 1 | 17 | S2 | 74.171 | 0.2% | 0.57x | 1.18 |
| mtj | 1 | 17 |  | 50.561 | 2.1% | 0.84x | 0.1 |
| mtj | 8 | 17 | S2 | 6.940 | 4.6% | 1.00x | 1.17 |
| mtj | 1 | 21 | S2 | 46.108 | 1.9% | 0.92x | 0.35 |
| k4x6rep | 1 | 21 | S2 | 52.363 | 0.5% | 0.81x | 1.04 |
| k4x6bc | 1 | 21 | S2 | 58.571 | 1.6% | 0.73x | 0.52 |
| k6x4bc | 1 | 21 | S2 | 63.684 | 0.2% | 0.67x | 1.2 |
| mtj | 1 | 21 |  | 49.789 | 2.3% | 0.85x | 0.35 |
| mtj | 8 | 21 | S2 | 7.640 | 12.0% | 0.91x | 0.17 |
| mtj | 1 | 25 | S2 | 46.258 | 1.8% | 0.92x | 0.08 |
| k4x6rep | 1 | 25 | S2 | 51.906 | 0.2% | 0.82x | 0.15 |
| k4x6bc | 1 | 25 | S2 | 60.028 | 0.5% | 0.71x | 0.36 |
| k6x4bc | 1 | 25 | S2 | 64.185 | 0.9% | 0.66x | 0.14 |
| mtj | 1 | 25 |  | 48.964 | 2.4% | 0.87x | 0.1 |
| mtj | 8 | 25 | S2 | 6.349 | 6.8% | 1.09x | 0.1 |

### softmax64x4096

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| twice (note 1) | 1 | 17 |  | 1.020 | 1.2% | 1.00x | 0.05 |
| acc | 1 | 17 |  | 1.934 | 0.3% | 0.53x | 0.16 |
| acc4 | 1 | 17 |  | 2.330 | 2.3% | 0.44x | 0.06 |
| fused | 1 | 17 |  | 0.604 | 8.0% | 1.69x | 0.05 |
| twice (note 1) | 8 | 17 |  | 1.313 | 21.5% | 1.00x | 1.02 |
| acc | 8 | 17 |  | 0.873 | 3.0% | 1.50x | 0.08 |
| acc4 | 8 | 17 |  | 0.354 | 6.1% | 3.71x | 1.07 |
| fused | 8 | 17 |  | 0.085 | 6.3% | 15.39x | 0.2 |
| twice (note 1) | 1 | 25 |  | 1.296 | 1.1% | 0.79x | 0.08 |
| acc | 1 | 25 |  | 1.866 | 0.2% | 0.55x | 0.15 |
| acc4 | 1 | 25 |  | 2.598 | 0.4% | 0.39x | 1.03 |
| fused | 1 | 25 |  | 0.726 | 1.5% | 1.41x | 0.06 |
| twice (note 1) | 8 | 25 |  | 0.278 | 11.1% | 4.72x | 0.49 |
| acc | 8 | 25 |  | 0.252 | 9.2% | 5.20x | 0.04 |
| acc4 | 8 | 25 |  | 0.315 | 10.5% | 4.17x | 0.58 |
| fused | 8 | 25 |  | 0.092 | 3.2% | 14.29x | 0.07 |
| acc4 | 1 | 17 | -XX:CompileCommand=inline,speed.labs.rows.FastRows::exp | 2.140 | 0.8% | 0.48x | 0.07 |

Note 1: run as 'mtj' by mistake; this is the e^x-twice path, not Tensor.softmax.

### softmax512x576

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| twice (note 1) | 1 | 17 |  | 1.181 | 1.2% | 1.00x | 0.25 |
| acc | 1 | 17 |  | 2.254 | 0.3% | 0.52x | 0.37 |
| acc4 | 1 | 17 |  | 2.612 | 3.3% | 0.45x | 0.59 |
| fused | 1 | 17 |  | 0.734 | 8.2% | 1.61x | 0.34 |
| twice (note 1) | 8 | 17 |  | 0.273 | 7.4% | 1.00x | 1.06 |
| acc | 8 | 17 |  | 0.291 | 9.4% | 0.94x | 0.1 |
| acc4 | 8 | 17 |  | 0.475 | 5.4% | 0.57x | 0.81 |
| fused | 8 | 17 |  | 0.105 | 30.0% | 2.59x | 0.06 |
| twice (note 1) | 1 | 25 |  | 1.496 | 2.2% | 0.79x | 1.03 |
| acc | 1 | 25 |  | 2.155 | 0.2% | 0.55x | 0.15 |
| acc4 | 1 | 25 |  | 2.996 | 2.3% | 0.39x | 1.28 |
| fused | 1 | 25 |  | 0.804 | 0.7% | 1.47x | 0.08 |
| twice (note 1) | 8 | 25 |  | 0.248 | 43.0% | 1.10x | 0.97 |
| acc | 8 | 25 |  | 0.278 | 7.5% | 0.98x | 0.06 |
| acc4 | 8 | 25 |  | 0.425 | 19.4% | 0.64x | 1.03 |
| fused | 8 | 25 |  | 0.113 | 38.2% | 2.41x | 0.08 |

Note 1: run as 'mtj' by mistake; this is the e^x-twice path, not Tensor.softmax.

### adam8m

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 |  | 96.730 | 1.0% | 1.00x | 0.96 |
| float | 1 | 17 |  | 38.738 | 0.3% | 2.50x | 0.42 |
| vector | 1 | 17 |  | 14.640 | 0.8% | 6.61x | 0.46 |
| mtj | 8 | 17 |  | 14.749 | 2.4% | 1.00x | 1.17 |
| float | 8 | 17 |  | 5.967 | 3.9% | 2.47x | 0.06 |
| vector | 8 | 17 |  | 3.149 | 8.5% | 4.68x | 1.29 |
| mtj | 1 | 25 |  | 82.379 | 2.1% | 1.17x | 1.3 |
| float | 1 | 25 |  | 38.086 | 0.7% | 2.54x | 0.18 |
| vector | 1 | 25 |  | 17.274 | 1.1% | 5.60x | 1.29 |
| mtj | 8 | 25 |  | 14.088 | 3.3% | 1.05x | 1.06 |
| float | 8 | 25 |  | 5.982 | 9.8% | 2.47x | 0.09 |
| vector | 8 | 25 |  | 3.288 | 5.5% | 4.49x | 1.05 |

### chain786k

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| fresh | 1 | 17 |  | 1.534 | 2.6% | 1.00x | 0.31 |
| reuse | 1 | 17 |  | 1.221 | 7.0% | 1.26x | 0.56 |
| fused | 1 | 17 |  | 0.544 | 1.2% | 2.82x | 0.06 |
| fresh | 8 | 17 |  | 0.583 | 9.1% | 1.00x | 0.04 |
| reuse | 8 | 17 |  | 0.284 | 50.2% | 2.05x | 0.32 |
| fused | 8 | 17 |  | 0.052 | 11.9% | 11.17x | 0.05 |
| fresh | 1 | 25 |  | 1.539 | 2.5% | 1.00x | 0.03 |
| reuse | 1 | 25 |  | 1.229 | 7.5% | 1.25x | 1.28 |
| fused | 1 | 25 |  | 0.553 | 6.4% | 2.78x | 0.15 |
| fresh | 8 | 25 |  | 0.605 | 9.8% | 0.96x | 0.05 |
| reuse | 8 | 25 |  | 0.337 | 6.6% | 1.73x | 1.02 |
| fused | 8 | 25 |  | 0.074 | 38.6% | 7.91x | 0.29 |

### pool65k

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 8 | 17 |  | 2.143 | 50.7% | 1.00x | 0.58 |
| fj | 8 | 17 |  | 14.320 | 3.7% | 0.15x | 0.43 |
| mtj | 8 | 25 |  | 1.542 | 58.6% | 1.39x | 0.07 |
| fj | 8 | 25 |  | 14.839 | 9.4% | 0.14x | 0.3 |

## desk-2026-12-09-batch3


### In turns: each idea against the baseline run just before it

| lab | idea | threads | Java | switches | baseline | baseline Java / switches | speed, pair by pair |
|---|---|---|---|---|---|---|---|
| matmul512 | k4x6rep | 1 | 17 | S2 | mtj | 17 / S2 | 0.95x, 0.95x |
| matmul512 | k6x4reppre | 1 | 17 | S2 | mtj | 17 / S2 | 0.83x, 0.80x |
| matmul512 | k4x6rep-zero | 1 | 17 | S2 | mtj | 17 / S2 | 0.96x, 0.95x |
| matmul512 | k4x6rep-grp4 | 1 | 17 | S2 | mtj | 17 / S2 | 0.92x, 0.91x |
| matmul512 | k4x6rep-grp8 | 1 | 17 | S2 | mtj | 17 / S2 | 0.92x, 1.02x |
| matmul512 | k4x6rep-reuse-zero | 1 | 17 | S2 | mtj | 17 / S2 | 0.94x, 0.95x |
| matmul2048x576 | k4x6rep | 1 | 17 | S2 | mtj | 17 / S2 | 0.92x, 1.01x |
| matmul2048x576 | k6x4reppre | 1 | 17 | S2 | mtj | 17 / S2 | 0.82x, 0.90x |
| matmul2048x576 | k4x6rep-zero | 1 | 17 | S2 | mtj | 17 / S2 | 0.99x, 0.88x |
| matmul2048x576 | k4x6rep-grp4 | 1 | 17 | S2 | mtj | 17 / S2 | 0.96x, 0.95x |
| matmul2048x576 | k4x6rep-grp8 | 1 | 17 | S2 | mtj | 17 / S2 | 0.80x, 0.95x |
| matmul2048x576 | k4x6rep-reuse-zero | 1 | 17 | S2 | mtj | 17 / S2 | 1.01x, 0.97x |
| matmul2048x576 | mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=120 | mtj | 17 / S2 | 0.96x, 0.92x |
| matmul2048x576 | mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=200 | mtj | 17 / S2 | 0.99x, 1.02x |
| matmul2048x576 | mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=600 | mtj | 17 / S2 | 0.99x, 0.98x |
| matmul2048x576 | mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=800 | mtj | 17 / S2 | 0.98x, 0.97x |
| matmul2048x576 | mtj | 1 | 17 | S2 | mtj | 17 / S2 | 1.00x |
| matmul2048x576 | mtj | 1 | 17 | S2 -XX:LoopMaxUnroll=4 | mtj | 17 / S2 | 1.04x, 1.04x |
| matmul512 | k4x6rep-reuse | 8 | 17 | S2 | mtj | 17 / S2 | 1.11x, 0.97x, 0.96x |
| matmul2048x576 | k4x6rep-reuse | 8 | 17 | S2 | mtj | 17 / S2 | 0.95x, 0.86x, 0.90x |

### matmul512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 8.757 | 1.1% | 1.00x | 0.17 |
| k4x6rep | 1 | 17 | S2 | 9.211 | 1.2% | 0.95x | 0.08 |
| mtj | 1 | 17 | S2 | 8.748 | 2.6% | 1.00x | 0.07 |
| k4x6rep | 1 | 17 | S2 | 9.223 | 2.0% | 0.95x | 0.07 |
| mtj | 1 | 17 | S2 | 8.784 | 1.2% | 1.00x | 0.17 |
| k6x4reppre | 1 | 17 | S2 | 10.560 | 1.4% | 0.83x | 0.05 |
| mtj | 1 | 17 | S2 | 8.561 | 0.8% | 1.02x | 0.06 |
| k6x4reppre | 1 | 17 | S2 | 10.639 | 1.0% | 0.82x | 0.04 |
| mtj | 1 | 17 | S2 | 8.622 | 1.0% | 1.02x | 0.12 |
| k4x6rep-zero | 1 | 17 | S2 | 8.956 | 1.6% | 0.98x | 0.08 |
| mtj | 1 | 17 | S2 | 8.606 | 1.0% | 1.02x | 0.05 |
| k4x6rep-zero | 1 | 17 | S2 | 9.084 | 1.7% | 0.96x | 0.08 |
| mtj | 1 | 17 | S2 | 8.643 | 1.0% | 1.01x | 0.05 |
| k4x6rep-grp4 | 1 | 17 | S2 | 9.402 | 3.5% | 0.93x | 0.08 |
| mtj | 1 | 17 | S2 | 8.561 | 0.7% | 1.02x | 0.25 |
| k4x6rep-grp4 | 1 | 17 | S2 | 9.443 | 5.4% | 0.93x | 0.3 |
| mtj | 1 | 17 | S2 | 8.516 | 0.8% | 1.03x | 0.52 |
| k4x6rep-grp8 | 1 | 17 | S2 | 9.210 | 7.0% | 0.95x | 0.31 |
| mtj | 1 | 17 | S2 | 9.647 | 2.1% | 0.91x | 1.02 |
| k4x6rep-grp8 | 1 | 17 | S2 | 9.489 | 1.6% | 0.92x | 0.3 |
| mtj | 1 | 17 | S2 | 8.580 | 2.7% | 1.02x | 1.02 |
| k4x6rep-reuse-zero | 1 | 17 | S2 | 9.162 | 0.4% | 0.96x | 0.31 |
| mtj | 1 | 17 | S2 | 8.652 | 0.9% | 1.01x | 1.02 |
| k4x6rep-reuse-zero | 1 | 17 | S2 | 9.123 | 0.9% | 0.96x | 0.3 |
| mtj | 8 | 17 | S2 | 1.420 | 9.5% | 1.00x | 0.08 |
| k4x6rep-reuse | 8 | 17 | S2 | 1.276 | 22.0% | 1.11x | 0.06 |
| mtj | 8 | 17 | S2 | 1.245 | 19.8% | 1.14x | 0.06 |
| k4x6rep-reuse | 8 | 17 | S2 | 1.277 | 38.3% | 1.11x | 0.05 |
| mtj | 8 | 17 | S2 | 1.242 | 4.7% | 1.14x | 0.08 |
| k4x6rep-reuse | 8 | 17 | S2 | 1.295 | 10.7% | 1.10x | 0.13 |

### matmul2048x576

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 42.581 | 1.3% | 1.00x | 1.05 |
| k4x6rep | 1 | 17 | S2 | 46.171 | 1.8% | 0.92x | 0.34 |
| mtj | 1 | 17 | S2 | 45.822 | 1.7% | 0.93x | 1.02 |
| k4x6rep | 1 | 17 | S2 | 45.519 | 1.1% | 0.94x | 0.3 |
| mtj | 1 | 17 | S2 | 43.089 | 0.4% | 0.99x | 1.02 |
| k6x4reppre | 1 | 17 | S2 | 52.514 | 2.4% | 0.81x | 0.07 |
| mtj | 1 | 17 | S2 | 46.546 | 4.5% | 0.91x | 1.05 |
| k6x4reppre | 1 | 17 | S2 | 51.718 | 2.0% | 0.82x | 0.09 |
| mtj | 1 | 17 | S2 | 42.710 | 0.4% | 1.00x | 1.06 |
| k4x6rep-zero | 1 | 17 | S2 | 43.316 | 0.5% | 0.98x | 0.07 |
| mtj | 1 | 17 | S2 | 42.865 | 0.1% | 0.99x | 1.04 |
| k4x6rep-zero | 1 | 17 | S2 | 48.516 | 4.2% | 0.88x | 0.05 |
| mtj | 1 | 17 | S2 | 44.006 | 0.9% | 0.97x | 1.02 |
| k4x6rep-grp4 | 1 | 17 | S2 | 45.727 | 0.4% | 0.93x | 0.05 |
| mtj | 1 | 17 | S2 | 42.909 | 0.5% | 0.99x | 1.01 |
| k4x6rep-grp4 | 1 | 17 | S2 | 45.017 | 0.3% | 0.95x | 0.09 |
| mtj | 1 | 17 | S2 | 44.503 | 4.1% | 0.96x | 1.05 |
| k4x6rep-grp8 | 1 | 17 | S2 | 55.786 | 1.3% | 0.76x | 0.07 |
| mtj | 1 | 17 | S2 | 42.898 | 0.1% | 0.99x | 1.05 |
| k4x6rep-grp8 | 1 | 17 | S2 | 45.097 | 2.1% | 0.94x | 0.07 |
| mtj | 1 | 17 | S2 | 44.060 | 2.0% | 0.97x | 1.28 |
| k4x6rep-reuse-zero | 1 | 17 | S2 | 43.423 | 0.7% | 0.98x | 0.05 |
| mtj | 1 | 17 | S2 | 43.563 | 0.5% | 0.98x | 1.27 |
| k4x6rep-reuse-zero | 1 | 17 | S2 | 44.945 | 2.2% | 0.95x | 0.07 |
| mtj | 1 | 17 | S2 | 44.287 | 2.9% | 0.96x | 1.31 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=120 | 45.904 | 0.8% | 0.93x | 0.07 |
| mtj | 1 | 17 | S2 | 43.661 | 2.2% | 0.98x | 0.9 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=120 | 47.468 | 2.1% | 0.90x | 0.08 |
| mtj | 1 | 17 | S2 | 42.752 | 0.3% | 1.00x | 0.58 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=200 | 43.377 | 0.4% | 0.98x | 0.05 |
| mtj | 1 | 17 | S2 | 42.527 | 0.4% | 1.00x | 0.23 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=200 | 41.828 | 1.0% | 1.02x | 0.09 |
| mtj | 1 | 17 | S2 | 42.446 | 0.3% | 1.00x | 0.21 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=600 | 42.903 | 0.2% | 0.99x | 0.07 |
| mtj | 1 | 17 | S2 | 42.629 | 0.2% | 1.00x | 0.04 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=600 | 43.685 | 2.4% | 0.97x | 0.3 |
| mtj | 1 | 17 | S2 | 42.734 | 0.7% | 1.00x | 0.13 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=800 | 43.828 | 0.3% | 0.97x | 0.3 |
| mtj | 1 | 17 | S2 | 42.461 | 0.2% | 1.00x | 0.05 |
| mtj | 1 | 17 | -XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=800 | 43.950 | 1.2% | 0.97x | 0.31 |
| mtj | 1 | 17 | S2 | 42.930 | 1.9% | 0.99x | 0.14 |
| mtj | 1 | 17 | S2 | 42.909 | 0.3% | 0.99x | 0.1 |
| mtj | 1 | 17 | S2 | 43.726 | 0.5% | 0.97x | 0.33 |
| mtj | 1 | 17 | S2 -XX:LoopMaxUnroll=4 | 42.196 | 0.3% | 1.01x | 0.15 |
| mtj | 1 | 17 | S2 | 43.319 | 1.5% | 0.98x | 0.12 |
| mtj | 1 | 17 | S2 -XX:LoopMaxUnroll=4 | 41.820 | 1.1% | 1.02x | 0.08 |
| mtj | 8 | 17 | S2 | 5.594 | 2.3% | 1.00x | 0.04 |
| k4x6rep-reuse | 8 | 17 | S2 | 5.905 | 13.6% | 0.95x | 0.31 |
| mtj | 8 | 17 | S2 | 5.614 | 5.1% | 1.00x | 0.17 |
| k4x6rep-reuse | 8 | 17 | S2 | 6.495 | 11.9% | 0.86x | 0.3 |
| mtj | 8 | 17 | S2 | 5.707 | 8.6% | 0.98x | 0.77 |
| k4x6rep-reuse | 8 | 17 | S2 | 6.316 | 7.7% | 0.89x | 0.08 |

## desk-2026-12-09-batch4


### In turns: each idea against the baseline run just before it

| lab | idea | threads | Java | switches | baseline | baseline Java / switches | speed, pair by pair |
|---|---|---|---|---|---|---|---|
| qkv512 | fused | 8 | 17 | S2 | separate | 17 / S2 | 0.95x, 0.71x, 0.78x |
| qkv512 | fused | 1 | 17 | S2 | separate | 17 / S2 | 1.03x, 0.95x |
| gateup512 | fused | 8 | 17 | S2 | separate | 17 / S2 | 0.94x, 0.94x, 1.02x |
| gateup512 | fused | 1 | 17 | S2 | separate | 17 / S2 | 1.00x, 1.00x |
| matmul512 | k4x5rep | 1 | 17 | S2 | mtj | 17 / S2 | 1.00x, 1.10x |
| matmul512 | k5x4rep | 1 | 17 | S2 | mtj | 17 / S2 | 0.95x, 0.96x |
| matmul512 | k4x6repinc | 1 | 17 | S2 | mtj | 17 / S2 | 0.93x, 0.95x |
| matmul2048x576 | k4x5rep | 1 | 17 | S2 | mtj | 17 / S2 | 0.98x, 0.91x |
| matmul2048x576 | k5x4rep | 1 | 17 | S2 | mtj | 17 / S2 | 0.98x, 1.00x |
| matmul2048x576 | k4x6repinc | 1 | 17 | S2 | mtj | 17 / S2 | 1.00x, 1.01x |

### qkv512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| separate | 8 | 17 | S2 | 2.637 | 6.2% | 1.00x | 0.08 |
| fused | 8 | 17 | S2 | 2.787 | 2.5% | 0.95x | 0.05 |
| separate | 8 | 17 | S2 | 2.615 | 2.3% | 1.01x | 0.08 |
| fused | 8 | 17 | S2 | 3.672 | 14.9% | 0.72x | 1.12 |
| separate | 8 | 17 | S2 | 2.618 | 24.9% | 1.01x | 0.05 |
| fused | 8 | 17 | S2 | 3.374 | 1.8% | 0.78x | 0.96 |
| separate | 1 | 17 | S2 | 19.113 | 2.8% | 1.00x | 0.07 |
| fused | 1 | 17 | S2 | 18.604 | 1.1% | 1.03x | 0.45 |
| separate | 1 | 17 | S2 | 18.876 | 2.1% | 1.01x | 0.08 |
| fused | 1 | 17 | S2 | 19.898 | 0.7% | 0.96x | 0.11 |

### gateup512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| separate | 8 | 17 | S2 | 8.087 | 4.3% | 1.00x | 0.05 |
| fused | 8 | 17 | S2 | 8.599 | 21.2% | 0.94x | 0.04 |
| separate | 8 | 17 | S2 | 8.091 | 7.2% | 1.00x | 0.08 |
| fused | 8 | 17 | S2 | 8.594 | 3.6% | 0.94x | 0.04 |
| separate | 8 | 17 | S2 | 8.602 | 6.1% | 0.94x | 0.42 |
| fused | 8 | 17 | S2 | 8.470 | 2.5% | 0.95x | 0.08 |
| separate | 1 | 17 | S2 | 58.652 | 0.5% | 1.00x | 0.34 |
| fused | 1 | 17 | S2 | 58.891 | 1.5% | 1.00x | 0.04 |
| separate | 1 | 17 | S2 | 58.799 | 1.3% | 1.00x | 0.06 |
| fused | 1 | 17 | S2 | 59.055 | 2.8% | 0.99x | 0.07 |

### matmul512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 8.750 | 2.8% | 1.00x | 0.08 |
| k4x5rep | 1 | 17 | S2 | 8.717 | 1.2% | 1.00x | 0.07 |
| mtj | 1 | 17 | S2 | 9.594 | 3.1% | 0.91x | 0.28 |
| k4x5rep | 1 | 17 | S2 | 8.750 | 1.8% | 1.00x | 0.06 |
| mtj | 1 | 17 | S2 | 8.586 | 1.6% | 1.02x | 0.54 |
| k5x4rep | 1 | 17 | S2 | 8.993 | 1.9% | 0.97x | 0.09 |
| mtj | 1 | 17 | S2 | 8.642 | 1.5% | 1.01x | 0.84 |
| k5x4rep | 1 | 17 | S2 | 9.029 | 2.9% | 0.97x | 0.34 |
| mtj | 1 | 17 | S2 | 8.566 | 1.0% | 1.02x | 1.06 |
| k4x6repinc | 1 | 17 | S2 | 9.171 | 2.4% | 0.95x | 0.34 |
| mtj | 1 | 17 | S2 | 8.657 | 2.2% | 1.01x | 1.02 |
| k4x6repinc | 1 | 17 | S2 | 9.084 | 1.9% | 0.96x | 0.3 |

### matmul2048x576

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 17 | S2 | 42.647 | 0.4% | 1.00x | 1.02 |
| k4x5rep | 1 | 17 | S2 | 43.648 | 0.2% | 0.98x | 0.3 |
| mtj | 1 | 17 | S2 | 42.561 | 0.3% | 1.00x | 1.03 |
| k4x5rep | 1 | 17 | S2 | 46.650 | 2.3% | 0.91x | 0.3 |
| mtj | 1 | 17 | S2 | 42.300 | 1.4% | 1.01x | 1.02 |
| k5x4rep | 1 | 17 | S2 | 43.095 | 2.9% | 0.99x | 0.09 |
| mtj | 1 | 17 | S2 | 43.004 | 0.8% | 0.99x | 0.18 |
| k5x4rep | 1 | 17 | S2 | 43.144 | 2.5% | 0.99x | 0.06 |
| mtj | 1 | 17 | S2 | 42.671 | 1.3% | 1.00x | 0.06 |
| k4x6repinc | 1 | 17 | S2 | 42.678 | 0.2% | 1.00x | 0.05 |
| mtj | 1 | 17 | S2 | 43.300 | 1.3% | 0.98x | 0.16 |
| k4x6repinc | 1 | 17 | S2 | 42.807 | 0.4% | 1.00x | 0.06 |

## desk-2026-12-09-batch5


### In turns: each idea against the baseline run just before it

| lab | idea | threads | Java | switches | baseline | baseline Java / switches | speed, pair by pair |
|---|---|---|---|---|---|---|---|
| matmul512 | mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | mtj | 25 / S2 | 0.76x, 0.79x |
| matmul2048x576 | mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | mtj | 25 / S2 | 0.76x, 0.78x |
| adam8m | vector | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | vector | 25 / S2 | 0.53x, 0.69x |
| softmax64x4096 | fused | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | fused | 25 / S2 | 1.08x, 1.06x |
| matmul512 | mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | mtj | 17 / S2 | 0.73x, 0.73x |
| matmul2048x576 | mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | mtj | 17 / S2 | 0.64x, 0.76x |
| adam8m | vector | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | vector | 17 / S2 | 0.68x, 0.70x |
| softmax64x4096 | fused | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | fused | 17 / S2 | 0.96x, 0.96x |

### matmul512

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 25 | S2 | 9.023 | 0.9% | 0.96x | 0.08 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 11.854 | 0.5% | 0.73x | 0.3 |
| mtj | 1 | 25 | S2 | 9.283 | 1.3% | 0.94x | 0.07 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 11.808 | 1.3% | 0.74x | 0.33 |
| mtj | 1 | 17 | S2 | 8.689 | 2.0% | 1.00x | 0.05 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 11.836 | 1.1% | 0.73x | 1.28 |
| mtj | 1 | 17 | S2 | 8.608 | 1.7% | 1.01x | 0.04 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 11.854 | 2.0% | 0.73x | 1.31 |

### matmul2048x576

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| mtj | 1 | 25 | S2 | 45.342 | 0.2% | 0.94x | 0.04 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 59.475 | 74.7% | 0.72x | 0.09 |
| mtj | 1 | 25 | S2 | 45.334 | 0.4% | 0.94x | 0.06 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 58.122 | 3.3% | 0.73x | 0.09 |
| mtj | 1 | 17 | S2 | 42.691 | 0.3% | 1.00x | 0.05 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 66.861 | 1.1% | 0.64x | 1.28 |
| mtj | 1 | 17 | S2 | 44.717 | 1.7% | 0.95x | 0.04 |
| mtj | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 59.163 | 1.8% | 0.72x | 1.3 |

### adam8m

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| vector | 1 | 25 | S2 | 13.986 | 0.5% | 1.00x | 0.08 |
| vector | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 26.415 | 2.4% | 0.53x | 0.08 |
| vector | 1 | 25 | S2 | 13.897 | 0.8% | 1.01x | 0.14 |
| vector | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 20.227 | 0.7% | 0.69x | 0.06 |
| vector | 1 | 17 | S2 | 14.014 | 1.9% | 1.00x | 0.08 |
| vector | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 20.730 | 0.8% | 0.68x | 1.29 |
| vector | 1 | 17 | S2 | 13.981 | 0.5% | 1.00x | 0.06 |
| vector | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 20.052 | 0.7% | 0.70x | 1.27 |

### softmax64x4096

| variant | threads | Java | switches | median ms | spread | vs baseline | others |
|---|---|---|---|---|---|---|---|
| fused | 1 | 25 | S2 | 0.694 | 6.7% | 0.90x | 0.04 |
| fused | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 0.644 | 40.9% | 0.97x | 1.27 |
| fused | 1 | 25 | S2 | 0.721 | 7.1% | 0.86x | 0.05 |
| fused | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 0.680 | 34.4% | 0.92x | 1.27 |
| fused | 1 | 17 | S2 | 0.623 | 4.6% | 1.00x | 0.05 |
| fused | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 0.648 | 41.8% | 0.96x | 1.33 |
| fused | 1 | 17 | S2 | 0.620 | 6.9% | 1.00x | 0.06 |
| fused | 1 | graal | -XX:ThreadPriorityPolicy=1 -XX:+UnlockExperimentalVMOptions -XX:+EnableJVMCIProduct -XX:+EnableJVMCI -XX:-UnlockExperimentalVMOptions S2 | 0.648 | 44.1% | 0.96x | 1.31 |

## Measured on mini-torch-java

Wins moved into mini-torch-java, timed there: main's build against the pull request's build, each in its own Java
process, in turns (5 turns, the order switched each turn). One-thread runs are pinned to one core; Java 17 with S2.
These runs were made while other programs kept the machine's load average at 24 to 37 on 8 cores, without the
load check of `tools/run_labs.sh`. Times are therefore slower than on a quiet machine and swing between turns; read
the turn-by-turn column, not the size of one number. Raw runs: `results/mtj/`; correctness checks:
`results/evidence/`.


### silu(gate) * up: main against mini-torch-java pull request 16, 1,572,864 numbers

| threads | part | main ms (range) | change ms (range) | change, turn by turn | load average |
|---|---|---|---|---|---|
| 1 | forward | 11.0 (9.1-12.4) | 11.4 (11.0-26.7) | 1.09x, 0.80x, 0.74x, 1.08x, 0.41x | 26-31 |
| 1 | forward and backward | 40.1 (31.4-43.8) | 31.5 (21.9-37.3) | 1.25x, 1.27x, 1.44x, 1.04x, 1.13x | 26-31 |
| 8 | forward | 11.6 (9.8-19.8) | 10.1 (8.5-10.5) | 1.10x, 2.15x, 1.15x, 1.54x, 0.99x | 30-35 |
| 8 | forward and backward | 31.8 (29.8-56.7) | 25.9 (24.6-28.1) | 1.21x, 1.84x, 1.19x, 2.30x, 1.13x | 30-35 |

### silu: main against mini-torch-java pull request 15, 1,572,864 numbers

| threads | part | main ms (range) | change ms (range) | change, turn by turn | load average |
|---|---|---|---|---|---|
| 1 | forward | 77.6 (69.8-94.4) | 9.5 (6.4-9.8) | 10.84x, 12.07x, 9.36x, 7.11x, 7.67x | 25-37 |
| 1 | forward and backward | 135.9 (107.9-255.7) | 19.6 (16.8-25.0) | 7.89x, 10.22x, 7.60x, 6.89x, 6.40x | 25-37 |
| 8 | forward | 42.9 (40.1-62.8) | 5.8 (5.2-7.3) | 8.47x, 5.87x, 10.05x, 7.49x, 6.89x | 24-30 |
| 8 | forward and backward | 88.3 (84.4-106.4) | 16.5 (15.2-23.9) | 5.14x, 5.56x, 5.35x, 6.08x, 3.69x | 24-30 |
