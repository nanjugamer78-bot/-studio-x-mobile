from flask import Flask, request, jsonify
from flask_cors import CORS
from yt_dlp import YoutubeDL
from pathlib import Path
from urllib.parse import urlparse, urlencode
from urllib.request import Request, urlopen

import tempfile, re, json, sqlite3, hashlib, os
from concurrent.futures import ThreadPoolExecutor, as_completed

app = Flask(__name__)
CORS(app)
CACHE = Path(__file__).with_name("transcript_cache.sqlite3")
YOUTUBE_HOSTS = {"youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "music.youtube.com"}
INVIDIOUS_INSTANCES = ["https://inv.nadeko.net", "https://invidious.nerdvpn.de", "https://yt.chocolatemoo53.com", "https://invidious.tiekoetter.com", "https://invidious.f5.si"]

def invidious_video(vid):
    errors = []
    def fetch(base):
        req = Request(f"{base}/api/v1/videos/{vid}", headers={"User-Agent": "Mozilla/5.0 StudioX/1.0"})
        with urlopen(req, timeout=7) as response:
            data = json.loads(response.read().decode("utf-8"))
        if not isinstance(data.get("captions"), list):
            raise RuntimeError("no captions field")
        return data, base

    # Query mirrors concurrently so one slow or dead instance cannot stall the app.
    with ThreadPoolExecutor(max_workers=len(INVIDIOUS_INSTANCES)) as pool:
        futures = {pool.submit(fetch, base): base for base in INVIDIOUS_INSTANCES}
        for future in as_completed(futures, timeout=9):
            base = futures[future]
            try:
                return future.result()
            except Exception as exc:
                errors.append(f"{base}: {exc}")
    raise RuntimeError("Public caption mirrors unavailable. " + " | ".join(errors[-3:]))

def invidious_caption(vid, lang, track_type):
    data, base = invidious_video(vid)
    tracks = data.get("captions") or []
    def is_auto(track):
        label = (track.get("label") or "").lower()
        return "auto-generated" in label or "automatic" in label
    matching = [t for t in tracks if t.get("languageCode") == lang]
    if track_type == "auto":
        matching = [t for t in matching if is_auto(t)]
    elif track_type == "creator":
        matching = [t for t in matching if not is_auto(t)]
    if not matching:
        raise RuntimeError(f"No {track_type} caption track found for {lang} on the mirror.")
    label = matching[0].get("label", "")
    req = Request(f"{base}/api/v1/captions/{vid}?{urlencode({'label': label})}", headers={"User-Agent": "StudioX/1.0"})
    with urlopen(req, timeout=20) as response:
        return response.read().decode("utf-8", errors="replace"), label

def video_id(url):
    p = urlparse(url)
    if p.hostname not in YOUTUBE_HOSTS:
        raise ValueError("Only YouTube video URLs are supported.")
    if p.hostname == "youtu.be":
        vid = p.path.strip("/").split("/")[0]
    else:
        from urllib.parse import parse_qs
        if "/shorts/" in p.path or "/embed/" in p.path:
            vid = p.path.split("/shorts/")[-1].split("/embed/")[-1].split("/")[0]
        else:
            vid = parse_qs(p.query).get("v", [""])[0]
    if not re.fullmatch(r"[A-Za-z0-9_-]{11}", vid or ""):
        raise ValueError("Could not identify a valid YouTube video ID.")
    return vid

def ydl_info(url):
    opts = {"quiet": True, "no_warnings": True, "skip_download": True, "noplaylist": True, "extractor_args": {"youtube": {"player_client": ["android", "ios", "web"]}}}
    with YoutubeDL(opts) as ydl:
        return ydl.extract_info(url, download=False)

def db():
    c = sqlite3.connect(CACHE)
    c.execute("CREATE TABLE IF NOT EXISTS transcripts (cache_key TEXT PRIMARY KEY, payload TEXT NOT NULL)")
    return c

def read_vtt(path):
    raw = path.read_text(encoding="utf-8", errors="replace")
    raw = re.sub(r"^WEBVTT[^\n]*\n", "", raw)
    raw = re.sub(r"\nNOTE[^\n]*(?:\n(?!\n).*)*", "", raw)
    out = []
    for block in re.split(r"\n\s*\n", raw):
        lines = [x.strip() for x in block.splitlines() if x.strip()]
        timing = next((x for x in lines if "-->" in x), None)
        if not timing:
            continue
        stamp = timing.split("-->")[0].strip().split()[0]
        parts = lines[lines.index(timing)+1:]
        text = re.sub(r"<[^>]+>", "", " ".join(parts))
        text = re.sub(r"&amp;", "&", text)
        text = re.sub(r"&lt;", "<", text)
        text = re.sub(r"&gt;", ">", text)
        text = re.sub(r"\s+", " ", text).strip()
        if not text:
            continue
        try:
            h, m, sec = stamp.split(":")
            start = int(h)*3600 + int(m)*60 + float(sec)
        except ValueError:
            try:
                m, sec = stamp.split(":")
                start = int(m)*60 + float(sec)
            except ValueError:
                continue
        out.append({"start": start, "text": text})
    return out

@app.get("/health")
def health():
    return jsonify({"ok": True, "engine": "yt-dlp with public caption-mirror fallback", "video_download": False})

@app.get("/languages")
def languages():
    try:
        url = request.args.get("url", "")
        video_id(url)
        info = ydl_info(url)
        manual = [{"code": k, "name": (v[0].get("name") if v else k), "type": "creator"} for k,v in (info.get("subtitles") or {}).items()]
        automatic = [{"code": k, "name": (v[0].get("name") if v else k), "type": "auto-generated"} for k,v in (info.get("automatic_captions") or {}).items()]
        return jsonify({"video_id": info.get("id"), "title": info.get("title"), "manual": manual, "automatic": automatic, "languages": manual + automatic})
    except Exception as primary_error:
        try:
            vid = video_id(request.args.get("url", ""))
            info, mirror = invidious_video(vid)
            tracks = info.get("captions") or []
            manual = [{"code": t.get("languageCode"), "name": t.get("label", t.get("languageCode")), "type": "creator"} for t in tracks if t.get("languageCode") and "auto-generated" not in (t.get("label") or "").lower()]
            automatic = [{"code": t.get("languageCode"), "name": t.get("label", t.get("languageCode")), "type": "auto-generated"} for t in tracks if t.get("languageCode") and "auto-generated" in (t.get("label") or "").lower()]
            return jsonify({"video_id": vid, "title": info.get("title"), "manual": manual, "automatic": automatic, "languages": manual + automatic, "provider": "Invidious public mirror"})
        except Exception as fallback_error:
            return jsonify({"error": f"YouTube extractor failed: {primary_error}; caption mirror failed: {fallback_error}"}), 502

@app.get("/transcript")
def transcript():
    try:
        url = request.args.get("url", "")
        vid = video_id(url)
        lang = request.args.get("lang", "")
        track_type = request.args.get("type", "best")
        if not lang:
            raise ValueError("Choose a language from /languages first.")
        key = hashlib.sha256(f"{vid}|{lang}|{track_type}".encode()).hexdigest()
        with db() as c:
            row = c.execute("SELECT payload FROM transcripts WHERE cache_key=?", (key,)).fetchone()
            if row:
                return jsonify(json.loads(row[0]) | {"cached": True})
        with tempfile.TemporaryDirectory() as td:
            opts = {
                "quiet": True, "no_warnings": True, "skip_download": True, "noplaylist": True,
                "extractor_args": {"youtube": {"player_client": ["android", "ios", "web"]}},
                "outtmpl": str(Path(td) / "%(id)s.%(ext)s"),
                "subtitleslangs": [lang], "subtitlesformat": "vtt/best",
                "writesubtitles": track_type in ("best", "creator"),
                "writeautomaticsub": track_type in ("best", "auto")
            }
            with YoutubeDL(opts) as ydl:
                info = ydl.extract_info(url, download=True)
            files = list(Path(td).glob("*.vtt")) + list(Path(td).glob("*.srv*")) + list(Path(td).glob("*.ttml"))
            if not files:
                raise RuntimeError("YouTube did not provide a downloadable caption track for this language.")
            segments = read_vtt(files[0])
            if not segments:
                raise RuntimeError("The caption track was retrieved but contained no readable cues.")
            payload = {"video_id": vid, "language": lang, "track_type": track_type, "segments": segments, "cached": False}
            with db() as c:
                c.execute("INSERT OR REPLACE INTO transcripts VALUES (?,?)", (key, json.dumps(payload, ensure_ascii=False)))
            return jsonify(payload)
    except Exception as primary_error:
        try:
            url = request.args.get("url", "")
            vid = video_id(url)
            lang = request.args.get("lang", "")
            track_type = request.args.get("type", "best")
            key = hashlib.sha256(f"{vid}|{lang}|{track_type}".encode()).hexdigest()
            with db() as c:
                row = c.execute("SELECT payload FROM transcripts WHERE cache_key=?", (key,)).fetchone()
                if row:
                    return jsonify(json.loads(row[0]) | {"cached": True})
            vtt, label = invidious_caption(vid, lang, track_type)
            with tempfile.TemporaryDirectory() as td:
                vtt_path = Path(td) / "mirror.vtt"
                vtt_path.write_text(vtt, encoding="utf-8")
                segments = read_vtt(vtt_path)
            if not segments:
                raise RuntimeError("Caption mirror returned no readable caption cues.")
            payload = {"video_id": vid, "language": lang, "track_type": track_type, "track_label": label, "segments": segments, "cached": False, "provider": "Invidious public mirror"}
            with db() as c:
                c.execute("INSERT OR REPLACE INTO transcripts VALUES (?,?)", (key, json.dumps(payload, ensure_ascii=False)))
            return jsonify(payload)
        except Exception as fallback_error:
            return jsonify({"error": f"YouTube extractor failed: {primary_error}; caption mirror failed: {fallback_error}"}), 502

if __name__ == "__main__":
    print("Studio X local transcript engine: http://127.0.0.1:8765")
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", "8765")), debug=False)
