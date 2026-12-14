"""Builds the app's built-in city list from GeoNames (CC BY 4.0).

Kept: every place in Israel (IL, PS) with at least 1000 people, and any place in the world with at least 100000.
Output: app/src/main/assets/cities.json, ordered by population (largest first).
"""
import csv
import datetime
import io
import json
import re
import sys
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
URL = "https://download.geonames.org/export/dump/cities1000.zip"
ALT_URL = "https://download.geonames.org/export/dump/alternateNamesV2.zip"
RAW = ROOT / "content" / "cities" / "raw"
OUT = ROOT / "app" / "src" / "main" / "assets" / "cities.json"
SOURCE = ROOT / "content" / "cities" / "SOURCE.md"
ISRAEL = {"IL", "PS"}
# Sections of a city, historical, abandoned and destroyed places are not places to pray in.
SKIP_CODES = {"PPLX", "PPLH", "PPLQ", "PPLW"}
HEBREW = re.compile("[א-ת]")
MARKS = re.compile("[֑-ׇ]")


def _plain(name: str) -> str:
    return MARKS.sub("", name).strip()


def hebrew_names(alt_rows) -> dict[str, str]:
    """Best Hebrew name per GeoNames id: preferred, then short, then plain, then colloquial, then historic."""
    best: dict[str, tuple[int, str]] = {}
    for r in alt_rows:
        if len(r) < 8 or r[2] != "he" or not HEBREW.search(r[3]):
            continue
        preferred, short, colloquial, historic = (x == "1" for x in r[4:8])
        rank = 4 if historic else 3 if colloquial else 0 if preferred else 1 if short else 2
        if r[1] not in best or rank < best[r[1]][0]:
            best[r[1]] = (rank, _plain(r[3]))
    return {gid: name for gid, (_, name) in best.items()}


def _int(s: str) -> int | None:
    try:
        return int(float(s))
    except ValueError:
        return None


def select(rows, hebrew: dict[str, str] | None = None) -> list[dict]:
    out = []
    for r in rows:
        name, alt, lat, lon, cc, pop, elev, dem, tz = r[1], r[3], r[4], r[5], r[8], int(r[14] or 0), r[15], r[16], r[17]
        if r[7] in SKIP_CODES or not ((cc in ISRAEL and pop >= 1000) or pop >= 100_000):
            continue
        el = _int(elev)
        if el is None:
            el = _int(dem)
        if el is None or el < -1000:
            el = 0
        c = {"en": name, "lat": round(float(lat), 4), "lon": round(float(lon), 4), "el": el, "tz": "Asia/Jerusalem" if cc in ISRAEL else tz, "il": cc in ISRAEL, "_pop": pop}
        he = (hebrew or {}).get(r[0]) or next((_plain(a) for a in alt.split(",") if HEBREW.search(a) and not MARKS.search(a)), None)
        if he:
            c["he"] = he
        out.append(c)
    out.sort(key=lambda c: -c["_pop"])
    for c in out:
        del c["_pop"]
    return out


def main() -> None:
    RAW.mkdir(parents=True, exist_ok=True)
    z = RAW / "cities1000.zip"
    if not z.exists():
        urllib.request.urlretrieve(URL, z)
    with zipfile.ZipFile(z) as f:
        text = f.read("cities1000.txt").decode("utf-8")
    rows = list(csv.reader(io.StringIO(text), delimiter="\t", quoting=csv.QUOTE_NONE))
    wanted = {r[0] for r in rows}
    a = RAW / "alternateNamesV2.zip"
    if not a.exists():
        urllib.request.urlretrieve(ALT_URL, a)
    with zipfile.ZipFile(a) as f, f.open("alternateNamesV2.txt") as fh:
        alt_rows = (line.split("\t") for line in io.TextIOWrapper(fh, encoding="utf-8") if "\the\t" in line)
        hebrew = {k: v for k, v in hebrew_names(r for r in alt_rows if r[1] in wanted).items()}
    cities = select(rows, hebrew)
    OUT.write_text(json.dumps(cities, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    SOURCE.write_text(
        "# City list\n\n"
        f"- Source: GeoNames `cities1000` ({URL}), licence CC BY 4.0 – https://www.geonames.org/\n"
        f"- Downloaded: {datetime.date.fromtimestamp(z.stat().st_mtime).isoformat()}\n"
        "- Kept: Israel (IL, PS) with population ≥ 1000; anywhere with population ≥ 100000. Skipped: city sections and historical, abandoned or destroyed places (PPLX, PPLH, PPLQ, PPLW).\n"
        "- Time zone: Asia/Jerusalem for every IL/PS place (GeoNames gives some Asia/Hebron or Asia/Gaza, which change clocks on other dates).\n"
        "- Elevation: `elevation`, else `dem` (SRTM), else 0. Hebrew name: GeoNames `alternateNamesV2` (language he: preferred, then short, then plain; historic last), niqqud removed.\n"
        f"- Entries: {len(cities)}\n", encoding="utf-8")
    print(f"wrote {len(cities)} cities to {OUT}", file=sys.stderr)


if __name__ == "__main__":
    main()
