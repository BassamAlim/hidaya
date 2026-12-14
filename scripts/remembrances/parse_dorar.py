"""Parse Dorar mukhtasar pages (dorar.json) into a flat list of dhikr items -> items.json."""
import json, re, sys, unicodedata
from bs4 import BeautifulSoup, NavigableString, Tag

src, out = sys.argv[1], sys.argv[2]
pages = json.load(open(src))


def clean(s):
    s = unicodedata.normalize("NFC", s.replace("\xa0", " "))
    return re.sub(r"\s+", " ", s).strip()


def strip_tip_no(s):
    return re.sub(r"^\[\d+\]\s*", "", s)


items = []
for pid in sorted(pages, key=int):
    p = pages[pid]
    soup = BeautifulSoup("<div id=r>" + p["html"] + "</div>", "lxml")
    root = soup.find(id="r")
    titles = root.find_all("span", class_="title-2")
    for i, t in enumerate(titles):
        # everything after this title up to the next title (document order)
        virtue, refs = [], []
        node = t.next_element
        stop = titles[i + 1] if i + 1 < len(titles) else None
        skip = set()
        while node is not None and node is not stop:
            if isinstance(node, Tag) and "tip" in (node.get("class") or []):
                refs.append(strip_tip_no(clean(node.get_text(" "))))
                skip.update(id(d) for d in node.descendants)
            elif isinstance(node, NavigableString) and id(node) not in skip \
                    and not any(id(a) == id(t) for a in node.parents):
                virtue.append(str(node))
            node = node.next_element
        items.append({
            "page": int(pid),
            "crumbs": [clean(c) for c in p["crumbs"]],
            "n": i,
            "title": clean(" ".join(x for x in t.find_all(string=True)
                                    if not any("tip" in (a.get("class") or []) for a in x.parents))),
            "virtue": clean(" ".join(virtue)),
            "refs": refs,
        })

json.dump(items, open(out, "w"), ensure_ascii=False, indent=1)
print(len(items), "items from", len({i["page"] for i in items}), "pages")
