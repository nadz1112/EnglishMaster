# ============================================================
# FILE: src/inference.py
# MỤC ĐÍCH: Nhận diện đồ vật trong ảnh bằng model đã train
#           Trả về kết quả dưới dạng JSON cho web frontend
# ============================================================

import cv2
import numpy as np
import base64
import json
import time
from pathlib import Path
from ultralytics import YOLO

# ---- LOAD MODEL MỘT LẦN KHI KHỞI ĐỘNG (tránh load lại mỗi request) ----
_model = None

def get_model(model_path="./ai-service/models/best.pt"):
    """
    Singleton pattern: chỉ load model một lần, tái sử dụng cho mọi request.
    Nếu chưa có best.pt (chưa train xong), dùng model mặc định của Ultralytics.
    """
    global _model
    if _model is None:
        if Path(model_path).exists():
            print(f"[MODEL] Đang load: {model_path}")
            _model = YOLO(model_path)
        else:
            # Fallback: dùng model pre-trained của Ultralytics
            print("[MODEL] Không tìm thấy best.pt, dùng yolov8n.pt mặc định")
            _model = YOLO("yolov8n.pt")
    return _model


def decode_base64_image(base64_str):
    """
    Chuyển ảnh từ chuỗi base64 (gửi từ browser) về numpy array (OpenCV).
    """
    # Xóa phần header "data:image/jpeg;base64," nếu có
    if "," in base64_str:
        base64_str = base64_str.split(",")[1]

    img_bytes = base64.b64decode(base64_str)
    img_array = np.frombuffer(img_bytes, np.uint8)
    img       = cv2.imdecode(img_array, cv2.IMREAD_COLOR)

    return img


def encode_image_to_base64(img):
    """
    Chuyển ảnh numpy array (đã vẽ bounding box) về base64 để gửi về browser.
    """
    _, buffer  = cv2.imencode(".jpg", img, [cv2.IMWRITE_JPEG_QUALITY, 85])
    b64_string = base64.b64encode(buffer).decode("utf-8")
    return f"data:image/jpeg;base64,{b64_string}"


def draw_detections(img, detections):
    """
    Vẽ bounding box, tên class và confidence score lên ảnh.
    """
    for det in detections:
        x1, y1, x2, y2 = det["bbox"]
        label      = det["class_name"]
        confidence = det["confidence"]
        class_id   = det["class_id"]

        # Màu khác nhau cho mỗi class (dựa vào class_id)
        color = (
            int((class_id * 50) % 255),
            int((class_id * 100) % 255),
            int((class_id * 150) % 255),
        )

        # Vẽ bounding box
        cv2.rectangle(img, (x1, y1), (x2, y2), color, 2)

        # Vẽ nền cho text
        label_text   = f"{label} {confidence:.0%}"
        (tw, th), _  = cv2.getTextSize(label_text, cv2.FONT_HERSHEY_SIMPLEX, 0.6, 2)
        cv2.rectangle(img, (x1, y1 - th - 8), (x1 + tw + 4, y1), color, -1)

        # Vẽ text
        cv2.putText(
            img, label_text,
            (x1 + 2, y1 - 4),
            cv2.FONT_HERSHEY_SIMPLEX, 0.6,
            (255, 255, 255), 2
        )

    return img


def predict(image_input, confidence_threshold=0.4, model_path="./models/best.pt"):
    """
    Hàm chính: nhận ảnh → chạy model → trả về kết quả JSON.

    Tham số:
        image_input: base64 string HOẶC đường dẫn file ảnh
        confidence_threshold: chỉ lấy detection có độ tin cậy >= ngưỡng này

    Trả về: dict chứa danh sách detected objects + ảnh có bounding box
    """
    start_time = time.time()

    # ---- Đọc ảnh ----
    if isinstance(image_input, str) and image_input.startswith("data:"):
        img = decode_base64_image(image_input)
    elif isinstance(image_input, str):
        img = cv2.imread(image_input)
    else:
        img = image_input  # Nhận trực tiếp numpy array

    if img is None:
        return {"error": "Không thể đọc ảnh", "detections": []}

    # ---- Chạy model ----
    model   = get_model(model_path)
    results = model.predict(
        source    = img,
        conf      = confidence_threshold,
        iou       = 0.45,   # Non-Maximum Suppression threshold
        imgsz     = 640,
        verbose   = False
    )

    # ---- Xử lý kết quả ----
    detections = []
    result     = results[0]  # Chỉ có 1 ảnh

    if result.boxes is not None:
        for box in result.boxes:
            # Tọa độ bounding box (pixel)
            x1, y1, x2, y2 = map(int, box.xyxy[0].tolist())

            detections.append({
                "class_id":   int(box.cls[0]),
                "class_name": model.names[int(box.cls[0])],
                "confidence": float(box.conf[0]),
                "bbox":       [x1, y1, x2, y2]
            })

    # Sắp xếp theo độ tin cậy giảm dần
    detections.sort(key=lambda x: x["confidence"], reverse=True)

    # ---- Vẽ kết quả lên ảnh ----
    img_with_boxes    = draw_detections(img.copy(), detections)
    result_image_b64  = encode_image_to_base64(img_with_boxes)

    inference_time_ms = (time.time() - start_time) * 1000

    return {
        "detections":     detections,
        "result_image":   result_image_b64,
        "inference_ms":   round(inference_time_ms, 1),
        "total_objects":  len(detections)
    }


# =====================================
# TEST NHANH KHI CHẠY TRỰC TIẾP
# =====================================
if __name__ == "__main__":
    import sys

    test_image = sys.argv[1] if len(sys.argv) > 1 else None

    if test_image and Path(test_image).exists():
        print(f"[TEST] Nhận diện ảnh: {test_image}")
        result = predict(test_image)
        print(f"  Tìm thấy {result['total_objects']} vật thể")
        print(f"  Thời gian: {result['inference_ms']}ms")
        for det in result["detections"]:
            print(f"  - {det['class_name']}: {det['confidence']:.1%}")
    else:
        print("Cách dùng: python src/inference.py <đường_dẫn_ảnh>")
        print("Ví dụ:     python src/inference.py ./test.jpg")