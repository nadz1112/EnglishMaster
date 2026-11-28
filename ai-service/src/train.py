# ============================================================
# FILE: src/train.py
# MỤC ĐÍCH: Huấn luyện model YOLOv8n bằng Transfer Learning
#           Sử dụng pre-trained weights từ Ultralytics
# ============================================================

import os
import shutil
from ultralytics import YOLO
import torch


def train_model(
    data_yaml   = "./data/data.yaml",
    model_size  = "yolov8n.pt",   # n=Nano, s=Small, m=Medium
    epochs      = 30,
    imgsz       = 512,            # Cân bằng tốc độ và độ nét (416 nhanh hơn, 640 nét hơn)
    batch_size  = 8,              # An toàn cho VRAM 4GB; có thể tăng lên 16 nếu không mở app nặng
    output_dir  = "./models"
):
    """
    Train YOLOv8 với Transfer Learning, tối ưu cho GPU 4GB VRAM (RTX 3050 Laptop).

    Chiến lược:
    - Bắt đầu từ yolov8n.pt (pre-trained trên COCO) → chỉ fine-tune thêm với dữ liệu mới
    - Bật AMP (Mixed Precision) + cuDNN benchmark để tăng tốc và tiết kiệm VRAM
    - Dùng Early Stopping (patience=10) để tránh train dư thừa khi đã hội tụ
    """
    if not os.path.exists(data_yaml):
        raise FileNotFoundError(
            f"Không tìm thấy file cấu hình dataset: {data_yaml}. "
            "Hãy chuẩn bị dữ liệu trong ./data/processed và chạy convert_coco.py trước."
        )

    # ---- TỰ ĐỘNG KIỂM TRA VÀ CHỌN DEVICE (GPU HOẶC CPU) ----
    if torch.cuda.is_available():
        selected_device = 0  # Dùng GPU NVIDIA đầu tiên
        torch.backends.cudnn.benchmark = True
        torch.cuda.empty_cache()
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
    print(f"  Device:     {selected_device}")

    # ---- Khởi tạo model với pre-trained weights ----
    model = YOLO(model_size)

    # ---- Bắt đầu training (tối ưu cho RTX 3050 4GB VRAM + 16GB RAM) ----
    results = model.train(
        data         = data_yaml,
        epochs       = epochs,
        imgsz        = imgsz,
        batch        = batch_size,
        optimizer    = "AdamW",
        lr0          = 0.001,
        lrf          = 0.01,
        cos_lr       = True,
        patience     = 10,       # Dừng sớm nếu val loss không cải thiện sau 10 epoch

        # Lưu kết quả
        project      = output_dir,
        name         = "train_v1",
        save         = True,
        save_period  = 5,

        # Hiệu suất & VRAM trên Windows
        device       = selected_device,
        workers      = 4,
        cache        = False,    # Tránh tràn RAM 16GB khi dataset lớn
        amp          = True,     # Mixed Precision giúp tăng tốc & giảm VRAM

        # Augmentation tích hợp của YOLO
        hsv_h        = 0.015,
        hsv_s        = 0.7,
        hsv_v        = 0.4,
        fliplr       = 0.5,
        mosaic       = 1.0,
        close_mosaic = 10,
    )

    # ---- Lưu model tốt nhất từ đúng thư mục run vừa tạo ----
    best_model_src = os.path.join(str(results.save_dir), "weights", "best.pt")
    best_model_dst = os.path.join(output_dir, "best.pt")

    if os.path.exists(best_model_src):
        os.makedirs(output_dir, exist_ok=True)
        shutil.copy2(best_model_src, best_model_dst)
        print(f"\n✅ Model tốt nhất lưu tại: {best_model_dst}")

    return results


def evaluate_model(model_path="./models/best.pt", data_yaml="./data/data.yaml", imgsz=512):
    """
    Đánh giá model sau khi train.
    Xuất các chỉ số: mAP@50, mAP@50-95, Precision, Recall.
    """
    if not os.path.exists(model_path):
        raise FileNotFoundError(f"Không tìm thấy model để đánh giá: {model_path}")

    eval_device = 0 if torch.cuda.is_available() else "cpu"
    print("\n[EVALUATE] Đang đánh giá model...")
    model   = YOLO(model_path)
    metrics = model.val(data=data_yaml, imgsz=imgsz, device=eval_device)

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
    results = train_model(
        data_yaml  = "./data/data.yaml",
        model_size = "yolov8n.pt",
        epochs     = 30,
        imgsz      = 512,
        batch_size = 8,
    )

    # Đánh giá sau khi train
    evaluate_model(imgsz=512)
