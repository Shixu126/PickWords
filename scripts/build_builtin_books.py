#!/usr/bin/env python3
"""Build normalized, deduplicated built-in wordbooks from the supplied sources.

Usage:
    python3 scripts/build_builtin_books.py --source /path/to/wordbook_sources

Expected source files:
    zk_unordered.json, zk_ordered.json, gaokao.json, cet4.json, cet6.json,
    kaoyan.json, toefl.json, sat.json, dictionary.txt

The source files are not committed. Only the normalized TSV assets and the
catalog are written into app/src/main/assets/builtin_books/.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

MEANING_LIMIT = 500
TAG_LIMIT = 300
PHONETIC_LIMIT = 120
ZHONGKAO_FIXES_PATH = Path(__file__).with_name("zhongkao_meaning_fixes.json")

CATALOG = [
    {
        "id": "zhongkao",
        "name": "中考词书",
        "category": "中学",
        "description": "中考核心词汇，合并乱序与顺序词表并去重。",
        "sources": ["zk_ordered.json", "zk_unordered.json"],
    },
    {
        "id": "gaokao",
        "name": "高考词书",
        "category": "中学",
        "description": "高考英语核心词汇与词义。",
        "sources": ["gaokao.json"],
    },
    {
        "id": "cet4",
        "name": "四级词书",
        "category": "大学",
        "description": "大学英语四级核心词汇。",
        "sources": ["cet4.json"],
    },
    {
        "id": "cet6",
        "name": "六级词书",
        "category": "大学",
        "description": "大学英语六级核心词汇。",
        "sources": ["cet6.json"],
    },
    {
        "id": "kaoyan",
        "name": "考研词书",
        "category": "考研",
        "description": "考研英语核心词汇。",
        "sources": ["kaoyan.json"],
    },
    {
        "id": "toefl",
        "name": "托福词书",
        "category": "留学",
        "description": "TOEFL 核心词汇与常用释义。",
        "sources": ["toefl.json"],
    },
    {
        "id": "sat",
        "name": "SAT 词书",
        "category": "留学",
        "description": "SAT 核心词汇与常用释义。",
        "sources": ["sat.json"],
    },
    {
        "id": "dictionary",
        "name": "现代英汉词典",
        "category": "工具书",
        "description": "综合英汉词典条目，适合查询和扩展学习。",
        "sources": ["dictionary.txt"],
    },
]


def load_zhongkao_fixes() -> dict[str, str]:
    data = json.loads(ZHONGKAO_FIXES_PATH.read_text(encoding="utf-8"))
    fixes = {}
    for row in data:
        term = clean(str(row.get("term") or ""))
        meaning = cap(str(row.get("meaning") or ""), MEANING_LIMIT)
        if term and meaning:
            fixes[term] = meaning
    if len(fixes) != 56:
        raise SystemExit(f"expected 56 zhongkao fixes, got {len(fixes)}")
    return fixes


def clean(value: str) -> str:
    value = value.replace("\t", " ").replace("\n", " ").replace("\r", " ")
    return re.sub(r"\s+", " ", value).strip()


def cap(value: str, limit: int) -> str:
    value = clean(value)
    return value if len(value) <= limit else value[: limit - 1].rstrip() + "…"


def merge_parts(parts: list[str]) -> str:
    seen = set()
    out = []
    for part in parts:
        part = clean(part)
        if not part:
            continue
        key = part.casefold()
        if key in seen:
            continue
        seen.add(key)
        out.append(part)
    return cap("；".join(out), MEANING_LIMIT)


def rich_translation(row: dict) -> tuple[str, str]:
    parts = []
    types = []
    for item in row.get("translations") or []:
        if not isinstance(item, dict):
            continue
        translation = clean(str(item.get("translation") or ""))
        kind = clean(str(item.get("type") or ""))
        if not translation:
            continue
        part = f"{kind}. {translation}" if kind and not translation.startswith(kind) else translation
        parts.append(part)
        if kind:
            types.append(kind)
    return merge_parts(parts), cap(" / ".join(dict.fromkeys(types)), TAG_LIMIT)


def load_dictionary(path: Path):
    phones = {}
    entries = []
    for raw in path.read_text(encoding="utf-8-sig", errors="replace").splitlines():
        if "⇒" not in raw:
            continue
        term, rest = raw.split("⇒", 1)
        term = clean(term)
        rest = rest.strip()
        if not term or not rest:
            continue
        phonetic = ""
        match = re.match(r"^/([^/]+)/\s*(.*)$", rest)
        if match:
            phonetic = cap(match.group(1), PHONETIC_LIMIT)
            meaning = match.group(2)
        else:
            meaning = rest
        meaning = cap(meaning, MEANING_LIMIT)
        if not meaning:
            continue
        key = term.casefold()
        phones.setdefault(key, phonetic)
        entries.append({"term": term, "meaning": meaning, "phonetic": phonetic, "tags": "词典"})
    return phones, entries


def build_book(item: dict, source_dir: Path, phones: dict[str, str]) -> tuple[list[dict], dict]:
    keyed: dict[str, dict] = {}
    if item["id"] == "zhongkao":
        ordered = json.loads((source_dir / "zk_ordered.json").read_text(encoding="utf-8-sig"))
        for row in ordered:
            term = clean(str(row.get("word") or ""))
            if not term:
                continue
            meaning, tags = rich_translation(row)
            if meaning:
                keyed[term.casefold()] = {
                    "term": term,
                    "meaning": meaning,
                    "phonetic": phones.get(term.casefold(), ""),
                    "tags": tags,
                }
        unordered = json.loads((source_dir / "zk_unordered.json").read_text(encoding="utf-8-sig"))
        for row in unordered:
            term = clean(str(row.get("word") or ""))
            key = term.casefold()
            if not term or key in keyed:
                continue
            meaning = clean(str(row.get("meaning_simple") or row.get("meaning") or ""))
            if not meaning:
                continue
            keyed[key] = {
                "term": term,
                "meaning": cap(meaning, MEANING_LIMIT),
                "phonetic": cap(str(row.get("phonetic") or phones.get(key, "")), PHONETIC_LIMIT),
                "tags": cap(str(row.get("pos") or ""), TAG_LIMIT),
            }
    elif item["id"] == "dictionary":
        _, entries = load_dictionary(source_dir / "dictionary.txt")
        for entry in entries:
            key = entry["term"].casefold()
            existing = keyed.get(key)
            if existing is None or len(entry["meaning"]) > len(existing["meaning"]):
                keyed[key] = entry
    else:
        data = json.loads((source_dir / item["sources"][0]).read_text(encoding="utf-8-sig"))
        for row in data:
            term = clean(str(row.get("word") or ""))
            if not term:
                continue
            key = term.casefold()
            meaning, tags = rich_translation(row)
            if not meaning:
                continue
            existing = keyed.get(key)
            if existing is None:
                keyed[key] = {
                    "term": term,
                    "meaning": meaning,
                    "phonetic": phones.get(key, ""),
                    "tags": tags,
                }
            else:
                existing["meaning"] = merge_parts([existing["meaning"], meaning])
                existing["tags"] = cap(
                    " / ".join(dict.fromkeys((existing["tags"] + " / " + tags).split(" / "))),
                    TAG_LIMIT,
                )
    if item["id"] == "zhongkao":
        fixes = load_zhongkao_fixes()
        missing = [term for term in fixes if term.casefold() not in keyed]
        if missing:
            raise SystemExit(f"zhongkao fix terms missing: {missing}")
        for term, meaning in fixes.items():
            keyed[term.casefold()]["meaning"] = meaning
        if any(row["meaning"] == "无" for row in keyed.values()):
            raise SystemExit("zhongkao still contains an empty meaning")
    rows = sorted(keyed.values(), key=lambda row: row["term"].casefold())
    return rows, item


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True, type=Path)
    parser.add_argument("--output", type=Path, default=Path("app/src/main/assets/builtin_books"))
    args = parser.parse_args()

    source_dir: Path = args.source
    output: Path = args.output
    output.mkdir(parents=True, exist_ok=True)
    phones, _ = load_dictionary(source_dir / "dictionary.txt")
    index = []
    for item in CATALOG:
        rows, _ = build_book(item, source_dir, phones)
        if not rows:
            raise SystemExit(f"no rows for {item['id']}")
        asset = f"{item['id']}.tsv"
        with (output / asset).open("w", encoding="utf-8", newline="\n") as stream:
            for row in rows:
                stream.write(
                    "\t".join(
                        [
                            cap(row["term"], 120),
                            cap(row["meaning"], MEANING_LIMIT),
                            cap(row["phonetic"], PHONETIC_LIMIT),
                            cap(row["tags"], TAG_LIMIT),
                        ]
                    )
                    + "\n"
                )
        index.append(
            {
                "id": item["id"],
                "name": item["name"],
                "category": item["category"],
                "description": item["description"],
                "wordCount": len(rows),
                "asset": asset,
            }
        )
        print(f"{item['name']}: {len(rows)} words -> {asset}")
    (output / "index.json").write_text(
        json.dumps(index, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"catalog: {output / 'index.json'}")


if __name__ == "__main__":
    main()