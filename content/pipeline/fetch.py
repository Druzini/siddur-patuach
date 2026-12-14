"""Download every section named in prayers.yaml from Sefaria into content/raw/.

Metsudah is the binding version; Torat Emet is used only when Metsudah has no text.
A raw file whose text changed on Sefaria is not overwritten unless --update is given.
"""
import argparse
import datetime
import hashlib
import json
import sys
import urllib.parse
from pathlib import Path

import requests
import yaml

CONTENT = Path(__file__).resolve().parent.parent
RAW_DIR = CONTENT / "raw"
BOOK = "Siddur Sefard"
VERSIONS = ["The Metsudah siddur, 1981", "Torat Emet 357"]
API = "https://www.sefaria.org/api"


def paragraphs_hash(paragraphs: list[str]) -> str:
    return hashlib.sha256(json.dumps(paragraphs, ensure_ascii=False).encode("utf-8")).hexdigest()


def raw_path(section: str) -> Path:
    name = section.replace(", ", "__").replace(" ", "_").replace("'", "").replace("&", "and")
    return RAW_DIR / (name.replace("(", "").replace(")", "") + ".json")


def entry_name(entry: dict) -> str:
    """The name the app uses for an entry's text (raw file, lock, conditions, ids). `as` gives another version of a
    Sefaria section its own name, so it does not replace the section's main version."""
    return entry.get("as", entry["section"])


def entry_book(entry: dict) -> str:
    return entry.get("book", BOOK)


def entry_versions(entry: dict) -> list[str]:
    return entry.get("versions", VERSIONS)


def section_entries() -> dict[str, dict]:
    """Entry name -> its first prayers.yaml entry (which may name another book and its own versions)."""
    prayers = yaml.safe_load((CONTENT / "prayers.yaml").read_text(encoding="utf-8"))
    seen: dict[str, dict] = {}
    for items in prayers.values():
        for item in items:
            seen.setdefault(entry_name(item), item)
    return seen


def sections_in_order() -> list[str]:
    return list(section_entries())


def hebrew_titles_from_index(index: dict) -> dict[str, str]:
    """English section name exactly as Sefaria gives it (a node may have a trailing space) -> Hebrew title."""
    out = {}

    def primary(node, lang):
        return next(t["text"] for t in node["titles"] if t["lang"] == lang and t.get("primary"))

    for top in index["schema"]["nodes"]:
        if "nodes" not in top:  # a section that is itself a top node, e.g. "Mealtime Blessings"
            out[primary(top, "en")] = primary(top, "he").strip()
        for child in top.get("nodes", []):
            out[f"{primary(top, 'en')}, {primary(child, 'en')}"] = primary(child, "he").strip()
    return out


def hebrew_titles(book: str = BOOK) -> dict[str, str]:
    return hebrew_titles_from_index(requests.get(f"{API}/v2/index/{book.replace(' ', '_')}", timeout=30).json())


def flatten(text) -> list[str]:
    if isinstance(text, str):
        return [text] if text.strip() else []
    return [p for part in text for p in flatten(part)]


def fetch_version(section: str, version: str, book: str = BOOK) -> dict | None:
    ref = urllib.parse.quote(f"{book}, {section}".replace(" ", "_"))
    url = f"{API}/v3/texts/{ref}?version=" + urllib.parse.quote(f"hebrew|{version}")
    data = requests.get(url, timeout=30).json()
    for v in data.get("versions", []):
        paragraphs = flatten(v.get("text", []))
        if paragraphs:
            return {"version": v["versionTitle"], "license": v.get("license", "unknown"), "paragraphs": paragraphs}
    return None


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--update", action="store_true", help="overwrite raw files whose text changed")
    args = ap.parse_args()
    RAW_DIR.mkdir(exist_ok=True)
    titles: dict[str, dict[str, str]] = {}
    failed = False
    for name, entry in section_entries().items():
        section = entry["section"]
        book = entry_book(entry)
        if book not in titles:
            titles[book] = hebrew_titles(book)
        got = next((r for v in entry_versions(entry) if (r := fetch_version(section, v, book))), None)
        path = raw_path(name)
        if got is None:
            print(f"MISSING  {name}")
            failed = True
            continue
        record = {
            "ref": f"{book}, {section}",
            "book": book,
            "section": section,
            "title_he": titles[book].get(section, section),
            "version": got["version"],
            "license": got["license"],
            "url": f"https://www.sefaria.org/{urllib.parse.quote((book + ', ' + section).replace(' ', '_'))}",
            "fetched": datetime.date.today().isoformat(),
            "sha256": paragraphs_hash(got["paragraphs"]),
            "paragraphs": got["paragraphs"],
        }
        if path.exists():
            old = json.loads(path.read_text(encoding="utf-8"))
            if old["sha256"] == record["sha256"]:
                print(f"same     {name}")
                continue
            if not args.update:
                print(f"CHANGED  {name} (run with --update to accept)")
                failed = True
                continue
        path.write_text(json.dumps(record, ensure_ascii=False, indent=1), encoding="utf-8")
        print(f"wrote    {name}: {len(got['paragraphs'])} paragraphs from {got['version']}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
