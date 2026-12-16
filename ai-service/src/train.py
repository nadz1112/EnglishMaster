# ============================================================
# FILE: ai-service/src/train.py
# MỤC ĐÍCH: Chuẩn bị dataset HomeObjects-3K (hoặc custom YAML),
#           huấn luyện Transfer Learning YOLOv8 tối ưu cho
#           RTX 3050 4GB VRAM, xuất trọng số yolov8-custom.pt,
#           chỉ số custom_metrics.json và biểu đồ đánh giá.
# ============================================================

import argparse
import json
import os
import shutil
import zipfile
from datetime import datetime, timezone
from pathlib import Path

import requests
import torch
from ultralytics import YOLO

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data"
MODELS_DIR = BASE_DIR / "models"
DOCS_CHARTS_DIR = BASE_DIR.parent / "docs" / "training-results" / "homeobjects3k"

HOMEOBJECTS_URL = "https://github.com/ultralytics/assets/releases/download/v0.0.0/homeobjects-3K.zip"
HOMEOBJECTS_CLASSES = [
    "bed",
    "sofa",
    "chair",
    "table",
    "lamp",
    "tv",
    "laptop",
    "wardrobe",
    "window",
    "door",
    "potted plant",
    "photo frame",
]
IMG_EXTS = {".jpg", ".jpeg", ".png", ".webp", ".bmp"}


def _download_file(url: str, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    last_err = None
    for trust_env in (True, False):
        try:
            sess = requests.Session()
            sess.trust_env = trust_env
            print(f"[DOWNLOAD] Đang tải {url} (trust_env={trust_env})...")
            with sess.get(url, stream=True, timeout=60) as resp:
                resp.raise_for_status()
                tmp = dest.with_suffix(".zip.part")
                total = int(resp.headers.get("Content-Length", 0))
                downloaded = 0
                with open(tmp, "wb") as f:
                    for chunk in resp.iter_content(chunk_size=1024 * 256):
                        if chunk:
                            f.write(chunk)
                            downloaded += len(chunk)
                tmp.replace(dest)
                mb = downloaded / (1024 * 1024)
                print(f"[DOWNLOAD] Hoàn tất: {dest} ({mb:.1f} MB, expected={total})")
                return
        except Exception as exc:
            last_err = exc
    raise RuntimeError(f"Không tải được dataset từ {url}: {last_err}")


def _count_images(folder: Path) -> int:
    if not folder.exists():
        return 0
    return sum(1 for p in folder.rglob("*") if p.is_file() and p.suffix.lower() in IMG_EXTS)


def _resolve_split_dirs(root: Path) -> tuple[Path, str, str]:
    candidates = [
        ("images/train", "images/val"),
        ("images/train", "images/valid"),
        ("train/images", "val/images"),
        ("train/images", "valid/images"),
    ]
    roots_to_check = [root] + [p for p in root.iterdir() if p.is_dir()]
    for base in roots_to_check:
        for train_rel, val_rel in candidates:
            if (base / train_rel).is_dir() and (base / val_rel).is_dir():
                return base, train_rel, val_rel
    raise FileNotFoundError(f"Không tìm thấy thư mục train/val trong {root}")


def ensure_homeobjects_3k(data_dir: Path = DATA_DIR) -> tuple[Path, int, int, list[str]]:
    """Tải, giải nén HomeObjects-3K nếu chưa có và sinh homeobjects_3k.yaml."""
    dataset_dir = data_dir / "homeobjects-3K"
    zip_path = data_dir / "homeobjects-3K.zip"

    has_data = False
    if dataset_dir.exists():
        try:
            root_path, tr_rel, va_rel = _resolve_split_dirs(dataset_dir)
            if _count_images(root_path / tr_rel) > 0 and _count_images(root_path / va_rel) > 0:
                has_data = True
        except FileNotFoundError:
            has_data = False

    if not has_data:
        if not zip_path.exists() or zip_path.stat().st_size < 1_000_000:
            _download_file(HOMEOBJECTS_URL, zip_path)
        dataset_dir.mkdir(parents=True, exist_ok=True)
        print(f"[EXTRACT] Đang giải nén {zip_path} -> {dataset_dir}...")
        with zipfile.ZipFile(zip_path, "r") as zf:
            zf.extractall(dataset_dir)

    root_path, train_rel, val_rel = _resolve_split_dirs(dataset_dir)
    train_count = _count_images(root_path / train_rel)
    val_count = _count_images(root_path / val_rel)

    yaml_path = data_dir / "homeobjects_3k.yaml"
    lines = [
        "# HomeObjects-3K dataset configuration for EngMaster",
        f"path: {root_path.resolve().as_posix()}",
        f"train: {train_rel}",
        f"val: {val_rel}",
        "",
        f"nc: {len(HOMEOBJECTS_CLASSES)}",
        "names:",
    ]
    for idx, cls_name in enumerate(HOMEOBJECTS_CLASSES):
        lines.append(f"  {idx}: {cls_name}")
    yaml_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    print(f"[DATASET] HomeObjects-3K sẵn sàng: {train_count} train / {val_count} val ({len(HOMEOBJECTS_CLASSES)} classes)")
    print(f"[DATASET] YAML: {yaml_path}")
    return yaml_path, train_count, val_count, HOMEOBJECTS_CLASSES


def train_and_evaluate(
    data_yaml: Path,
    model_size: str = "yolov8n.pt",
    epochs: int = 50,
    imgsz: int = 640,
    batch_size: int = 16,
    workers: int = 2,
    run_name: str = "homeobjects3k_v1",
    output_dir: Path = MODELS_DIR,
    dataset_name: str = "HomeObjects-3K",
    train_count: int = 0,
    val_count: int = 0,
    class_names: list[str] | None = None,
) -> dict:
    if not data_yaml.exists():
        raise FileNotFoundError(f"Không tìm thấy file cấu hình dataset: {data_yaml}")

    if torch.cuda.is_available():
        selected_device: int | str = 0
        torch.backends.cudnn.benchmark = True
        torch.cuda.empty_cache()
        device_label = torch.cuda.get_device_name(0)
        print(f"[GPU] Phát hiện GPU: {device_label}")
    else:
        selected_device = "cpu"
        device_label = "cpu"
        print("[CPU] Không tìm thấy GPU CUDA, chạy trên CPU.")

    print("=" * 60)
    print(f"BẮT ĐẦU TRAINING {model_size} TRÊN {dataset_name}")
    print(f"  Epochs: {epochs} | Imgsz: {imgsz} | Batch: {batch_size} | Workers: {workers}")
    print("=" * 60)

    weights_input = str(BASE_DIR / model_size) if (BASE_DIR / model_size).exists() else model_size
    model = YOLO(weights_input)
    project_dir = str(output_dir / "custom_runs")

    results = model.train(
        data=str(data_yaml),
        epochs=epochs,
        imgsz=imgsz,
        batch=batch_size,
        optimizer="AdamW",
        lr0=0.001,
        lrf=0.01,
        cos_lr=True,
        patience=10,
        project=project_dir,
        name=run_name,
        exist_ok=True,
        save=True,
        save_period=10,
        device=selected_device,
        workers=workers,
        cache=False,
        amp=True,
        hsv_h=0.015,
        hsv_s=0.7,
        hsv_v=0.4,
        fliplr=0.5,
        mosaic=1.0,
        close_mosaic=10,
    )

    save_dir = Path(str(results.save_dir))
    best_src = save_dir / "weights" / "best.pt"
    best_dst = output_dir / "yolov8-custom.pt"
    if not best_src.exists():
        raise FileNotFoundError(f"Không tìm thấy best.pt sau khi train tại {best_src}")

    output_dir.mkdir(parents=True, exist_ok=True)
    shutil.copy2(best_src, best_dst)
    print(f"\n[SAVED] Model tốt nhất: {best_dst}")

    print("[EVALUATE] Đang đánh giá mô hình trên tập validation...")
    eval_model = YOLO(str(best_dst))
    metrics = eval_model.val(data=str(data_yaml), imgsz=imgsz, device=selected_device, workers=workers)

    resolved_names = class_names or [eval_model.names[i] for i in sorted(eval_model.names.keys())]
    per_class_ap50 = {}
    ap50_arr = getattr(metrics.box, "ap50", None)
    if ap50_arr is not None:
        for idx, val in enumerate(ap50_arr):
            if idx < len(resolved_names):
                per_class_ap50[resolved_names[idx]] = round(float(val), 4)

    summary = {
        "model_name": "yolov8-custom.pt",
        "base_model": model_size,
        "dataset": dataset_name,
        "num_classes": len(resolved_names),
        "classes": resolved_names,
        "train_images": train_count,
        "val_images": val_count,
        "epochs": epochs,
        "imgsz": imgsz,
        "batch_size": batch_size,
        "map50": round(float(metrics.box.map50), 4),
        "map50_95": round(float(metrics.box.map), 4),
        "precision": round(float(metrics.box.mp), 4),
        "recall": round(float(metrics.box.mr), 4),
        "per_class_ap50": per_class_ap50,
        "device": device_label,
        "trained_at": datetime.now(timezone.utc).isoformat(),
    }

    metrics_path = output_dir / "custom_metrics.json"
    metrics_path.write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[METRICS] Đã lưu chỉ số tại: {metrics_path}")
    print(f"  mAP@50: {summary['map50']:.4f} | mAP@50-95: {summary['map50_95']:.4f} | "
          f"Precision: {summary['precision']:.4f} | Recall: {summary['recall']:.4f}")

    DOCS_CHARTS_DIR.mkdir(parents=True, exist_ok=True)
    for fname in ("results.png", "confusion_matrix.png", "confusion_matrix_normalized.png",
                  "PR_curve.png", "F1_curve.png", "results.csv"):
        src_file = save_dir / fname
        if src_file.exists():
            shutil.copy2(src_file, DOCS_CHARTS_DIR / fname)
    (DOCS_CHARTS_DIR / "custom_metrics.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(f"[CHARTS] Đã lưu biểu đồ đánh giá vào: {DOCS_CHARTS_DIR}")
    return summary


def main():
    parser = argparse.ArgumentParser(description="Train custom YOLOv8 model for EngMaster.")
    parser.add_argument("--dataset", default="homeobjects-3k", choices=["homeobjects-3k", "custom"])
    parser.add_argument("--data", default=str(DATA_DIR / "data.yaml"), help="Path to YAML when --dataset=custom")
    parser.add_argument("--model", default="yolov8n.pt")
    parser.add_argument("--epochs", type=int, default=50)
    parser.add_argument("--imgsz", type=int, default=640)
    parser.add_argument("--batch", type=int, default=16)
    parser.add_argument("--workers", type=int, default=2)
    parser.add_argument("--name", default="homeobjects3k_v1")
    parser.add_argument("--output-dir", default=str(MODELS_DIR))
    args = parser.parse_args()

    if args.dataset == "homeobjects-3k":
        yaml_path, train_cnt, val_cnt, cls_names = ensure_homeobjects_3k(DATA_DIR)
        dataset_name = "HomeObjects-3K"
    else:
        yaml_path = Path(args.data)
        train_cnt, val_cnt, cls_names, dataset_name = 0, 0, None, yaml_path.stem

    train_and_evaluate(
        data_yaml=yaml_path,
        model_size=args.model,
        epochs=args.epochs,
        imgsz=args.imgsz,
        batch_size=args.batch,
        workers=args.workers,
        run_name=args.name,
        output_dir=Path(args.output_dir),
        dataset_name=dataset_name,
        train_count=train_cnt,
        val_count=val_cnt,
        class_names=cls_names,
    )


if __name__ == "__main__":
    main()
