"""Every text must exist in English (values) and Polish (values-pl), with the same placeholders.

Run: python3 tools/check_locales.py
"""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODULES = ("watchface", "energy-bridge-watch", "energy-bridge-companion")
POLISH = re.compile("[ąćęłńóśźż]", re.I)
problems = []


def strings(path):
    return {s.get("name"): s for s in ET.parse(path).getroot().iter("string")}


def placeholders(text):
    return sorted(re.findall(r"%\d\$[sd]", text or ""))


for module in MODULES:
    main = ROOT / module / "src" / "main"
    en, pl = (strings(main / "res" / d / "strings.xml") for d in ("values", "values-pl"))
    for name, node in en.items():
        if POLISH.search(node.text or ""):
            problems.append(f"{module}: {name} is Polish in values/")
        if node.get("translatable") == "false":
            continue
        if name not in pl:
            problems.append(f"{module}: {name} has no Polish text")
        elif not (pl[name].text or "").strip() or placeholders(node.text) != placeholders(pl[name].text):
            problems.append(f"{module}: {name} is empty or has other placeholders in Polish")
    problems += [f"{module}: {name} has no English text" for name in pl.keys() - en.keys()]

    for source in [*main.rglob("*.java"), *main.rglob("*.kt")]:
        code = source.read_text(encoding="utf-8")
        for name in set(re.findall(r"\bR\.string\.(\w+)", code)) - en.keys():
            problems.append(f"{source.name}: R.string.{name} does not exist")
        for number, line in enumerate(code.splitlines(), 1):
            if any(POLISH.search(text) for text in re.findall(r'"([^"]*)"', line)):
                problems.append(f"{source.name}:{number}: Polish text in the code")

# The watch face names its texts by resource name, so a missing one is not a build error.
face = ET.parse(ROOT / "watchface/src/main/res/raw/watchface.xml").getroot()
known = strings(ROOT / "watchface/src/main/res/values/strings.xml").keys()
used = {n.get("displayName") for n in face.iter() if n.get("displayName")}
used |= {n.get("expression") for n in face.iter("Parameter") if re.fullmatch(r"[a-z_]+", n.get("expression", ""))}
problems += [f"watchface.xml: {name} is not in strings.xml" for name in used - known]
for font in face.iter("Font"):
    if re.search(r"[^\W\d_]{2,}", font.text or ""):
        problems.append(f"watchface.xml: text '{font.text.strip()}' is not in strings.xml")

print("\n".join(sorted(problems)) or "English and Polish texts match.")
sys.exit(bool(problems))
