# סידור פתוח

סידור לאנדרואיד בנוסח ספרד: חינמי, בקוד פתוח, בלי אינטרנט, בלי פרסומות ובלי מעקב. כל תפילה מוצגת כמו שאומרים אותה היום.

A free, offline Android siddur (Nusach Sefard) that shows each prayer the way it is said today. The interface is in Hebrew.

## מבנה

- `content/` – הטקסטים מספריא, והכללים מתי אומרים כל קטע (`conditions/sefard.yaml`)
- `core/` – לוח, זמנים והרכבת התפילה (Kotlin, עם KosherJava)
- `app/` – האפליקציה (Jetpack Compose)

## בנייה

JDK 21 ו־Android SDK:

```bash
./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug
```

בנייה מחדש של הטקסטים אחרי שינוי בכללים:

```bash
python3 -m venv content/pipeline/.venv && content/pipeline/.venv/bin/pip install -r content/pipeline/requirements.txt
```

```bash
content/pipeline/.venv/bin/python content/pipeline/build.py
```

## מצאתם טעות בנוסח או במנהג?

פתחו issue וכתבו את התאריך העברי, שם התפילה, ההגדרות שלכם ומה צריך להופיע, עם מקור אם אפשר.

## רישיונות

הקוד ברישיון Apache 2.0. לטקסטים רישיונות משלהם, וחלקם לשימוש לא מסחרי בלבד: [NOTICE.md](NOTICE.md). מדיניות הפרטיות: [PRIVACY.md](PRIVACY.md).
