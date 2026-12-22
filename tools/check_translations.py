#!/usr/bin/env python3
"""Cheap structural checks for the checked-in translation tables."""
from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TRANSLATIONS = ROOT / "translations"
JAVA_DIR = ROOT / "app/src/main/java/com/ggmanovo/antigravityzh"
PRINTF = re.compile(r"%(?:(\d+)\$)?([#0\-+ ]*\d*(?:\.\d+)?)([a-zA-Z%])")


def check_printf(name: str, value: str) -> list[str]:
    errors: list[str] = []
    pos = 0
    while True:
        start = value.find("%", pos)
        if start < 0:
            break
        match = PRINTF.match(value, start)
        if match is None:
            errors.append(f"{name}: malformed printf near {value[start:start + 10]!r}")
            pos = start + 1
        else:
            pos = match.end()
    return errors


def check_icu(name: str, value: str) -> list[str]:
    depth = 0
    for char in value:
        if char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth < 0:
                return [f"{name}: unbalanced ICU braces"]
    return [] if depth == 0 else [f"{name}: unbalanced ICU braces"]


def main() -> None:
    strings = json.loads((TRANSLATIONS / "strings_zh.json").read_text(encoding="utf-8"))
    plurals = json.loads((TRANSLATIONS / "plurals_zh.json").read_text(encoding="utf-8"))
    arrays = json.loads((TRANSLATIONS / "arrays_zh.json").read_text(encoding="utf-8"))

    errors: list[str] = []
    for name, value in strings.items():
        errors += check_printf(name, value)
        errors += check_icu(name, value)
    for name, forms in plurals.items():
        if set(forms) != {"one", "other"}:
            errors.append(f"{name}: plural needs one/other")
        for value in forms.values():
            errors += check_printf(name, value)
            errors += check_icu(name, value)
    for name in ("ZhStrings", "ZhPlurals", "ZhArrays"):
        if not (JAVA_DIR / f"{name}.java").is_file():
            errors.append(f"missing generated {name}.java")

    if errors:
        raise SystemExit("\n".join(errors[:50]) + f"\n{len(errors)} error(s)")
    print(
        f"ok: {len(strings)} strings, {len(plurals)} plurals, {len(arrays)} arrays; "
        "printf/ICU structure valid"
    )


if __name__ == "__main__":
    main()
