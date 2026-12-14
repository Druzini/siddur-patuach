import cities


def row(name="Town", gid="1", fcode="PPL", alt="", cc="IL", pop=1200, elev="", dem="100", tz="Asia/Jerusalem", lat="32.0", lon="34.8"):
    # GeoNames dump columns: id, name, asciiname, alternatenames, lat, lon, fclass, fcode, cc, cc2,
    # admin1-4, population, elevation, dem, timezone, modified
    return [gid, name, name, alt, lat, lon, "P", fcode, cc, "", "", "", "", "", str(pop), elev, dem, tz, "2026-01-01"]


def test_keeps_israel_small_towns_and_big_world_cities():
    out = cities.select([row("Small", cc="IL", pop=1200), row("Paris-ish", cc="FR", pop=50000, tz="Europe/Paris"),
                         row("Big", cc="US", pop=900000, tz="America/New_York"), row("Tiny", cc="IL", pop=500)])
    assert [c["en"] for c in out] == ["Big", "Small"]


def test_hebrew_name_taken_from_alternate_names_without_niqqud():
    out = cities.select([row("Paris", alt="Paris,Παρίσι,פָּרִיז,פריז", cc="FR", pop=2_000_000), row("Nowhere", alt="Nada", pop=5000)])
    assert out[0]["he"] == "פריז"
    assert "he" not in out[1]


def alt(gid, name, lang="he", preferred="", short="", colloquial="", historic=""):
    # alternateNamesV2 columns: id, geonameid, lang, name, isPreferred, isShort, isColloquial, isHistoric, from, to
    return ["9", gid, lang, name, preferred, short, colloquial, historic, "", ""]


def test_preferred_hebrew_name_wins():
    names = cities.hebrew_names([alt("7", "אֵילִיָּה קַפִּיטוֹלִינָה", historic="1"), alt("7", "יבוס"), alt("7", "ירושלים", preferred="1"),
                                 alt("7", "Jerusalem", lang="en", preferred="1"), alt("8", "תל אביב-יפו"), alt("8", "תל אביב", short="1")])
    assert names == {"7": "ירושלים", "8": "תל אביב"}
    out = cities.select([row("Jerusalem", gid="7", alt="אֵילִיָּה קַפִּיטוֹלִינָה,ירושלים")], {"7": "ירושלים"})
    assert out[0]["he"] == "ירושלים"


def test_historic_and_colloquial_only_used_last():
    assert cities.hebrew_names([alt("5", "עתיק", historic="1"), alt("5", "מדובר", colloquial="1"), alt("5", "רגיל")]) == {"5": "רגיל"}


def test_elevation_uses_dem_when_elevation_empty():
    assert cities.select([row(elev="", dem="754")])[0]["el"] == 754
    assert cities.select([row(elev="800", dem="754")])[0]["el"] == 800
    assert cities.select([row(elev="", dem="-9999")])[0]["el"] == 0


def test_israel_flag_for_IL_and_PS():
    out = cities.select([row("A", cc="IL"), row("B", cc="PS"), row("C", cc="US", pop=200000, tz="America/Chicago")])
    assert {c["en"]: c["il"] for c in out} == {"A": True, "B": True, "C": False}


def test_skips_neighbourhoods_and_abandoned_places():
    out = cities.select([row("West Jerusalem", fcode="PPLX"), row("Old", fcode="PPLH"), row("Gone", fcode="PPLQ"),
                         row("Ruin", fcode="PPLW"), row("Capital", fcode="PPLC"), row("Town", fcode="PPLA2")])
    assert [c["en"] for c in out] == ["Capital", "Town"]


def test_israel_places_use_jerusalem_zone():
    # GeoNames puts some Israeli towns in Asia/Hebron or Asia/Gaza, which change clocks on other dates.
    out = cities.select([row("Givat Zeev", cc="PS", tz="Asia/Hebron"), row("Oranit", cc="PS", tz="Asia/Gaza"),
                         row("Big", cc="US", pop=900000, tz="America/New_York")])
    assert [c["tz"] for c in out] == ["America/New_York", "Asia/Jerusalem", "Asia/Jerusalem"]
