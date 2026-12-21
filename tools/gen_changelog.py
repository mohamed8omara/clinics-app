#!/usr/bin/env python3
"""يبني assets/changelog.json للتطبيق من CHANGELOG.md في الريبو.

بيتنده تلقائيًا من build.sh قبل كل بناء، فسجل التحديث جوه التطبيق
عمره ما يتخلف عن آخر إصدار. الترتيب من الأحدث للأقدم.
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "CHANGELOG.md")
OUT = os.path.join(ROOT, "assets", "changelog.json")

HEAD_RE = re.compile(r"^##\s+v?([0-9][0-9.]*)\s*[—-]?\s*(.*)$")


def clean(line):
    s = line.strip()
    s = re.sub(r"^[-*]\s+", "", s)
    s = s.replace("**", "").replace("`", "")
    s = re.sub(r"^#+\s*", "", s)
    s = re.sub(r"\s+", " ", s).strip()
    return s


def parse(text):
    entries = []
    cur = None
    for raw in text.splitlines():
        m = HEAD_RE.match(raw.strip())
        if m:
            if cur:
                entries.append(cur)
            cur = {"v": m.group(1), "parts": []}
            title = clean(m.group(2))
            if re.match(r"^\d{4}-\d{2}-\d{2}$", title):
                title = ""
            if title:
                cur["parts"].append(title + ".")
            continue
        if cur is None:
            continue
        line = clean(raw)
        if not line:
            continue
        if not line.endswith((".", "!", "؟", ":")):
            line += "."
        cur["parts"].append(line)
    if cur:
        entries.append(cur)
    out = []
    for e in entries:
        body = " ".join(e["parts"]).strip()
        body = re.sub(r"\s+([.،])", r"\1", body)
        if body:
            out.append({"v": e["v"], "t": body})
    return out


def main():
    with open(SRC, encoding="utf-8") as f:
        entries = parse(f.read())
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(entries, f, ensure_ascii=False, separators=(",", ":"))
    print("changelog.json: %d إصدار، الأحدث %s" % (len(entries), entries[0]["v"] if entries else "-"))


if __name__ == "__main__":
    main()
