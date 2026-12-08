"""Counts the instructions of the hottest loop of a method compiled by C2, from a -XX:CompileCommand=print dump.
No hsdis needed: the dump's [MachCode] hex is disassembled with objdump (binutils, aarch64).

    java ... -XX:+UnlockDiagnosticVMOptions -XX:CompileCommand=print,CLASS::METHOD ... > DUMP.txt
    python3 tools/loop_asm.py DUMP.txt [--all] [--show]

For the last compiled version of each method in the dump, it finds the innermost hot loop (the backward-branch loop
with the most fmla, fused multiply-add, per instruction) and prints, for that loop: its instructions, fmla, vector loads (ldr q, ld1),
broadcasts (dup, ld1r), stack spills (loads and stores of q registers at [sp...]) and instructions per fmla.
--all lists every loop with fmla; --show prints the chosen loop's instructions.
"""
import re
import subprocess
import sys
import tempfile


def methods(text):
    """(name, bytes) for each [MachCode] block; the method name is taken from the line before it."""
    lines = text.splitlines()
    out = []
    for i, line in enumerate(lines):
        if not line.startswith("[MachCode]"):
            continue
        name = "?"
        for j in range(i - 1, max(i - 40, -1), -1):
            if "Compiled method (c2)" in lines[j]:
                name = next((word for word in lines[j].split() if "::" in word), "?")
                break
        code, base = bytearray(), None
        for row in lines[i + 1:]:
            if row.startswith("[/MachCode]"):
                break
            m = re.match(r"\s+0x([0-9a-f]+): ([0-9a-f |]+)$", row)
            if m and not row.rstrip().endswith(";"):
                address = int(m.group(1), 16)
                base = address if base is None else base
                data = bytes.fromhex(m.group(2).replace("|", "").replace(" ", ""))
                code[address - base:address - base + len(data)] = data
        out.append((name, bytes(code)))
    return out


def is_hex(text):
    return text != "" and all(ch in "0123456789abcdef" for ch in text)


def disassemble(code):
    with tempfile.NamedTemporaryFile(suffix=".bin") as f:
        f.write(code)
        f.flush()
        text = subprocess.run(["objdump", "-D", "-b", "binary", "-m", "aarch64", f.name],
                              capture_output=True, text=True, check=True).stdout
    rows = []
    for line in text.splitlines():
        address, colon, rest = line.partition(":")
        words = rest.split(None, 1)
        if colon and len(words) == 2 and is_hex(address.strip()) and is_hex(words[0]):
            rows.append((int(address.strip(), 16), words[1].strip()))
    return rows


def loops(rows):
    """Every backward-branch loop (start, end) that holds an fmla."""
    found = []
    for address, text in rows:
        words = text.replace(",", " ").split()
        branch = words and (words[0] == "b" or words[0].startswith("b.") or words[0] in ("cbz", "cbnz", "tbz", "tbnz"))
        targets = [w for w in words[1:] if w.startswith("0x") and is_hex(w[2:])]
        if not branch or not targets:
            continue
        target = int(targets[-1], 16)
        if target >= address:
            continue
        if any(target <= a <= address and t.startswith("fmla") for a, t in rows):
            found.append((target, address))
    return found


def hottest_loop(rows):
    """The innermost loop with fmla: of the loops that hold the most fmla per instruction, the shortest one.
    An outer loop also counts set-up code (loads of C, spills around calls), so it is never chosen over a loop
    inside it that is denser."""
    best, best_density = None, -1.0
    for start, end in loops(rows):
        body = [t for a, t in rows if start <= a <= end]
        density = sum(1 for t in body if t.startswith("fmla")) / len(body)
        if density > best_density + 1e-9 or (abs(density - best_density) < 1e-9 and end - start < best[1] - best[0]):
            best, best_density = (start, end), density
    return best


def stats(rows, loop):
    body = [t for a, t in rows if loop[0] <= a <= loop[1]]
    def count(pattern):
        return sum(1 for t in body if re.match(pattern, t))
    fmla = count(r"fmla\b")
    return {
        "instructions": len(body),
        "fmla": fmla,
        "vector_loads": count(r"(ldr\s+q|ldp\s+q|ld1\s)"),
        "broadcasts": count(r"(dup\s+v|ld1r\s)"),
        "spills": count(r"(str|ldr|stp|ldp)\s+q\d+.*\[sp"),
        "per_fmla": round(len(body) / fmla, 2) if fmla else None,
    }, body


if __name__ == "__main__":
    dump = open(sys.argv[1], errors="replace").read()
    seen = {}
    for name, code in methods(dump):
        seen[name] = code  # the last compiled version of each method wins
    for name, code in seen.items():
        rows = disassemble(code)
        loop = hottest_loop(rows)
        if not loop:
            continue
        numbers, body = stats(rows, loop)
        print(name, numbers)
        if "--all" in sys.argv:
            for start, end in loops(rows):
                print("    loop", hex(start), hex(end), stats(rows, (start, end))[0])
        if "--show" in sys.argv:
            print("\n".join("    " + t for t in body))
