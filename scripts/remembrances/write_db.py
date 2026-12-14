"""Replace the remembrance tables in HidayaDB.db with new_data.json (Dorar). Adds source_url."""
import json, sqlite3, sys

DB, DATA = sys.argv[1:3]
data = json.load(open(DATA))
con = sqlite3.connect(DB)
cols = [r[1] for r in con.execute("PRAGMA table_info(remembrance_passages)")]
if "source_url" not in cols:
    con.execute('ALTER TABLE remembrance_passages ADD COLUMN "source_url" TEXT')
con.execute("DELETE FROM remembrance_passages")
con.execute("DELETE FROM remembrances")
con.executemany("INSERT INTO remembrances (id, category_id, name_ar, name_en) VALUES (?,?,?,?)",
                [(r["id"], r["category_id"], r["name_ar"], r["name_en"]) for r in data["remembrances"]])
con.executemany(
    "INSERT INTO remembrance_passages (id, remembrance_id, title_ar, text_ar, repetition_ar, repetition_en,"
    " virtue_ar, reference_ar, source_url) VALUES (?,?,?,?,?,?,?,?,?)",
    [(p["id"], p["remembrance_id"], p["title_ar"], p["text_ar"], str(p["repetition"]), str(p["repetition"]),
      p["virtue_ar"], p["reference_ar"], p["source_url"]) for p in data["passages"]])
con.commit()
assert con.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
assert con.execute("PRAGMA foreign_key_check(remembrance_passages)").fetchall() + con.execute("PRAGMA foreign_key_check(remembrances)").fetchall() == []
print(con.execute("select count(*) from remembrances").fetchone(),
      con.execute("select count(*) from remembrance_passages").fetchone(),
      con.execute("pragma user_version").fetchone())
con.execute("VACUUM")
con.close()
