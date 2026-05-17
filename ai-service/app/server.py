# ============================================================
# FILE: ai-service/app/server.py
# Chỉ khác bản VSCode ở dòng sys.path
# ============================================================

import sys
import os

# Trỏ đúng tới ai-service/src/
sys.path.append(os.path.join(os.path.dirname(__file__), "..", "src"))

from flask import Flask, request, jsonify, render_template
from flask_cors import CORS
from inference import predict

# Định nghĩa đường dẫn tuyệt đối
SPRING_BOOT_TEMPLATES = "D:/StudyMaterials/DACN1/code/DACN1-main/EngMaster/src/main/resources/templates"

# Ép Flask nhận diện thư mục chứa template bên đồ án Java Spring Boot
app = Flask(__name__, template_folder=SPRING_BOOT_TEMPLATES)
CORS(app)

@app.route("/api/detect", methods=["POST"])
def detect():
    try:
        data         = request.get_json()
        image_base64 = data.get("image")
        confidence   = float(data.get("confidence", 0.4))

        if not image_base64:
            return jsonify({"success": False, "error": "Thiếu dữ liệu ảnh"}), 400

        result = predict(image_base64, confidence_threshold=confidence)

        if "error" in result:
            return jsonify({"success": False, "error": result["error"]}), 500

        return jsonify({"success": True, **result})

    except Exception as e:
        return jsonify({"success": False, "error": str(e)}), 500

# ROUTE: Trang chủ - Trỏ đến file HTML mới
# ============================================================
@app.route("/")
def index():
    """Phục vụ trang HTML giao diện nhận diện ảnh mới."""
    # Bạn phải điền đường dẫn tính từ bên trong thư mục templates/
    return render_template("MainUI/ImageDetection.html")

@app.route("/health", methods=["GET"])
def health():
    """Spring Boot gọi để kiểm tra Flask còn sống."""
    return jsonify({"status": "ok"})

if __name__ == "__main__":
    print("=" * 45)
    print(" Flask AI Service: http://localhost:5000")
    print("=" * 45)
    app.run(debug=False, host="0.0.0.0", port=5000)