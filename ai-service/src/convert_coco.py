# ============================================================
# FILE: src/convert_coco.py
# MỤC ĐÍCH: Chuyển annotation từ định dạng COCO JSON
#           sang định dạng YOLO .txt
#
# COCO format:  [x_top_left, y_top_left, width, height]  (pixel)
# YOLO format:  [class_id, x_center, y_center, w, h]     (normalized 0-1)
# ============================================================

import json
import os
from pathlib import Path

# Danh sách 80 class của COCO (chỉ lấy những class phổ biến cho scavenger hunt)
COCO_CLASSES = {
    1: "person", 2: "bicycle", 3: "car", 4: "motorcycle", 5: "airplane",
    6: "bus", 7: "train", 8: "truck", 9: "boat", 10: "traffic light",
    11: "fire hydrant", 13: "stop sign", 14: "parking meter", 15: "bench",
    16: "bird", 17: "cat", 18: "dog", 19: "horse", 20: "sheep",
    21: "cow", 22: "elephant", 23: "bear", 24: "zebra", 25: "giraffe",
    27: "backpack", 28: "umbrella", 31: "handbag", 32: "tie", 33: "suitcase",
    34: "frisbee", 35: "skis", 36: "snowboard", 37: "sports ball", 38: "kite",
    39: "baseball bat", 40: "baseball glove", 41: "skateboard", 42: "surfboard",
    43: "tennis racket", 44: "bottle", 46: "wine glass", 47: "cup",
    48: "fork", 49: "knife", 50: "spoon", 51: "bowl",
    52: "banana", 53: "apple", 54: "sandwich", 55: "orange",
    56: "broccoli", 57: "carrot", 58: "hot dog", 59: "pizza",
    60: "donut", 61: "cake", 62: "chair", 63: "couch",
    64: "potted plant", 65: "bed", 67: "dining table", 70: "toilet",
    72: "tv", 73: "laptop", 74: "mouse", 75: "remote",
    76: "keyboard", 77: "cell phone", 78: "microwave", 79: "oven",
    80: "toaster", 81: "sink", 82: "refrigerator", 84: "book",
    85: "clock", 86: "vase", 87: "scissors", 88: "teddy bear",
    89: "hair drier", 90: "toothbrush"
}

def coco_bbox_to_yolo(bbox, img_width, img_height):
    """
    Chuyển đổi bounding box từ format COCO sang YOLO.

    COCO:  [x_top_left, y_top_left, box_width, box_height]  (pixel)
    YOLO:  [x_center, y_center, width, height]               (normalized 0~1)
    """
    x_tl, y_tl, w, h = bbox

    # Tính tọa độ tâm
    x_center = (x_tl + w / 2) / img_width
    y_center = (y_tl + h / 2) / img_height

    # Normalize chiều rộng và chiều cao
    width_norm  = w / img_width
    height_norm = h / img_height

    # Đảm bảo giá trị trong khoảng [0, 1]
    x_center    = max(0, min(1, x_center))
    y_center    = max(0, min(1, y_center))
    width_norm  = max(0, min(1, width_norm))
    height_norm = max(0, min(1, height_norm))

    return x_center, y_center, width_norm, height_norm


def convert_coco_to_yolo(annotation_file, output_dir, split="train"):
    """
    Đọc file JSON của COCO và tạo ra các file .txt theo định dạng YOLO.

    Tham số:
        annotation_file: đường dẫn tới file .json của COCO
        output_dir:      thư mục lưu các file .txt đầu ra
        split:           'train' hoặc 'val'
    """
    print(f"\n[CONVERT] Đang xử lý: {annotation_file}")

    # Tạo thư mục output nếu chưa tồn tại
    labels_dir = os.path.join(output_dir, "labels", split)
    os.makedirs(labels_dir, exist_ok=True)

    # Đọc file JSON
    with open(annotation_file, "r") as f:
        coco_data = json.load(f)

    # === XÂY DỰNG CÁC BẢN ĐỒ TRA CỨU NHANH ===

    # Map: image_id → thông tin ảnh (width, height, filename)
    image_info = {
        img["id"]: img
        for img in coco_data["images"]
    }

    # Map: category_id COCO → class_id liên tục (0, 1, 2, ...)
    # YOLO cần class_id bắt đầu từ 0 và liên tục
    sorted_cat_ids = sorted([cat["id"] for cat in coco_data["categories"]])
    cat_id_to_yolo_id = {
        coco_id: yolo_id
        for yolo_id, coco_id in enumerate(sorted_cat_ids)
    }

    # Lưu tên class theo thứ tự YOLO để tạo data.yaml
    class_names = []
    for cat in sorted(coco_data["categories"], key=lambda x: x["id"]):
        class_names.append(cat["name"])

    # Map: image_id → danh sách annotations
    image_to_annotations = {}
    for ann in coco_data["annotations"]:
        img_id = ann["image_id"]
        if img_id not in image_to_annotations:
            image_to_annotations[img_id] = []
        image_to_annotations[img_id].append(ann)

    # === CHUYỂN ĐỔI TỪNG ẢNH ===
    processed = 0
    skipped   = 0

    for img_id, img_info in image_info.items():
        annotations = image_to_annotations.get(img_id, [])

        if not annotations:
            skipped += 1
            continue  # Bỏ qua ảnh không có annotation

        img_w = img_info["width"]
        img_h = img_info["height"]

        # Tạo tên file .txt tương ứng với tên ảnh
        img_filename = img_info["file_name"]
        txt_filename = Path(img_filename).stem + ".txt"
        txt_path     = os.path.join(labels_dir, txt_filename)

        # Ghi các dòng YOLO vào file .txt
        lines = []
        for ann in annotations:
            # Bỏ qua annotation không có bounding box
            if "bbox" not in ann or ann.get("iscrowd", 0) == 1:
                continue

            cat_id   = ann["category_id"]
            yolo_id  = cat_id_to_yolo_id.get(cat_id, -1)

            if yolo_id == -1:
                continue

            x_c, y_c, w, h = coco_bbox_to_yolo(ann["bbox"], img_w, img_h)

            # Bỏ qua box quá nhỏ (có thể gây nhiễu khi train)
            if w < 0.001 or h < 0.001:
                continue

            lines.append(f"{yolo_id} {x_c:.6f} {y_c:.6f} {w:.6f} {h:.6f}")

        if lines:
            with open(txt_path, "w") as f:
                f.write("\n".join(lines))
            processed += 1

    print(f"  ✅ Đã xử lý: {processed} ảnh")
    print(f"  ⏭  Bỏ qua:   {skipped} ảnh (không có annotation)")

    return class_names


def create_data_yaml(class_names, output_path="./data/data.yaml"):
    """
    Tạo file data.yaml - file cấu hình bắt buộc khi train với Ultralytics.
    """
    yaml_content = f"""# ============================================================
# data.yaml - Cấu hình dataset cho YOLOv8
# ============================================================

path: ./data/processed    # Thư mục gốc của dataset
train: images/train        # Thư mục ảnh train
val:   images/val          # Thư mục ảnh validation

# Số lượng class
nc: {len(class_names)}

# Tên các class (thứ tự phải khớp với class_id trong file .txt)
names:
"""
    for i, name in enumerate(class_names):
        yaml_content += f"  {i}: {name}\n"

    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    with open(output_path, "w", encoding="utf-8") as f:
        f.write(yaml_content)

    print(f"\n✅ Đã tạo data.yaml tại: {output_path}")

# =====================================
# CHẠY KHI GỌI TRỰC TIẾP FILE NÀY
# =====================================
if __name__ == "__main__":

    # Đường dẫn gốc dataset trong cache Kaggle
    DATASET_ROOT = "D:/kagglehub_cache/datasets/aishwr/coco2017/versions/1"

    # JSON annotation (đã copy về, nhẹ ~1MB nên copy được)
    train_ann = "./data/raw/instances_train2017.json"
    val_ann   = "./data/raw/instances_val2017.json"

    # Chỉ tạo thư mục labels (không tạo images vì trỏ thẳng)
    output_dir = "./data/processed"

    if os.path.exists(train_ann):
        class_names = convert_coco_to_yolo(train_ann, output_dir, split="train")
    else:
        print(f"⚠ Không tìm thấy: {train_ann}")
        class_names = list(COCO_CLASSES.values())

    if os.path.exists(val_ann):
        convert_coco_to_yolo(val_ann, output_dir, split="val")
    else:
        print(f"⚠ Không tìm thấy: {val_ann}")

    create_data_yaml(class_names, output_path="./data/data.yaml")