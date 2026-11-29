# Báo Cáo Đối Chiếu & Góp Ý Chỉnh Sửa Sơ Đồ Phân Tích Thiết Kế Hệ Thống (EngMaster / MasterEnglish)

* **Tài liệu đối chiếu:**
  * File sơ đồ gốc (`original.drawio`, 6 trang: `usecase`, `activity`, `sequence`, `usecasedetail`, `Page-5`, `TTDN`) tải từ link Google Drive được cung cấp *(giữ nguyên hoàn toàn, không chỉnh sửa trên file gốc)*.
  * Đặc tả chức năng: [danh-sach-yeu-cau-chuc-nang.md](file:///d:/DACN1-main/doc/danh-sach-yeu-cau-chuc-nang.md).
  * Mã nguồn thực tế hiện tại trên nhánh `develop`: Spring Boot (`EngMaster`) + Python Flask AI Service (`ai-service`).
* **Sản phẩm chỉnh sửa mới đi kèm:** [EngMaster-PTTKHT-fixed.drawio](file:///d:/DACN1-main/doc/EngMaster-PTTKHT-fixed.drawio) gồm **9 trang** vector đã chuẩn hóa UML 2.5 (bao gồm đầy đủ các sơ đồ trong Mục lục báo cáo + các phân hệ mới), định tuyến tránh chồng lấn mũi tên và đồng bộ với mã nguồn mới nhất.

---

## 1. Tổng quan các điểm lệch lớn giữa Sơ đồ gốc, Đặc tả và Mã nguồn hiện tại

| Khía cạnh | Trong sơ đồ gốc (`original.drawio`) | Trong mã nguồn thực tế (`EngMaster` + `ai-service`) | Mức độ ảnh hưởng |
| :--- | :--- | :--- | :---: |
| **Cơ sở dữ liệu** | Giả định CSDL quan hệ (SQL): dùng câu truy vấn `SELECT * FROM ...`, `INSERT INTO progress`, thực thể `e_Person`, `DB_User`, `e_Pogress`. | Sử dụng **MongoDB** (`engmaster`) với **13 collection `@Document`**: `user`, `course`, `session` (nhúng `LessonVideo`), `vocab`, `grammar`, `lesson_audio`, `lesson_question`, `lesson_score`, `test`, `quizz`, `progress` (nhúng `CurrentSessionDetails`, `CurrentTestDetails`, `testResults`), `become_lec_request`, `personal_vocab`. | **Rất cao** |
| **AI Nhận diện đồ vật** | Chỉ mô tả `YOLOv8n` cũ, 1 bước tải ảnh trả về tên tiếng Anh đơn giản. | Kiến trúc lai **YOLOv8 OIV7 (`yolov8s-oiv7.pt`, 601 lớp) + YOLO-World (`yolov8s-worldv2.pt` + CLIP `ViT-B/32` + từ khóa tùy chỉnh)** qua Flask (`server.py`, `inference.py`, `vocab_enricher.py`), hỗ trợ tải ảnh & Camera, 4 chủ đề học tập (`classroom`, `kitchen`, `bedroom`, `vehicles`) + `all`, ngưỡng mặc định **60%**, trả Bounding Box + IPA + loại từ + nghĩa tiếng Việt + câu ví dụ EN/VI. | **Rất cao** |
| **Sổ tay từ vựng cá nhân** | Hoàn toàn chưa có trong mọi sơ đồ Use Case, Activity, Sequence. | Có đầy đủ `PersonalVocab`, `PersonalVocabController`, `Notebook.html`, `NotebookFlashcards.html`: lưu từng từ/hàng loạt từ kết quả nhận diện, lọc theo chủ đề/từ khóa/trạng thái đã thuộc (`mastered`), xóa từ, ôn tập Flashcard sổ tay. | **Rất cao** |
| **Phân quyền AI Nhận diện & Giọng nói** | Use Case trang 1 gắn AI/Chat/Tra từ vào actor chung `User`; tài liệu đặc tả bảng 1.3 ghi Giảng viên được dùng Nhận diện AI. | Trong code thực tế (`ImageDetectionController`, `PersonalVocabController`), `/MainUI/ImageDetection` và `/MainUI/Notebook` **chỉ cho phép `learner`** (`isLearner`). `VoiceToText` & `TextToVoice` trong `TranslateController` hiện chuyển hướng sang `/MainUI/Translate` (`TranslationService` + Web Speech API). | **Cao** |
| **Quản lý khóa học & Bài học đa kỹ năng** | Mới dừng ở mức thêm/sửa/xóa khóa học, chương, test cơ bản; có Use Case `Tải về bài giảng` không tồn tại. | Đã mở rộng thành `CourseStudioController` và `TeacherDashboard`: quản lý cover Cloudinary/ảnh, video bài giảng (`LessonVideo` Cloudinary/GridFS), audio (`LessonAudioController`), bài tập Đọc/Nghe (`LessonQuestion`, `LessonExerciseController` -> `LessonScore`), từ vựng (`Vocab`), ngữ pháp (`Grammar`), lưu khóa học (`savedCourseIds`). | **Cao** |
| **Quản lý tài khoản & Duyệt giảng viên (Admin)** | Trang 1 ghi `Gửi cảnh cáo`, `Khóa tài khoản`; Sequence `Become a lecturer` gộp luôn bước duyệt của Admin vào luồng đồng bộ khi Học viên nộp đơn; tạo bảng `Lecturer` riêng. | Trong code (`AdminAccounts`, `ViewUserUiController`, `DeleteUserUiController`, `LecturerApplicationController`, `RequestServiceImp`): Admin xem/tạo/sửa/xóa tài khoản `learner`/`lecturer` (không có khóa tài khoản hay cảnh cáo). Khi duyệt đơn (`POST /AcceptRequest/{id}`), hệ thống đổi `user.role = "lecturer"` và xóa bản ghi `become_lec_request`, không có collection `Lecturer` riêng. | **Cao** |
| **Kiến trúc Chat AI, Grammar Check, Tra từ** | Vẽ Controller tự phân tích text trước khi gọi AI (`ChatAI`), hoặc `CheckGrammar` qua Backend Controller, `LookUpVocab` qua `VocabAPI` phía server. | `ChatAIController` -> `ChatAIService` (kèm tối đa 8 lượt hội thoại) -> `GeminiService` gửi thẳng prompt ràng buộc phạm vi tiếng Anh tới **Gemini API** (Gemini tự từ chối câu hỏi ngoài lề). `CheckGrammar.js` gọi trực tiếp **LanguageTool API** từ trình duyệt (kèm đính kèm `.txt` và SpeechRecognition). `CheckVocab.js` gọi song song `/MainUI/CheckVocab/translation` (`VietnameseDictionary`) và `api.dictionaryapi.dev`. | **Trung bình - Cao** |

---

## 2. Phân tích chi tiết các lỗi trên từng trang của file gốc

### Trang 1: `usecase` (Use Case tổng quát)
1. **Sai hướng mũi tên tổng quát hóa (Generalization) giữa các Actor:**
   * Mũi tên `User -> Lecturer` và `User -> Learner` đang trỏ từ cha (`User`) xuống con (`Lecturer`, `Learner`). Theo chuẩn UML, quan hệ kế thừa phải dùng mũi tên tam giác rỗng **từ lớp con (`Learner`, `Lecturer`) trỏ về lớp cha (`User`)**, và phải phân tách rõ `Guest (Khách)` (chưa đăng nhập: Xem trang chủ, Đăng ký, Đăng nhập) với `User` (đã đăng nhập).
2. **Dùng sai ký hiệu và nhãn cho `<<include>>` và `<<extend>>`:**
   * Dùng đường nét liền + đầu mũi tên tam giác đặc/rỗng (`endArrow=block;endFill=0`) thay vì **đường nét đứt + mũi tên mở (`dashed=1;endArrow=open;endFill=0`)**.
   * Nhãn viết sai chuẩn UML: `Include`, `Extend`, `Extends` thiếu cặp dấu `<<...>>`.
   * **Ngược/sai ngữ nghĩa UML giữa `<<include>>` và `<<extend>>`:**
     * `Quản lí khóa học -> Xóa khóa học` / `Chỉnh sửa khóa học` đang gắn `Include` (sai vì khi vào quản lý không bắt buộc lúc nào cũng phải xóa/sửa -> phải là `<<extend>>` trỏ ngược từ `Xóa/Sửa khóa học` về `Quản lí khóa học`).
     * Tương tự, `Quản lí các khóa học đã tham gia -> Xem tiến trình` và `-> Thoát khỏi khóa học` đang gắn `Include` -> sai bản chất lựa chọn của người dùng (phải là `<<extend>>`).
     * `Đăng kí -> Đăng nhập` gắn `Include` là sai logic: đăng ký tài khoản không "bao hàm bắt buộc" hành vi đăng nhập bên trong nó (chỉ chuyển hướng sau khi đăng ký xong).
3. **4 đường nối đứt đoạn (dangling edges) không gắn nguồn hoặc đích:**
   * `() -> Chụp ảnh nhận diện đồ vật` (mất actor nguồn).
   * `Đăng kí làm giảng viên -> ()` (`Include` trỏ vào khoảng trống).
   * `() -> Viết văn bản từ giọng nói` (mất actor nguồn).
   * `() -> Đọc văn bản` (mất actor nguồn).
4. **Chức năng thừa/thiếu và lỗi trình bày:**
   * Có Use Case không tồn tại trong hệ thống: `Tải về bài giảng`, `Gửi cảnh cáo`, `Khóa t ài khoản` (còn lỗi chính tả dính khoảng trắng).
   * Thiếu hoàn toàn **System Boundary** (khung chữ nhật bao hệ thống).
   * Có một hình chữ nhật rỗng thừa nằm ngoài ở tọa độ `(-810, -400)`.
   * Thiếu hàng loạt chức năng mới đã code: **Sổ tay từ vựng cá nhân**, **Ôn tập Flashcard sổ tay**, **Dịch thuật (`Translate`)**, **Lưu khóa học yêu thích**, **Học bài học đa kỹ năng (Video/Audio/Reading/Listening Exercise)**, **CRUD tài khoản (Thêm/Sửa tài khoản)** của Admin.

---

### Trang 2: `activity` (Biểu đồ hoạt động)
1. **Lỗi rác HTML/CSS từ Microsoft Word:**
   * Tiêu đề sơ đồ AI có nội dung thô bị lỗi: `107%;font-family:"Times New Roman",serif;... >Nhận diện đồ vật hỗ trợ học từ vựng`.
2. **Đặt sai Swimlane (tọa độ âm văng sang làn bên cạnh) trên nhiều sơ đồ:**
   * **Đăng nhập:** `Nhập thông tin đăng nhập` bị gán `parent` là swimlane `Hệ thống` rồi kéo tọa độ âm `x=-210` sang đè lên swimlane `Người dùng`.
   * **Tạo khóa học:** `Điền nội dung`, `Nhấn tạo chương`, `Nhấn tạo nội dung chương` thuộc về `Giảng viên` nhưng bị đặt `parent` là `Hệ thống` với tọa độ âm (`x=-365`).
   * **Chat with AI:** `Hiển thị giao diện trò chuyện` của `Hệ thống` bị đặt `parent` là `Người dùng` với `x=370`.
   * **Become a lecturer:** `Nhấn "Send"` (của Học viên) và `Gửi đến admin` (của Hệ thống) đều bị gán `parent` là swimlane `Admin` với tọa độ âm (`-460`, `-171`).
   * **Manage account & Manage course:** Các node xác nhận/chỉnh sửa của `Admin`/`Giảng viên` bị đặt lẫn lộn swimlane (`x=655`, `x=940`, `x=-240`).
   * **Text To Voice:** `Nhập đoạn văn bản` bị gán `parent` là `Hệ thống` (`x=-157`).
3. **Mũi tên bị đứt hoặc sai luồng nghiệp vụ:**
   * Sơ đồ **Tạo khóa học** và **Tham gia khóa học** có nhiều cạnh có `source=""` (không nối từ bước trước).
   * Sơ đồ **Manage account** khi Admin phê duyệt CV lại hiện `"Thông báo thêm tài khoản thành công"` (sai ngữ cảnh, phải là thông báo phê duyệt thành công và nâng role `lecturer`), nhánh `"Xóa tài khoản"` chỉ hiện câu hỏi xác nhận rồi không có bước người dùng nhấn xác nhận và hệ thống xóa trong DB (nút `Nhấn xác nhận` bị cô lập).
   * Sơ đồ **Tham gia khóa học** thiếu bước kiểm tra học viên đã đăng ký khóa học đó hay chưa; sơ đồ **View Enrolled Course** nhánh `"Delete Course"` nhảy thẳng tới kết thúc mà không có bước hỏi xác nhận & xóa `Progress`.
   * Sơ đồ **Flashcard** có lỗi chính tả `"Không có khoá hóc nào"`, mũi tên đi qua điều kiện `Có ít nhất 1 khóa học` không kiểm tra xem chương học có từ vựng hay không và chưa có luồng mở Flashcard từ **Sổ tay từ vựng (`/MainUI/Notebook/Flashcards`)**.
   * Sơ đồ **Nhận diện đồ vật** chỉ có luồng cũ (chọn -> tải ảnh -> AI -> hiện tên tiếng Anh), thiếu bước chọn chế độ (`YOLOv8 OIV7` / `YOLO-World`), chọn chủ đề, nhập từ khóa tùy chọn, chỉnh ngưỡng tin cậy (60%), chụp từ Camera, và thao tác **Nghe phát âm / Lưu vào Sổ tay từ vựng**.
   * **Thiếu hoàn toàn Activity Diagram** cho chức năng **Làm bài kiểm tra / Bài tập kỹ năng** và **Quản lý Sổ tay từ vựng**.

---

### Trang 3: `sequence` (Biểu đồ tuần tự)
1. **Lỗi nghiêm trọng - Ngược điều kiện `alt` trong sơ đồ `Đăng nhập` (bản thứ 2):**
   * Trong `alt` kiểm tra mật khẩu: nhánh **`[Hợp lệ]`** lại chứa `"Mật khẩu không trùng khớp"` -> `"Đăng nhập thất bại"`, còn nhánh **`[Không hợp lệ]`** lại chứa `"Mật khẩu trùng khớp"` -> `"Đăng nhập thành công"`. Đây là lỗi ngược logic nghiêm trọng nhất trong toàn bộ file.
2. **Lỗi dữ liệu thô XML chưa giải mã trong sơ đồ `Flashcard`:**
   * Có một node chứa nguyên chuỗi URL-encoded XML: `%3CmxGraphModel%3E%3Croot%3E...Tr%E1%BA%A3%20v%E1%BB%81...` khiến sơ đồ hiển thị sai ký tự.
3. **Trùng lặp sơ đồ ngay trong cùng một trang và giữa các trang:**
   * `Đăng nhập` bị vẽ 2 lần trên cùng trang `sequence` (`x=1161` và `x=990, y=1470`).
   * `Tham gia khóa học` bị vẽ 2 lần trên trang `sequence` (`x=2520` và `x=2550, y=1830`), và lặp lại lần thứ 3 dưới dạng ảnh chụp PNG ở **Trang 5 (`Page-5`)**.
4. **Sai bản chất kỹ thuật so với codebase:**
   * Viết truy vấn SQL (`SELECT * FROM course WHERE id = ?`, `SELECT * FROM progress...`, `INSERT INTO progress`) dù dự án dùng **MongoDB** (`MongoTemplate` / `MongoRepository`).
   * Dùng sai endpoint (`POST/JoinCourse` không tồn tại; thực tế là `POST /MainUI/ViewCourseDetails/enroll` hoặc `POST /EnrollInCourse/{CourseId}`; `POST /text-to-speech` không tồn tại; `VoiceToText` & `TextToVoice` dùng `TranslateController` + Web Speech API).
   * Đặt tên lớp/thực thể không tồn tại hoặc sai chính tả: `e_Person`, `e_Pogress`, `DB_User`, `YOLOModel` (YOLOv8n cũ), `xosKhoaHoc()`, `getUser(username,password)` (thực tế tìm theo `userName` rồi đối chiếu `UserPasswords.matches` trong Java chứ không query password thô trong DB!).
   * Sơ đồ **Trở thành giảng viên** gộp cả hành động **Admin đồng ý / không đồng ý** trực tiếp vào bên trong Sequence Diagram khi Học viên vừa gửi đơn (`GuiYeuCauTroThanhGiangVien()`) -> sai bản chất bất đồng bộ giữa 2 tác nhân khác phiên làm việc; đồng thời ghi `"Tạo thông tin giảng viên"` dù code chỉ nâng `user.setRole("lecturer")` và xóa đơn trong `become_lec_request`.
   * Sơ đồ **Quản lý tài khoản** của Admin thiếu hoàn toàn mũi tên/thông điệp cho nhánh `Xóa tài khoản` phần cuối và thiếu chức năng Thêm/Sửa tài khoản thực tế trong `ViewUserUiController`.
   * **Hàng trăm cạnh bị tách rời khỏi lifeline** (vẽ bằng tọa độ tự do thay vì neo vào activation bar), mũi tên trả về lúc dùng nét liền, lúc dùng mũi tên đặc (`endFill=1`) thay vì **mũi tên nét đứt đầu mở (`endArrow=open;dashed=1`)**.
   * Nhiều lỗi chính tả: `thạm gia`, `văn vản`, `truy vẫn`, `Tím kiếm`, `Hiển thi`.

---

### Trang 4: `usecasedetail` (Use Case tổng quát trùng & các Use Case chi tiết)
1. **Chứa lại một bản `Usecase tổng quát` khác mâu thuẫn với Trang 1:**
   * Bản ở góc trái Trang 4 thiếu `Nhận diện đồ vật`, `Làm bài kiểm tra`, `Flashcard`, `Sổ tay từ vựng`.
   * Cho `Admin` và `Giảng viên` nối trực tiếp với `Đăng kí` (sai: thực tế mọi người dùng mới đăng ký đều mặc định role `learner` trong `UserController.registerUser()`).
   * Có 1 cạnh thừa trôi nổi không nối node nào (`pbm977vZ-h12MN85M-FU-9`).
2. **Sai ngữ nghĩa `<<include>>` ở `Tạo khóa học`:**
   * `Tạo khóa học --<<include>>--> Tạo chương` và `Tạo khóa học --<<include>>--> Tạo test`: trong code (`AddCourseUiController`), giảng viên tạo xong `Course` trước, rồi mới chủ động thêm `Session` hoặc `Test` sau (nên đây là quan hệ mở rộng/tùy chọn `<<extend>>` chứ không phải bắt buộc tạo test ngay trong giao dịch tạo khóa học).
3. **Thiếu các sơ đồ Use Case chi tiết quan trọng:**
   * Thiếu hẳn Use Case chi tiết cho **AI Nhận diện đồ vật & Sổ tay từ vựng cá nhân**, **Tiện ích & Chat AI**, và thiếu Thêm/Sửa tài khoản trong cụm **Quản lý tài khoản**, cũng như chưa thể hiện các phần tử mới trong chương học (`Video`, `Audio`, `Bài tập Đọc/Nghe`).

---

### Trang 5: `Page-5`
* Chỉ chứa **duy nhất một ảnh PNG tĩnh** (`3482x2794 px`) chụp màn hình sơ đồ tuần tự `Tham gia khóa học` (chữ trắng xám nền trong suốt rất khó đọc, dùng thực thể `Learner` không có thật, trùng nội dung với Trang 3 và không thể chỉnh sửa các phần tử trong draw.io).

---

### Trang 6: `TTDN`
* Là một sơ đồ **không liên quan đến dự án EngMaster**: vẽ chức năng trang tuyển dụng/giới thiệu doanh nghiệp cho actor `Ứng viên` (`Xem lĩnh vực kinh doanh`, `Xem các dự án`, `Xem lãnh đạo và nhân viên`, `Xem thông tin tuyển dụng`, `Gửi CV` còn lỗi mũi tên không nối đích). Trang này cần loại bỏ khỏi tài liệu của hệ thống EngMaster.

---

## 3. Cấu trúc bản vẽ mới đã chỉnh sửa ([EngMaster-PTTKHT-fixed.drawio](file:///d:/DACN1-main/doc/EngMaster-PTTKHT-fixed.drawio))

File mới gồm **9 trang vector chuẩn UML 2.5**, giữ nguyên các chỉnh sửa của bạn trên `03-Activity-Diagrams` (đồng thời nâng cấp nốt 4 nút kết thúc còn lại sang `shape=endState` hình tròn 2 vòng chuẩn) và bổ sung đầy đủ các biểu đồ còn thiếu theo Mục lục file báo cáo [BCDA-CN1-Lê Xuân Hoài Nam - Lê Thị Ngọc Huệ.pdf](file:///d:/DACN1-main/doc/BCDA-CN1-L%C3%AA%20Xu%C3%A2n%20Ho%C3%A0i%20Nam%20-%20L%C3%AA%20Th%E1%BB%8B%20Ng%E1%BB%8Dc%20Hu%E1%BB%87.pdf):

1. **`01-UseCase-TongQuat` (`Hình 2.1`)**: Có `System Boundary`, 5 tác nhân chuẩn kế thừa (`Khách`, `Người dùng`, `Học viên --|> Người dùng`, `Giảng viên --|> Người dùng`, `Quản trị viên`), chuẩn `<<include>>` / `<<extend>>` và định tuyến cổng vào/ra không chồng lấn.
2. **`02-UseCase-ChiTiet` (`Hình 2.2` – `Hình 2.5` & Mở rộng mới)**: Chia 6 khung Use Case chi tiết rõ ràng (`Quản lý tài khoản`, `Tạo khóa học`, `Quản lý khóa học - Course Studio`, `Quản lý khóa học đã tham gia & Kiểm tra`, `Nhận diện đồ vật AI & Sổ tay từ vựng`, `Tiện ích Học tập & Chat AI Tutor`).
3. **`03-Activity-Diagrams`**: Giữ nguyên bản đã căn chỉnh tay của bạn gồm 8 sơ đồ gộp theo nhóm luồng, chuẩn hóa toàn bộ nút kết thúc về `shape=endState`.
4. **`03b-Activity-BoSung` (`Hình 3.1` – `Hình 3.13`)**: Tách riêng **12 biểu đồ hoạt động độc lập** khớp từng hình trong báo cáo (Đăng ký, Đăng nhập, Tạo khóa học, Chuyển giọng nói sang văn bản/Translate, Trở thành giảng viên, Kiểm tra ngữ pháp, Flashcard, Tra từ vựng, Quản lý tài khoản, Quản lý khóa học, Đọc văn bản/TTS, Xem khóa học đã đăng ký) với hành lang hồi vòng riêng tránh cắt chữ/chồng mũi tên.
5. **`04-Sequence-Core-AI` (`Hình 4.2`, `4.14`, `4.15` & Mở rộng Sổ tay)**: Đăng nhập, Nhận diện đồ vật AI (`OIV7 + YOLO-World`), Lưu Sổ tay & Flashcard, Chat AI (`Gemini`).
6. **`05-Sequence-Courses-Admin` (`Hình 4.3`, `4.8`, `4.10` & Kiểm tra)**: Tham gia khóa học, Làm bài kiểm tra (`CourseTestController`), Nộp đơn Giảng viên (PDF), Admin Quản lý tài khoản & Duyệt đơn.
7. **`05b-Sequence-BoSung` (`Hình 4.1`, `4.4` – `4.7`, `4.9`, `4.11` – `4.13`)**: Bổ sung đủ **9 biểu đồ tuần tự còn thiếu** (Đăng ký, Tạo khóa học, Kiểm tra ngữ pháp, Chuyển giọng nói sang văn bản, Flashcard khóa học & sổ tay, Tra từ vựng, Quản lý khóa học, Đọc văn bản TTS, Xem khóa học đã đăng ký).
8. **`06-Class-Diagram` (`Hình 5. Class Diagram`)**: Bổ sung **Sơ đồ lớp hoàn chỉnh** cho toàn bộ 17 class/record miền thực tế trong `com.DACN1.EngMaster.Models` (`User`, `Course`, `Session`, `LessonVideo`, `Vocab`, `Grammar`, `LessonAudio`, `LessonQuestion`, `LessonScore`, `Test`, `Quizz`, `Progress`, `CurrentSessionDetails`, `CurrentTestDetails`, `Progress.TestResult`, `BecomeLecRequest`, `PersonalVocab`) với quan hệ Composition (`◆`) và Association kèm bội số chuẩn.
9. **`07-Architecture-Database` (`Hình 6. Cơ sở dữ liệu` & Pipeline AI Mục 5)**: Gồm 3 phần: Kiến trúc tổng thể hệ thống, Pipeline AI kép `YOLOv8 OIV7 + YOLO-World` (thay cho `YOLOv8n` cũ) và Schema **MongoDB (`engmaster`)** đủ 13 collection `@Document` thay thế bản MySQL cũ trong báo cáo.

---

## 4. Bảng ánh xạ đối chiếu 1–1 theo Mục lục file báo cáo PDF

| Hình trong báo cáo | Tên biểu đồ theo Mục lục báo cáo (code cũ) | Vị trí trong file `.drawio` mới & Cập nhật theo code mới |
| :--- | :--- | :--- |
| **Hình 2.1** | Biểu đồ Use case tổng quát | `01-UseCase-TongQuat` (bổ sung Sổ tay, Translate, Course Studio, sửa kế thừa & include/extend) |
| **Hình 2.2** | Biểu đồ Use case Quản lý tài khoản | `02-UseCase-ChiTiet` (Khung 1: Thêm/Sửa/Xóa/Xem tài khoản + Phê duyệt Giảng viên) |
| **Hình 2.3** | Biểu đồ Use case Tạo khóa học | `02-UseCase-ChiTiet` (Khung 2: Thêm Course, Session, Test, Video/Audio, Câu hỏi) |
| **Hình 2.4** | Biểu đồ Use case Quản lý khóa học | `02-UseCase-ChiTiet` (Khung 3: Course Studio + Teacher Dashboard) |
| **Hình 2.5** | Biểu đồ Use case Quản lý khóa học đã tham gia | `02-UseCase-ChiTiet` (Khung 4: Tiến trình, 4 kỹ năng, Bài tập, Flashcard, Test, Hủy) |
| **Hình 3.1 – 3.4** | Activity: Đăng ký, Đăng nhập, Tạo khóa học, Giọng nói -> Văn bản | `03b-Activity-BoSung` (4 hình riêng trên Hàng 1; đồng thời có bản tổng hợp ở `03-Activity-Diagrams`) |
| **Hình 3.5** | Activity: Đăng ký khóa học (Tham gia khóa học) | `03-Activity-Diagrams` (Khung 4) |
| **Hình 3.6 – 3.13** | Activity: Trở thành giảng viên, Ngữ pháp, Flashcard, Tra từ, QL tài khoản, QL khóa học, Đọc văn bản, Xem khóa học đã đăng ký | `03b-Activity-BoSung` (8 hình riêng trên Hàng 2 & Hàng 3; có bản tổng hợp ở `03-Activity-Diagrams`) |
| **Hình 3.14 – 3.15** | Activity: Chat với AI, Nhận diện đồ vật AI | `03-Activity-Diagrams` (Khung 2, Khung 7 + Khung 3 cho Sổ tay từ vựng) |
| **Hình 4.1, 4.4–4.7, 4.9, 4.11–4.13** | Sequence: Đăng ký, Tạo khóa học, Ngữ pháp, STT, Flashcard, Tra từ, QL khóa học, TTS, Xem khóa học đã đăng ký | `05b-Sequence-BoSung` (đầy đủ 9 Sequence Diagrams tách riêng theo từng chức năng) |
| **Hình 4.2, 4.14, 4.15** | Sequence: Đăng nhập, Chat AI, Nhận diện đồ vật | `04-Sequence-Core-AI` (+ thêm `SD-03` Lưu Sổ tay & Flashcard) |
| **Hình 4.3, 4.8, 4.10** | Sequence: Tham gia khóa học, Trở thành giảng viên, QL tài khoản | `05-Sequence-Courses-Admin` (+ thêm `SD-06` Làm bài kiểm tra `CourseTestController`) |
| **Hình 5** | Class Diagram (Mô hình cấu trúc tĩnh) | `06-Class-Diagram` (17 class/record thực tế thay cho bản cũ chỉ có 6 lớp & `Person`) |
| **Hình 6** | Cơ sở dữ liệu (& Pipeline AI Mục 5) | `07-Architecture-Database` (MongoDB 13 collections thay cho MySQL + Pipeline OIV7/YOLO-World) |

*Lưu ý nhỏ khi sửa văn bản báo cáo Word/PDF sau này:*
* Trong file báo cáo PDF cũ, tên đề mục `5.3. riển khai và tích hợp vào hệ thống` bị thiếu chữ `T` đầu dòng (`Triển khai`).
* Hình 4.6 (gắn tên *Chuyển giọng nói sang văn bản*) trong PDF cũ lại chèn nhầm mũi tên *Nhập đoạn văn bản / Trả về âm thanh*, còn Hình 4.12 (gắn tên *Đọc văn bản*) lại chèn ảnh *Voice To Text (`Listen` / `speechToText`)* — trong file `.drawio` mới đã chuẩn hóa lại đúng chức năng của từng hình và phản ánh việc hợp nhất vào `/MainUI/Translate`.

---

## 5. Gợi ý đồng bộ lại tài liệu đặc tả [danh-sach-yeu-cau-chuc-nang.md](file:///d:/DACN1-main/doc/danh-sach-yeu-cau-chuc-nang.md)

Để toàn bộ bộ hồ sơ đồ án nhất quán từ tài liệu đặc tả -> sơ đồ UML -> mã nguồn, bạn nên cập nhật thêm 4 điểm sau trong `danh-sach-yeu-cau-chuc-nang.md` (nếu cần sử dụng làm báo cáo):
1. **Mục 1.1 & 7 (UC-AI-01):** Cập nhật từ `YOLOv8n (COCO 80 lớp)` sang **YOLOv8 OIV7 (601 lớp) + YOLO-World (Open-Vocabulary với chủ đề & từ khóa tiếng Anh tùy chỉnh)**, ngưỡng mặc định **60%**, bổ sung bước làm giàu từ vựng (`IPA`, loại từ, nghĩa tiếng Việt, ví dụ EN/VI) và **UC-AI-03: Quản lý Sổ tay từ vựng cá nhân & Flashcard sổ tay**.
2. **Bảng 1.3 (Ma trận phân quyền):** Sửa dòng **Nhận diện Đồ vật AI** thành chỉ dành cho **Học viên (Learner)** (khớp với kiểm tra `isLearner` trong `ImageDetectionController` và `PersonalVocabController`).
3. **Mục 3 (UC-ADM-01):** Bổ sung thao tác **Thêm / Sửa tài khoản** (`ViewUserUiController` / `AdminAccounts`) của Admin; ghi rõ CV đăng ký giảng viên (`UC-AUTH-03`) bắt buộc định dạng **PDF <= 10 MB** (`LecturerApplicationController.isPdf`).
4. **Mục 6 (UC-UTL-03/04):** Cập nhật việc hợp nhất `VoiceToText` & `TextToVoice` thành trang **Dịch thuật & Giọng nói (`/MainUI/Translate`)** hỗ trợ đa ngôn ngữ qua `TranslationService` + Web Speech API.
