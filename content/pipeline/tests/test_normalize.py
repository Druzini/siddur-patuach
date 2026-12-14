import json
from pathlib import Path

import normalize

RAW = json.loads((Path(__file__).parent / "fixtures" / "amidah_sample.json").read_text(encoding="utf-8"))


def segs():
    return normalize.segments(RAW, "Weekday Shacharit, Amidah")


def test_bold_only_paragraph_is_heading():
    s = segs()[1]
    assert s["kind"] == "heading"
    assert s["text"] == "אבות"


def test_small_paragraph_is_instruction():
    assert segs()[3]["kind"] == "instruction"
    assert segs()[3]["text"] == 'בעשי"ת:'


def test_mixed_bold_is_text():
    s = segs()[2]
    assert s["kind"] == "text"
    assert "<" not in s["text"]
    assert s["text"] == RAW["paragraphs"][2].replace("<b>", "").replace("</b>", "").strip()


def test_ids_are_one_based():
    assert segs()[0]["id"] == "Weekday Shacharit, Amidah:1"
    assert segs()[12]["id"] == "Weekday Shacharit, Amidah:13"


def test_source_recorded():
    assert segs()[0]["source"] == "The Metsudah siddur, 1981"


def test_vocalized_small_or_bold_is_prayer_text():
    raw = {"version": "Torat Emet 357", "paragraphs": [
        "<small><b>יְהִי</b> רָצוֹן מִלְּפָנֶיךָ</small>",
        "<b>אֲדֹנָי, שְׂפָתַי תִּפְתָּח</b>",
        "<small><small>קדיש שלם</small></small>",
        "<b>סדר ברכת התורה:</b>",
        "קריאה לחוה\"מ פסח",
    ]}
    kinds = [s["kind"] for s in normalize.segments(raw, "X")]
    assert kinds == ["text", "text", "instruction", "heading", "instruction"]
