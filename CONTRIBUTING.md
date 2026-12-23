# Contributing

Thanks for helping. The most useful thing you can send is a lab: one idea, measured against the baseline.

## Set up

You need JDK 17 or newer and Maven. Nothing else: the labs have no dependencies.

```bash
git clone https://github.com/phungmanhcuong/java-llm-training-speed && cd java-llm-training-speed
mvn package       # builds, then checks that every variant of every lab gives its baseline's answer
python3 tools/check_docs.py   # links and file names in the documents
```

CI runs the same on Java 17 and 21 and scans the code with SonarQube. A pull request merges when the check
`sonar / sonar` passes.

## Adding a lab

1. Write a class that implements `speed.Lab`. The first variant is the baseline, the way it is done today.
2. Add it to `speed.Labs`. The tests then check that every variant gives the baseline's answer, with 1 and 4
   threads.
3. Time it with `tools/run_labs.sh` on a quiet machine, and add the results file to `results/`.

## Rules

- **Correct first.** A faster wrong answer counts as nothing. Every variant is compared with the baseline before
  it is timed.
- **Report what you measured.** "No gain" and "slower" are results too; they stay in the tables.
- **Compare side by side.** Run the baseline and the idea in turns. A single run can be off by 10% on a shared
  machine.
- **A claim needs a test.** "Java 21 does X" or "this switch helps" is believed only after a run shows it.
