"""Turn a raw Sefaria section (list of HTML paragraphs) into typed segments."""
import html
import re

_TAG = re.compile(r"<[^>]+>")
_WHOLE = r"^\s*<{tag}>(?P<inner>.*)</{tag}>\s*$"


def _plain(fragment: str) -> str:
    fragment = re.sub(r"<br\s*/?>", "\n", fragment)
    text = html.unescape(_TAG.sub("", fragment))
    return re.sub(r"[ \t]+", " ", text).strip()


_NIQQUD = re.compile("[\u05B0-\u05BC\u05C1\u05C2\u05C7]")


def _kind(paragraph: str) -> str:
    # Words that are said carry niqqud; editors' instructions and titles do not. Torat Emet sets quiet
    # prayers in <small> and some prayers in <b>, so the tags alone cannot tell text from instruction.
    if _NIQQUD.search(_plain(paragraph)):
        return "text"
    m = re.match(_WHOLE.format(tag="b"), paragraph, re.S)
    if m and "<b>" not in m.group("inner"):
        return "heading"
    return "instruction"


def segments(raw: dict, section: str) -> list[dict]:
    out = []
    for n, p in enumerate(raw["paragraphs"], start=1):
        out.append({
            "id": f"{section}:{n}",
            "kind": _kind(p),
            "text": _plain(p),
            "source": raw["version"],
        })
    return out
