"""Checks the documents: every relative link points at a file, and every tool or results file named in backticks exists.

    python3 tools/check_docs.py     exit code 1 and one line per problem
"""
import re
import sys
from pathlib import Path


def problems(root):
    found = []
    for page in sorted([*root.glob("*.md"), *root.glob("docs/*.md")]):
        text = page.read_text(encoding="utf-8")
        for target in re.findall(r"\]\(([^)#\s]+)(?:#[^)]*)?\)", text):
            if not re.match(r"[a-z]+:", target) and not (page.parent / target).exists():
                found.append(f"{page.relative_to(root)}: the link {target} points at nothing")
        for name in re.findall(r"`((?:tools|results)/[\w./-]+\.\w+)`", text):
            if not (root / name).exists():
                found.append(f"{page.relative_to(root)}: there is no file {name}")
    return found


if __name__ == "__main__":
    found = problems(Path(__file__).resolve().parent.parent)
    print("\n".join(found) or "documents: no problem found")
    sys.exit(bool(found))
