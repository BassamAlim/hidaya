# Remembrances data (Dorar)

The remembrance tables in `HidayaDB.db` are generated from الدرر السنية's
مختصر الأذكار والأدعية (https://dorar.net/azkar/mukhtasar), used with Dorar's permission:
credit Dorar, link every dhikr to its page (`source_url`), never alter texts or gradings,
and regenerate when Dorar publishes corrections. Do not commit Dorar's pages to the repo.

1. Collect the pages: a JSON object `{page_id: {crumbs, title, html}}`, where `html` is the
   page's `.adhkar-content` innerHTML (fetched from a dorar.net tab, about one page a second).
2. `python3 -I parse_dorar.py dorar.json items.json`
3. `python3 -I build.py items.json dorar.json new_data.json`, then read `new_data_review.txt`
   (which page goes to which list is the `REMS` table in `build.py`; ids < 64 keep their
   old meaning so favorites carry over)
4. `python3 -I write_db.py app/src/main/assets/databases/HidayaDB.db new_data.json`, then bump
   `Globals.DB_VERSION` and `PRAGMA user_version` together.
