# ============================================================
# FILE: src/augment.py
# MỤC ĐÍCH: Tăng cường dữ liệu bằng Albumentations
#           Tạo thêm ảnh giả lập các điều kiện thực tế
#           (tối, sáng, nghiêng, mờ) → model robust hơn
# ============================================================

import cv2
import numpy as np
import albumentations as A
from pathlib import Path
import os

def get_augmentation_pipeline():
    """
    Định nghĩa pipeline augmentation.
    Albumentations tự động cập nhật tọa độ bounding box khi transform ảnh.
    """
    return A.Compose([
        # ---- Biến đổi hình học ----
        A.HorizontalFlip(p=0.5),               # Lật ngang (50% xác suất)
        A.Rotate(limit=15, p=0.4),             # Xoay tối đa ±15 độ
        A.RandomScale(scale_limit=0.2, p=0.4), # Phóng to/thu nhỏ ±20%

        # ---- Biến đổi màu sắc (giả lập ánh sáng khác nhau) ----
        A.RandomBrightnessContrast(
            brightness_limit=0.3,
            contrast_limit=0.3,
            p=0.5
        ),
        A.HueSaturationValue(
            hue_shift_limit=10,
            sat_shift_limit=30,
            val_shift_limit=20,
            p=0.3
        ),

        # ---- Giả lập camera điện thoại ----
        A.GaussianBlur(blur_limit=(3, 5), p=0.2),  # Hơi mờ như ảnh điện thoại
        A.GaussNoise(p=0.2),                        # Nhiễu ảnh

    ],
    # BBox format YOLO: [x_center, y_center, width, height] normalized
    bbox_params=A.BboxParams(
        format="yolo",
        label_fields=["class_labels"],
        min_visibility=0.3,  # Bỏ qua box bị che khuất > 70%
        clip = True  # Tự động cắt box ra khỏi ảnh nếu bị tràn ra ngoài
    ))


def read_yolo_labels(label_path):
    """
    Đọc file .txt định dạng YOLO, trả về danh sách bbox và class.
    """
    bboxes       = []
    class_labels = []

    if not os.path.exists(label_path):
        return bboxes, class_labels

    with open(label_path, "r") as f:
        for line in f.read().strip().split("\n"):
            if not line:
                continue
            parts = line.split()
            if len(parts) == 5:
                class_id = int(parts[0])
                x_c, y_c, w, h = map(float, parts[1:])
                bboxes.append([x_c, y_c, w, h])
                class_labels.append(class_id)

    return bboxes, class_labels


def save_yolo_labels(label_path, bboxes, class_labels):
    """
    Ghi bounding box và class ra file .txt định dạng YOLO.
    """
    with open(label_path, "w") as f:
        for cls, bbox in zip(class_labels, bboxes):
            x_c, y_c, w, h = bbox
            f.write(f"{cls} {x_c:.6f} {y_c:.6f} {w:.6f} {h:.6f}\n")


def augment_dataset(images_dir, labels_dir, output_images_dir, output_labels_dir,
                    augment_count=2):
    """
    Áp dụng augmentation cho toàn bộ dataset.

    Tham số:
        images_dir:        thư mục ảnh gốc
        labels_dir:        thư mục label gốc (.txt)
        output_images_dir: thư mục lưu ảnh sau augment
        output_labels_dir: thư mục lưu label sau augment
        augment_count:     số ảnh augmented tạo ra từ mỗi ảnh gốc
    """
    os.makedirs(output_images_dir, exist_ok=True)
    os.makedirs(output_labels_dir, exist_ok=True)

    transform  = get_augmentation_pipeline()
    image_files = [
        img for img in (
            list(Path(images_dir).glob("*.jpg")) +
            list(Path(images_dir).glob("*.png"))
        )
        if "_aug" not in img.stem
    ]

    print(f"[AUGMENT] Đang xử lý {len(image_files)} ảnh...")
    # TEST NHANH
    image_files = image_files[:500]

    success_count = 0
    for idx, img_path in enumerate(image_files):
        if idx % 50 == 0:
            print(f"  Đã xử lý: {idx}/{len(image_files)} ảnh")
        # Đọc ảnh
        img   = cv2.imread(str(img_path))
        if img is None:
            continue
        img = cv2.cvtColor(img, cv2.COLOR_BGR2RGB)

        # Đọc label tương ứng
        label_path = Path(labels_dir) / (img_path.stem + ".txt")
        bboxes, class_labels = read_yolo_labels(str(label_path))

        if not bboxes:
            continue

        # Tạo augment_count ảnh mới từ mỗi ảnh gốc
        for i in range(augment_count):
            try:
                result = transform(
                    image=img,
                    bboxes=bboxes,
                    class_labels=class_labels
                )

                aug_img    = result["image"]
                aug_bboxes = result["bboxes"]
                aug_labels = result["class_labels"]

                if not aug_bboxes:
                    continue

                # Lưu ảnh augmented
                out_img_path = Path(output_images_dir) / f"{img_path.stem}_aug{i}.jpg"
                cv2.imwrite(
                    str(out_img_path),
                    cv2.cvtColor(aug_img, cv2.COLOR_RGB2BGR)
                )

                # Lưu label augmented
                out_lbl_path = Path(output_labels_dir) / f"{img_path.stem}_aug{i}.txt"
                save_yolo_labels(str(out_lbl_path), aug_bboxes, aug_labels)

                success_count += 1

            except Exception as e:
                print(f"  ⚠ Lỗi augment {img_path.name}: {e}")

    print(f"  ✅ Đã tạo {success_count} ảnh augmented")


# =====================================
# CHẠY KHI GỌI TRỰC TIẾP FILE NÀY
# =====================================
if __name__ == "__main__":
    augment_dataset(
        images_dir        = "./data/processed/images/train",
        labels_dir        = "./data/processed/labels/train",
        output_images_dir = "./data/processed/images/train",  # Ghi thêm vào cùng thư mục
        output_labels_dir = "./data/processed/labels/train",
        augment_count     = 2   # Mỗi ảnh tạo thêm 2 biến thể
    )