# ============================================================
# FILE: src/vocab_enricher.py
# MỤC ĐÍCH: Chuẩn hóa nhãn nhận diện từ YOLO, phân loại chủ đề
#           và làm giàu thông tin từ vựng (IPA, loại từ,
#           nghĩa tiếng Việt, câu ví dụ) với từ điển nội bộ
#           + fallback API miễn phí có cache cục bộ.
# ============================================================

import json
import threading
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data"
TOPICS_FILE = DATA_DIR / "topics.json"
VOCAB_DICT_FILE = DATA_DIR / "vocab_dict.json"
VOCAB_CACHE_FILE = DATA_DIR / "vocab_cache.json"

_cache_lock = threading.Lock()
_topics_cfg = None
_vocab_dict = None
_vocab_cache = None


def _load_json(path, default):
    if path.exists():
        try:
            with open(path, "r", encoding="utf-8") as f:
                return json.load(f)
        except Exception:
            return default
    return default


def _ensure_loaded():
    global _topics_cfg, _vocab_dict, _vocab_cache
    if _topics_cfg is None:
        _topics_cfg = _load_json(TOPICS_FILE, {"topics": [], "general_topic": {}, "aliases": {}})
    if _vocab_dict is None:
        _vocab_dict = _load_json(VOCAB_DICT_FILE, {})
    if _vocab_cache is None:
        _vocab_cache = _load_json(VOCAB_CACHE_FILE, {})


def get_topics_config():
    """Trả về cấu hình 4 chủ đề chính + chủ đề chung cho API và YOLO-World."""
    _ensure_loaded()
    return {
        "topics": _topics_cfg.get("topics", []),
        "general_topic": _topics_cfg.get("general_topic", {
            "id": "general",
            "label": "Đời sống & Khác",
            "icon": "🌍",
            "color_bgr": [120, 120, 120],
        }),
    }


def get_topic_meta(topic_id):
    """Lấy label, icon, color_bgr theo mã chủ đề."""
    _ensure_loaded()
    for t in _topics_cfg.get("topics", []):
        if t.get("id") == topic_id:
            return t
    return _topics_cfg.get("general_topic", {
        "id": "general",
        "label": "Đời sống & Khác",
        "icon": "🌍",
        "color_bgr": [120, 120, 120],
    })


def get_world_classes(topic="all", custom_words=None):
    """Tạo danh sách class tiếng Anh cho YOLO-World theo chủ đề và từ khóa tùy chọn."""
    _ensure_loaded()
    classes = []
    seen = set()

    def _add(word):
        w = str(word).strip().lower()
        if w and w not in seen:
            seen.add(w)
            classes.append(w)

    if custom_words:
        if isinstance(custom_words, str):
            raw_list = [x.strip() for x in custom_words.split(",") if x.strip()]
        else:
            raw_list = list(custom_words)
        for w in raw_list:
            _add(w)

    if topic and topic != "all":
        for t in _topics_cfg.get("topics", []):
            if t.get("id") == topic:
                for w in t.get("words", []):
                    _add(w)
                break
    elif not classes or topic == "all":
        for t in _topics_cfg.get("topics", []):
            for w in t.get("words", []):
                _add(w)

    return classes[:120]


def normalize_label(raw_label):
    """Chuẩn hóa tên nhãn YOLO về từ tiếng Anh chuẩn."""
    _ensure_loaded()
    w = str(raw_label).strip().lower().replace("_", " ")
    aliases = _topics_cfg.get("aliases", {})
    return aliases.get(w, w)


def classify_topic(word, selected_topic=None):
    """Xác định chủ đề học tập phù hợp nhất cho từ vựng."""
    _ensure_loaded()
    w = word.strip().lower()

    if selected_topic and selected_topic != "all":
        for t in _topics_cfg.get("topics", []):
            if t.get("id") == selected_topic and w in [x.lower() for x in t.get("words", [])]:
                return selected_topic

    entry = _vocab_dict.get(w)
    if entry and entry.get("topic"):
        return entry["topic"]

    for t in _topics_cfg.get("topics", []):
        if w in [x.lower() for x in t.get("words", [])]:
            return t.get("id")

    if selected_topic and selected_topic not in (None, "", "all"):
        return selected_topic
    return "general"


def _fetch_dictionary_api(word):
    """Tra cứu IPA, loại từ và ví dụ từ DictionaryAPI."""
    url = f"https://api.dictionaryapi.dev/api/v2/entries/en/{urllib.parse.quote(word)}"
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    try:
        with urllib.request.urlopen(req, timeout=4) as resp:
            if resp.status != 200:
                return "", "noun", ""
            data = json.loads(resp.read().decode("utf-8"))
            if not isinstance(data, list) or not data:
                return "", "noun", ""
            entry = data[0]
            ipa = entry.get("phonetic") or ""
            if not ipa:
                for ph in entry.get("phonetics", []):
                    if ph.get("text"):
                        ipa = ph["text"]
                        break
            pos = "noun"
            example = ""
            for m in entry.get("meanings", []):
                if not pos and m.get("partOfSpeech"):
                    pos = m["partOfSpeech"]
                for d in m.get("definitions", []):
                    if not example and d.get("example"):
                        example = d["example"]
                        break
                if example:
                    break
            if entry.get("meanings") and entry["meanings"][0].get("partOfSpeech"):
                pos = entry["meanings"][0]["partOfSpeech"]
            return ipa, pos, example
    except Exception:
        return "", "noun", ""


def _translate_en_to_vi(text):
    """Dịch ngắn EN -> VI qua MyMemory API miễn phí."""
    q = str(text).strip()
    if not q:
        return ""
    url = f"https://api.mymemory.translated.net/get?q={urllib.parse.quote(q)}&langpair=en|vi"
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    try:
        with urllib.request.urlopen(req, timeout=4) as resp:
            if resp.status != 200:
                return ""
            data = json.loads(resp.read().decode("utf-8"))
            translated = data.get("responseData", {}).get("translatedText", "").strip()
            if translated and translated.upper() != "QUERY LENGTH LIMIT EXCEEDED":
                return translated
    except Exception:
        pass
    return ""


def _save_cache():
    try:
        DATA_DIR.mkdir(parents=True, exist_ok=True)
        with open(VOCAB_CACHE_FILE, "w", encoding="utf-8") as f:
            json.dump(_vocab_cache, f, ensure_ascii=False, indent=2)
    except Exception:
        pass


def enrich_word(raw_label, selected_topic=None):
    """
    Trả về thẻ từ vựng hoàn chỉnh:
    word, ipa, part_of_speech, meaning_vi, example_en, example_vi,
    topic, topic_label, topic_icon, color_bgr, source.
    """
    _ensure_loaded()
    word = normalize_label(raw_label)

    # 1. Tra trong từ điển nội bộ
    if word in _vocab_dict:
        base = dict(_vocab_dict[word])
        topic_id = classify_topic(word, selected_topic)
        meta = get_topic_meta(topic_id)
        base.update({
            "word": word,
            "topic": topic_id,
            "topic_label": meta.get("label", "Đời sống & Khác"),
            "topic_icon": meta.get("icon", "🌍"),
            "color_bgr": meta.get("color_bgr", [120, 120, 120]),
            "source": "local",
        })
        return base

    # 2. Tra trong cache
    with _cache_lock:
        if word in _vocab_cache:
            base = dict(_vocab_cache[word])
            topic_id = classify_topic(word, selected_topic)
            meta = get_topic_meta(topic_id)
            base.update({
                "word": word,
                "topic": topic_id,
                "topic_label": meta.get("label", "Đời sống & Khác"),
                "topic_icon": meta.get("icon", "🌍"),
                "color_bgr": meta.get("color_bgr", [120, 120, 120]),
                "source": "cache",
            })
            return base

    # 3. Fallback API miễn phí cho từ mới / từ tùy chọn
    ipa, pos, example_en = _fetch_dictionary_api(word)
    meaning_vi = _translate_en_to_vi(word) or word
    topic_id = classify_topic(word, selected_topic)
    meta = get_topic_meta(topic_id)

    if not example_en:
        article = "an" if word[:1].lower() in ("a", "e", "i", "o", "u") else "a"
        example_en = f"I can see {article} {word} in this picture."
        example_vi = f"Tôi có thể nhìn thấy {meaning_vi} trong bức ảnh này."
    else:
        example_vi = _translate_en_to_vi(example_en) or f"Ví dụ sử dụng từ '{word}'."

    entry = {
        "word": word,
        "ipa": ipa or "N/A",
        "part_of_speech": pos or "noun",
        "meaning_vi": meaning_vi,
        "example_en": example_en,
        "example_vi": example_vi,
        "topic": topic_id,
    }

    with _cache_lock:
        _vocab_cache[word] = entry
        _save_cache()

    result = dict(entry)
    result.update({
        "topic_label": meta.get("label", "Đời sống & Khác"),
        "topic_icon": meta.get("icon", "🌍"),
        "color_bgr": meta.get("color_bgr", [120, 120, 120]),
        "source": "api_fallback",
    })
    return result
