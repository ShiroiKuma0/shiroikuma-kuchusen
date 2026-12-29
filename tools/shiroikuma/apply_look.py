#!/usr/bin/env python3
"""白い熊 空中線: point upstream's screens at the fork's look. Run again after every upstream sync.

    tools/shiroikuma/apply_look.py            rewrite
    tools/shiroikuma/apply_look.py --check    change nothing; must print "0 files"

The mixed way: upstream's screens stay as upstream wrote them, apart from three mechanical rewrites.

1. Material's widgets become the drop-ins of the same name in ac.mdiq.podcini.ui.sk.m3. Only the
   import line changes.
2. Compose's named colours (Color.Green, Color.Gray, …) become the role-backed names of SkNamed.kt.
3. A menu row that names its string resource gets `act = R.string.…`, by which the drop-in finds
   the row's icon, its colour and its › in SkMenuActs.kt. A string that table does not know is
   listed at the end; give it a line there.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "app/src/main/kotlin/ac/mdiq/podcini"
M3 = "androidx.compose.material3"
OURS = "ac.mdiq.podcini.ui.sk.m3"
SK = "ac.mdiq.podcini.ui.sk"
WIDGETS = ["AlertDialog", "Button", "Checkbox", "DropdownMenu", "DropdownMenuItem", "FilterChip", "FloatingActionButton",
           "OutlinedButton", "RadioButton", "Slider", "Switch", "TextButton"]
COLOURS = {"White": "SkWhite", "Black": "SkBlack", "Gray": "SkGray", "LightGray": "SkLightGray", "DarkGray": "SkDarkGray",
           "Red": "SkRed", "Green": "SkGreen", "Yellow": "SkYellow", "Cyan": "SkCyan"}
IMPORT = re.compile(rf"^import {re.escape(M3)}\.({'|'.join(WIDGETS)})$", re.M)
COLOUR = re.compile(rf"(?<![\w.])Color\.({'|'.join(COLOURS)})\b")
ROW = re.compile(r"DropdownMenuItem\(text = \{ Text\(stringResource\((R\.string\.\w+)\)")


def rewrite(text: str) -> str:
    text = IMPORT.sub(rf"import {OURS}.\1", text)
    used = set()
    lines = text.split("\n")
    for i, line in enumerate(lines):
        if line.lstrip().startswith(("import ", "//", "*", "/*")):
            continue

        def swap(m):
            used.add(COLOURS[m.group(1)])
            return COLOURS[m.group(1)]
        line = ROW.sub(r"DropdownMenuItem(act = \1, text = { Text(stringResource(\1)", line)
        lines[i] = COLOUR.sub(swap, line)
    text = "\n".join(lines)
    for name in sorted(used):
        line = f"import {SK}.{name}\n"
        if line not in text:
            at = re.search(r"^import ", text, re.M).start()
            text = text[:at] + line + text[at:]
    return text


def main() -> int:
    check = "--check" in sys.argv[1:]
    changed, acts = 0, set()
    for path in sorted(SRC.rglob("*.kt")):
        if "/ui/sk/" in path.as_posix():
            continue
        old = path.read_text(encoding="utf-8")
        new = rewrite(old)
        acts |= set(re.findall(r"act = R\.string\.(\w+)", new))
        if new != old:
            changed += 1
            print(("would change " if check else "changed ") + path.relative_to(ROOT).as_posix())
            if not check:
                path.write_text(new, encoding="utf-8")
    table = (SRC / "ui/sk/SkMenuActs.kt").read_text(encoding="utf-8")
    unknown = sorted(a for a in acts if not re.search(rf"R\.string\.{a}\b", table))
    if unknown:
        print("menu rows without an icon: " + ", ".join(unknown))
    print(f"{changed} files")
    return 1 if check and (changed or unknown) else 0


if __name__ == "__main__":
    sys.exit(main())
