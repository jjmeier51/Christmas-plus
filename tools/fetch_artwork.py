#!/usr/bin/env python3
"""
Finds artwork for catalog titles and caches it in catalog/artwork.json.

For each title it reads the official preview image ("og:image") that the streaming
service publishes on the title's own page. Netflix and Paramount+ don't serve one to
simple clients, so titles only on those services keep the app's generated card art
(YouTube titles use YouTube thumbnails automatically).

  python3 tools/fetch_artwork.py            # fetch art for titles that don't have any yet
  python3 tools/fetch_artwork.py --refresh  # re-fetch everything

Then run tools/build_catalog.py, which copies the images into catalog.json.
"""
import html
import json
import re
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "catalog" / "sources"
CACHE = ROOT / "catalog" / "artwork.json"
UA = "ChristmasPlus-artwork/1.0 (personal TV app catalog)"

# Services whose pages expose og:image, best artwork first.
PREFERENCE = ["appletv", "disney", "max", "hulu", "prime", "peacock", "tubi", "hallmark", "roku"]
OG = re.compile(r'<meta[^>]+property="og:image"[^>]+content="([^"]+)"|<meta[^>]+content="([^"]+)"[^>]+property="og:image"', re.I)


def page_url(service: str, url: str) -> str:
    if service == "peacock":
        # The public "watch-online" page carries the artwork; the app link doesn't.
        return url.replace("/watch/asset/movies/", "/watch-online/movies/")
    return url


def og_image(url: str):
    try:
        req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept-Language": "en-US"})
        with urllib.request.urlopen(req, timeout=25) as r:
            text = r.read(3_000_000).decode("utf-8", "replace")
    except Exception:
        return None
    m = OG.search(text)
    if not m:
        return None
    img = html.unescape(m.group(1) or m.group(2))
    if "transparent" in img or not img.startswith("https://"):
        return None
    return img


def key_for(entry) -> str:
    from build_catalog import key_of  # same keys as the catalog builder
    return key_of(entry)


def main() -> int:
    sys.path.insert(0, str(Path(__file__).parent))
    refresh = "--refresh" in sys.argv
    cache = json.loads(CACHE.read_text()) if CACHE.exists() else {}

    todo = {}
    for path in sorted(SOURCES.glob("*.json")):
        for e in json.loads(path.read_text()):
            k = key_for(e)
            if (k in cache and not refresh) or any(s["service"] == "youtube" for s in e.get("sources", [])):
                continue
            todo.setdefault(k, []).extend(e.get("sources", []))

    def work(item):
        k, sources = item
        for svc in PREFERENCE:
            for s in sources:
                if s["service"] == svc:
                    img = og_image(page_url(svc, s["url"]))
                    if img:
                        return k, img
        return k, None

    found = 0
    with ThreadPoolExecutor(max_workers=6) as pool:
        for k, img in pool.map(work, todo.items()):
            if img:
                cache[k] = img
                found += 1
    CACHE.write_text(json.dumps(dict(sorted(cache.items())), indent=1) + "\n")
    print(f"Checked {len(todo)} titles, found artwork for {found}. Cache has {len(cache)} entries.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
