"""Combine raw Sefaria sections, prayers.yaml and conditions into the app's JSON asset."""
import json
import re
import shutil
import sys
from pathlib import Path

import yaml

from fetch import entry_name, paragraphs_hash, raw_path
import normalize

CONTENT = Path(__file__).resolve().parent.parent
ASSETS = CONTENT.parent / "app" / "src" / "main" / "assets"
DYNAMICS = {"personal_verse", "sick_name", "omer_day"}
GROUPS = {"daily", "blessings", "more_blessings", "special"}


class BuildError(Exception):
    pass


# ---- condition expressions: ident | not E | E and E | E or E | ( E ) -------------------------
_TOKEN = re.compile(r"\s*(\(|\)|[a-z_][a-z0-9_]*)")


def check_expr(expr: str, facts: set[str], where: str) -> None:
    pos, tokens = 0, []
    expr = expr.strip()
    while pos < len(expr):
        m = _TOKEN.match(expr, pos)
        if not m:
            raise BuildError(f"{where}: bad character in '{expr}'")
        tokens.append(m.group(1))
        pos = m.end()
    i = 0

    def peek():
        return tokens[i] if i < len(tokens) else None

    def take():
        nonlocal i
        if i >= len(tokens):
            raise BuildError(f"{where}: unexpected end of '{expr}'")
        i += 1
        return tokens[i - 1]

    def or_():
        and_()
        while peek() == "or":
            take(); and_()

    def and_():
        unary()
        while peek() == "and":
            take(); unary()

    def unary():
        t = take()
        if t == "not":
            unary()
        elif t == "(":
            or_()
            if take() != ")":
                raise BuildError(f"{where}: missing ')' in '{expr}'")
        elif t in ("and", "or", ")"):
            raise BuildError(f"{where}: unexpected '{t}' in '{expr}'")
        elif t not in facts:
            raise BuildError(f"{where}: unknown fact '{t}' in '{expr}'")

    or_()
    if i != len(tokens):
        raise BuildError(f"{where}: trailing tokens in '{expr}'")


def combine(section_when: str | None, when: str | None) -> str | None:
    if section_when and when:
        return f"({section_when}) and ({when})"
    return section_when or when


def parse_refs(refs, count: int, where: str) -> list[int]:
    out = []
    for part in str(refs).split(","):
        a, _, b = part.strip().partition("-")
        lo, hi = int(a), int(b or a)
        if lo < 1 or hi > count or lo > hi:
            raise BuildError(f"{where}: ref {part.strip()} out of range 1-{count}")
        out.extend(range(lo, hi + 1))
    return out


def load_raw(content: Path, section: str) -> dict:
    p = content / "raw" / raw_path(section).name
    if not p.exists():
        raise BuildError(f"{section}: raw file missing ({p.name}); run fetch.py")
    raw = json.loads(p.read_text(encoding="utf-8"))
    if raw["sha256"] != paragraphs_hash(raw["paragraphs"]):
        raise BuildError(f"{section}: sha256 does not match its paragraphs")
    return raw


_MARKS = re.compile("[\u0591-\u05C7]")


def _find_ignoring_niqqud(text: str, word: str) -> int:
    """Index in text where word starts, comparing letters only (niqqud order differs between sources)."""
    letters = [(i, c) for i, c in enumerate(text) if not _MARKS.match(c)]
    target = _MARKS.sub("", word)
    plain = "".join(c for _, c in letters)
    at = plain.find(target)
    return letters[at][0] if at >= 0 else -1


def _remove_ignoring_niqqud(text: str, words: str) -> str | None:
    """text without the first occurrence of words (compared letters only), or None when it is not there."""
    at = _find_ignoring_niqqud(text, words)
    if at < 0:
        return None
    n, end = len(_MARKS.sub("", words)), at
    while n:
        if not _MARKS.match(text[end]):
            n -= 1
        end += 1
    while end < len(text) and _MARKS.match(text[end]):
        end += 1
    return text[:at] + text[end:]


def _dropped(segs: list[dict], nums: list[int], drop: dict, count: int, where: str) -> list[dict]:
    """The alternative's segments, with the given words removed from the given paragraphs (inline forms such as
    "(בעשרה אלהינו)" or "אשתי/בעלי": only removal, never added words)."""
    out = {n: segs[n - 1] for n in nums}
    for refs, words in (drop or {}).items():
        for n in parse_refs(refs, count, where):
            if n not in out:
                raise BuildError(f"{where}: drop names paragraph {n}, which is not in the alternative")
            text = out[n]["text"]
            for w in words:
                text = _remove_ignoring_niqqud(text, w)
                if text is None:
                    raise BuildError(f"{where}: '{w}' not found in paragraph {n}")
            out[n] = {**out[n], "text": text}
    return [out[n] for n in nums]


def build_section(raw: dict, section: str, rules: list[dict], section_when: str | None, facts: set[str],
                  only: str | None = None, title: str | None = None) -> list[dict]:
    segs = normalize.segments(raw, section)
    count = len(segs)
    keep = set(parse_refs(only, count, f"prayers.yaml {section}")) if only else set(range(1, count + 1))
    when_of: dict[int, str] = {}
    group_at: dict[int, dict] = {}
    in_group: set[int] = set()
    dynamic_after: dict[int, list[dict]] = {}
    dynamic_range: set[int] = set()
    for rule in rules:
        where = f"{section} {rule}"
        if "drop" in rule and "group" not in rule:
            raise BuildError(f"{where}: drop is allowed only inside a group alternative")
        if "group" in rule:
            alts = []
            first = None
            for alt in rule["alternatives"]:
                check_expr(alt["when"], facts, where)
                nums = parse_refs(alt["refs"], count, where)
                in_group.update(nums)
                first = min(nums) if first is None else min(first, min(nums))
                alts.append({"when": alt["when"], "segments": _dropped(segs, nums, alt.get("drop"), count, where)})
            group_at[first] = {"type": "group", "id": rule["group"], "alternatives": alts}
            if section_when:
                group_at[first]["when"] = section_when
        elif "note" in rule:
            # A short note from the app (not prayer text), shown as a heading after a paragraph.
            check_expr(rule["when"], facts, where)
            (n,) = parse_refs(rule["after"], count, where)
            item = {"type": "segment", "id": f"{section}:note{n}", "kind": "heading", "text": rule["note"],
                    "source": "app"}
            w = combine(section_when, rule["when"])
            if w:
                item["when"] = w
            dynamic_after.setdefault(n, []).append(item)
        elif "excerpt" in rule:
            # The tail of one paragraph, from a given word, placed after another paragraph (shared words
            # that the source prints only inside an alternative we do not show).
            check_expr(rule["when"], facts, where)
            (src,) = parse_refs(rule["excerpt"], count, where)
            (n,) = parse_refs(rule["after"], count, where)
            text = segs[src - 1]["text"]
            at = _find_ignoring_niqqud(text, rule["from"])
            if at < 0:
                raise BuildError(f"{where}: '{rule['from']}' not found in paragraph {src}")
            item = {"type": "segment", "id": f"{section}:{src}b", "kind": "text", "text": text[at:],
                    "source": segs[src - 1]["source"]}
            w = combine(section_when, rule["when"])
            if w:
                item["when"] = w
            dynamic_after.setdefault(n, []).append(item)
        elif "dynamic" in rule:
            if rule["dynamic"] not in DYNAMICS:
                raise BuildError(f"{where}: unknown dynamic '{rule['dynamic']}'")
            if "when" in rule:
                check_expr(rule["when"], facts, where)
            item = {"type": "dynamic", "id": rule["dynamic"]}
            if "refs" in rule:
                # The paragraphs themselves become the candidates, shown one at a time; the item sits where the first was.
                nums = parse_refs(rule["refs"], count, where)
                dynamic_range.update(nums)
                item["texts"] = [segs[k - 1] for k in nums]
                n = nums[0]
            elif "after" in rule:
                (n,) = parse_refs(rule["after"], count, where)
            else:
                raise BuildError(f"{where}: a dynamic needs 'after' or 'refs'")
            if "template_ref" in rule:
                (t,) = parse_refs(rule["template_ref"], count, where)
                item["text"] = segs[t - 1]["text"]
            w = combine(section_when, rule.get("when"))
            if w:
                item["when"] = w
            dynamic_after.setdefault(n, []).append(item)
        else:
            check_expr(rule["when"], facts, where)
            for n in parse_refs(rule["refs"], count, where):
                if n in when_of:
                    raise BuildError(f"{where}: ref {n} has two conditions")
                when_of[n] = rule["when"]
    marker = {"type": "section", "title": title or raw["title_he"]}
    if section_when:
        marker["when"] = section_when
    out = [marker]
    for n, seg in enumerate(segs, start=1):
        if n not in keep:
            continue
        if n in dynamic_range:
            if n in dynamic_after:
                out.extend(dynamic_after[n])
            continue
        if n in group_at:
            out.append(group_at[n])
        if n not in in_group:
            item = {"type": "segment", **seg}
            w = combine(section_when, when_of.get(n))
            if w:
                item["when"] = w
            out.append(item)
        out.extend(dynamic_after.get(n, []))
    return out


def build_catalog(content: Path, prayers: dict, facts: set[str]) -> list[dict]:
    catalog = yaml.safe_load((content / "catalog.yaml").read_text(encoding="utf-8")) or {}
    without_entry = [p for p in prayers if p not in catalog]
    without_prayer = [p for p in catalog if p not in prayers]
    if without_entry or without_prayer:
        raise BuildError(f"catalog.yaml and prayers.yaml differ: no catalog entry for {without_entry}, "
                         f"no prayer for {without_prayer}")
    out = []
    for pid, entry in catalog.items():
        if entry["group"] not in GROUPS:
            raise BuildError(f"catalog.yaml {pid}: unknown group '{entry['group']}'")
        choices = []
        for choice in entry.get("choices", []):
            if choice["fact"] not in facts:
                raise BuildError(f"catalog.yaml {pid}: unknown fact '{choice['fact']}' in choices")
            choices.append({"fact": choice["fact"], "label": choice["label"]})
        out.append({"id": pid, "title": entry["title"], "group": entry["group"], "choices": choices})
    return out


def build(content: Path = CONTENT) -> dict:
    facts = set(json.loads((content / "facts.json").read_text(encoding="utf-8")))
    prayers = yaml.safe_load((content / "prayers.yaml").read_text(encoding="utf-8"))
    conditions = yaml.safe_load((content / "conditions" / "sefard.yaml").read_text(encoding="utf-8")) or {}
    unknown = set(conditions) - {entry_name(i) for items in prayers.values() for i in items}
    if unknown:
        raise BuildError(f"conditions for sections not in prayers.yaml: {sorted(unknown)}")
    lock_file = content / "locks.json"
    locks = json.loads(lock_file.read_text(encoding="utf-8")) if lock_file.exists() else None
    result = {"version": 1, "sources": [], "catalog": build_catalog(content, prayers, facts), "prayers": {}}
    seen_sources = set()
    for prayer, items in prayers.items():
        out = []
        for entry in items:
            section = entry_name(entry)
            if entry.get("when"):
                check_expr(entry["when"], facts, f"prayers.yaml {prayer}/{section}")
            raw = load_raw(content, section)
            if (raw["version"], raw["license"]) not in seen_sources:
                seen_sources.add((raw["version"], raw["license"]))
                book = raw.get("book", "Siddur Sefard").replace(" ", "_")
                result["sources"].append({"title": raw["version"], "license": raw["license"],
                                          "url": f"https://www.sefaria.org/{book}"})
            if locks is not None:
                lock = locks.get(section)
                if lock is None:
                    raise BuildError(f"{section}: no lock in locks.json; review the text and run build.py --relock")
                if lock["sha256"] != raw["sha256"] or lock["count"] != len(raw["paragraphs"]):
                    raise BuildError(f"{section}: text differs from the locked version; re-check its refs in "
                                     f"conditions/sefard.yaml, then run build.py --relock")
            out.extend(build_section(raw, section, conditions.get(section, []), entry.get("when"), facts,
                                     entry.get("refs"), entry.get("title")))
        result["prayers"][prayer] = out
    return result


def relock(content: Path = CONTENT) -> None:
    prayers = yaml.safe_load((content / "prayers.yaml").read_text(encoding="utf-8"))
    locks = {}
    for items in prayers.values():
        for entry in items:
            raw = load_raw(content, entry_name(entry))
            locks[entry_name(entry)] = {"sha256": raw["sha256"], "count": len(raw["paragraphs"])}
    (content / "locks.json").write_text(json.dumps(locks, ensure_ascii=False, indent=1, sort_keys=True), encoding="utf-8")


def main() -> int:
    if "--relock" in sys.argv:
        relock()
    if not (CONTENT / "locks.json").exists():
        print("BUILD ERROR: content/locks.json missing; run build.py --relock after reviewing the text")
        return 1
    try:
        data = build()
    except BuildError as e:
        print(f"BUILD ERROR: {e}")
        return 1
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / "siddur_sefard.json").write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")
    customs = CONTENT / "customs" / "sefard_default.json"
    if customs.exists():
        shutil.copy(customs, ASSETS / "customs_sefard_default.json")
    n = {k: len(v) for k, v in data["prayers"].items()}
    print(f"wrote {ASSETS / 'siddur_sefard.json'}: {n}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
