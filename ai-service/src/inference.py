# ============================================================
# FILE: src/inference.py
# MỤC ĐÍCH: Nhận diện đồ vật đa lớp bằng YOLOv8 OIV7 (601 classes),
#           YOLO-World (Open-Vocabulary) và YOLOv8 Custom
#           (tự huấn luyện trên HomeObjects-3K), quản lý VRAM 4GB,
#           làm giàu từ vựng và phân nhóm theo chủ đề.
# ============================================================

import base64
import gc
import json
import threading
import time
from pathlib import Path

import cv2
import numpy as np
import torch
from ultralytics import YOLO, YOLOWorld

from vocab_enricher import enrich_word, get_topic_meta, get_world_classes

BASE_DIR = Path(__file__).resolve().parent.parent
MODELS_DIR = BASE_DIR / "models"

OIV7_WEIGHTS = MODELS_DIR / "yolov8s-oiv7.pt"
WORLD_WEIGHTS = MODELS_DIR / "yolov8s-worldv2.pt"
CUSTOM_WEIGHTS = MODELS_DIR / "yolov8-custom.pt"
CUSTOM_METRICS_FILE = MODELS_DIR / "custom_metrics.json"

_model_lock = threading.Lock()
_active_key = None
_active_model = None
_world_classes_sig = None


def get_device():
    return 0 if torch.cuda.is_available() else "cpu"


def get_model_info():
    """Trả về thông tin thiết bị, các chế độ hỗ trợ và chỉ số model tự huấn luyện."""
    custom_metrics = None
    if CUSTOM_METRICS_FILE.exists():
        try:
            custom_metrics = json.loads(CUSTOM_METRICS_FILE.read_text(encoding="utf-8"))
        except Exception:
            custom_metrics = None

    custom_available = CUSTOM_WEIGHTS.exists()
    models_supported = ["oiv7", "world"] + (["custom"] if custom_available else [])
    return {
        "cuda": torch.cuda.is_available(),
        "device": torch.cuda.get_device_name(0) if torch.cuda.is_available() else "cpu",
        "models_supported": models_supported,
        "custom_available": custom_available,
        "custom_metrics": custom_metrics,
    }


def get_active_model(mode="oiv7", topic="all", custom_words=None):
    """
    Chỉ giữ 1 model active trên GPU tại một thời điểm để bảo vệ VRAM 4GB.
    """
    global _active_key, _active_model, _world_classes_sig

    raw_mode = str(mode or "oiv7").strip().lower()
    if raw_mode == "world":
        normalized_mode = "world"
    elif raw_mode == "custom":
        normalized_mode = "custom"
    else:
        normalized_mode = "oiv7"

    target_classes = get_world_classes(topic=topic, custom_words=custom_words) if normalized_mode == "world" else None
    classes_sig = tuple(target_classes) if target_classes is not None else None

    if _active_key != normalized_mode or _active_model is None:
        if normalized_mode == "custom" and not CUSTOM_WEIGHTS.exists():
            raise FileNotFoundError("Chưa có model tự huấn luyện yolov8-custom.pt.")

        if _active_model is not None:
            del _active_model
            _active_model = None
            _world_classes_sig = None
            gc.collect()
            if torch.cuda.is_available():
                torch.cuda.empty_cache()

        if normalized_mode == "world":
            weight_path = str(WORLD_WEIGHTS) if WORLD_WEIGHTS.exists() else "yolov8s-worldv2.pt"
            print(f"[MODEL] Loading YOLO-World: {weight_path}")
            _active_model = YOLOWorld(weight_path)
            _active_key = "world"
        elif normalized_mode == "custom":
            weight_path = str(CUSTOM_WEIGHTS)
            print(f"[MODEL] Loading YOLOv8-Custom: {weight_path}")
            _active_model = YOLO(weight_path)
            _active_key = "custom"
        else:
            weight_path = str(OIV7_WEIGHTS) if OIV7_WEIGHTS.exists() else "yolov8s-oiv7.pt"
            print(f"[MODEL] Loading YOLOv8-OIV7 (601 classes): {weight_path}")
            _active_model = YOLO(weight_path)
            _active_key = "oiv7"

    if normalized_mode == "world" and classes_sig and _world_classes_sig != classes_sig:
        _active_model.set_classes(list(classes_sig))
        _world_classes_sig = classes_sig

    if normalized_mode == "world":
        model_used = "yolov8s-worldv2.pt"
    elif normalized_mode == "custom":
        model_used = "yolov8-custom.pt"
    else:
        model_used = "yolov8s-oiv7.pt"
    return _active_model, model_used, normalized_mode


def decode_base64_image(base64_str):
    try:
        if not isinstance(base64_str, str) or not base64_str.strip():
            return None
        if base64_str.startswith("data:") and not base64_str.startswith("data:image/"):
            return None
        if "," in base64_str:
            base64_str = base64_str.split(",", 1)[1]
        img_bytes = base64.b64decode(base64_str, validate=False)
        if not img_bytes:
            return None
        img_array = np.frombuffer(img_bytes, np.uint8)
        return cv2.imdecode(img_array, cv2.IMREAD_COLOR)
    except Exception:
        return None


def encode_image_to_base64(img):
    _, buffer = cv2.imencode(".jpg", img, [cv2.IMWRITE_JPEG_QUALITY, 85])
    b64_string = base64.b64encode(buffer).decode("utf-8")
    return f"data:image/jpeg;base64,{b64_string}"


def draw_detections(img, detections):
    """Vẽ bounding box với màu sắc theo chủ đề học tập."""
    for det in detections:
        x1, y1, x2, y2 = det["bbox"]
        label = det["word"]
        confidence = det["confidence"]
        raw_color = det.get("color_bgr") or [52, 152, 219]
        color = (int(raw_color[0]), int(raw_color[1]), int(raw_color[2]))

        cv2.rectangle(img, (x1, y1), (x2, y2), color, 2)

        label_text = f"{label} {confidence:.0%}"
        (tw, th), _ = cv2.getTextSize(label_text, cv2.FONT_HERSHEY_SIMPLEX, 0.58, 2)
        top_y = max(0, y1 - th - 10)
        cv2.rectangle(img, (x1, top_y), (x1 + tw + 8, top_y + th + 10), color, -1)
        cv2.putText(
            img,
            label_text,
            (x1 + 4, top_y + th + 4),
            cv2.FONT_HERSHEY_SIMPLEX,
            0.58,
            (255, 255, 255),
            2,
        )
    return img


def predict(image_input, confidence_threshold=0.6, mode="oiv7", topic="all", custom_words=None, allow_file_path=False):
    """
    Nhận ảnh → chạy model (OIV7, YOLO-World hoặc Custom) → làm giàu từ vựng → phân nhóm chủ đề.
    """
    start_time = time.time()

    if isinstance(image_input, str):
        if allow_file_path and not image_input.startswith("data:") and len(image_input) <= 260 and Path(image_input).exists():
            img = cv2.imread(image_input)
        else:
            img = decode_base64_image(image_input)
    else:
        img = image_input

    if img is None:
        return {"error": "Định dạng ảnh không hợp lệ hoặc không thể đọc ảnh", "status_code": 400, "detections": []}

    device = get_device()
    selected_topic = (topic or "all").strip().lower()

    with _model_lock:
        model, model_used, active_mode = get_active_model(
            mode=mode, topic=selected_topic, custom_words=custom_words
        )
        results = model.predict(
            source=img,
            conf=confidence_threshold,
            iou=0.45,
            imgsz=640,
            device=device,
            verbose=False,
        )

    detections = []
    result = results[0]

    if result.boxes is not None:
        for box in result.boxes:
            x1, y1, x2, y2 = map(int, box.xyxy[0].tolist())
            cls_id = int(box.cls[0])
            raw_name = model.names[cls_id]
            conf = float(box.conf[0])

            vocab_info = enrich_word(raw_name, selected_topic=selected_topic)

            # Nếu người dùng lọc chủ đề cụ thể ở chế độ OIV7/Custom, chỉ giữ từ thuộc chủ đề đó
            if active_mode in ("oiv7", "custom") and selected_topic != "all" and vocab_info["topic"] != selected_topic:
                continue

            detections.append({
                "class_id": cls_id,
                "class_name": vocab_info["word"],
                "raw_label": raw_name,
                "word": vocab_info["word"],
                "confidence": conf,
                "bbox": [x1, y1, x2, y2],
                "topic": vocab_info["topic"],
                "topic_label": vocab_info["topic_label"],
                "topic_icon": vocab_info["topic_icon"],
                "color_bgr": vocab_info["color_bgr"],
                "ipa": vocab_info["ipa"],
                "part_of_speech": vocab_info["part_of_speech"],
                "meaning_vi": vocab_info["meaning_vi"],
                "example_en": vocab_info["example_en"],
                "example_vi": vocab_info["example_vi"],
                "source": vocab_info["source"],
            })

    detections.sort(key=lambda x: x["confidence"], reverse=True)

    # Khử trùng từ vựng (giữ độ tin cậy cao nhất)
    vocab_map = {}
    for det in detections:
        w = det["word"]
        if w not in vocab_map:
            vocab_map[w] = {
                "word": w,
                "confidence": det["confidence"],
                "topic": det["topic"],
                "topic_label": det["topic_label"],
                "topic_icon": det["topic_icon"],
                "ipa": det["ipa"],
                "part_of_speech": det["part_of_speech"],
                "meaning_vi": det["meaning_vi"],
                "example_en": det["example_en"],
                "example_vi": det["example_vi"],
                "source": det["source"],
                "count": 1,
            }
        else:
            vocab_map[w]["count"] += 1

    vocabulary = list(vocab_map.values())

    # Phân nhóm theo chủ đề học tập
    topic_groups = {}
    for item in vocabulary:
        tid = item["topic"]
        if tid not in topic_groups:
            meta = get_topic_meta(tid)
            topic_groups[tid] = {
                "topic": tid,
                "topic_label": meta.get("label", item["topic_label"]),
                "topic_icon": meta.get("icon", item["topic_icon"]),
                "items": [],
            }
        topic_groups[tid]["items"].append(item)

    grouped_by_topic = []
    for g in topic_groups.values():
        g["count"] = len(g["items"])
        grouped_by_topic.append(g)
    grouped_by_topic.sort(key=lambda x: x["count"], reverse=True)

    img_with_boxes = draw_detections(img.copy(), detections)
    result_image_b64 = encode_image_to_base64(img_with_boxes)
    inference_time_ms = (time.time() - start_time) * 1000

    return {
        "detections": detections,
        "vocabulary": vocabulary,
        "grouped_by_topic": grouped_by_topic,
        "result_image": result_image_b64,
        "inference_ms": round(inference_time_ms, 1),
        "total_objects": len(detections),
        "unique_words": len(vocabulary),
        "mode": active_mode,
        "topic": selected_topic,
        "model_used": model_used,
        "device": "cuda" if device == 0 else "cpu",
    }
