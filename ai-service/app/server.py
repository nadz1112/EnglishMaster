# ============================================================
# FILE: ai-service/app/server.py
# ============================================================

import hmac
import os
import sys

# Trỏ đúng tới ai-service/src/
sys.path.append(os.path.join(os.path.dirname(__file__), "..", "src"))

from flask import Flask, jsonify, render_template, request
from inference import get_model_info, predict
from vocab_enricher import get_topics_config

SPRING_BOOT_TEMPLATES = os.path.abspath(
    os.path.join(os.path.dirname(__file__), "..", "..", "EngMaster", "src", "main", "resources", "templates")
)

app = Flask(__name__, template_folder=SPRING_BOOT_TEMPLATES)


def _expected_service_key():
    return os.environ.get("AI_SERVICE_KEY", "engmaster-local-ai-secret")


@app.before_request
def require_service_key():
    if request.method == "GET" and request.path == "/health":
        return None
    expected = _expected_service_key()
    provided = request.headers.get("X-AI-Service-Key", "")
    if not expected or not hmac.compare_digest(provided, expected):
        return jsonify({"success": False, "error": "Unauthorized"}), 401
    return None


@app.route("/api/topics", methods=["GET"])
def topics():
    """Trả về danh sách 4 chủ đề học tập và từ vựng mặc định."""
    return jsonify({"success": True, **get_topics_config()})


@app.route("/api/model-info", methods=["GET"])
def model_info():
    """Trả về thông tin phần cứng, chế độ AI hỗ trợ và chỉ số model tự huấn luyện."""
    return jsonify({"success": True, **get_model_info()})


@app.route("/api/detect", methods=["POST"])
def detect():
    try:
        data = request.get_json(silent=True) or {}
        image_base64 = data.get("image")
        try:
            confidence = float(data.get("confidence", 0.6))
        except (TypeError, ValueError):
            return jsonify({"success": False, "error": "Ngưỡng độ tin cậy không hợp lệ"}), 400
        if not 0.05 <= confidence <= 0.95:
            return jsonify({"success": False, "error": "Ngưỡng độ tin cậy phải trong khoảng 0.05 - 0.95"}), 400

        mode = data.get("mode", "oiv7")
        topic = data.get("topic", "all")
        custom_words = data.get("custom_words")

        if not isinstance(image_base64, str) or not image_base64.strip():
            return jsonify({"success": False, "error": "Thiếu dữ liệu ảnh"}), 400

        result = predict(
            image_base64,
            confidence_threshold=confidence,
            mode=mode,
            topic=topic,
            custom_words=custom_words,
            allow_file_path=False,
        )

        if "error" in result:
            status_code = result.pop("status_code", 500)
            return jsonify({"success": False, **result}), status_code

        return jsonify({"success": True, **result})

    except FileNotFoundError as e:
        return jsonify({"success": False, "error": str(e)}), 503
    except Exception as e:
        return jsonify({"success": False, "error": str(e)}), 500


@app.route("/")
def index():
    return render_template("MainUI/ImageDetection.html")


@app.route("/health", methods=["GET"])
def health():
    """Spring Boot gọi để kiểm tra Flask và trạng thái GPU."""
    info = get_model_info()
    return jsonify({
        "status": "ok",
        "cuda": info["cuda"],
        "device": info["device"],
        "models_supported": info["models_supported"],
        "custom_available": info["custom_available"],
    })


if __name__ == "__main__":
    host = os.environ.get("AI_SERVICE_HOST", "127.0.0.1")
    print("=" * 50)
    print(f" Flask AI Service: http://{host}:5000")
    print("=" * 50)
    app.run(debug=False, host=host, port=5000)
