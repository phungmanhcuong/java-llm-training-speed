"""Groups Java Flight Recorder samples by the code that asked for the work, not by the library frame on top.

    jfr print --events jdk.ExecutionSample --stack-depth 40 run.jfr > run.txt
    python3 tools/jfr_ops.py run.txt PREFIX [TOP]

With the vector API, compiled code is credited to the API's own methods (lanewiseTemplate, fromArray0Template) and
work run by a thread pool is credited to the pool. This script walks each sample's stack from the top and reports
the first frame whose class starts with PREFIX (for example "minitorch.") and is not part of the thread pool
(class names containing "Threads"). A second table names the first frame of the classes Tensor or Functional, the
operation the model asked for.
"""
import collections
import sys


def samples(path):
    """Each sample as a list of frames, top first ("Class.method")."""
    stack = []
    inside = False
    for line in open(path, errors="replace"):
        text = line.strip()
        if text.startswith("stackTrace = ["):
            stack, inside = [], True
            continue
        if inside and text.startswith("]"):
            inside = False
            yield stack
            continue
        if inside and text and not text.startswith("..."):
            stack.append(text.split("(")[0].split(" line:")[0].strip())


def first(stack, test):
    return next((frame for frame in stack if test(frame)), "(none)")


def main():
    path, prefix = sys.argv[1], sys.argv[2]
    top = int(sys.argv[3]) if len(sys.argv) > 3 else 25
    by_code, by_op, total = collections.Counter(), collections.Counter(), 0
    for stack in samples(path):
        total += 1
        by_code[first(stack, lambda f: f.startswith(prefix) and "Threads" not in f)] += 1
        by_op[first(stack, lambda f: f.startswith(prefix) and (".Tensor." in f or ".Functional." in f))] += 1
    print(f"{total} samples")
    for title, counts in (("-- the first own frame (not the thread pool)", by_code),
                          ("-- the operation (first Tensor or Functional frame)", by_op)):
        print(title)
        for frame, count in counts.most_common(top):
            print(f"{100 * count / total:5.1f}%  {frame}")


if __name__ == "__main__":
    main()
