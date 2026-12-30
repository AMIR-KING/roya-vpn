#!/usr/bin/env python3
"""Fail on new raw Card/Button/TextField/border/shadow/Color(0x outside
the design system. Baseline exceptions: tools/design-exceptions.txt
(one 'path # reason' per line, legacy Carbon/Roya/Glass variants)."""
import pathlib, re, sys
ROOT = pathlib.Path(__file__).resolve().parent.parent
ALLOW_DIRS = ("ui/designsystem/", "ui/components/SeatedCard.kt", "ui/theme/")
PAT = re.compile(r"\b(Card|ElevatedCard|OutlinedCard|Button|TextField|OutlinedTextField)\s*\(|\.border\(|\.shadow\(|shadowElevation|Color\(0x")
exc = {}
for line in (ROOT / "tools/design-exceptions.txt").read_text().splitlines():
    line = line.strip()
    if line and not line.startswith("#"):
        path, _, reason = line.partition("#")
        exc[path.strip()] = reason.strip()
bad = []
for base in ("shared/src", "app/src"):
    for f in (ROOT / base).rglob("*.kt"):
        rel = str(f.relative_to(ROOT))
        if any(a in rel for a in ALLOW_DIRS) or rel in exc:
            continue
        if PAT.search(f.read_text(errors="ignore")):
            bad.append(rel)
if bad:
    print("DESIGN GUARD FAIL — use designsystem or document exception:")
    print("\n".join(bad)); sys.exit(1)
print("design guard OK")
