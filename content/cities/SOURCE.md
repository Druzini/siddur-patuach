# City list

- Source: GeoNames `cities1000` (https://download.geonames.org/export/dump/cities1000.zip), licence CC BY 4.0 – https://www.geonames.org/
- Downloaded: 2026-12-10
- Kept: Israel (IL, PS) with population ≥ 1000; anywhere with population ≥ 100000. Skipped: city sections and historical, abandoned or destroyed places (PPLX, PPLH, PPLQ, PPLW).
- Time zone: Asia/Jerusalem for every IL/PS place (GeoNames gives some Asia/Hebron or Asia/Gaza, which change clocks on other dates).
- Elevation: `elevation`, else `dem` (SRTM), else 0. Hebrew name: GeoNames `alternateNamesV2` (language he: preferred, then short, then plain; historic last), niqqud removed.
- Entries: 6641
