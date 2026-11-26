# ============================================================
# FILE: ai-service/app/server.py
# ============================================================

import os
import sys

# Trỏ đúng tới ai-service/src/
sys.path.append(os.path.join(os.path.dirname(__file__), "..", "src"))

import torch
from flask import Flask, jsonify, render_template, request
from flask_cors import CORS
from inference import predict
from vocab_enricher import get_topics_config

SPRING_BOOT_TEMPLATES = os.path.abspath(
    os.path.join(os.path.dirname(__file__), "..", "..", "EngMaster", "src", "main", "resources", "templates")
)

app = Flask(__name__, template_folder=SPRING_BOOT_TEMPLATES)
CORS(app)


@app.route("/api/topics", methods=["GET"])
def topics():
    """Trả về danh sách 4 chủ đề học tập và từ vựng mặc định."""
    return jsonify({"success": True, **get_topics_config()})


@app.route("/api/detect", methods=["POST"])
def detect():
    try:
        data = request.get_json(silent=True) or {}
        image_base64 = data.get("image")
        confidence = float(data.get("confidence", 0.6))
        mode = data.get("mode", "oiv7")
        topic = data.get("topic", "all")
        custom_words = data.get("custom_words")

        if not image_base64:
            return jsonify({"success": False, "error": "Thiếu dữ liệu ảnh"}), 400

        result = predict(
            image_base64,
            confidence_threshold=confidence,
            mode=mode,
            topic=topic,
            custom_words=custom_words,
        )

        if "error" in result:
            return jsonify({"success": False, "error": result["error"]}), 500

        return jsonify({"success": True, **result})

    except Exception as e:
        return jsonify({"success": False, "error": str(e)}), 500


@app.route("/")
def index():
    return render_template("MainUI/ImageDetection.html")


@app.route("/health", methods=["GET"])
def health():
    """Spring Boot gọi để kiểm tra Flask và trạng thái GPU."""
    return jsonify({
        "status": "ok",
        "cuda": torch.cuda.is_available(),
        "device": torch.cuda.get_device_name(0) if torch.cuda.is_available() else "cpu",
        "models_supported": ["oiv7", "world"],
    })


if __name__ == "__main__":
    print("=" * 50)
    print(" Flask AI Service: http://localhost:5000")
    print("=" * 50)
    app.run(debug=False, host="0.0.0.0", port=5000)
