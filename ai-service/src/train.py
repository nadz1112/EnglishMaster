# ============================================================
# FILE: src/train.py
# MỤC ĐÍCH: Huấn luyện model YOLOv8n bằng Transfer Learning
#           Sử dụng pre-trained weights từ Ultralytics
# ============================================================

import os
os.environ['CUDA_LAUNCH_BLOCKING'] = "1"
from ultralytics import YOLO
import torch

def train_model(
    data_yaml   = "./data/data.yaml",
    model_size  = "yolov8n.pt",   # n=Nano, s=Small, m=Medium
    epochs      = 20,
    imgsz       = 416,
    batch_size  = 8,      # Giảm xuống 4 đnếu muốn an toàn cho VRAM 4GB
    output_dir  = "./models"
):
    """
    Train YOLOv8 với Transfer Learning.

    Chiến lược:
    - Bắt đầu từ yolov8n.pt (pre-trained trên COCO) → hầu hết weights đã tốt
    - Chỉ cần fine-tune thêm với dữ liệu của mình
    - Tiết kiệm thời gian và tài nguyên so với train từ đầu
    """
    # ---- TỰ ĐỘNG KIỂM TRA VÀ CHỌN DEVICE (GPU HOẶC CPU) ----
    if torch.cuda.is_available():
        selected_device = 0  # Dùng GPU NVIDIA đầu tiên
        print(f"🔥 Phát hiện GPU: {torch.cuda.get_device_name(0)}")
    else:
        selected_device = "cpu"  # Lùi về dùng CPU
        print("⚠️ Không tìm thấy GPU hỗ trợ CUDA. Chạy bằng CPU (Sẽ rất chậm!).")
        
    print("=" * 50)
    print("BẮT ĐẦU TRAINING YOLOV8")
    print("=" * 50)
    print(f"  Model:      {model_size}")
    print(f"  Epochs:     {epochs}")
    print(f"  Image size: {imgsz}px")
    print(f"  Batch size: {batch_size}")

    # ---- Khởi tạo model với pre-trained weights ----
    # Lần đầu chạy sẽ tự tải yolov8n.pt từ internet (~6MB)
    model = YOLO(model_size)

    # # ---- Bắt đầu training ----
    # results = model.train(
    #     data      = data_yaml,
    #     epochs    = epochs,
    #     imgsz     = imgsz,
    #     batch     = batch_size,

    #     # Optimizer: AdamW tốt cho fine-tuning
    #     optimizer = "AdamW",
    #     lr0       = 0.001,      # Learning rate ban đầu
    #     lrf       = 0.01,       # Learning rate cuối = lr0 * lrf

    #     # Lưu kết quả
    #     project   = output_dir,
    #     name      = "train_v1",
    #     save      = True,
    #     save_period = 10,       # Lưu checkpoint mỗi 10 epoch

    #     # Augmentation tích hợp sẵn của YOLO (bổ sung cho Albumentations)
    #     hsv_h     = 0.015,      # Biến đổi màu Hue
    #     hsv_s     = 0.7,        # Biến đổi màu Saturation
    #     hsv_v     = 0.4,        # Biến đổi độ sáng Value
    #     fliplr    = 0.5,        # Lật ngang 50%
    #     mosaic    = 1.0,        # Mosaic augmentation (ghép 4 ảnh)

    #     # Hiệu suất
    #     workers   = 4,          # Số luồng tải data (giảm nếu lỗi)
    #     device    = "cpu",      # Đổi thành "0" nếu có GPU NVIDIA
    # )
    # ---- BẮT ĐẦU TRAINING VỚI CẤU HÌNH TRÁNH LỖI BUSY/CUDA ----
    results = model.train(
        data      = data_yaml,
        epochs    = epochs,
        imgsz     = imgsz,
        batch     = batch_size,
        optimizer = "AdamW",
        
        # Lưu kết quả
        project   = output_dir,
        name      = "train_v1",
        save      = True,
        save_period = 10,

        # CẤU HÌNH HIỆU SUẤT (Rất quan trọng để tránh lỗi CUDA trên Windows)
        device    = selected_device,
        workers   = 2,
        amp       = True,        # Sử dụng Mixed Precision để tiết kiệm VRAM
        
        # Augmentation
        hsv_h     = 0.015,
        hsv_s     = 0.7,
        hsv_v     = 0.4,
        fliplr    = 0.5,
        mosaic    = 1.0,
        close_mosaic = 5,
    )

    # ---- Lưu model tốt nhất ----
    best_model_src = os.path.join(output_dir, "train_v1", "weights", "best.pt")
    best_model_dst = os.path.join(output_dir, "best.pt")

    if os.path.exists(best_model_src):
        import shutil
        shutil.copy2(best_model_src, best_model_dst)
        print(f"\n✅ Model tốt nhất lưu tại: {best_model_dst}")

    return results


def evaluate_model(model_path="./models/best.pt", data_yaml="./data/data.yaml"):
    """
    Đánh giá model sau khi train.
    Xuất các chỉ số: mAP@50, mAP@50-95, Precision, Recall.
    """
    print("\n[EVALUATE] Đang đánh giá model...")
    model   = YOLO(model_path)
    metrics = model.val(data=data_yaml, imgsz=640)

    print("\n--- KẾT QUẢ ĐÁNH GIÁ ---")
    print(f"  mAP@50:    {metrics.box.map50:.4f}")
    print(f"  mAP@50-95: {metrics.box.map:.4f}")
    print(f"  Precision: {metrics.box.p.mean():.4f}")
    print(f"  Recall:    {metrics.box.r.mean():.4f}")

    return metrics


# =====================================
# CHẠY KHI GỌI TRỰC TIẾP FILE NÀY
# =====================================
if __name__ == "__main__":
    # Nếu chưa có dataset đầy đủ, dùng COCO128 để test nhanh pipeline
    # Thay data_yaml = "coco128.yaml" (Ultralytics tự tải về)

    results = train_model(
        data_yaml  = "./data/data.yaml",
        epochs     = 20,
        batch_size = 6,    # Giảm nếu máy yếu RAM
    )

    # Đánh giá sau khi train
    evaluate_model()