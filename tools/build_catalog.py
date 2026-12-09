#!/usr/bin/env python3
"""
Builds app/src/main/assets/catalog.json from the research files in catalog/sources/.

  python3 tools/build_catalog.py           # rebuild the catalog
  python3 tools/build_catalog.py --check   # only validate, don't write

Each file in catalog/sources/ is a JSON list of entries like:
  {"title": "Klaus", "year": 2019, "type": "movie", "genres": ["animated"],
   "rating": "PG", "runtimeMinutes": 98, "description": "...",
   "sources": [{"service": "netflix", "url": "https://www.netflix.com/title/80183187"}],
   "confidence": "high", "evidence": "where it was checked"}

The same film found on several services (e.g. Disney+ and Hulu) is merged into one
title with several sources. Titles listed in catalog/featured.txt get featured=true;
catalog/picks.txt sets pick=1, 2, 3... in the order listed (the "Your Picks" row).
The catalog version is a timestamp, so the app knows a downloaded copy is newer.
"""
import json
import re
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "catalog" / "sources"
FEATURED = ROOT / "catalog" / "featured.txt"
PICKS = ROOT / "catalog" / "picks.txt"
ARTWORK = ROOT / "catalog" / "artwork.json"
OUT = ROOT / "app" / "src" / "main" / "assets" / "catalog.json"

URL_RULES = {
    "netflix": r"^https://www\.netflix\.com/(title|watch)/\d+$",
    "prime": r"^https://(www\.amazon\.com/(dp|gp/video/detail)/[A-Z0-9]+|www\.primevideo\.com/detail/[^ ]+|app\.primevideo\.com/detail\?gti=[^ ]+)",
    "disney": r"^https://www\.disneyplus\.com/",
    "hulu": r"^https://www\.hulu\.com/(movie|series|watch)/",
    "max": r"^https://play\.(max|hbomax)\.com/",
    "peacock": r"^https://www\.peacocktv\.com/watch/asset/",
    "paramount": r"^https://www\.paramountplus\.com/",
    "appletv": r"^https://tv\.apple\.com/",
    "youtube": r"^https://www\.youtube\.com/watch\?v=[A-Za-z0-9_-]{11}$",
    "tubi": r"^https://tubitv\.com/(movies|series)/\d+",
    "pluto": r"^https://pluto\.tv/",
    "hallmark": r"^https://www\.hallmarkplus\.com/details/",
    "roku": r"^https://therokuchannel\.roku\.com/",
    "plex": r"^https://(watch|app)\.plex\.tv/",
}
TYPES = {"movie", "series", "special", "short", "music", "ambience", "channel", "episode"}
GENRES = {"classic", "animated", "family", "comedy", "romance", "drama", "musical", "kids", "music", "ambience"}

# Prefixes that differ between services for the same film.
PREFIXES = ["dr seuss ", "tim burtons ", "disneys "]


def norm(title: str) -> str:
    t = title.lower().replace("&", "and")
    t = re.sub(r"\(.*?\)", "", t)
    t = re.sub(r"[^a-z0-9 ]+", "", t)
    t = re.sub(r"\s+", " ", t).strip()
    for p in PREFIXES:
        if t.startswith(p):
            t = t[len(p):]
    return t


def key_of(e) -> str:
    if e.get("type") == "episode":
        return f"{norm(e.get('show', ''))}|s{e.get('season')}e{e.get('episode')}"
    return f"{norm(e['title'])}|{e.get('year')}"


def slug(title: str, year) -> str:
    s = re.sub(r"[^a-z0-9]+", "-", title.lower()).strip("-")
    return f"{s}-{year}" if year else s


def main() -> int:
    check_only = "--check" in sys.argv
    errors = []
    merged = {}   # key -> title dict
    order = []

    for path in sorted(SOURCES.glob("*.json")):
        for i, e in enumerate(json.loads(path.read_text())):
            where = f"{path.name}[{i}] {e.get('title')!r}"
            if e.get("type") not in TYPES:
                errors.append(f"{where}: unknown type {e.get('type')!r}")
            for g in e.get("genres", []):
                if g not in GENRES:
                    errors.append(f"{where}: unknown genre {g!r}")
            for s in e.get("sources", []):
                rule = URL_RULES.get(s.get("service"))
                if rule is None:
                    errors.append(f"{where}: unknown service {s.get('service')!r}")
                elif not re.match(rule, s.get("url", "")):
                    errors.append(f"{where}: URL doesn't look like a {s['service']} link: {s.get('url')}")

            if not e.get("sources"):
                continue  # not streaming anywhere right now; kept in the source file for later
            key = key_of(e)
            if key in merged:
                m = merged[key]
                known = {s["url"] for s in m["sources"]}
                m["sources"] += [s for s in e["sources"] if s["url"] not in known]
                m["genres"] = list(dict.fromkeys(m["genres"] + e.get("genres", [])))[:4]
                for f in ("rating", "runtimeMinutes"):
                    if m.get(f) is None and e.get(f) is not None:
                        m[f] = e[f]
            else:
                ident = slug(e["title"], e.get("year"))
                if e.get("type") == "episode":
                    ident = slug(f"{e.get('show')} s{e.get('season')}e{e.get('episode')}", None)
                merged[key] = {
                    "id": ident,
                    "title": e["title"],
                    "year": e.get("year"),
                    "type": e["type"],
                    "genres": e.get("genres", []),
                    "rating": e.get("rating"),
                    "runtimeMinutes": e.get("runtimeMinutes"),
                    "description": e.get("description", ""),
                    "sources": [
                        {k: v for k, v in (("service", s["service"]), ("url", s["url"]), ("note", s.get("note"))) if v}
                        for s in e.get("sources", [])
                    ],
                    "show": e.get("show"),
                    "season": e.get("season"),
                    "episode": e.get("episode"),
                    "network": e.get("network"),
                }
                order.append(key)

    titles = [merged[k] for k in order]
    # Keep the user's picks and episodes grouped by show in a stable order.
    titles.sort(key=lambda t: (t.get("show") or "", t.get("season") or 0, t.get("episode") or 0) if t["type"] == "episode" else ("",))
    ids = {}
    for t in titles:
        if t["id"] in ids:
            errors.append(f"duplicate id {t['id']}")
        ids[t["id"]] = t

    def id_list(path):
        return [l.strip() for l in path.read_text().splitlines() if l.strip() and not l.startswith("#")] if path.exists() else []

    for flag, path in (("featured", FEATURED), ("pick", PICKS)):
        for rank, fid in enumerate(id_list(path), start=1):
            if fid in ids:
                # featured is a flag; pick is the position in the user's own list
                ids[fid][flag] = True if flag == "featured" else rank
            else:
                errors.append(f"{path.name}: no title with id {fid!r}")

    art = json.loads(ARTWORK.read_text()) if ARTWORK.exists() else {}
    for k in order:
        img = art.get(f"{k[0]}|{k[1]}") if isinstance(k, tuple) else art.get(k)
        if img:
            merged[k]["image"] = img

    if errors:
        print("Problems found:\n  " + "\n  ".join(errors))
        return 1

    now = datetime.now(timezone.utc)
    catalog = {
        "version": int(now.strftime("%Y%m%d%H")),
        "updated": now.strftime("%Y-%m-%d"),
        "titles": [{k: v for k, v in t.items() if v not in (None, [], "")} for t in titles],
    }
    by_service = {}
    for t in titles:
        for s in {s["service"] for s in t["sources"]}:
            by_service[s] = by_service.get(s, 0) + 1
    print(f"{len(titles)} titles; by service: " + ", ".join(f"{k} {v}" for k, v in sorted(by_service.items())))
    if not check_only:
        OUT.write_text(json.dumps(catalog, indent=1, ensure_ascii=False) + "\n")
        print(f"Wrote {OUT.relative_to(ROOT)} (version {catalog['version']})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
