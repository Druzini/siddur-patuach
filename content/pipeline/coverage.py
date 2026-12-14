"""Write content/coverage.md: which version supplies each section and which are missing."""
import json

from fetch import CONTENT, raw_path, sections_in_order


NOTES = [
    "",
    "## Notes",
    "",
    "- **Tikkun Chatzot** is not in Siddur Sefard. Sefaria's Siddur Edot HaMizrach has it (\"The Midnight Rite\": "
    "LeShem Yichud, Tikkun Rachel, Tikkun Leah) in the Hebrew version \"Shaliehsaboo Edition\", licence CC0, "
    "so it is used under `tikkun_chatzot` (title: Edot HaMizrach rite). Its other Hebrew version there, "
    "Torat Emet 357, is CC-BY-NC and is not used for this book.",
    "- **MISSING: Me'ein Shalosh combined with fruit** (fruit together with mezonot and/or wine, e.g. "
    "\"…ועל העץ ועל פרי העץ\" with its combined ending). Siddur Sefard (Metsudah, Torat Emet) has a combined form "
    "only for mezonot + wine. Searched on 2026-12-10: Siddur Edot HaMizrach (Shaliehsaboo Edition, CC0) has no "
    "Me'ein Shalosh (\"Blessings on Enjoyments\", \"Post Meal Blessing\"); Sefaria's other hits (Weekday Siddur Chabad, "
    "Wikisource; Seder Birkat HaNehenin, Kehot) have no open licence. The app leaves out the fruit lines for these "
    "choices and shows a note pointing to a printed siddur.",
    "- **Birkat HaMazon, blessing for one who forgot on a Shabbat that is Rosh Chodesh**: Metsudah does not print it; "
    "it is taken from Siddur Sefard's Torat Emet 357 version of the same section (Sefaria segments 97-98, raw paragraphs 80-81), fetched as "
    "\"Birchat HaMazon, Birchat HaMazon (Torat Emet)\".",
    "- **MISSING: Birkat HaMazon, blessing for one who forgot on Chol HaMoed** (and on Shabbat Chol HaMoed). Not in "
    "Metsudah or Torat Emet; searched on 2026-12-10, no CC0/CC-BY/Public Domain source on Sefaria (only Kehot, "
    "unlicensed). The app shows a note pointing to a printed siddur.",
    "- **MISSING: סליחות לצום גדליה, לאלול ולעשרת ימי תשובה – לא בשלב זה.** The app has the Selichot of Asara "
    "B'Tevet, Taanit Esther and 17 Tammuz only; on those other days no Selichot card is shown.",
]


def main() -> None:
    rows = ["# Text coverage", "", "| Section | Hebrew | Source | Paragraphs | License |", "|---|---|---|---|---|"]
    for section in sections_in_order():
        p = raw_path(section)
        if not p.exists():
            rows.append(f"| {section} | – | **MISSING** | 0 | – |")
            continue
        r = json.loads(p.read_text(encoding="utf-8"))
        rows.append(f"| {section} | {r['title_he']} | {r['version']} | {len(r['paragraphs'])} | {r['license']} |")
    rows += NOTES
    (CONTENT / "coverage.md").write_text("\n".join(rows) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
