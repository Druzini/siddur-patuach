from pathlib import Path

import coverage

SELICHOT_MISSING = "סליחות לצום גדליה, לאלול ולעשרת ימי תשובה – לא בשלב זה"
COVERAGE_MD = Path(__file__).resolve().parents[2] / "coverage.md"


def test_selichot_not_in_this_stage_is_listed_as_missing():
    lines = [n for n in coverage.NOTES if SELICHOT_MISSING in n]
    assert len(lines) == 1
    assert "MISSING" in lines[0]


def test_coverage_md_is_written_from_the_notes():
    assert SELICHOT_MISSING in COVERAGE_MD.read_text(encoding="utf-8")
