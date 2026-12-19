"""Build the new remembrance data from parsed Dorar items -> new_data.json (+ review.txt)."""
import json, re, sys, unicodedata
from bs4 import BeautifulSoup

ITEMS, PAGES, OUT = sys.argv[1:4]
items = json.load(open(ITEMS))
pages = json.load(open(PAGES))
URL = "https://dorar.net/azkar/mukhtasar/{}"
N = lambda s: unicodedata.normalize("NFC", s)

# remembrance id -> (category, name_ar, name_en, [dorar pages]); ids < 64 keep the old meaning
REMS = {
    0: (0, "أذكار الصباح", "Morning remembrance", [343]),
    1: (0, "أذكار المساء", "Evening remembrance", [343]),
    2: (0, "أذكار الاستيقاظ", "Wakeup athkar", [362]),
    3: (0, "أذكار النوم", "Before sleep athkar", [355]),
    56: (0, "ما يقال عند الانتباه من نوم الليل", "When waking up at night", [357]),
    71: (0, "ما يقرأ ويقال في الليل", "Night recitations", [345]),
    72: (0, "ما يقال في الرؤى والأحلام", "Dreams", [360]),
    4: (1, "أذكار بعد الصلاة", "After prayer athkar", [284]),
    5: (1, "أذكار الأذان", "Athan athkar", [249, 251]),
    6: (1, "أذكار الوضوء", "Ablution athkar", [227]),
    8: (1, "أدعية الاستفتاح", "Prayer start dua", [260]),
    57: (1, "أذكار الركوع", "Bowing athkar", [264]),
    58: (1, "أذكار الرفع من الركوع", "Standing from bowing athkar", [266]),
    59: (1, "أذكار السجود", "Prostration athkar", [268]),
    60: (1, "الجلسة بين السجدتين", "Sitting between prostrations", [270]),
    61: (1, "التشهد والصلاة على النبي ﷺ", "Tashahhud and salawat", [272, 274]),
    62: (1, "الدعاء بعد التشهد الأخير", "After last tashahhud duas", [276, 278, 280]),
    67: (1, "التكبير والتسليم في الصلاة", "Takbeer and tasleem in prayer", [256, 258, 282]),
    68: (1, "صيغ الأذان والإقامة", "Athan and iqama wording", [243, 245, 247]),
    10: (1, "أدعية القنوت", "Qunoot duas", [296]),
    53: (1, "ما يقال بعد الوتر", "After witr", []),  # filled from 296
    9: (1, "دعاء الاستخارة", "Istikhara dua", [298]),
    55: (1, "أدعية الاستسقاء", "Duas for rain", [294, 506]),
    63: (1, "الدعاء للميت في صلاة الجنازة", "Funeral prayer duas", [466, 468]),
    69: (1, "تكبيرات العيد", "Eid takbeer", [292]),
    13: (2, "أدعية من القرآن", "Duas from Quran", [214]),
    14: (3, "أذكار الطعام", "Food athkar", [365, 367, 369, 371, 373]),
    15: (3, "ما يقال للابس الثوب الجديد", "For someone wearing new clothes", [544]),
    16: (3, "أذكار الركوب", "Riding athkar", [422, 424, 426]),
    17: (3, "أذكار العطاس", "Sneezing athkar", [395, 397, 399]),
    18: (3, "ما يقال عند الإفطار", "Breaking fast", [300]),
    54: (3, "أذكار الذبح", "When slaughtering", [328, 330]),
    70: (3, "أذكار الحج والعمرة", "Hajj and umrah athkar", [305, 307, 313]),
    73: (3, "السلام ورده", "Greeting with salam", [378, 390]),
    20: (4, "ما يقال إذا هاجت الريح", "Wind dua", [500]),
    21: (4, "ما يقال عند سماع الرعد", "Thunder dua", [504]),
    22: (4, "أذكار المطر والسحاب", "Rain and clouds", [502, 508]),
    23: (4, "دعاء رؤية الهلال", "When seeing crescent moon", [514]),
    24: (4, "عند سماع أصوات الحيوانات", "When hearing animals", [540, 542]),
    74: (4, "أذكار النكاح", "Marriage athkar", [407, 409, 411, 413]),
    76: (4, "أذكار الموت والدفن والعزاء", "Death, burial and condolence", [459, 461, 463, 472, 476]),
    81: (4, "ما يقال عند الكسوف", "Eclipse", [510]),
    82: (4, "ما يقال عند دخول الليل", "Nightfall", [512]),
    26: (5, "أذكار المريض", "Patient's athkar", [449]),
    50: (5, "ما يقال عند زيارة المريض", "When visiting the sick", [451]),
    75: (5, "رقية المريض", "Ruqya for the sick", [453, 455]),
    33: (5, "أذكار المحتضر", "The dying person", [457]),
    27: (5, "ما يقال عند الغضب", "Anger", [485]),
    28: (5, "ما يقال عند الكرب والشدائد", "Distress", [493]),
    30: (5, "ما يقال عند المصيبة", "Calamity", [520]),
    31: (5, "إذا غلبه أمر", "When overcome by a matter", [497]),
    32: (5, "دفع الرياء والشرك", "Fear of showing off and shirk", [487]),
    77: (5, "دفع الوسوسة", "Whispers and doubts", [479]),
    78: (5, "التعجب ورؤية ما يعجبه أو يسوؤه", "Amazement and pleasing things", [481, 483]),
    79: (5, "إذا رأى ما يعجبه من نفسه أو ماله", "Admiring one's self or wealth", [489]),
    80: (5, "ما يقال عند الفزع", "Fright", [491]),
    34: (6, "أذكار المنزل", "Home athkar", [403]),
    35: (6, "أذكار المسجد", "Mosque athkar", [232, 234, 236, 238]),
    36: (6, "أذكار السفر", "Travel athkar", [429, 431, 433, 435, 441, 443, 445]),
    7: (6, "عند رؤية القرية أو البلدة", "When seeing a town", [437]),
    37: (6, "إذا نزل منزلا", "When arriving at a place", [439]),
    39: (6, "ما يقال في المجلس وكفارته", "Gathering and its expiation", [518]),
    41: (6, "أذكار الخلاء", "Toilet athkar", [348, 350]),
    42: (6, "زيارة القبور", "Visiting graves", [474]),
    43: (7, "صيغ الاستغفار", "Seeking forgiveness", [188]),
    44: (7, "صيغ التسبيح", "Tasbeeh", [165]),
    64: (7, "صيغ الذكر", "Forms of dhikr", [155, 172, 179, 195, 202]),
    46: (7, "أدعية نبوية", "Prophet's duas", [216]),
    45: (7, "أدعية كان النبي ﷺ يكثر منها", "Duas the Prophet ﷺ often made", [218]),
    65: (7, "التعوذات", "Seeking refuge", [220]),
    66: (7, "أدعية مأثورة عن الصحابة", "Duas narrated from the Companions", [222]),
    52: (7, "عند لقاء العدو", "When facing the enemy", [335]),
    83: (7, "أذكار متفرقة", "Miscellaneous", [524, 526, 528, 530, 532, 534, 536, 538,
                                                546, 548, 550, 552, 554, 556, 562]),
}

# Pages whose dhikr sits only inside the hadith (no title line): wording must occur verbatim there
MANUAL = {
    348: ["اللَّهُمَّ إنِّي أعوذُ بكَ مِنَ الخُبُثِ والخَبائِثِ"],
    350: ["غُفرانَكَ"],
    367: ["باسمِ اللهِ"],
}

SKIP_PREFIX = re.compile(r"^(فائد|الفائدة|المخالفة|تمهيد|هَل|هل |ورَدَت|ورد في|كما |الأوَّلُ|والثَّاني|"
                         r"الثَّاني|ودليل|حَديثُ|حديثُ|لا يَثبُتُ|لا يثبت|أوَّلًا|ثانيًا|ثالِثًا|رابعًا|خامسًا|سادسًا)")
LETTER = re.compile(r"^(أ|ب|ج|د|هـ|و|ز|ح)-\s*")
NUM = re.compile(r"^\d+\s*-\s*")
COUNTS = {"مَرَّتَينِ": 2, "ثَلاثَ": 3, "ثَلاثًا": 3, "أربَعَ": 4, "سَبعَ": 7, "سَبعًا": 7,
          "عَشرَ": 10, "عَشْرَ": 10, "مِئةَ": 100, "مائةَ": 100}
COUNT_PAREN = re.compile(r"\s*\((" + "|".join(COUNTS) + r")(?: مَرَّاتٍ| مرَّاتٍ| مَرَّةٍ)?\)")
TIME = re.compile(r"\s*\(يُقالُ في (الصَّباحِ|المَساءِ)\)")


def keep(x):
    t, p = NUM.sub("", x["title"]), x["page"]
    if not x["virtue"] or t.endswith(":") or SKIP_PREFIX.match(t):
        return False
    if LETTER.match(t) and p not in (284, 328):
        return False
    if p == 249 and not x["title"].startswith("1-"):
        return False
    if p == 296 and x["title"].startswith("4-"):
        return False
    if p == 292 and "أكبر" not in re.sub(r"[\u064B-\u0652]", "", t):
        return False
    return True


def heading(page):
    h = pages[str(page)]["crumbs"][-1]
    h = re.sub(r"\s*\[\d+\].*$", "", h)
    h = re.sub(r"^[^:]{1,25}:\s*(?=\S)", "", h) if not h.startswith("ما ") else h
    return LETTER.sub("", h).strip()


def refs_of(x, done):
    out = []
    for r in x["refs"]:
        if re.match(r"^تقدَّم تَخريجُه", r):
            key = x["virtue"].split(":")[0]
            prev = next((d for d in reversed(done) if d["virtue"].split(":")[0] == key
                         and any(s.startswith("أخرجه") for s in d["refs"])), None)
            if prev:
                out += [s for s in prev["refs"] if s.startswith("أخرجه")]
        else:
            out.append(r)
    return "\n\n".join(out) or None


def make(x, done):
    t = NUM.sub("", x["title"])
    if x["page"] in (284, 328):
        t = LETTER.sub("", t)
    times = {m.group(1) for m in TIME.finditer(t)}
    t = TIME.sub("", t)
    counts = [COUNTS[m.group(1)] for m in COUNT_PAREN.finditer(t)]
    rep = 1
    # one count per alternative, or a count closing the whole text (covers every phrase before it)
    if counts and len(set(counts)) == 1 and (len(counts) == t.count("أو:") + 1
                                             or re.search(COUNT_PAREN.pattern + r"$", t.rstrip(" ."))):
        rep = counts[0]
        t = COUNT_PAREN.sub("", t)
    return {"text": t.strip(" ."), "rep": rep, "times": times,
            "virtue": x["virtue"].rstrip(" ."), "reference": refs_of(x, done), "page": x["page"]}


by_page, done = {}, []
for x in items:
    if keep(x):
        by_page.setdefault(x["page"], []).append(make(x, done))
    done.append(x)

for page, texts in MANUAL.items():
    soup = BeautifulSoup(pages[str(page)]["html"], "lxml")
    for t in texts:
        hit = None
        for h in soup.select(".hadith"):
            tip = h.find_next("span", class_="tip")
            for tp in h.select(".tip"):
                tp.decompose()
            ht = N(re.sub(r"\s+", " ", h.get_text())).strip()
            if N(t) in ht:
                ref = re.sub(r"^\[\d+\]\s*", "", N(re.sub(r"\s+", " ", tip.get_text()))).strip() if tip else None
                hit = {"text": N(t), "rep": 1, "times": set(), "virtue": ht, "reference": ref, "page": page}
                break
        assert hit, (page, t)
        by_page.setdefault(page, []).append(hit)

# Quranic duas: numbered <span class="aaya"> with a following <span class="sora">
soup = BeautifulSoup(pages["214"]["html"], "lxml")
by_page[214] = []
for a in soup.select(".aaya"):
    sora = a.find_next("span", class_="sora")
    by_page[214].append({"text": N(re.sub(r"\s+", " ", a.get_text()).strip()), "rep": 1, "times": set(),
                         "virtue": None, "reference": N(sora.get_text().strip()) if sora else None, "page": 214})

# morning/evening split; Dorar gives the morning wording of 4 and 7, the hadith gives the evening one
EVENING_SWAP = [("أصبَحنا وأصبَحَ المُلكُ للهِ", "أمسَينا وأمسى المُلكُ للهِ"),
                ("هذا اليَومِ", "هذه اللَّيلةِ"), ("ما بَعدَه", "ما بَعدَها"),
                ("أصبَحتُ أُثني عليكَ", "أمسَيتُ أُثني عليكَ")]
morning, evening = [], []
for d in by_page.pop(343):
    t = d["text"]
    if "المَساءِ" in d["times"] or t.startswith("اللَّهُمَّ بكَ أمسَيْنا"):
        evening.append(d)
    elif "الصَّباحِ" in d["times"] or t.startswith("اللَّهُمَّ بكَ أصبَحنا") or t.startswith("أصبَحنا على"):
        morning.append(d)
    else:
        morning.append(d)
        if t.startswith(("أصبَحنا وأصبَحَ", "أصبَحتُ")):
            e = dict(d)
            for a, b in EVENING_SWAP:
                e["text"] = e["text"].replace(N(a), N(b))
            assert e["text"] != t
            evening.append(e)
        else:
            evening.append(d)

witr = [d for d in by_page.get(296, []) if d["text"].startswith(N("سُبحانَ المَلِكِ القُدُّوسِ"))]
by_page[296] = [d for d in by_page.get(296, []) if d not in witr]

rems, passages, pid = [], [], 0
for rid, (cat, name_ar, name_en, pgs) in sorted(REMS.items()):
    rems.append({"id": rid, "category_id": cat, "name_ar": name_ar, "name_en": name_en})
    if rid == 0: plist = [(343, morning)]
    elif rid == 1: plist = [(343, evening)]
    elif rid == 53: plist = [(296, witr)]
    else: plist = [(p, by_page.pop(p, [])) for p in pgs]
    multi = len(pgs) > 1
    n = 0
    for page, ds in plist:
        assert ds, (rid, page)
        for i, d in enumerate(ds):
            passages.append({
                "id": pid, "remembrance_id": rid,
                "title_ar": heading(page) if multi and i == 0 else None,
                "text_ar": d["text"], "repetition": d["rep"],
                "virtue_ar": d["virtue"], "reference_ar": d["reference"],
                "source_url": URL.format(page)})
            pid += 1; n += 1

leftover = {p: len(v) for p, v in by_page.items() if v}
json.dump({"remembrances": rems, "passages": passages}, open(OUT, "w"), ensure_ascii=False, indent=1)
with open(OUT.rsplit(".", 1)[0] + "_review.txt", "w") as f:
    for r in rems:
        f.write(f"\n## {r['id']} [{r['category_id']}] {r['name_ar']} / {r['name_en']}\n")
        for p in passages:
            if p["remembrance_id"] == r["id"]:
                f.write(("   ## " + p["title_ar"] + "\n" if p["title_ar"] else "")
                        + f"   - x{p['repetition']} {p['text_ar'][:110]}\n")
print(len(rems), "remembrances,", len(passages), "passages; unused pages:", leftover)
