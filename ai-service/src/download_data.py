# ============================================================
# FILE: src/download_data.py
# MỤC ĐÍCH: Tải dataset COCO 2017 từ Kaggle về máy local
# ============================================================

import kagglehub
import os
import shutil

def download_coco_dataset():
    """ ← GIỮ NGUYÊN """
    print("=" * 50)
    print("Đang cấu hình tải dataset về ổ D...")
    print("=" * 50)

    os.environ["KAGGLEHUB_CACHE"] = "D:/kagglehub_cache"
    path = kagglehub.dataset_download("aishwr/coco2017")
    print("Path to dataset files:", path)
    return path


def inspect_dataset(dataset_path):
    """ ← GIỮ NGUYÊN """
    print("\n--- Cấu trúc Dataset ---")
    for root, dirs, files in os.walk(dataset_path):
        level = root.replace(dataset_path, "").count(os.sep)
        if level < 3:
            indent = "  " * level
            print(f"{indent}{os.path.basename(root)}/")
            if level < 2:
                for f in files[:5]:
                    print(f"{indent}  {f}")
                if len(files) > 5:
                    print(f"{indent}  ... và {len(files)-5} file khác")


# def copy_to_project(dataset_path, project_root="./data/raw"):
#     """
#     Chỉ copy file JSON annotation (~1MB) vào data/raw.
#     KHÔNG copy ảnh - trỏ thẳng tới cache Kaggle bên dưới.
#     """
#     os.makedirs(project_root, exist_ok=True)
#     print(f"\nĐang copy JSON annotations vào {project_root}...")

#     annotations_dir = os.path.join(
#         dataset_path,
#         "annotations_trainval2017",
#         "annotations"
#     )

#     if not os.path.exists(annotations_dir):
#         print(f"  ⚠ Không thấy {annotations_dir}, đang tìm kiếm...")
#         for root, dirs, files in os.walk(dataset_path):
#             for file in files:
#                 if file.endswith('.json'):
#                     shutil.copy2(os.path.join(root, file),
#                                  os.path.join(project_root, file))
#                     print(f"  Đã copy: {file}")
#         return

#     copied = 0
#     for file in os.listdir(annotations_dir):
#         if file.endswith('.json'):
#             shutil.copy2(os.path.join(annotations_dir, file),
#                          os.path.join(project_root, file))
#             print(f"  Đã copy: {file}")
#             copied += 1

#     print(f"Hoàn tất! Đã copy {copied} file JSON.")

def copy_to_project(dataset_path, project_root="./data/processed"):
    """
    Copy toàn bộ ảnh COCO vào project theo đúng cấu trúc YOLOv8.

    Kết quả:
    data/processed/
    ├── images/
    │   ├── train/
    │   └── val/
    │
    ├── labels/
    │   ├── train/
    │   └── val/
    │
    └── *.json
    """

    print("\n" + "=" * 50)
    print("COPY DATASET VÀO PROJECT")
    print("=" * 50)

    # ========================================================
    # TẠO THƯ MỤC
    # ========================================================
    images_train = os.path.join(project_root, "images", "train")
    images_val   = os.path.join(project_root, "images", "val")

    labels_train = os.path.join(project_root, "labels", "train")
    labels_val   = os.path.join(project_root, "labels", "val")

    os.makedirs(images_train, exist_ok=True)
    os.makedirs(images_val, exist_ok=True)
    os.makedirs(labels_train, exist_ok=True)
    os.makedirs(labels_val, exist_ok=True)

    # ========================================================
    # COPY JSON ANNOTATIONS
    # ========================================================
    annotations_dir = os.path.join(
        dataset_path,
        "annotations_trainval2017",
        "annotations"
    )

    print("\nĐang copy JSON annotations...")

    copied_json = 0

    if os.path.exists(annotations_dir):
        for file in os.listdir(annotations_dir):
            if file.endswith(".json"):
                src = os.path.join(annotations_dir, file)
                dst = os.path.join(project_root, file)

                shutil.copy2(src, dst)

                print(f"  Đã copy: {file}")
                copied_json += 1

    print(f"Hoàn tất JSON: {copied_json} file")

    # ========================================================
    # COPY TRAIN IMAGES
    # ========================================================
    train_src = os.path.join(dataset_path, "train2017", "train2017")

    print("\nĐang copy TRAIN images...")

    copied_train = 0

    if os.path.exists(train_src):
        for file in os.listdir(train_src):

            if file.lower().endswith((".jpg", ".jpeg", ".png")):

                src = os.path.join(train_src, file)
                dst = os.path.join(images_train, file)

                shutil.copy2(src, dst)

                copied_train += 1

                if copied_train % 1000 == 0:
                    print(f"  Đã copy {copied_train} ảnh train...")

    print(f"Hoàn tất TRAIN images: {copied_train} ảnh")

    # ========================================================
    # COPY VAL IMAGES
    # ========================================================
    val_src = os.path.join(dataset_path, "val2017", "val2017")

    print("\nĐang copy VAL images...")

    copied_val = 0

    if os.path.exists(val_src):
        for file in os.listdir(val_src):

            if file.lower().endswith((".jpg", ".jpeg", ".png")):

                src = os.path.join(val_src, file)
                dst = os.path.join(images_val, file)

                shutil.copy2(src, dst)

                copied_val += 1

                if copied_val % 1000 == 0:
                    print(f"  Đã copy {copied_val} ảnh val...")

    print(f"Hoàn tất VAL images: {copied_val} ảnh")

    print("\n✅ Dataset đã được copy đúng cấu trúc YOLOv8")


# ============================================================
# HÀM MỚI: in ra đường dẫn ảnh thực tế để dùng ở các file khác
# ============================================================
def get_image_dirs(dataset_path):
    """
    Trả về đường dẫn trực tiếp tới thư mục ảnh trong cache Kaggle.
    Không copy gì cả - dùng thẳng từ D:/kagglehub_cache.
    """
    dirs = {
        "train": os.path.join(dataset_path, "train2017", "train2017"),
        "val":   os.path.join(dataset_path, "val2017",   "val2017"),
    }
    print("\n--- Đường dẫn ảnh trực tiếp ---")
    for split, path in dirs.items():
        exists = "✅" if os.path.exists(path) else "❌ KHÔNG TÌM THẤY"
        print(f"  [{split}] {path}  {exists}")
    return dirs


# =====================================
# CHẠY KHI GỌI TRỰC TIẾP FILE NÀY
# =====================================
if __name__ == "__main__":
    path = download_coco_dataset()
    inspect_dataset(path)
    copy_to_project(path)          # Chỉ copy JSON nhẹ
    get_image_dirs(path)           # In đường dẫn ảnh để kiểm tra