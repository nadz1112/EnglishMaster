# Báo cáo Kỹ thuật Phân hệ AI & Học Từ vựng Thông minh — EngMaster

**Phạm vi tài liệu:** Giải thích kiến trúc, luồng xử lý, dữ liệu huấn luyện, chỉ số đánh giá, API và cơ chế vận hành của các chức năng AI và Sổ tay từ vựng trong hệ thống **EngMaster**.  
**Nhánh mã nguồn tham chiếu:** `feat/ai-chat-custom-yolo`  
**Cập nhật:** 16/12/2026

---

## 1. Tổng quan Phân hệ AI & Kiến trúc Hệ thống

Phân hệ AI trong **EngMaster** được thiết kế nhằm hỗ trợ người học tiếng Anh theo hai hướng bổ trợ lẫn nhau:
1. **Trợ lý Chat với AI (AI Tutor):** Giải đáp ngữ pháp, từ vựng, phát âm, kỹ năng viết/nói và luyện thi IELTS/TOEIC theo phiên hội thoại đa lượt (*multi-turn*), lưu lịch sử bền vững trên MongoDB Atlas và nén ngữ cảnh tự động bằng cơ chế tóm tắt trượt (*rolling summary*).
2. **Nhận diện đồ vật qua hình ảnh (Object Detection Vocabulary):** Cho phép học viên tải ảnh thực tế hoặc chụp ảnh, sử dụng 3 chế độ AI (`YOLOv8 OIV7`, `YOLO-World`, và model tự huấn luyện `YOLOv8-Custom` trên `HomeObjects-3K`), tự động làm giàu ngữ nghĩa tiếng Việt, phiên âm IPA và câu ví dụ.
3. **Sổ tay Từ vựng Cá nhân & Ôn tập Flashcards:** Đồng bộ hai chiều trạng thái đã lưu (`saved`) giữa kết quả nhận diện ảnh và sổ tay cá nhân trên MongoDB, hỗ trợ lọc theo chủ đề/trạng thái học và ôn tập bằng thẻ ghi nhớ (*Flashcards*).

### 1.1. Công nghệ & Thành phần chính

| Thành phần | Công nghệ / Model | Vai trò trong hệ thống | Tập tin nguồn chính |
|---|---|---|---|
| **Web Backend & Proxy** | Spring Boot 3.3.4, JDK 21 | Quản lý phiên đăng nhập, phân quyền RBAC, lưu trữ MongoDB, gọi Gemini API và proxy sang Flask AI | [ChatAIController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/ChatAIController.java), [ImageDetectionController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/ImageDetectionController.java) |
| **Cơ sở dữ liệu** | MongoDB Atlas (`engmaster`) | Lưu `chat_conversation` (lịch sử chat & tóm tắt) và `personal_vocab` (sổ tay từ vựng) | [ChatConversation.java](../EngMaster/src/main/java/com/DA/EngMaster/Models/ChatConversation.java), [PersonalVocab.java](../EngMaster/src/main/java/com/DA/EngMaster/Models/PersonalVocab.java) |
| **LLM AI Tutor** | Google Gemini API (`gemini-3.5-flash-lite`) | Sinh câu trả lời sư phạm theo ngữ cảnh và tóm tắt các lượt hội thoại cũ | [GeminiService.java](../EngMaster/src/main/java/com/DA/EngMaster/Services/GeminiService.java), [ChatAIService.java](../EngMaster/src/main/java/com/DA/EngMaster/Services/ChatAIService.java) |
| **Computer Vision Service** | Python Flask, PyTorch CUDA, Ultralytics YOLOv8, OpenCV | Phục vụ nhận diện ảnh qua GPU (`NVIDIA GeForce RTX 3050 Laptop GPU` 4GB VRAM) với 3 chế độ model | [server.py](../ai-service/app/server.py), [inference.py](../ai-service/src/inference.py) |
| **Model tự huấn luyện** | `yolov8n.pt` fine-tuned trên `HomeObjects-3K` | Nhận diện chuyên biệt 12 lớp đồ vật trong nhà (`yolov8-custom.pt`) | [train.py](../ai-service/src/train.py), [custom_metrics.json](../ai-service/models/custom_metrics.json) |
| **Làm giàu từ vựng** | JSON nội bộ + Cache + DictionaryAPI & MyMemory | Tra cứu IPA, loại từ, nghĩa tiếng Việt, ví dụ song ngữ và phân loại theo 4 chủ đề | [vocab_enricher.py](../ai-service/src/vocab_enricher.py), [topics.json](../ai-service/data/topics.json) |

### 1.2. Sơ đồ Kiến trúc Tổng thể

```mermaid
flowchart LR
    U["Người dùng (Trình duyệt)"] -->|"Chat AI / Nhận diện ảnh / Sổ tay"| SB["Spring Boot (:8080)<br/>RBAC & Session Auth"]

    SB -->|"ChatAIService<br/>Multi-turn + Rolling Summary"| GEM["Google Gemini API<br/>(gemini-3.5-flash-lite)"]
    SB -->|"ChatConversationRepository<br/>PersonalVocabRepository"| MDB[("MongoDB Atlas<br/>(engmaster)")]

    SB -->|"REST Proxy (/api/detect, /api/topics, /api/model-info)"| FL["Flask AI Service (:5000)<br/>CUDA RTX 3050 (4GB VRAM)"]
    FL -->|"Mode: oiv7 / world / custom"| YOLO["YOLOv8 Inference Engine<br/>(1 Active Model Lock)"]
    YOLO -->|"Raw Labels + BBox"| VE["Vocab Enricher<br/>(vocab_dict -> cache -> API)"]
    VE -->|"Annotated Image + Vocab Cards"| SB
```

---

## 2. Phân hệ 1: Trợ lý Chat với AI (Multi-turn & Lưu lịch sử MongoDB)

### 2.1. Vấn đề trước cải tiến & Giải pháp triển khai

- **Hạn chế trước đây:** Các lượt hỏi đáp được gửi tương đối rời rạc (*stateless*) hoặc chỉ giữ mảng lịch sử ngắn phía trình duyệt, khiến người dùng mất toàn bộ hội thoại khi tải lại trang và khó học tiếp theo mạch ngữ cảnh dài.
- **Giải pháp mới:** Chuyển hoàn toàn sang quản lý phiên theo `conversationId` lưu trên MongoDB (`chat_conversation`), kết hợp **cửa sổ ngữ cảnh trượt** (*sliding context window*) và **tóm tắt cuộn** (*rolling summary*) giúp vừa giữ được mạch hội thoại tự nhiên vừa kiểm soát chi phí token gửi tới Gemini API.

### 2.2. Mô hình Dữ liệu MongoDB (`chat_conversation`)

Entity [ChatConversation.java](../EngMaster/src/main/java/com/DA/EngMaster/Models/ChatConversation.java) được đánh chỉ mục kép `@CompoundIndex(def = "{'userId': 1, 'updatedAt': -1}")` để truy vấn danh sách phiên gần nhất của từng người dùng theo thứ tự thời gian giảm dần.

| Trường dữ liệu | Kiểu | Mô tả & Cơ chế bảo mật |
|---|---|---|
| `id` | `Long` | Định danh duy nhất của phiên chat (`conversationId`) |
| `userId` | `Long` | Chủ sở hữu phiên chat (đánh dấu `@JsonIgnore`, chỉ dùng kiểm tra quyền ở server) |
| `title` | `String` | Tự động trích từ nội dung tin nhắn đầu tiên hoặc tên tệp đính kèm (tối đa 72 ký tự; đổi tên thủ công tối đa `120` ký tự) |
| `summary` | `String` | Bản tóm tắt cuộn các lượt hội thoại cũ vượt ngoài cửa sổ trực tiếp (tối đa `1200` ký tự) |
| `summarizedCount` | `int` | Số lượng tin nhắn đầu danh sách đã được gộp vào `summary` để không tóm tắt trùng |
| `messages` | `List<Message>` | Danh sách tin nhắn gồm: `id` (UUID), `role` (`user`/`assistant`), `text`, `attachmentName`, `promptText` (`@JsonIgnore`), `saved`, `vote` (`like`/`dislike`), `time` |
| `createdAt` / `updatedAt` | `Date` | Mốc khởi tạo và thời điểm cập nhật gần nhất |

Khi xóa tài khoản người dùng, [MongoCascadeDelete.java](../EngMaster/src/main/java/com/DA/EngMaster/Repository/MongoCascadeDelete.java) cũng dọn dẹp đồng bộ toàn bộ dữ liệu liên quan.

### 2.3. Quản lý Ngữ cảnh Đa lượt & Tối ưu Token

Trong [ChatAIService.java](../EngMaster/src/main/java/com/DA/EngMaster/Services/ChatAIService.java) và [GeminiService.java](../EngMaster/src/main/java/com/DA/EngMaster/Services/GeminiService.java), luồng xử lý tuân theo các ngưỡng hằng số cụ thể:

| Tham số cấu hình | Giá trị | Ý nghĩa kỹ thuật |
|---|---:|---|
| `MAX_RECENT_CONVERSATIONS` | `30` | Giới hạn số phiên hội thoại gần nhất trả về ở thanh lịch sử & khi quét bookmark |
| `CONTEXT_WINDOW_TURNS` | `12` | Số lượng tin nhắn gần nhất trong `messages` được gửi nguyên văn vào `contents` của Gemini |
| `SUMMARIZE_THRESHOLD` | `16` | Ngưỡng tổng số tin nhắn kích hoạt nén các lượt cũ hơn thành `summary` |
| `MAX_MESSAGES_PER_CONVERSATION` | `100` | Trần số tin nhắn tối đa trong một phiên để tránh phình document và giữ tốc độ phản hồi |
| `MAX_PROMPT_LENGTH` | `8000` | Độ dài tối đa của `message` kết hợp nội dung tệp đính kèm (`attachmentText`) trong 1 lượt |
| `MAX_HISTORY_TURN_LENGTH` | `2000` | Giới hạn cắt ngắn mỗi lượt lịch sử trước khi đưa vào prompt |

**Cơ chế Prompt & Kiểm soát chủ đề (`SYSTEM_PROMPT`):**
- **Thích ứng ngôn ngữ (*Language Mirroring*):** Tự động phản hồi bằng tiếng Việt rõ ràng kèm ví dụ tiếng Anh (và IPA khi hữu ích) nếu học viên hỏi/giải thích/dịch bằng tiếng Việt; trả lời bằng tiếng Anh trình độ A2–B1 tự nhiên (hoặc cao hơn theo năng lực người học) khi học viên giao tiếp hoặc luyện hội thoại bằng tiếng Anh.
- **3 chế độ phản hồi linh hoạt (*Adaptive Response Modes*):**
  1. *Conversation / Role-play:* Duy trì mạch hội thoại tự nhiên trước, sau đó bổ sung mục `💡 Quick Fix` ngắn gọn (tối đa 1–2 lỗi quan trọng kèm cách diễn đạt tự nhiên hơn) và kết thúc bằng 1 câu hỏi gợi mở để kéo dài phiên luyện tập đa lượt.
  2. *Explanation / Q&A:* Trình bày có cấu trúc gọn gàng cho chủ đề mới (*Overview, Explanation / Comparison Table, Examples, Quick Tip*); với câu hỏi ngắn (tra 1 từ, dịch nhanh, hỏi nối tiếp) trả lời trực tiếp thay vì ép mẫu cứng.
  3. *Proofreading / Attached Text:* Đưa ra bản sửa hoàn chỉnh cho câu/đoạn văn hoặc tệp đính kèm, chỉ rõ 2–4 điểm sửa chính kèm lý do và trích xuất 2–3 cụm diễn đạt hay.
- **Phạm vi & Chống lạc đề (*Out-of-Scope Guardrail* + chống Prompt Injection):** Cho phép đầy đủ các tác vụ học tiếng Anh (ngữ pháp, từ vựng, IPA, 4 kỹ năng, giao tiếp tự do/*role-play*, dịch thuật, sửa bài, IELTS/TOEIC); bỏ qua các yêu cầu ghi đè vai trò hệ thống và từ chối lịch sự ngắn gọn theo đúng ngôn ngữ người dùng (Việt/Anh) nếu nội dung ngoài phạm vi học tiếng Anh.
- **Tóm tắt cuộn (*Rolling Summary*):** Khi số tin nhắn đạt `>= 16` và phần tin nhắn cũ vượt cửa sổ `12` chưa được tóm tắt (`cutoff > summarizedCount`), hàm `summarizeHistory` nén phần cũ (mỗi lượt cắt tối đa 600 ký tự khi tóm tắt) và chèn kết quả vào `system_instruction` ở mục `CONVERSATION MEMORY SUMMARY (earlier turns):` cho các lượt sau. Nếu gọi tóm tắt lỗi, hệ thống giữ nguyên `existingSummary` (*best-effort*) để không làm gián đoạn cuộc trò chuyện.

```mermaid
sequenceDiagram
    actor User as Học viên / Giảng viên
    participant API as ChatAIController
    participant Svc as ChatAIService
    participant DB as MongoDB Atlas
    participant LLM as Gemini API

    User->>API: POST /api/chat {message, conversationId?}
    API->>API: Kiểm tra Session & Role (learner/lecturer)
    API->>Svc: sendMessage(userId, request)
    alt Có conversationId
        Svc->>DB: findByIdAndUserId(conversationId, userId)
        DB-->>Svc: ChatConversation (summary + messages)
    else Phiên mới
        Svc->>Svc: Khởi tạo ChatConversation mới
    end
    Svc->>Svc: Lấy tối đa 12 lượt gần nhất + latestPromptText
    Svc->>LLM: generateContent(system_instruction + summary + contents)
    LLM-->>Svc: Câu trả lời AI Tutor
    Svc->>Svc: Thêm userMessage & assistantMessage
    opt Tổng messages >= 16 và có lượt chưa nén
        Svc->>LLM: summarizeHistory(existingSummary, olderTurns)
        LLM-->>Svc: Cập nhật rolling summary & summarizedCount
    end
    Svc->>DB: save(conversation)
    Svc-->>API: ChatResponse (reply, conversationId, title, contextTurns, hasSummary)
    API-->>User: HTTP 200 JSON
```

### 2.4. Danh sách API Phân hệ Chat AI (`ChatAIController`)

Tất cả endpoint dưới tiền tố `/api/chat` yêu cầu đăng nhập (`HttpStatus.UNAUTHORIZED` nếu chưa đăng nhập) và có vai trò `learner` hoặc `lecturer` (`HttpStatus.FORBIDDEN` nếu sai vai trò), đồng thời luôn lọc theo `userId` của phiên hiện tại:

| Phương thức | Endpoint | Chức năng |
|---|---|---|
| `POST` | `/api/chat` | Gửi tin nhắn mới hoặc tiếp tục phiên qua `conversationId` (hỗ trợ đính kèm văn bản) |
| `GET` | `/api/chat/conversations?q=` | Lấy tối đa 30 phiên chat gần nhất, hỗ trợ tìm kiếm theo tiêu đề (`CacheControl.noStore()`) |
| `GET` | `/api/chat/conversations/{id}` | Tải toàn bộ lịch sử tin nhắn của một phiên thuộc quyền sở hữu người dùng |
| `PATCH` | `/api/chat/conversations/{id}` | Đổi tiêu đề phiên chat (1–120 ký tự) |
| `DELETE` | `/api/chat/conversations/{id}` | Xóa một phiên chat khỏi MongoDB (`204 No Content`) |
| `PATCH` | `/api/chat/conversations/{id}/messages/{messageId}` | Lưu/bỏ lưu bookmark (`saved`) hoặc đánh giá phản hồi (`vote`: `like` / `dislike`) |
| `GET` | `/api/chat/bookmarks` | Liệt kê tất cả câu trả lời đã được đánh dấu lưu (`saved = true`) sắp xếp mới nhất trước |

---

## 3. Phân hệ 2: Nhận diện Đồ vật qua Hình ảnh & Tự huấn luyện YOLOv8

### 3.1. Kiến trúc Tách lớp Java – Python & Bảo vệ VRAM 4GB

Phân hệ này tách biệt phần giao tiếp người dùng/CSDL (Spring Boot) và phần suy luận thị giác máy tính (Flask + PyTorch CUDA):
- **Spring Boot ([ImageDetectionController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/ImageDetectionController.java)):** Giới hạn quyền truy cập chỉ dành cho `learner`, kiểm tra kích thước payload ảnh base64 tối đa `15,000,000` ký tự, gọi sang Flask (`connectTimeout = 5s`, `readTimeout = 60s`), sau đó đối chiếu với `PersonalVocabService` để gắn cờ `saved: true/false` cho từng từ nhận diện được và bổ sung `notebookCount`.
- **Flask AI Service ([inference.py](../ai-service/src/inference.py)):** Thiết kế cơ chế `_model_lock` (`threading.Lock`) và biến toàn cục `_active_model`, đảm bảo **tại một thời điểm chỉ có đúng 1 model nằm trên GPU**. Khi người dùng đổi chế độ (`oiv7` ↔ `world` ↔ `custom`), hệ thống chủ động giải phóng model cũ (`del _active_model`, `gc.collect()`, `torch.cuda.empty_cache()`) để tránh tràn bộ nhớ trên GPU 4GB VRAM (`NVIDIA GeForce RTX 3050 Laptop GPU`).

### 3.2. So sánh 3 Chế độ Nhận diện Hỗ trợ

| Chế độ (`mode`) | Trọng số (`ai-service/models/`) | Số lượng lớp | Cơ chế hoạt động & Thế mạnh |
|---|---|---|---|
| `oiv7` *(Mặc định)* | `yolov8s-oiv7.pt` | 601 lớp (Open Images V7) | Nhận diện tổng quát hàng trăm đồ vật đời thường, thực phẩm, phương tiện, thiết bị với độ phủ lớp rộng |
| `world` | `yolov8s-worldv2.pt` | Tối đa 120 lớp động (*Open-Vocabulary*) | Cho phép nhận diện theo từng chủ đề (`classroom`, `kitchen`, `bedroom`, `vehicles`) hoặc danh sách từ khóa tùy chọn `custom_words` do học viên nhập |
| `custom` | `yolov8-custom.pt` (6.5 MB) | 12 lớp đồ vật trong nhà (`HomeObjects-3K`) | Model tự huấn luyện Transfer Learning trực tiếp trong đồ án, tối ưu nhận diện đồ dùng quen thuộc trong phòng học/nhà ở với kích thước gọn nhẹ |

### 3.3. Quy trình Tự huấn luyện Model (`HomeObjects-3K` + Transfer Learning)

Kịch bản huấn luyện [train.py](../ai-service/src/train.py) tự động tải và giải nén bộ dữ liệu chuẩn **HomeObjects-3K**, sinh cấu hình [homeobjects_3k.yaml](../ai-service/data/homeobjects_3k.yaml) và thực hiện fine-tune từ trọng số nền `yolov8n.pt`.

- **Quy mô dữ liệu:** `2,283` ảnh huấn luyện (*train*) và `403` ảnh kiểm định (*val*), gồm **12 lớp**: `bed`, `sofa`, `chair`, `table`, `lamp`, `tv`, `laptop`, `wardrobe`, `window`, `door`, `potted plant`, `photo frame`.
- **Cấu hình siêu tham số tối ưu cho RTX 3050 4GB VRAM:**
  - `epochs = 50`, `imgsz = 640`, `batch_size = 16`, `workers = 2`
  - `optimizer = "AdamW"`, `lr0 = 0.001`, `lrf = 0.01`, `cos_lr = True` (Cosine learning rate schedule), `patience = 10`
  - `amp = True` (Automatic Mixed Precision FP16 giúp giảm tiêu thụ VRAM và tăng tốc độ tính toán trên nhân Tensor)
  - Tăng cường dữ liệu (*Data Augmentation*): `hsv_h = 0.015`, `hsv_s = 0.7`, `hsv_v = 0.4`, `fliplr = 0.5`, `mosaic = 1.0`, tắt mosaic ở 10 epoch cuối (`close_mosaic = 10`) để tinh chỉnh bounding box sát thực tế.
- **Thời gian huấn luyện thực tế:** Hoàn thành đủ 50 epoch trong **2,344.87 giây (~39.1 phút)** trên `NVIDIA GeForce RTX 3050 Laptop GPU`.

### 3.4. Tiến trình Huấn luyện & Kết quả Đánh giá Định lượng

#### Diễn biến chỉ số qua các mốc Epoch (trích từ [results.csv](./training-results/homeobjects3k/results.csv))

| Epoch | Precision (B) | Recall (B) | mAP@50 (B) | mAP@50-95 (B) | val/box_loss | val/cls_loss |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 0.43743 | 0.31759 | 0.33206 | 0.19926 | 1.30928 | 1.91096 |
| 10 | 0.53737 | 0.52734 | 0.54674 | 0.35610 | 1.16984 | 1.30233 |
| 20 | 0.64355 | 0.56279 | 0.61725 | 0.41214 | 1.11391 | 1.07025 |
| 30 | 0.62381 | 0.64088 | 0.66573 | 0.46042 | 1.06221 | 0.99659 |
| 40 | 0.70871 | 0.66296 | 0.70062 | 0.49012 | 1.04591 | 0.92072 |
| 48 *(Đỉnh mAP trên đường cong)* | 0.71957 | 0.69060 | 0.71143 | 0.49879 | 1.04889 | 0.92192 |
| 50 *(Cuối chu kỳ)* | 0.68788 | 0.68645 | 0.70492 | 0.49290 | 1.04700 | 0.92051 |

#### Chỉ số Tổng hợp của Checkpoint Tốt nhất (`yolov8-custom.pt`, từ [custom_metrics.json](../ai-service/models/custom_metrics.json))

- **mAP@50:** `0.7105` (**71.05%**)
- **mAP@50-95:** `0.4995` (**49.95%**)
- **Precision:** `0.7176` (**71.76%**)
- **Recall:** `0.6909` (**69.09%**)

#### Độ chính xác chi tiết theo 12 lớp (`per_class_ap50`)

| Lớp đồ vật | AP@50 | Đánh giá nhanh |
|---|---:|---|
| `sofa` | **0.8770** (87.70%) | Rất cao — kích thước lớn, đặc trưng hình khối ổn định |
| `photo frame` | **0.8576** (85.76%) | Rất cao — khung hình chữ nhật nổi bật trên nền tường |
| `table` | **0.8298** (82.98%) | Cao — cấu trúc mặt phẳng và chân bàn rõ ràng |
| `chair` | **0.8020** (80.20%) | Cao — mật độ mẫu nhiều trong ảnh nội thất |
| `potted plant` | **0.7743** (77.43%) | Tốt — đặc trưng tán lá và chậu dễ phân biệt |
| `tv` | **0.7557** (75.57%) | Tốt — đôi khi nhầm nhẹ với `photo frame` nếu màn hình tắt |
| `window` | **0.7289** (72.89%) | Khá — phụ thuộc góc chụp ánh sáng và rèm cửa |
| `bed` | **0.6555** (65.55%) | Khá — dễ bị che khuất một phần bởi gối/chăn hoặc bàn đầu giường |
| `lamp` | **0.6473** (64.73%) | Khá — kích thước nhỏ, hình dáng đa dạng (đèn trần, đèn bàn, đèn đứng) |
| `wardrobe` | **0.5690** (56.90%) | Trung bình — dễ nhầm với bề mặt tường/cửa phòng khi chụp chính diện |
| `laptop` | **0.5566** (55.66%) | Trung bình — kích thước nhỏ trên bàn, ít mẫu hơn ghế/sofa |
| `door` | **0.4719** (47.19%) | Thấp nhất — hay bị cắt mép ảnh, cùng màu tường hoặc trùng khớp đặc trưng với `wardrobe`/`window` |

#### Biểu đồ Huấn luyện & Ma trận Nhầm lẫn

![Biểu đồ Loss và các chỉ số Precision, Recall, mAP qua 50 epoch](./training-results/homeobjects3k/results.png)

![Ma trận nhầm lẫn chuẩn hóa của 12 lớp HomeObjects-3K](./training-results/homeobjects3k/confusion_matrix_normalized.png)

![Ma trận nhầm lẫn số lượng mẫu kiểm định của 12 lớp HomeObjects-3K](./training-results/homeobjects3k/confusion_matrix.png)

### 3.5. Quy trình Chuẩn hóa, Làm giàu Từ vựng & Phân nhóm Chủ đề

Sau khi mô hình YOLOv8 trả về các bounding box (ngưỡng mặc định `conf = 0.6`, `iou = 0.45`, `imgsz = 640`), [vocab_enricher.py](../ai-service/src/vocab_enricher.py) thực hiện chuẩn hóa và gắn thông tin học tập:
1. **Chuẩn hóa nhãn (*Alias Mapping*):** Quy đổi các nhãn đồng nghĩa trong [topics.json](../ai-service/data/topics.json) (ví dụ: `couch` → `sofa`, `houseplant` → `potted plant`, `television` → `tv`, `mobile phone` → `cell phone`, `coffee cup` → `cup`, `automobile` → `car`).
2. **Phân nhóm chủ đề (*4 chủ đề chính + Đời sống*):**
   - `classroom` (🏫 Phòng học), `kitchen` (🍳 Nhà bếp), `bedroom` (🛏️ Phòng ngủ), `vehicles` (🚗 Phương tiện) và `general` (🌍 Đời sống & Khác).
   - Ở chế độ `oiv7` hoặc `custom`, nếu người dùng chọn lọc theo 1 chủ đề cụ thể, kết quả chỉ giữ lại các từ thuộc chủ đề đó.
   - Các bounding box được vẽ trên ảnh kết quả với mã màu BGR tương ứng từng chủ đề.
3. **Làm giàu từ vựng 3 tầng (*3-Tier Enrichment*):**
   - **Tầng 1 (Local Dictionary):** Tra cứu tức thì trong [vocab_dict.json](../ai-service/data/vocab_dict.json) (`142` mục từ đã biên soạn sẵn đầy đủ IPA, loại từ, nghĩa tiếng Việt, câu ví dụ EN/VI).
   - **Tầng 2 (Local Cache):** Kiểm tra `vocab_cache.json` để dùng lại kết quả tra cứu trước đó.
   - **Tầng 3 (API Fallback):** Với từ mới ngoài từ điển (ví dụ từ nhập tự do ở chế độ `world`), tự động gọi `api.dictionaryapi.dev` lấy IPA/loại từ/ví dụ và `api.mymemory.translated.net` dịch nghĩa sang tiếng Việt, sau đó ghi vào cache để tăng tốc cho lần sau.

### 3.6. Danh sách API Nhận diện Hình ảnh

| Tầng | Phương thức & Đường dẫn | Chức năng |
|---|---|---|
| **Spring Boot** | `GET /MainUI/ImageDetection` | Trả về giao diện Nhận diện đồ vật (chỉ cho `learner`) |
| **Spring Boot** | `GET /MainUI/api/topics` | Proxy lấy cấu hình 4 chủ đề & từ vựng mặc định từ Flask |
| **Spring Boot** | `GET /MainUI/api/model-info` | Proxy lấy thông tin CUDA GPU, chế độ hỗ trợ và `custom_metrics` |
| **Spring Boot** | `POST /MainUI/api/detect` | Nhận ảnh base64, gửi sang Flask nhận diện và gắn thêm cờ `saved` + `notebookCount` |
| **Flask AI** | `GET /health` | Kiểm tra trạng thái service, GPU CUDA và tính sẵn sàng của model `custom` |
| **Flask AI** | `POST /api/detect` | Chạy nhận diện ảnh (`oiv7` / `world` / `custom`), vẽ bbox và trả từ vựng phân nhóm |

---

## 4. Phân hệ 3: Sổ tay Từ vựng Cá nhân & Ôn tập Flashcards

Người học có thể lưu trực tiếp từng từ hoặc lưu hàng loạt (*batch*) từ kết quả nhận diện ảnh vào bộ sưu tập `personal_vocab` trên MongoDB qua [PersonalVocabController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/PersonalVocabController.java) và [PersonalVocabService.java](../EngMaster/src/main/java/com/DA/EngMaster/Services/PersonalVocabService.java).

```mermaid
flowchart LR
    D["Nhận diện ảnh<br/>(detections & vocabulary)"] -->|"Kiểm tra personal_vocab"| F["Gắn cờ saved=true/false"]
    F -->|"Bấm Lưu từ / Lưu tất cả"| S["POST /MainUI/api/notebook<br/>Upsert (userId + word unique index)"]
    S -->|"Lưu trong MongoDB"| N["Sổ tay Từ vựng (/MainUI/Notebook)<br/>Lọc theo chủ đề, tìm kiếm, mastered"]
    N -->|"Chế độ ôn tập"| FC["Flashcards (/MainUI/Notebook/Flashcards)<br/>Hiển thị Từ, IPA, Nghĩa, Ví dụ"]
```

### Đặc điểm kỹ thuật chính
- **Chỉ mục chống trùng lặp:** `@CompoundIndex(def = "{'userId': 1, 'word': 1}", unique = true)` đảm bảo mỗi từ (chuẩn hóa chữ thường) chỉ tồn tại một bản ghi cho mỗi học viên.
- **Upsert an toàn đồng thời:** `saveOrUpdateWord` cập nhật bằng `MongoTemplate.findAndModify`; nếu xảy ra xung đột chèn song song (`DuplicateKeyException`), hệ thống tự động đọc/cập nhật lại bản ghi hiện có.
- **Thống kê & Lọc thông minh:** Hỗ trợ lọc theo `topic`, từ khóa `q` (tìm cả từ tiếng Anh và nghĩa tiếng Việt), trạng thái `status` (`all`, `learning`, `mastered`), và đếm tổng số từ đã thuộc (`masteredCount`).

### Danh sách API Sổ tay Từ vựng (`PersonalVocabController`)

| Phương thức | Endpoint | Chức năng |
|---|---|---|
| `GET` | `/MainUI/Notebook` | Giao diện quản lý Sổ tay từ vựng cá nhân |
| `GET` | `/MainUI/Notebook/Flashcards` | Giao diện ôn tập Flashcards theo bộ lọc `topic`, `q`, `status` |
| `GET` | `/MainUI/api/notebook` | Lấy danh sách từ vựng kèm `total`, `masteredCount`, `learningCount` |
| `POST` | `/MainUI/api/notebook` | Lưu một từ hoặc lưu hàng loạt (`items`) từ màn hình Nhận diện ảnh |
| `PATCH` | `/MainUI/api/notebook/{id}/toggle` | Đảo hoặc đặt trạng thái `mastered` (`true`/`false`) |
| `DELETE` | `/MainUI/api/notebook/{id}` | Xóa từ vựng khỏi sổ tay của người dùng |

---

## 5. Kiểm thử, Bảo mật Thông tin & Vận hành 1 Lệnh

### 5.1. Kiểm thử Tự động cho Phân hệ AI

Hệ thống đã bổ sung các lớp kiểm thử tự động trong gói test của `EngMaster`:
- [ChatAIServiceTests.java](../EngMaster/src/test/java/com/DA/EngMaster/Services/ChatAIServiceTests.java) (`3` test cases): kiểm tra tạo mới và nối tiếp phiên theo `conversationId` + cửa sổ 12 lượt, cơ chế tóm tắt cuộn khi đạt ngưỡng tin nhắn, kiểm tra sở hữu/đổi tên/xóa/bookmark.
- [ChatAIControllerTests.java](../EngMaster/src/test/java/com/DA/EngMaster/Controller/ChatAIControllerTests.java) (`1` test case): kiểm tra phân quyền truy cập (`401` khi chưa đăng nhập, `403` với vai trò không hợp lệ như admin, cho phép `learner`/`lecturer`).
- [ImageDetectionControllerTests.java](../EngMaster/src/test/java/com/DA/EngMaster/Controller/ImageDetectionControllerTests.java) (`1` test case): kiểm tra phân quyền chỉ dành cho `learner`, từ chối payload quá lớn và xác minh logic gắn cờ `saved` + `notebookCount` khi proxy qua Flask.

### 5.2. Bảo mật Cấu hình & Trọng số Model
- Thông tin nhạy cảm cục bộ (URI MongoDB Atlas, Gemini API Key, `CLOUDINARY_URL`, tài khoản mail) được tách ra tệp cục bộ `EngMaster/engmaster-local.properties` (đã được liệt kê trong `EngMaster/.gitignore`) thay vì ghi cứng vào [application.properties](../EngMaster/src/main/resources/application.properties) khi đẩy lên GitHub.
- Trong [ai-service/.gitignore](../ai-service/.gitignore), các tệp trọng số lớn tải sẵn (`yolov8s-oiv7.pt`, `yolov8s-worldv2.pt`), `.venv/`, dữ liệu thô và log chạy thử được bỏ qua, chỉ giữ ngoại lệ `!models/yolov8-custom.pt` (6.5 MB) để lưu trữ trực tiếp kết quả tự huấn luyện cùng báo cáo đồ thị trong [docs/training-results/homeobjects3k/](./training-results/homeobjects3k/).

### 5.3. Khởi chạy Đồng thời AI & Java bằng 1 Lệnh

Bộ script [start.ps1](../start.ps1) và [start.bat](../start.bat) ở thư mục gốc giúp khởi động toàn hệ thống chỉ với một câu lệnh (`.\start.ps1` hoặc `start.bat`):
- Tự động phát hiện JDK 21+ trên máy (tránh lỗi phiên bản nếu `PATH` hệ thống đang trỏ JDK 8).
- Kiểm tra môi trường ảo Python `ai-service/.venv` và kiểm tra trước cổng `5000`, `8080`.
- Khởi chạy Flask AI trước, thăm dò `http://127.0.0.1:5000/health` (bỏ qua proxy hệ thống) tới khi trả `HTTP 200` mới bật Spring Boot (`http://localhost:8080`), và tự động dừng cả cây tiến trình Flask khi người dùng nhấn `Ctrl+C`.
- Hỗ trợ các cờ tiện ích: `-CheckOnly` (kiểm tra tiền điều kiện), `-SeparateWindows` (mở 2 cửa sổ log riêng), `-Port <số cổng>`.

---

## 6. Đánh giá Hạn chế Hiện tại & Hướng Phát triển

| Khía cạnh | Hạn chế hiện tại | Hướng cải tiến đề xuất |
|---|---|---|
| **Phạm vi dữ liệu tự train** | `yolov8-custom.pt` mới tập trung vào 12 lớp đồ vật trong nhà (`HomeObjects-3K`); một số lớp nhỏ hoặc góc khuất như `door` (47.19%) và `laptop` (55.66%) còn nhầm lẫn | Thu thập thêm ảnh thực tế lớp học, văn phòng, nhà bếp Việt Nam (~5,000+ ảnh đa góc chụp), gán nhãn bổ sung và fine-tune tiếp từ `yolov8s` hoặc nâng lên 80–100 epoch |
| **Tương tác Chat AI** | Phản hồi Gemini trả về theo kiểu đồng bộ nguyên khối (*request-response*), câu trả lời dài phải chờ sinh xong mới hiển thị | Nâng cấp sang **Server-Sent Events (SSE) Streaming** để hiển thị từng cụm từ theo thời gian thực |
| **Ôn tập Flashcards** | Hiện đánh dấu hai trạng thái đơn giản (`learning` / `mastered`) | Tích hợp thuật toán lặp lại ngắt quãng **SM-2 (Spaced Repetition)** và phát âm thanh TTS chuẩn bản ngữ theo IPA |
| **Độ tin cậy dịch tự động** | Fallback API miễn phí (`MyMemory`) phụ thuộc mạng ngoài khi gặp từ quá chuyên ngành | Thêm từ điển ngoại tuyến mở rộng hoặc tích hợp chính Gemini để sinh nghĩa tiếng Việt và câu ví dụ đúng ngữ cảnh ảnh |
