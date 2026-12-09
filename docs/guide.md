# Making Java train language models faster: what held up on a real machine

This guide sums up what the labs in this repository found. Every number here comes from `results/*.jsonl`
(the full tables are in [results.md](results.md)). The machine is an AWS Graviton2 server: 8 Arm Neoverse-N1 cores,
4 floats per vector instruction. Most ideas came from review rounds with a large language model (Gemini); each one
was tested before it was believed.

## The short answer

1. **Find out where the time goes first.** In a SmolLM2-135M training step, about three quarters of the time is
   matrix products. Everything else together is a quarter.
2. **Outside the matrix product, plain fixes pay a lot.** Doing the optimizer step in 32-bit floats with Java's
   vector instructions made it 6.6x faster. Doing four small array steps in one pass made them 2.8x faster.
3. **The matrix product is where Java hits a wall.** The best Java kernel reaches about 74-80% of what one core can
   do; PyTorch reaches about 90%. More than 30 ideas to close that gap were measured; none beat the current kernel.
4. **Measure in turns, and check the answer first.** On a shared machine, one run can be 10% off. Two of my own
   early "wins" were noise, and one was measured against the wrong baseline.

## 1. Where the time goes

A Java Flight Recorder profile of 5 SmolLM2 training steps (8 threads, mini-torch-java after its faster optimizer):

| Part of the step | Share of the time |
|---|---|
| The matrix-product kernel (`fourBySix`) | 66.4% |
| Getting the matrices ready for that kernel (packing) and setting it up | about 7% |
| Helper threads waiting for their next piece of work | 10.9% |
| Making starting weights and reading the model file (only at the start) | 3.8% |
| `silu` | 1.8% |
| The Adam optimizer step | 1.5% |
| Everything else | 1.2% or less each |

One trap when reading such a profile: with Java's vector API, the profiler credits the work to the API's own
methods (`lanewiseTemplate`, `fromArray0Template`), and work done by a thread pool to the pool. Count each sample
under the first frame of your own code instead (`tools/jfr_ops.py` does this).

## 2. What worked

| Change | Before | After | Faster by |
|---|---|---|---|
| Adam step over 8 million weights in 32-bit floats with the vector API, instead of 64-bit math one weight at a time | 96.7 ms | 14.6 ms | 6.6x (one core) |
| The same step as plain 32-bit Java loops (no vector API) | 96.7 ms | 38.7 ms | 2.5x |
| Four elementwise steps in one pass instead of four passes, each with a new array | 1.53 ms | 0.54 ms | 2.8x (one core) |
| The same four passes, writing into kept arrays instead of new ones | 1.53 ms | 1.22 ms | 1.26x |
| A full SmolLM2 training step with the faster Adam (8 threads, middle of 3 runs each, in turns) | 2.03 s | 1.88 s | 1.08x |

Why the Adam change helps so much: the old loop turned every number into a 64-bit `double`, tested a setting inside
the loop, and divided twice per weight. The new loop works out the constant parts once per step, stays in 32-bit
floats, and handles 4 weights per instruction. The answer changes only in the last bits, the same as PyTorch's own
32-bit Adam. This change is now in [mini-torch-java](https://github.com/phungmanhcuong/mini-torch-java) (pull
request 14).

Also tested and kept as it was: mini-torch-java's own thread pool is 7x faster than Java's ForkJoinPool for 200
short parallel loops (2.1 ms against 14.3 ms). Its helper threads keep spinning for 0.2 ms after a loop, so the next
loop starts without waking them up.

## 3. The matrix product: why Java stops at about 75%

### What the kernel does

A matrix product C = A · B is worked out in small blocks of C: 4 rows by 6 vectors (24 numbers wide on this machine).
The 24 vectors of that block stay in the processor's registers. In each step, the loop reads 6 vectors of B and
4 numbers of A, and does 24 multiply-adds.

The catch is the 4 numbers of A. A hand-written Arm kernel multiplies a whole vector of B by *one lane* of a vector
of A in a single instruction. Java's vector API cannot ask for that instruction. So Java has two choices:

- store each number of A four times ("repeated"), so it can be loaded as a whole vector (mini-torch-java does this);
- or copy the number into a vector inside the loop ("broadcast"), which takes an extra instruction each time.

### What the compiled code shows

`tools/loop_asm.py` takes the machine code Java compiled (without extra tools) and counts the instructions in the
hottest loop. A "spill" is a value the processor had to park in memory because its 32 vector registers were full.

| Kernel (Java 17) | Instructions per multiply-add | Spills per 192 multiply-adds | Speed against the current kernel |
|---|---|---|---|
| 4 rows by 6 vectors, A repeated (current) | 1.53 | 6 | 1.00x |
| 6 rows by 4 vectors, A repeated | 1.91 | 74 | 0.72-0.75x |
| 8 rows by 3 vectors, A broadcast | 3.96 | 156 (and 32 broadcasts) | 0.38-0.43x |

More spills go with slower kernels. On Java 25, the current kernel compiles to 1.65 instructions per multiply-add
with 34 spills, which fits its 5-9% slower time there.

### Everything tried to close the gap

Each idea below was run in turns with the current kernel (one core unless stated), so that a slow moment of the
machine hits both equally. Below 1.00x is slower.

| Idea | Speed against the current kernel |
|---|---|
| Other block shapes: 6x4, 5x4, 4x5, 4x4, 8x3 | 0.38x to 1.00x |
| Broadcast A in the loop instead of storing it repeated | 0.54-0.64x (Java 17), 0.71-0.79x (Java 21 and 25) |
| Load all of B's vectors first in a step | 0.57-0.90x |
| Start the sums at zero on the first pass instead of reading C | 0.88-0.99x |
| Keep the packing buffers between calls | 0.94-1.01x (one core), 0.86-1.11x (8 threads) |
| Smaller groups of rows, a longer pass along k, finer thread pieces | 0.77-1.02x |
| Read positions that grow by a constant instead of being multiplied | 0.93-1.01x |
| Merge the Q, K and V products (or gate and up) into one wider product | 0.71-1.03x |
| Java 21 or 25 instead of 17, same code | 0.92-0.95x |
| GraalVM 25 and its own compiler | 0.64-0.79x |
| JVM switches: huge pages, ParallelGC, prefetch distance, unroll limits 120-800 | 0.92-1.02x |
| `-XX:LoopMaxUnroll=4` | 1.04x in the lab; no change on a full training step (1.90 s against 1.92 s) |

Two switches that do help were found before this repository: `-XX:ObjectAlignmentInBytes=16` and
`-XX:LoopUnrollLimit=400` give about 10% together on this machine. They are on in every run here.

### Ways that were not tried

- **A native library** (OpenBLAS or Arm Performance Libraries through Java's foreign function API). The model's
  reviews expect 1.15-1.25x on large products, because those libraries use the lane-indexed instruction. It would
  end "plain Java", which is the point of mini-torch-java, so it is not measured here.
- **Fewer multiplications** (for example Strassen's method), which changes the rounding of the results.
- **A machine with SVE vectors** (Graviton3 or newer), where Java's vector API has more to work with.

## 4. What did not help, and why it is still worth knowing

| Idea | Result | Why |
|---|---|---|
| Two or four e^x calculations side by side in a softmax | 2x slower | not settled; the model blamed register spills, but the compiled-code count could not show which loop copy is the hot one |
| The spin-wait switch `-XX:OnSpinWaitInst=isb` | no effect | it is already the default on Corretto 17, 21 and 25 (`-XX:+PrintFlagsFinal`) |
| Applying `LoopUnrollLimit` to one method with `-XX:CompileCommand=option` | refused | Java 17 does not accept this option per method |
| ForkJoinPool for many short loops | 7x slower | it makes and joins a task object per piece |

## 5. How to measure without fooling yourself

- **Check the answer before the time.** Every lab compares each idea's result with the baseline's before it times
  it. A faster wrong answer counts as nothing.
- **Run the baseline and the idea in turns.** In the first batch, a switch looked 1.22x faster. Run in turns, the
  same switch did nothing. The machine is shared, and other programs come and go.
- **Make sure the baseline is the real one.** One lab first compared a softmax against code that worked out e^x
  twice. The real library already did it once, so the "1.7x" it showed did not apply.
- **Test the winner where it matters.** `-XX:LoopMaxUnroll=4` was 4% faster in a lab and made no difference to a
  full training step.
- **Read the switch's real value.** `java -XX:+UnlockDiagnosticVMOptions -XX:+PrintFlagsFinal -version` shows what a
  switch is set to. Two model replies disagreed about a default; this command settled it in a second.
- **Treat the model's answers as leads.** All its planted-mistake checks were caught, but ideas all four of its
  replies agreed on (merging the products) still did not help here.
