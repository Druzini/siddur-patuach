import json
from pathlib import Path

import pytest
import yaml

import build
from fetch import paragraphs_hash


def make_content(tmp: Path, paragraphs=None, conditions=None, prayers=None, sha=None, catalog=None) -> Path:
    paragraphs = paragraphs or [f"<b>כותרת</b>"] + [f"פסקה {i}" for i in range(2, 13)]
    (tmp / "raw").mkdir()
    (tmp / "conditions").mkdir()
    (tmp / "customs").mkdir()
    (tmp / "catalog.yaml").write_text(yaml.safe_dump(
        catalog or {"shacharit": {"title": "שחרית", "group": "daily"}}, allow_unicode=True))
    (tmp / "facts.json").write_text(json.dumps(["shacharit", "rosh_chodesh", "morid_hatal", "mashiv_haruach", "show_notes"]))
    (tmp / "prayers.yaml").write_text(yaml.safe_dump(prayers or {"shacharit": [{"section": "Weekday Shacharit, Amidah"}]}))
    (tmp / "conditions" / "sefard.yaml").write_text(yaml.safe_dump(conditions or {}, allow_unicode=True))
    (tmp / "customs" / "sefard_default.json").write_text("{}")
    raw = {"ref": "Siddur Sefard, Weekday Shacharit, Amidah", "section": "Weekday Shacharit, Amidah",
           "title_he": "עמידה", "version": "V", "license": "CC-BY", "url": "u", "fetched": "2026-12-09",
           "sha256": sha or paragraphs_hash(paragraphs), "paragraphs": paragraphs}
    (tmp / "raw" / "Weekday_Shacharit__Amidah.json").write_text(json.dumps(raw, ensure_ascii=False))
    return tmp


def test_unknown_fact_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [{"refs": "2", "when": "rosh_chodsh"}]})
    with pytest.raises(build.BuildError, match="rosh_chodsh"):
        build.build(c)


def test_stale_ref_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [{"refs": "200", "when": "rosh_chodesh"}]})
    with pytest.raises(build.BuildError, match="200"):
        build.build(c)


def test_hash_mismatch_fails(tmp_path):
    c = make_content(tmp_path, sha="0" * 64)
    with pytest.raises(build.BuildError, match="sha256"):
        build.build(c)


def test_bad_syntax_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [{"refs": "2", "when": "rosh_chodesh and"}]})
    with pytest.raises(build.BuildError):
        build.build(c)


def test_group_alternatives_preserved(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"group": "gevurot_season", "alternatives": [
            {"refs": "9-10", "when": "morid_hatal"},
            {"refs": "11-12", "when": "mashiv_haruach"}]}]})
    items = build.build(c)["prayers"]["shacharit"]
    groups = [i for i in items if i["type"] == "group"]
    assert len(groups) == 1
    alts = groups[0]["alternatives"]
    assert [a["when"] for a in alts] == ["morid_hatal", "mashiv_haruach"]
    assert [s["id"] for s in alts[0]["segments"]] == ["Weekday Shacharit, Amidah:9", "Weekday Shacharit, Amidah:10"]
    plain_ids = [i["id"] for i in items if i["type"] == "segment"]
    assert "Weekday Shacharit, Amidah:9" not in plain_ids
    # the group sits where its first segment was
    ids = [i.get("id") for i in items]
    assert ids.index("gevurot_season") == ids.index("Weekday Shacharit, Amidah:8") + 1


def test_section_markers(tmp_path):
    c = make_content(tmp_path)
    items = build.build(c)["prayers"]["shacharit"]
    assert items[0] == {"type": "section", "title": "עמידה"}
    assert items[1]["id"] == "Weekday Shacharit, Amidah:1"


def test_section_when_is_combined(tmp_path):
    c = make_content(tmp_path, prayers={"shacharit": [{"section": "Weekday Shacharit, Amidah", "when": "rosh_chodesh"}]},
                     conditions={"Weekday Shacharit, Amidah": [{"refs": "2", "when": "show_notes"}]})
    items = build.build(c)["prayers"]["shacharit"]
    assert items[0]["when"] == "rosh_chodesh"
    assert items[1]["when"] == "rosh_chodesh"
    assert items[2]["when"] == "(rosh_chodesh) and (show_notes)"


def test_sources_listed(tmp_path):
    c = make_content(tmp_path)
    assert build.build(c)["sources"] == [{"title": "V", "license": "CC-BY", "url": "https://www.sefaria.org/Siddur_Sefard"}]


def test_dynamic_inserted_after_ref(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"dynamic": "sick_name", "after": "5", "when": "rosh_chodesh"}]})
    items = build.build(c)["prayers"]["shacharit"]
    ids = [i.get("id") for i in items]
    assert ids.index("sick_name") == ids.index("Weekday Shacharit, Amidah:5") + 1
    assert items[ids.index("sick_name")] == {"type": "dynamic", "id": "sick_name", "when": "rosh_chodesh"}


def test_dynamic_template_text(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"dynamic": "sick_name", "after": "5", "when": "rosh_chodesh", "template_ref": "4"}]})
    items = build.build(c)["prayers"]["shacharit"]
    dyn = next(i for i in items if i.get("id") == "sick_name")
    assert dyn["text"] == "פסקה 4"


def test_omer_day_dynamic_holds_the_range_as_texts(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [{"dynamic": "omer_day", "refs": "5-8"}]})
    items = build.build(c)["prayers"]["shacharit"]
    ids = [i.get("id") for i in items]
    assert not any(i in ids for i in (f"Weekday Shacharit, Amidah:{n}" for n in (5, 6, 7, 8)))
    at = ids.index("omer_day")
    assert ids[at - 1] == "Weekday Shacharit, Amidah:4" and ids[at + 1] == "Weekday Shacharit, Amidah:9"
    dyn = items[at]
    assert dyn["type"] == "dynamic" and "when" not in dyn
    assert [t["id"] for t in dyn["texts"]] == [f"Weekday Shacharit, Amidah:{n}" for n in (5, 6, 7, 8)]
    assert dyn["texts"][0]["text"] == "פסקה 5"


def test_omer_day_keeps_section_condition(tmp_path):
    c = make_content(tmp_path, prayers={"shacharit": [{"section": "Weekday Shacharit, Amidah", "when": "rosh_chodesh"}]},
                     conditions={"Weekday Shacharit, Amidah": [{"dynamic": "omer_day", "refs": "5-8"}]})
    dyn = next(i for i in build.build(c)["prayers"]["shacharit"] if i.get("id") == "omer_day")
    assert dyn["when"] == "rosh_chodesh"


def test_dynamic_needs_after_or_refs(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [{"dynamic": "sick_name", "when": "rosh_chodesh"}]})
    with pytest.raises(build.BuildError, match="after"):
        build.build(c)


def test_section_subset_and_title(tmp_path):
    c = make_content(tmp_path, prayers={"shacharit": [
        {"section": "Weekday Shacharit, Amidah", "refs": "10-12", "title": "החזרת ספר תורה"},
        {"section": "Weekday Shacharit, Amidah", "refs": "1-9"}]})
    items = build.build(c)["prayers"]["shacharit"]
    assert items[0] == {"type": "section", "title": "החזרת ספר תורה"}
    assert [i["id"] for i in items[1:4]] == [f"Weekday Shacharit, Amidah:{n}" for n in (10, 11, 12)]
    assert items[4] == {"type": "section", "title": "עמידה"}
    assert items[5]["id"] == "Weekday Shacharit, Amidah:1"
    assert len(items) == 1 + 3 + 1 + 9


def test_lock_mismatch_fails(tmp_path):
    c = make_content(tmp_path)
    (c / "locks.json").write_text(json.dumps({"Weekday Shacharit, Amidah": {"sha256": "1" * 64, "count": 12}}))
    with pytest.raises(build.BuildError, match="locked"):
        build.build(c)


def test_missing_lock_fails(tmp_path):
    c = make_content(tmp_path)
    (c / "locks.json").write_text("{}")
    with pytest.raises(build.BuildError, match="no lock"):
        build.build(c)


def test_excerpt_takes_paragraph_tail_after_another_paragraph(tmp_path):
    # Source has dagesh before segol in "הַזֶּה"; the rule is typed with segol before dagesh.
    paragraphs = ["<b>כותרת</b>", "פסקה ב", "<small>בשמיני עצרת:</small> שְׁמִינִי הַזֶּ\u05bc\u05b6ה, נַעֲשֶׂה כָּאָמוּר:"]
    c = make_content(tmp_path, paragraphs=paragraphs,
                     prayers={"shacharit": [{"section": "Weekday Shacharit, Amidah", "refs": "1-2"}]},
                     conditions={"Weekday Shacharit, Amidah": [
                         {"excerpt": "3", "from": "הַזֶ\u05bc\u05b6ה".replace("\u05b6\u05bc\u05b6", "\u05b6\u05bc"), "after": "2", "when": "rosh_chodesh"}]})
    items = build.build(c)["prayers"]["shacharit"]
    ex = items[-1]
    assert ex["id"] == "Weekday Shacharit, Amidah:3b"
    assert ex["text"].startswith("הַז") and ex["text"].endswith("נַעֲשֶׂה כָּאָמוּר:")
    assert ex["kind"] == "text" and ex["when"] == "rosh_chodesh"


def test_excerpt_word_missing_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"excerpt": "3", "from": "אין", "after": "2", "when": "rosh_chodesh"}]})
    with pytest.raises(build.BuildError, match="אין"):
        build.build(c)


def test_catalog_ids_match_prayers(tmp_path):
    c = make_content(tmp_path, catalog={"other": {"title": "x", "group": "daily"}})
    with pytest.raises(build.BuildError, match="shacharit.*other|other.*shacharit"):
        build.build(c)


def test_catalog_entry_without_prayer_fails(tmp_path):
    c = make_content(tmp_path, catalog={"shacharit": {"title": "שחרית", "group": "daily"},
                                        "extra": {"title": "x", "group": "daily"}})
    with pytest.raises(build.BuildError, match="extra"):
        build.build(c)


def test_prayer_without_catalog_entry_fails(tmp_path):
    c = make_content(tmp_path, prayers={"shacharit": [{"section": "Weekday Shacharit, Amidah"}],
                                        "mincha": [{"section": "Weekday Shacharit, Amidah"}]})
    with pytest.raises(build.BuildError, match="mincha"):
        build.build(c)


def test_catalog_unknown_group_fails(tmp_path):
    c = make_content(tmp_path, catalog={"shacharit": {"title": "שחרית", "group": "nope"}})
    with pytest.raises(build.BuildError, match="nope"):
        build.build(c)


def test_choice_fact_must_exist(tmp_path):
    c = make_content(tmp_path, catalog={"shacharit": {"title": "שחרית", "group": "daily",
                                                      "choices": [{"fact": "zimun", "label": "זימון"}]}})
    with pytest.raises(build.BuildError, match="zimun"):
        build.build(c)


def test_catalog_in_output_in_order(tmp_path):
    c = make_content(
        tmp_path,
        prayers={"mincha": [{"section": "Weekday Shacharit, Amidah"}],
                 "shacharit": [{"section": "Weekday Shacharit, Amidah"}]},
        catalog={"mincha": {"title": "מנחה", "group": "daily"},
                 "shacharit": {"title": "שחרית", "group": "daily",
                               "choices": [{"fact": "rosh_chodesh", "label": "ראש חודש"}]}})
    assert build.build(c)["catalog"] == [
        {"id": "mincha", "title": "מנחה", "group": "daily", "choices": []},
        {"id": "shacharit", "title": "שחרית", "group": "daily",
         "choices": [{"fact": "rosh_chodesh", "label": "ראש חודש"}]}]


def test_section_name_with_space_before_comma():
    import fetch
    assert fetch.raw_path("Motzaei Shabbat , Havdala").name == "Motzaei_Shabbat___Havdala.json"
    index = {"schema": {"nodes": [{"titles": [{"lang": "en", "text": "Motzaei Shabbat ", "primary": True}],
                                   "nodes": [{"titles": [{"lang": "en", "text": "Havdala", "primary": True},
                                                         {"lang": "he", "text": " הבדלה", "primary": True}]}]}]}}
    assert fetch.hebrew_titles_from_index(index) == {"Motzaei Shabbat , Havdala": "הבדלה"}


def test_top_level_section_has_hebrew_title():
    import fetch
    index = {"schema": {"nodes": [{"titles": [{"lang": "en", "text": "Mealtime Blessings", "primary": True},
                                              {"lang": "he", "text": "ברכות הסעודה", "primary": True}]}]}}
    assert fetch.hebrew_titles_from_index(index) == {"Mealtime Blessings": "ברכות הסעודה"}


def test_section_from_another_book_has_its_own_source_url(tmp_path):
    c = make_content(tmp_path)
    path = c / "raw" / "Weekday_Shacharit__Amidah.json"
    raw = json.loads(path.read_text(encoding="utf-8"))
    raw["book"] = "Siddur Edot HaMizrach"
    path.write_text(json.dumps(raw, ensure_ascii=False), encoding="utf-8")
    assert build.build(c)["sources"] == [
        {"title": "V", "license": "CC-BY", "url": "https://www.sefaria.org/Siddur_Edot_HaMizrach"}]


def test_entry_may_name_its_book_and_versions():
    import fetch
    assert fetch.entry_book({"section": "x"}) == "Siddur Sefard"
    assert fetch.entry_versions({"section": "x"}) == fetch.VERSIONS
    other = {"section": "x", "book": "Siddur Edot HaMizrach", "versions": ["Shaliehsaboo Edition"]}
    assert fetch.entry_book(other) == "Siddur Edot HaMizrach"
    assert fetch.entry_versions(other) == ["Shaliehsaboo Edition"]


def test_group_alternative_drop_removes_words_ignoring_niqqud(tmp_path):
    # Inline forms such as "(בעשרה אֱלֹהֵינוּ)" or "אִשְׁתִּי/בַּעֲלִי": an alternative shows the paragraph with words removed.
    paragraphs = ["<b>כותרת</b>", "נְבָרֵךְ (<small>בעשרה</small> אֱלֺהֵֽינוּ) שֶׁאָכַֽלְנוּ:", "בָּרוּךְ (בעשרה אֱלֺהֵֽינוּ) שֶׁאָכַֽלְנוּ:",
                  "וְאֶת־אִשְׁתִּי/בַּעֲלִי וְאֶת־זַרְעִי"]
    c = make_content(tmp_path, paragraphs=paragraphs, conditions={"Weekday Shacharit, Amidah": [
        {"group": "elokeinu", "alternatives": [
            {"refs": "2-3", "when": "rosh_chodesh", "drop": {"2-3": ["(בעשרה ", ")"]}},
            {"refs": "2-3", "when": "not rosh_chodesh", "drop": {"2-3": ["(בעשרה אלהינו) "]}}]},
        {"group": "spouse", "alternatives": [
            {"refs": "4", "when": "show_notes", "drop": {"4": ["אשתי/"]}},
            {"refs": "4", "when": "not show_notes", "drop": {"4": ["/בעלי"]}}]}]})
    items = build.build(c)["prayers"]["shacharit"]
    g = {i["id"]: i for i in items if i["type"] == "group"}
    asara, plain = g["elokeinu"]["alternatives"]
    assert [s["text"] for s in asara["segments"]] == ["נְבָרֵךְ אֱלֺהֵֽינוּ שֶׁאָכַֽלְנוּ:", "בָּרוּךְ אֱלֺהֵֽינוּ שֶׁאָכַֽלְנוּ:"]
    assert [s["text"] for s in plain["segments"]] == ["נְבָרֵךְ שֶׁאָכַֽלְנוּ:", "בָּרוּךְ שֶׁאָכַֽלְנוּ:"]
    assert [s["id"] for s in plain["segments"]] == ["Weekday Shacharit, Amidah:2", "Weekday Shacharit, Amidah:3"]
    woman, man = g["spouse"]["alternatives"]
    assert woman["segments"][0]["text"] == "וְאֶת־בַּעֲלִי וְאֶת־זַרְעִי"
    assert man["segments"][0]["text"] == "וְאֶת־אִשְׁתִּי וְאֶת־זַרְעִי"


def test_drop_words_missing_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"group": "g", "alternatives": [{"refs": "2-3", "when": "rosh_chodesh", "drop": {"2-3": ["אין"]}}]}]})
    with pytest.raises(build.BuildError, match="אין"):
        build.build(c)


def test_drop_outside_the_alternative_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"group": "g", "alternatives": [{"refs": "2", "when": "rosh_chodesh", "drop": {"3": ["פסקה"]}}]}]})
    with pytest.raises(build.BuildError, match="3"):
        build.build(c)


def test_drop_on_a_plain_rule_fails(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"refs": "2", "when": "rosh_chodesh", "drop": {"2": ["פסקה"]}}]})
    with pytest.raises(build.BuildError, match="drop"):
        build.build(c)


def test_note_is_a_heading_after_a_paragraph(tmp_path):
    c = make_content(tmp_path, conditions={"Weekday Shacharit, Amidah": [
        {"note": "הערה למשתמש", "after": "3", "when": "rosh_chodesh"}]})
    items = build.build(c)["prayers"]["shacharit"]
    ids = [i.get("id") for i in items]
    note = items[ids.index("Weekday Shacharit, Amidah:3") + 1]
    assert note == {"type": "segment", "id": "Weekday Shacharit, Amidah:note3", "kind": "heading",
                    "text": "הערה למשתמש", "source": "app", "when": "rosh_chodesh"}


def test_entry_may_take_another_version_of_a_section_under_its_own_name():
    import fetch
    assert fetch.entry_name({"section": "A, B"}) == "A, B"
    other = {"section": "A, B", "versions": ["Torat Emet 357"], "as": "A, B (Torat Emet)"}
    assert fetch.entry_name(other) == "A, B (Torat Emet)"
    assert fetch.raw_path("A, B (Torat Emet)").name == "A__B_Torat_Emet.json"


def test_named_entry_has_its_own_raw_file_lock_conditions_and_ids(tmp_path):
    c = make_content(tmp_path, prayers={"shacharit": [
        {"section": "Weekday Shacharit, Amidah", "refs": "1-2"},
        {"section": "Weekday Shacharit, Amidah", "versions": ["Torat Emet 357"], "as": "Weekday Shacharit, Amidah (TE)",
         "refs": "2-3", "when": "show_notes"}]},
        conditions={"Weekday Shacharit, Amidah": [{"refs": "2", "when": "morid_hatal"}],
                    "Weekday Shacharit, Amidah (TE)": [{"refs": "3", "when": "rosh_chodesh"}]})
    te = ["<b>כותרת</b>", "שנייה", "שלישית"]
    raw = {"ref": "Siddur Sefard, Weekday Shacharit, Amidah", "section": "Weekday Shacharit, Amidah", "title_he": "עמידה",
           "version": "Torat Emet 357", "license": "CC-BY-NC", "url": "u", "fetched": "2026-12-10",
           "sha256": paragraphs_hash(te), "paragraphs": te}
    (c / "raw" / "Weekday_Shacharit__Amidah_TE.json").write_text(json.dumps(raw, ensure_ascii=False))
    build.relock(c)
    assert set(json.loads((c / "locks.json").read_text())) == {"Weekday Shacharit, Amidah", "Weekday Shacharit, Amidah (TE)"}
    out = build.build(c)
    items = out["prayers"]["shacharit"]
    te_items = [i for i in items if i.get("id", "").startswith("Weekday Shacharit, Amidah (TE):")]
    assert [(i["id"], i["text"], i.get("when")) for i in te_items] == [
        ("Weekday Shacharit, Amidah (TE):2", "שנייה", "show_notes"),
        ("Weekday Shacharit, Amidah (TE):3", "שלישית", "(show_notes) and (rosh_chodesh)")]
    assert {"title": "Torat Emet 357", "license": "CC-BY-NC", "url": "https://www.sefaria.org/Siddur_Sefard"} in out["sources"]
