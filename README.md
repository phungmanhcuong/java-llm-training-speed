# java-llm-training-speed

What makes Java fast or slow when it trains a language model on the CPU, measured on a real machine.

Each idea here is tested as a small lab: the way it is done now (the baseline) against the idea, on the same input.
A lab first checks that the idea gives the same answer, then times it. Ideas that do not help stay in the results,
marked as such. The baseline code comes from [mini-torch-java](https://github.com/phungmanhcuong/mini-torch-java),
a small version of PyTorch in plain Java; ideas that win go back into it.

Most ideas came from many review rounds with a large language model (Gemini). Its answers were treated as leads to
test, not as facts.

## The machine

An AWS Graviton2 server: 8 Arm Neoverse-N1 cores, 128-bit vectors (4 floats at a time). Java 17, 21 and 25
(Amazon Corretto, installed with SDKMAN). One-thread runs are pinned to one core. How each number is measured:
[docs/method.md](docs/method.md).

## What we found so far

| Idea | Result on this machine |
|---|---|
| Adam optimizer step in 32-bit floats with Java's vector API (instead of 64-bit math, one weight at a time) | **6.6x faster** (96.7 ms to 14.6 ms for 8 million weights, one core). Now in mini-torch-java. |
| `silu` and its gradient in 32-bit floats with the vector API (instead of one 64-bit `Math.exp` per number) | **about 7-8x faster** (77.6 ms to 9.5 ms forward, one core, measured on a busy machine). Sent to mini-torch-java (pull request 15). |
| SmolLM2's gate, silu(gate) * up, in one pass forward and backward (same numbers, bit for bit) | forward and backward **about 1.25x faster** on one core (40.1 ms to 31.5 ms), faster in 5 of 5 turns; forward alone no gain. Busy machine, so the size is rough. Sent to mini-torch-java (pull request 16). |
| Do four elementwise steps in one pass instead of four passes with a new array each | **2.8x faster** (1.53 ms to 0.54 ms, one core) |
| Reuse arrays instead of making new ones (same four passes) | 1.26x faster on one core |
| mini-torch-java's own thread pool against Java's ForkJoinPool, for many short loops | own pool about **6.7x faster** (2.1 ms against 14.3 ms) |
| Other block shapes for the matrix-product kernel (6x4, 5x4, 4x5, 4x4, 8x3) | none clearly faster: 0.38x to 1.10x of the current 4x6 kernel (the 1.10x pair had a slow baseline run) |
| Broadcast each number of A inside the loop instead of storing it repeated | slower: 0.54x to 0.64x on Java 17; 0.71x to 0.79x on Java 21 and 25 (against the same Java's baseline) |
| Java 21 or 25 instead of 17, same code | matrix product 5-9% slower on one core |
| GraalVM 25 and its own compiler instead of the usual one | slower: matrix product 0.76x to 0.79x against Corretto 25 in quiet runs, Adam 0.53x to 0.70x |
| Merge the Q, K and V products (or gate and up) into one wider product | no gain: 0.94x to 1.03x in quiet runs |
| Several JVM switches (huge pages, ParallelGC, prefetch distance, unroll limits 120-800) | no clear gain: 0.92x to 1.02x, except single runs on 512x512 against a slow baseline run |
| Two or four e^x calculations side by side in a softmax | 2x slower than one |

What it all means, in one page: [docs/guide.md](docs/guide.md). The full tables, with every run:
[docs/results.md](docs/results.md).

**The main open question:** the matrix product is still about 1.2x slower than PyTorch's on one core. Every kernel
change tried so far is slower than the current one. The likely reason, from the model's review (not yet confirmed
in the compiled code): Java's vector API has no way to ask for Arm's "multiply by one lane of a vector" instruction, so
each number of A must be stored four times or copied into a vector inside the loop.

## Run it yourself

You need JDK 17 or newer and Maven. Every lab checks its answer before it is timed.

```bash
mvn package                                      # build and test
java --add-modules jdk.incubator.vector -cp target/classes speed.Main list                 # the labs
java --add-modules jdk.incubator.vector -cp target/classes speed.Main matmul512 mtj 1      # one timing
tools/run_labs.sh my.runs results/mine.jsonl     # a list of runs, pinned and load-checked on Linux
python3 tools/report.py results/mine.jsonl       # the tables
```

## Documents

| Page | What it covers |
|---|---|
| [docs/guide.md](docs/guide.md) | What held up and what did not, where the training time goes, how to measure |
| [docs/method.md](docs/method.md) | How a number is measured, and what counts as a win |
| [docs/results.md](docs/results.md) | Every run, lab by lab (written by `tools/report.py`) |
| [CHANGELOG.md](CHANGELOG.md) | What changed, version by version |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to add a lab |
| [SECURITY.md](SECURITY.md) | How to report a security problem |

## License

Apache 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
