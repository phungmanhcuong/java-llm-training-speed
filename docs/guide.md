# Making Java train language models faster: what held up on a real machine

This guide sums up what the labs in this repository found. Every number comes from a file in `results/`: the timing
runs are in `results/*.jsonl` (all tables in [results.md](results.md)), and the profile, the full training-step
timings and the compiled-code counts are in `results/evidence/`. The machine is an AWS Graviton2 server with 8 Arm
Neoverse-N1 cores; one vector instruction handles 4 floats. Most ideas came from review rounds with a large language
model (Gemini). Each one was tested before it was believed.

## The short answer

1. **Find out where the time goes first.** In a SmolLM2-135M training step, about three quarters of the time is
   matrix products.
2. **Outside the matrix product, simple fixes pay a lot.** Doing the optimizer step in 32-bit floats with Java's
   vector instructions made it 6.6x faster on one core (4.7x on 8 threads). Doing four small array steps in one pass
   made them 2.8x faster.
3. **The matrix product is where Java hits a wall.** The best Java kernel reaches about 74-80% of what one core can
   do; PyTorch reaches about 90%. More than 30 ideas to close that gap were measured. None beat the current kernel by
   more than the noise between runs, and the one small lab gain (4%) did not show up in a full training step.
4. **Measure in turns, and check the answer first.** On a shared machine, one run can be 10% off. Two of my early
   "wins" were noise, and one was measured against the wrong baseline.

## 1. Where the time goes

A Java Flight Recorder profile of 5 SmolLM2 training steps (8 threads, mini-torch-java after its faster optimizer;
`results/evidence/profile-smollm2-step.txt`):

| Part of the step | Share of the time |
|---|---|
| The matrix-product kernel (`fourBySix`) | 66.4% |
| Getting the matrices ready for that kernel (packing) and setting it up | about 7% |
| Helper threads waiting for their next piece of work | 10.9% |
| Making starting weights and reading the model file (only at the start) | 3.8% |
| `silu` | 1.8% |
| The Adam optimizer step | 1.5% |
| Everything else | 1.2% or less each |

Two traps when reading such a profile:

- With Java's vector API, the profiler credits the work to the API's own methods (`lanewiseTemplate`,
  `fromArray0Template`), and work done by a thread pool to the pool. Count each sample under the first frame of your
  own code instead (`tools/jfr_ops.py` does this).
- A sampling profiler also counts threads that are spinning while they wait. So the 10.9% is time those threads
  burned while idle, not time the step was held up.

## 2. What worked

| Change | Before | After | Faster by |
|---|---|---|---|
| Adam step over 8 million weights in 32-bit floats with the vector API, instead of 64-bit math one weight at a time | 96.7 ms | 14.6 ms | 6.6x on one core; 4.7x on 8 threads |
| The same step as plain 32-bit Java loops (no vector API) | 96.7 ms | 38.7 ms | 2.5x on one core |
| Four elementwise steps in one pass instead of four passes, each with a new array | 1.53 ms | 0.54 ms | 2.8x on one core |
| The same four passes, writing into kept arrays instead of new ones | 1.53 ms | 1.22 ms | 1.26x on one core |
| A full SmolLM2 training step with the faster Adam (8 threads, middle of 3 runs each, in turns) | 2.03 s | 1.88 s | 1.08x |
| SmolLM2's gate, silu(gate) * up, forward and backward in one pass each instead of five passes, over 1.6 million numbers (one core, middle of 5 turns, in turns; busy machine) | 40.1 ms | 31.5 ms | about 1.25x (1.04x to 1.44x by turn); forward alone: no gain |
| `silu` over 1.6 million numbers in 32-bit floats with the vector API and softmax's e^x, instead of one 64-bit `Math.exp` per number (one core, middle of 5 turns, in turns; busy machine, see below) | 77.6 ms forward, 136 ms with backward | 9.5 ms forward, 19.6 ms with backward | about 8x forward, 7x with backward |

The rows above that are not marked "in turns" were single runs (batch 2). The gains are far larger than the noise
between runs, so they hold anyway.

The `silu` row was measured later, on mini-torch-java itself (main against pull request 15, 5 turns, order switched
each turn), while other programs kept the machine's load average at 25 to 36 on 8 cores. Its times are slower than a
quiet machine would give, and runs of the same build swung by up to 2.5x. The gap between the builds is still far
larger: the slowest turn of the new code against the fastest turn of the old is 7.1x (forward, one core), and even
the single slowest run against the single fastest is 2.6x. A full training step was not timed:
`silu` is about 2% of it, and at that load a step took 12 to 20 s instead of about 2 s. The raw runs and the
training-loss check are in `results/evidence/silu-before-after.txt`.

The one-pass gate was measured the same way, at a load average of 26 to 35. It won every turn of forward and
backward (1.04x to 1.44x on one core, 1.13x to 2.30x on 8 threads), so it likely helps, but at that load the size is
rough. A first version that worked out silu(x) again in the backward pass with a second division was slower on one
core in 4 of 5 turns; the kept version shares one division between silu and its slope. Tables: the last section of
[results.md](results.md); checks: `results/evidence/gate-before-after.txt`.

Why the Adam change helps so much: the old loop turned every number into a 64-bit `double`, tested a setting inside
the loop, and divided twice per weight. The new loop works out the constant parts once per step, stays in 32-bit
floats, and handles 4 weights per instruction. The answer changes only in the last bits. On 8 threads the gain is
smaller (4.7x), most likely because 8 cores reading 4 arrays of 8 million floats run into the memory's speed limit.
This change is now in [mini-torch-java](https://github.com/phungmanhcuong/mini-torch-java) (pull request 14); the
`silu` change is pull request 15, the one-pass gate pull request 16.

Also kept as it was: mini-torch-java's own thread pool against Java's ForkJoinPool, for 200 short parallel loops on
8 threads. The own pool took 2.1 ms and ForkJoinPool 14.3 ms, about 6.7x slower. That was one run each, not in
turns, and the own pool's runs varied by about 50%. The gap is still far larger than that.

## 3. The matrix product: why Java stops at about 75-80%

### What the kernel does

A matrix product C = A · B is worked out in small blocks of C: 4 rows by 6 vectors (24 numbers wide on this machine).
The 24 vectors of that block stay in the processor's registers. In each step, the loop reads 6 vectors of B and
4 numbers of A, and does 24 multiply-adds.

The catch is the 4 numbers of A. A hand-written Arm kernel multiplies a whole vector of B by *one lane* of a vector
of A in a single instruction. Java's vector API cannot ask for that instruction. So Java has two choices:

- store each number of A four times ("repeated"), so it can be loaded as a whole vector (mini-torch-java does this);
- or copy the number into a vector inside the loop ("broadcast"), which takes an extra instruction each time.

### What the compiled code shows

`tools/loop_asm.py` takes the machine code Java compiled (no extra tools needed) and counts the instructions in the
hottest loop. A "spill" is a value that Java's compiler had to park in memory because all 32 vector registers were in
use; each spill costs a store and a load. Counts are in `results/evidence/compiled-loop-counts.txt`.

| Kernel (Java 17) | Instructions per multiply-add | Spills per 192 multiply-adds | Speed against the current kernel |
|---|---|---|---|
| 4 rows by 6 vectors, A repeated (current) | 1.53 | 6 | 1.00x |
| 6 rows by 4 vectors, A repeated | 1.91 | 74 | 0.72-0.75x |
| 8 rows by 3 vectors, A broadcast | 3.96 | 156 (and 32 broadcasts) | 0.38-0.43x |

More spills go with slower kernels. On Java 25, the current kernel compiles to 1.65 instructions per multiply-add
with 34 spills, which fits its slower time there. This is a count of instructions in the code, not a measurement of
what the processor did. It cannot rule out other causes such as cache misses.

### Everything tried to close the gap

From batch 3 on, each idea was run in turns with the current kernel (pairs of runs, one right after the other), so
that a slow moment of the machine hits both. Batches 1 and 2 ran each idea once, so those rows are rougher. One core
unless stated; below 1.00x is slower.

| Idea | Speed against the current kernel | In turns? |
|---|---|---|
| 6x4, 5x4, 4x4 and 8x3 blocks | 0.38-0.75x | no (batch 1) |
| 4x5 and 5x4 blocks with A repeated | 0.91-1.10x (the 1.10x pair had a slow baseline run: 9.6 ms against its usual 8.6-8.8) | yes |
| Broadcast A in the loop instead of storing it repeated | Java 17: 0.38-0.67x. Java 21 and 25: 0.71-0.79x against the same Java's current kernel (0.66-0.73x against Java 17) | no (batches 1 and 2) |
| Load all of B's vectors first in a step (with other shapes) | 0.57-0.90x | partly |
| Start the sums at zero on the first pass instead of reading C | 0.88-0.99x | yes |
| Keep the packing buffers between calls | one core: 0.84-0.87x on its own (batch 1, single runs), 0.94-1.01x together with a zero start; 8 threads in turns: 0.86-0.97x, and one pair at 1.11x against a slow baseline run (single runs in batch 1: 0.83x and 1.05x) | partly |
| Smaller groups of rows, a longer pass along k, finer thread pieces | 0.77-1.02x | partly |
| Read positions that grow by a constant instead of being multiplied | 0.93-1.01x | yes |
| Merge the Q, K and V products (or gate and up) into one wider product | 0.94-1.03x in the quiet pairs; two 8-thread pairs at 0.71x and 0.78x had other programs taking about 1 core during the merged run only | yes |
| Java 21 or 25 instead of 17, same code | one core: 0.92-0.95x; 8 threads: 0.91-1.17x, with runs varying 5-28% | no (batch 2) |
| GraalVM 25 and its own compiler | 0.76-0.79x against Corretto 25 in quiet pairs; 0.64-0.76x against Java 17, but other programs took about 1.3 cores during those GraalVM runs | yes |
| JVM switches: huge pages, ParallelGC, prefetch distance | 2048x576: 0.95-1.01x. 512x512: 1.09-1.12x, but measured against a slow first run of the baseline (9.5 ms against its usual 8.6-9.0) | no (batch 1) |
| Unroll limits 120, 200, 600, 800 instead of 400 | 0.92-1.02x | yes |
| `-XX:LoopMaxUnroll=4` | 1.04x, 1.04x in the lab; no change on a full training step (1.90 s against 1.92 s; `results/evidence/smollm2-step-loopmaxunroll4.txt`) | yes |

Two switches that do help were found before this repository: `-XX:ObjectAlignmentInBytes=16` and
`-XX:LoopUnrollLimit=400`. Together they made the kernel 10% faster on 512x512 and 19% faster on 2048x576 (batch 2,
single runs). They are on in every matrix-product run here (the merged-product labs too), and off in the softmax, Adam, chain
and pool labs. The GraalVM runs carried them
too, but GraalVM's compiler does not use `LoopUnrollLimit`.

### Ways that were not tried

- **A native library** (OpenBLAS or Arm Performance Libraries through Java's foreign function API). The model's
  reviews expect 1.15-1.25x on large products, because those libraries use the lane-indexed instruction. That would
  end "plain Java", which is the point of mini-torch-java, so it is not measured here.
- **Fewer multiplications** (for example Strassen's method), which changes how the results round.
- **Other processors.** Graviton3 has 256-bit SVE vectors, twice as wide as here, so Java's vector API has more to
  work with. Graviton4 has 128-bit SVE2, the same width as here, with more pipelines. Neither was tested.
- **Packing ideas from the last review round**: a hand-unrolled kernel with the compiler's own unrolling switched off,
  64-byte loop alignment (Java 21 and newer), a 2D split of the work between threads, and block sizes tuned to the
  repeated A.

## 4. What did not help, and why it is still worth knowing

| Idea | Result | Why |
|---|---|---|
| Two or four e^x calculations side by side in a softmax | 2x slower | Measured against the same code with one e^x calculation (the "twice" variant, which differs only in this). Not explained: the model blamed register spills, but the compiled-code count could not show which loop copy runs |
| The spin-wait switch `-XX:OnSpinWaitInst=isb` | no effect | it is already the default on Corretto 17, 21 and 25 (`-XX:+PrintFlagsFinal`) |
| Applying `LoopUnrollLimit` to one method with `-XX:CompileCommand=option` | refused | Java 17 does not accept this option per method |
| ForkJoinPool for many short loops | about 6.7x slower | not measured why; likely making and joining a task object per piece, and waking parked threads |

## 5. How to measure without fooling yourself

- **Check the answer before the time.** Every lab compares each idea's result with the baseline's before it times
  it. A faster wrong answer counts as nothing.
- **Run the baseline and the idea in turns.** In the first batch, the spin-wait switch looked 1.22x faster on
  8 threads. Reading the switch's value showed it was already on by default, so that "gain" was noise.
- **Make sure the baseline is the real one.** One lab first compared a softmax against code that worked out e^x
  twice. The real library already did it once, so the "1.7x" it showed did not apply.
- **Test the winner where it matters.** `-XX:LoopMaxUnroll=4` was 4% faster in a lab and made no difference to a
  full training step.
- **Read the switch's real value.** `java -XX:+UnlockDiagnosticVMOptions -XX:+PrintFlagsFinal -version` shows what a
  switch is set to. Two model replies disagreed about a default; this command settled it in a second.
- **Treat the model's answers as leads.** Every planted mistake was caught, but an idea all four replies agreed on
  (merging the products) still did not help here.

## 6. Limits of these measurements

- **Background load.** A run was repeated only if other programs took more than 1.5 cores. That let one side of a pair
  run with about 1 core of background work while the other side ran clean. The tables above name the pairs where this
  happened.
- **Few pairs, fixed order.** Most ideas got 2 or 3 pairs, always baseline first. That is enough to rule out a large
  gain, but not to measure a 2-3% one.
- **Mostly one core.** Most kernel ideas were timed on one core. Results on 8 threads can differ: Java 25 was slower
  on one core and faster on 8 threads, but the 8-thread runs varied a lot.
- **Short warm-up.** Each run warms up for 3 seconds. That is enough for Java's usual compiler, but maybe not for
  GraalVM: its runs varied by up to 75%.
- **Counted, not measured.** The instruction and spill counts come from the code, not from the processor's own
  counters, which were not used here.
