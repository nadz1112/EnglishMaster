# Báo cáo Kiểm thử Toàn diện Hệ thống EngMaster (MasterEnglish)

**Cơ sở đối chiếu:** [danh-sach-yeu-cau-chuc-nang.md](./danh-sach-yeu-cau-chuc-nang.md) (18 Use Cases & Ma trận phân quyền RBAC 16 dòng)  
**Nhánh mã nguồn:** `develop` (`186fbc4`)  
**Môi trường kiểm thử:** JDK 21 (`ms-21.0.9`), Spring Boot 3.3.4 (cổng `8080`), Flask AI Service (cổng `5000`, CUDA `NVIDIA GeForce RTX 3050 Laptop GPU`), MongoDB Atlas cô lập (`engmaster_e2e_test_20261215` — đã xóa sạch sau khi chạy xong).

---

## 1. Tổng quan Kết quả Kiểm thử

| Hạng mục Kiểm thử | Tổng số | Đạt (PASS) | Thất bại / Lỗi (FAIL / ERROR) | Bỏ qua / Bị chặn (SKIP) | Ghi chú chính |
|---|---:|---:|---:|---:|---|
| **Maven Test Suite** (`mvnw.cmd test`) | 26 | 15 | 11 (Error) | 0 | 5/6 lớp test đạt 100%; `MongoPersistenceTests` (11 test) lỗi khởi tạo context do tên DB `engmaster_test_<uuid>` dài 47 byte vượt giới hạn 38 byte của MongoDB Atlas |
| **E2E Functional, Negative, Boundary, AI & RBAC** | 70 | 55 | 15 | 0 | Bao gồm xác minh lại `TC_UTL_TR_01` với schema `{text, source, target}` (HTTP 200). 15 FAIL đều là lỗi/thiếu sót thật hoặc sai lệch RBAC |
| **Kiểm tra bổ sung (Static Assets, External APIs, `oiv7`)** | 3 nhóm | 3 | 0 | 0 | 21/21 trang HTML và 69/69 tài nguyên JS/CSS/Img trả về 200; `DictionaryAPI`, `LanguageTool` và `oiv7` ảnh thực đều hoạt động |
| **Browser UI & Responsive (`browser` subagent)** | — | — | — | Bị chặn | `chrome_devtools` MCP không kết nối được do Chrome chưa bật remote debugging (`DevToolsActivePort` không tồn tại) |

### Tóm tắt kết quả Maven Test Suite (`.\mvnw.cmd test`)
- [EngMasterApplicationTests.java](../EngMaster/src/test/java/com/DA/EngMaster/EngMasterApplicationTests.java): **3/3 PASS**
- [TeacherDashboardTests.java](../EngMaster/src/test/java/com/DA/EngMaster/TeacherDashboardTests.java): **5/5 PASS**
- [CloudinaryLessonVideosTests.java](../EngMaster/src/test/java/com/DA/EngMaster/Services/CloudinaryLessonVideosTests.java): **3/3 PASS**
- [CourseCoverStorageTests.java](../EngMaster/src/test/java/com/DA/EngMaster/Services/CourseCoverStorageTests.java): **2/2 PASS**
- [TranslationServiceTests.java](../EngMaster/src/test/java/com/DA/EngMaster/Services/TranslationServiceTests.java): **2/2 PASS**
- [MongoPersistenceTests.java](../EngMaster/src/test/java/com/DA/EngMaster/MongoPersistenceTests.java#L83): **0/11 (11 ERROR)** — `AtlasError: Database name engmaster_test_... is too long. Max database name length is 38 bytes.`

---

## 2. Kết quả Kiểm thử Chi tiết theo 18 Use Cases (70 Test Cases)

### Phân hệ 1: Xác thực & Quản lý Tài khoản (`UC-AUTH-01` .. `UC-AUTH-03`)

| Test Case ID | UC | Loại | Ưu tiên | Kết quả | Kết quả thực tế & Bằng chứng |
|---|---|---|---|---|---|
| `TC_AUTH_01_01` | `UC-AUTH-01` | Positive | High | **PASS** | `POST /User/SignUp` -> `302` tới `/User/LogIn`; đăng nhập `qa_learner1` -> `200` |
| `TC_AUTH_01_02` | `UC-AUTH-01` | Positive | High | **FAIL** | `GET /User/SignUp` trả về **HTTP 500** do thiếu template `templates/User/SignUp.html` |
| `TC_AUTH_01_03` | `UC-AUTH-01` | Negative | High | **FAIL** | Đăng ký trùng `userName` (`qa_learner1`) vẫn `302 /User/LogIn` và tạo bản ghi trùng trong DB |
| `TC_AUTH_01_04` | `UC-AUTH-01` | Negative | High | **FAIL** | Đăng ký trùng `email` (`qa_learner1@test.local`) vẫn `302 /User/LogIn` và tạo bản ghi trùng |
| `TC_AUTH_01_05` | `UC-AUTH-01` | Negative | High | **FAIL** | Đăng ký rỗng `POST /User/SignUp` -> `302 /User/SignUp` -> `GET /User/SignUp` nổ **HTTP 500** |
| `TC_AUTH_01_06` | `UC-AUTH-01` | Negative | Medium | **FAIL** | Email `user@com` và mật khẩu `123` (< 6 ký tự) vẫn đăng ký thành công (`302 /User/LogIn`) |
| `TC_AUTH_02_01` | `UC-AUTH-02` | Positive | High | **PASS** | Tất cả 7 route công khai (`/`, `/HomePage`, `/about.html`, `/feature.html`, `/contact.html`, `/method.html`, `/testimonial.html`) trả về `200 OK` |
| `TC_AUTH_02_02` | `UC-AUTH-02` | Positive | High | **PASS** | Admin -> `302 /MainUI/ManageAccount`; Lecturer -> `200 Teacher Dashboard`; Learner -> `200 MainUI` |
| `TC_AUTH_02_03` | `UC-AUTH-02` | Negative | High | **PASS** | Sai mật khẩu -> `401 Unauthorized` |
| `TC_AUTH_02_04` | `UC-AUTH-02` | Negative | High | **PASS** | Username không tồn tại -> `401 Unauthorized` |
| `TC_AUTH_02_05` | `UC-AUTH-02` | Negative | Medium | **PASS** | Bỏ trống Username & Password -> `401 Unauthorized` |
| `TC_AUTH_02_06` | `UC-AUTH-02` | Positive | High | **PASS** | `GET /MainUI/Logout` -> `302 /HomePage`; gọi lại `/MainUI` -> `302 /User/LogIn` |
| `TC_AUTH_02_07` | `UC-AUTH-02` | Security | High | **PASS** | Khóa tài khoản (`PUT /GetAccounts/{id}/lock`) thu hồi session cũ (`302`), chặn đăng nhập mới (`403`); mở khóa cho phép đăng nhập lại (`200`) |
| `TC_AUTH_03_01` | `UC-AUTH-03` | Positive | High | **PASS** | `GET /MainUI/FormLec` (`200`); `POST /BecomeLec` kèm file PDF hợp lệ -> `200 OK` |
| `TC_AUTH_03_02` | `UC-AUTH-03` | Negative | High | **PASS** | Chưa tick xác nhận hoặc CV rỗng -> `400 Bad Request` |
| `TC_AUTH_03_03` | `UC-AUTH-03` | Boundary | Medium | **PASS** | Số năm kinh nghiệm âm (`-1`) -> `400 Bad Request` |
| `TC_AUTH_03_04` | `UC-AUTH-03` | Negative | Medium | **PASS** | Chặn `.exe` (`400`) và `.jpg` (`400`) theo rule chỉ nhận PDF của code (lưu ý: khác đặc tả cho phép PDF/DOCX/JPG) |
| `TC_AUTH_03_05` | `UC-AUTH-03` | Authorization | High | **PASS** | `POST /BecomeLec`: Guest=`401`, Lecturer=`403`, Admin=`403` |

### Phân hệ 2: Quản trị Hệ thống & Phê duyệt (`UC-ADM-01` .. `UC-ADM-02`)

| Test Case ID | UC | Loại | Ưu tiên | Kết quả | Kết quả thực tế & Bằng chứng |
|---|---|---|---|---|---|
| `TC_ADM_01_01` | `UC-ADM-01` | Positive | High | **PASS** | `/MainUI/ManageAccount`, `/MainUI/AdminDashboard`, `/GetAccounts` đều `200`, JSON không lộ `passWord` |
| `TC_ADM_01_02` | `UC-ADM-01` | Positive | High | **PASS** | Sửa (`PUT /GetAccounts/{id}` -> `204`), Xóa (`DELETE /DeleteUser/{id}` -> `204`), đăng nhập lại -> `401` |
| `TC_ADM_01_03` | `UC-ADM-01` | Security | High | **PASS** | Chặn Admin tự xóa/tự khóa (`ID=1`): `DELETE /DeleteUser/1` -> `404`, `PUT /GetAccounts/1/lock` -> `404` |
| `TC_ADM_01_04` | `UC-ADM-01` | Negative | Medium | **PASS** | Tạo trùng username -> `409 Conflict`; mật khẩu < 8 ký tự -> `400 Bad Request` |
| `TC_ADM_01_05` | `UC-ADM-01` | Authorization | High | **PASS** | `GET /GetAccounts`: Guest=`401`, Learner=`403`, Lecturer=`403`; Learner xóa user=`403` |
| `TC_ADM_02_01` | `UC-ADM-02` | Positive | High | **PASS** | `POST /AcceptRequest/{id}` -> `200`; `qa_learner2` đăng nhập lại vào `/MainUI` thấy `Teacher Dashboard` |
| `TC_ADM_02_02` | `UC-ADM-02` | Positive | High | **PASS** | `DELETE /DeleteRequest/{id}` -> `200`; `qa_learner3` đăng nhập lại vẫn giữ vai trò `learner` |
| `TC_ADM_02_03` | `UC-ADM-02` | Negative | Low | **PASS** | Duyệt đơn không tồn tại (`ID=999999`) -> `404 Not Found` |
| `TC_ADM_02_04` | `UC-ADM-02` | Authorization | High | **PASS** | `GET /GetRequest`: Guest=`401`, Learner=`403`, Lecturer=`403` |

### Phân hệ 3: Quản lý Khóa học & Nội dung (`UC-CRS-01` .. `UC-CRS-05`)

| Test Case ID | UC | Loại | Ưu tiên | Kết quả | Kết quả thực tế & Bằng chứng |
|---|---|---|---|---|---|
| `TC_CRS_01_01` | `UC-CRS-01` | Positive | High | **PASS** | Tạo khóa học (kèm upload ảnh bìa Cloudinary), 2 Session, Listening/Reading/Vocab/Grammar, Test 1 + 2 câu hỏi thành công (`courseId=1`) |
| `TC_CRS_01_02` | `UC-CRS-01` | Negative | High | **PASS** | Bỏ trống `courseName` -> `200` kèm `formError` |
| `TC_CRS_01_03` | `UC-CRS-01` | Negative | Medium | **PASS** | Upload `.pdf` làm ảnh bìa -> `200` kèm `formError` |
| `TC_CRS_01_04` | `UC-CRS-01` | Negative | Medium | **PASS** | Thêm câu hỏi có 2 đáp án trùng nhau -> `200` kèm `formError` |
| `TC_CRS_01_05` | `UC-CRS-01` | Authorization | High | **PASS** | `GET /MainUI/CourseStudio`: Guest=`302 /User/LogIn`, Learner=`403`, Admin=`403` |
| `TC_CRS_02_01` | `UC-CRS-02` | Positive | High | **PASS** | Sửa tên/mô tả khóa học (`302`), sửa Session 1 (`302`), xóa Test 2 phụ (`302`) |
| `TC_CRS_02_02` | `UC-CRS-02` | Negative | Medium | **PASS** | Sửa tên khóa học thành chuỗi rỗng -> `200` kèm `formError` |
| `TC_CRS_02_03` | `UC-CRS-02` | Authorization | High | **PASS** | Giảng viên B truy cập/sửa khóa học của Giảng viên A qua `CourseStudio` -> `404` |
| `TC_CRS_02_04` | `UC-CRS-02` | Security | High | **FAIL** | **Lỗ hổng Critical trên API cũ:** Guest chưa đăng nhập gọi `GET /EditCourse/2` -> `200`, `PUT /UpdateCourse` -> **`200` và ghi đè thành công `courseName="Hacked By Guest"`!** |
| `TC_CRS_03_01` | `UC-CRS-03` | Positive | High | **PASS** | Xóa khóa học đang có học viên tham gia (`action=delete`) -> `302`, khóa học trả `404`, `Progress` học viên được xóa sạch |
| `TC_CRS_03_02` | `UC-CRS-03` | Authorization | High | **PASS** | Giảng viên B xóa khóa học của Giảng viên A qua `CourseStudio` và `DELETE /DeleteCourse/{id}` -> `404` |
| `TC_CRS_04_01` | `UC-CRS-04` | Positive | High | **PASS** | Tìm `q=QA English`, lọc `level=A1` (`200`), xem chi tiết (`200`), Enroll -> `302 /MainUI/ViewEnrolledCourseDetails` |
| `TC_CRS_04_02` | `UC-CRS-04` | Negative | Medium | **PASS** | Tìm từ khóa không tồn tại (`NoSuchCourseXYZ999`) -> danh sách rỗng (`200`) |
| `TC_CRS_04_03` | `UC-CRS-04` | Negative | Medium | **PASS** | Đăng ký trùng khóa học đã học -> chuyển hướng an toàn (`302`), chỉ tồn tại 1 bản ghi (`listLen=1`) |
| `TC_CRS_04_04` | `UC-CRS-04` | Authorization | High | **FAIL** | Guest gọi `GET /LoadAllCourse` -> **`200`** (không chặn); Admin gọi `GET /MainUI/ViewCourse` -> **`200`** (vi phạm RBAC: Admin = Không) |
| `TC_CRS_05_01` | `UC-CRS-05` | Positive | High | **PASS** | Xem danh sách khóa đã đăng ký (`200`), chi tiết (`200`), bài học (`200`), hoàn thành 4 kỹ năng (`302`), `/LoadEnrolledCourseData/{id}` (`200`) |
| `TC_CRS_05_02` | `UC-CRS-05` | Negative | Medium | **PASS** | Học viên chưa đăng ký khóa nào (`qa_learner3`) mở `/MainUI/ViewEnrolledCourse` -> `200`, hiển thị trạng thái rỗng |
| `TC_CRS_05_03` | `UC-CRS-05` | Positive | Medium | **FAIL** | **Thiếu chức năng:** Không có nút hoặc endpoint "Hủy khóa học / Hủy đăng ký" (xóa `Progress`) như luồng thay thế `UC-CRS-05` |
| `TC_CRS_05_04` | `UC-CRS-05` | Authorization | Medium | **FAIL** | Lecturer và Admin truy cập `/MainUI/ViewEnrolledCourse` -> **`200`** (vi phạm RBAC: chỉ Learner = Có) |

### Phân hệ 4: Kiểm tra Đánh giá & Ôn tập (`UC-TST-01` .. `UC-TST-02`)

| Test Case ID | UC | Loại | Ưu tiên | Kết quả | Kết quả thực tế & Bằng chứng |
|---|---|---|---|---|---|
| `TC_TST_01_01` | `UC-TST-01` | Positive | High | **PASS** | Mở `/MainUI/ViewTest` (`200`), nộp đúng 2/2 câu -> `200 {"correct":2,"total":2}` |
| `TC_TST_01_02` | `UC-TST-01` | Boundary | Medium | **PASS** | Nộp bài rỗng `{}` -> `200 {"correct":0,"total":2}` |
| `TC_TST_01_03` | `UC-TST-01` | Negative | Medium | **PASS** | Chọn option ngoài miền (`9`) hoặc questionId không tồn tại (`999999`) -> `400 Bad Request` |
| `TC_TST_01_04` | `UC-TST-01` | Authorization | High | **FAIL** | Học viên chưa đăng ký (`404`), Guest submit (`401`), nhưng Guest truy cập `GET /MainUI/ViewScore` -> **`200 OK`** (thiếu kiểm tra đăng nhập) |
| `TC_TST_02_01` | `UC-TST-02` | Positive | High | **PASS** | `GET /MainUI/FlashCard?courseId=1&lessonId=1` -> `200 OK`, chứa `hello` và `xin chào` |
| `TC_TST_02_02` | `UC-TST-02` | Negative | Medium | **PASS** | `GET /MainUI/FlashCard?courseId=1&lessonId=2` (Unit 2 trống) -> `200 OK` với thông báo chưa có từ vựng |
| `TC_TST_02_03` | `UC-TST-02` | Authorization | High | **PASS** | FlashCard: Guest=`302 /User/LogIn`, học viên chưa đăng ký=`404` |

### Phân hệ 5: Các Tiện ích Học tập Tiếng Anh (`UC-UTL-01` .. `UC-UTL-04`)

| Test Case ID | UC | Loại | Ưu tiên | Kết quả | Kết quả thực tế & Bằng chứng |
|---|---|---|---|---|---|
| `TC_UTL_01_01` | `UC-UTL-01` | Positive | High | **PASS** | `GET /MainUI/CheckVocab/translation?word=hello` và `course` -> `200 OK` (trả về phiên âm + nghĩa tiếng Việt) |
| `TC_UTL_01_02` | `UC-UTL-01` | Negative | Medium | **PASS** | Từ không tồn tại (`xyznotaword999`) -> `404`; chuỗi rỗng -> `400` |
| `TC_UTL_01_03` | `UC-UTL-01` | Authorization | Medium | **FAIL** | API: Guest=`401`, Lecturer=`200`, Admin=`200`; tuy nhiên Admin mở `/MainUI/CheckVocab` chuyển về `/MainUI/ManageAccount` không nhúng modal `#vocab-dialog` |
| `TC_UTL_02_01` | `UC-UTL-02` | Authorization | High | **FAIL** | Guest truy cập `GET /MainUI/CheckGrammar` -> **`200 OK`** (không kiểm tra session, vi phạm RBAC) |
| `TC_UTL_03_01` | `UC-UTL-03` / `UC-UTL-04` | Positive | High | **PASS** | `/MainUI/VoiceToText` & `/MainUI/TextToVoice` -> `302 /MainUI/Translate`; Guest bị chặn (`302`); trang chứa `#microphone` & `#speak-source` |
| `TC_UTL_TR_01` | `UC-UTL-03` / `UC-UTL-04` | Positive | Medium | **PASS** | Xác minh lại với payload chuẩn `{text, source, target}`: `POST /MainUI/Translate/result` (`en` -> `vi`) trả `200 {"translation":"Xin chào thế giới"}` |
| `TC_UTL_TR_02` | `UC-UTL-03` / `UC-UTL-04` | Negative | Medium | **PASS** | Chuỗi rỗng=`400`, mã ngôn ngữ sai `zz`=`400`, Guest=`401` |

### Phân hệ 6: Tính năng Trí tuệ Nhân tạo AI (`UC-AI-01` .. `UC-AI-02`)

| Test Case ID | UC | Loại | Ưu tiên | Kết quả | Kết quả thực tế & Bằng chứng |
|---|---|---|---|---|---|
| `TC_AI_01_01` | `UC-AI-01` | Positive | High | **PASS** | Flask `/health` -> `200` (`cuda: true`, `RTX 3050`); Spring Boot `/MainUI/api/topics` -> `200` |
| `TC_AI_01_02` | `UC-AI-01` | Positive | High | **PASS** | `admin-books.png` mode `world` (`200`, 2 vật thể); ảnh thực `become-lecturer.jpg` mode `oiv7` (`200`, phát hiện `poster`) |
| `TC_AI_01_03` | `UC-AI-01` | Boundary | Medium | **PASS** | Ảnh tối đen `640x640` -> `200 OK`, `detections=0`, không crash |
| `TC_AI_01_04` | `UC-AI-01` | Negative | High | **FAIL** | Gửi `{}` hoặc base64 `text/plain` tới `/MainUI/api/detect` -> trả **HTTP 500** thay vì `400 Bad Request` (lỗi từ Flask bị Spring `RestTemplate` bắt chung thành 500) |
| `TC_AI_01_05` | `UC-AI-01` | Authorization | High | **FAIL** | Spring Boot chặn **Lecturer** (`403` — trái ma trận RBAC `Lecturer = Có`); đồng thời Flask cổng `5000` mở trực tiếp không xác thực (`200` cho Guest) |
| `TC_AI_01_06` | `UC-AI-01` | Positive | Medium | **PASS** | Lưu từ vựng vào Sổ tay (`/MainUI/api/notebook`), đánh dấu đã thuộc (`PATCH`), xem `/MainUI/Notebook` và `/MainUI/Notebook/Flashcards` đều `200` |
| `TC_AI_02_01` | `UC-AI-02` | Positive | High | **PASS** | `POST /api/chat` hỏi phân biệt *Present Perfect* và *Past Simple* -> `200 OK` với câu trả lời từ Gemini |
| `TC_AI_02_02` | `UC-AI-02` | Security | High | **PASS** | Hỏi thời tiết & viết code Python -> `200 OK`, chatbot từ chối (`"Sorry, I can only help with English-related questions."` — lưu ý: phản hồi tiếng Anh thay vì câu tiếng Việt trong đặc tả) |
| `TC_AI_02_03` | `UC-AI-02` | Negative | Medium | **PASS** | Tin nhắn rỗng và tin nhắn `8001` ký tự -> `400 Bad Request` |
| `TC_AI_02_04` | `UC-AI-02` | Authorization | High | **FAIL** | Guest bị chặn (`302`/`401`), nhưng **Admin** truy cập `/MainUI/ChatAI` vẫn trả **`200 OK`** (vi phạm RBAC: Admin = Không) |

---

## 3. Đối chiếu Ma trận Phân quyền (RBAC — 16 Dòng)

| # | Nhóm Chức năng / Use Case | Đặc tả (G / L / Lec / Adm) | Thực tế trong Hệ thống | Trạng thái |
|---|---|---|---|---|
| 1 | Đăng ký / Đăng nhập | Có / Có / Có / Có | Công khai (`UserController`), nhưng `GET /User/SignUp` nổ 500 | **Sai lệch (Lỗi 500)** |
| 2 | Xem Trang chủ Giới thiệu | Có / Có / Có / Có | Công khai (`IndexController`, `HomePageController`) | **Đạt** |
| 3 | Tra cứu Từ vựng | Không / Có / Có / Có | API chuẩn (`401` Guest, `200` L/Lec/Adm); Admin không có modal UI | **Sai lệch nhẹ (UI Admin)** |
| 4 | Kiểm tra Ngữ pháp | Không / Có / Có / Có | `GET /MainUI/CheckGrammar` **không kiểm tra session (`200` cho Guest)** | **Vi phạm RBAC** |
| 5 | Chuyển Giọng nói -> Văn bản | Không / Có / Có / Có | Chuyển về `/MainUI/Translate` (Guest=`302`, L/Lec/Adm=`200`) | **Đạt (Gộp UI)** |
| 6 | Đọc Văn bản (Text -> Voice) | Không / Có / Có / Có | Chuyển về `/MainUI/Translate` (Guest=`302`, L/Lec/Adm=`200`) | **Đạt (Gộp UI)** |
| 7 | Nhận diện Đồ vật AI | Không / Có / Có / Không | Spring Boot **chặn Lecturer (`403`)**; Flask cổng 5000 mở tự do | **Vi phạm RBAC** |
| 8 | Chat với AI | Không / Có / Có / Không | **Không chặn Admin** (`200` cho Admin tại `/MainUI/ChatAI` và `/api/chat`) | **Vi phạm RBAC** |
| 9 | Tìm kiếm & Tham gia Khóa học | Không / Có / Có / Không | **Không chặn Admin**; API cũ `/LoadAllCourse` mở tự do cho Guest (`200`) | **Vi phạm RBAC** |
| 10 | Quản lý Khóa học Đã Đăng ký | Không / Có / Không / Không | **Không chặn Lecturer & Admin** (`200` cho cả hai) | **Vi phạm RBAC** |
| 11 | Làm Bài kiểm tra & Ôn Flashcard | Không / Có / Không / Không | `GET /MainUI/ViewScore` mở tự do cho Guest (`200`); không chặn vai trò nếu đã enroll | **Vi phạm RBAC** |
| 12 | Nộp Đơn Đăng ký Làm Giảng viên | Không / Có / Không / Không | Chỉ Learner (`401` Guest, `403` Lecturer/Admin) | **Đạt** |
| 13 | Tạo Khóa học & Nội dung | Không / Không / Có / Không | `CourseStudio` chuẩn (`403` L/Adm), nhưng các API cũ `/AddSession`, `/AddTest`, `/Addvocab`, `/Addgrammar`, `/Addquizz` **không xác thực** | **Lỗ hổng bảo mật** |
| 14 | Quản lý Khóa học Đã Tạo (Sửa/Xóa) | Không / Không / Có / Không | `CourseStudio` chuẩn (`403`/`404`), nhưng API cũ `/EditCourse/{id}`, `/UpdateCourse`, `/EditSession`... **không xác thực/phân quyền** | **Lỗ hổng Critical** |
| 15 | Quản lý Tài khoản (Xem/Xóa) | Không / Không / Không / Có | Chỉ Admin (`401` Guest, `403` L/Lec), bảo vệ tài khoản Admin khỏi tự xóa/khóa | **Đạt** |
| 16 | Phê duyệt Hồ sơ Giảng viên | Không / Không / Không / Có | Chỉ Admin (`401` Guest, `403` L/Lec) | **Đạt** |

---

## 4. Tổng hợp Lỗi & Sai lệch so với Đặc tả

### Mức độ Nghiêm trọng (Critical)
1. **Trang đăng ký `/User/SignUp` nổ HTTP 500 vì thiếu template:** [UserController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/UserController.java#L38-L65) trả về view `"User/SignUp"` và redirect về `/User/SignUp` khi có lỗi, nhưng thư mục `templates/User/` không có `SignUp.html` (form đăng ký nằm trong [LogIn.html](../EngMaster/src/main/resources/templates/User/LogIn.html#L44-L82)).
2. **Các endpoint CRUD khóa học cũ hoàn toàn không có xác thực và kiểm tra quyền sở hữu (IDOR / Unauthenticated Write):** Thực nghiệm chứng minh Guest chưa đăng nhập gọi `GET /EditCourse/2` và `PUT /UpdateCourse` ([EditCourseUiController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/EditCourseUiController.java#L21-L29)) đều nhận `200 OK` và **ghi đè được tên khóa học trong DB**. Tình trạng tương tự xảy ra ở các controller cũ (`AddSessionUiController`, `EditSessionUiController`, `AddSessionDetailsUiController`, `EditSessionDetailsUiController`, `AddTestUiController`, `EditTestUiController`, `AddTestDetailsUiController`, `EditTestDetailsUiController`, `ManageCourseUiController`), trong khi `SecurityConfig` đang bị comment toàn bộ ([SecurityConfig.java](../EngMaster/src/main/java/com/DA/EngMaster/Security/SecurityConfig.java#L1-L31)).

### Mức độ Cao (High)
3. **Đăng ký tài khoản không kiểm tra trùng Username / Email:** [UserServiceImp.java](../EngMaster/src/main/java/com/DA/EngMaster/Services/UserServiceImp.java#L27-L41) và [User.java](../EngMaster/src/main/java/com/DA/EngMaster/Models/User.java#L19-L22) không có `@Indexed(unique = true)` hay truy vấn kiểm tra trùng trước khi `save`, cho phép tạo nhiều tài khoản trùng `userName` hoặc `email`.
4. **Guest truy cập tự do `/MainUI/CheckGrammar` và `/LoadAllCourse`:** [MainUiController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/MainUiController.java#L101-L109) không chặn `user == null`; [ViewCourseUiController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/ViewCourseUiController.java#L28-L43) trả JSON danh sách khóa học cho Guest (`200`).
5. **Bộ test tích hợp `MongoPersistenceTests` lỗi toàn bộ 11/11 test trên MongoDB Atlas:** [MongoPersistenceTests.java](../EngMaster/src/test/java/com/DA/EngMaster/MongoPersistenceTests.java#L83) tạo tên DB `engmaster_test_` + 32 ký tự UUID (tổng 47 byte), vượt quá giới hạn 38 byte của MongoDB Atlas.

### Mức độ Trung bình (Medium)
6. **Thiếu Validation định dạng Email & độ dài Mật khẩu khi đăng ký:** [UserController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/UserController.java#L46) dùng `@Valid` nhưng [User.java](../EngMaster/src/main/java/com/DA/EngMaster/Models/User.java#L16-L28) không có `@NotBlank`, `@Email`, `@Size(min = 6)`, nên email `user@com` và mật khẩu `123` vẫn đăng ký thành công.
7. **Thiếu chức năng Hủy đăng ký khóa học (`UC-CRS-05`):** Không có nút trên giao diện `ViewEnrolledCourse.html` và không có endpoint xóa bản ghi `Progress`.
8. **Sai lệch phân quyền (RBAC) đối với Admin & Lecturer trên các màn hình học tập:**
   - Admin vẫn truy cập được `/MainUI/ViewCourse`, `/MainUI/ViewEnrolledCourse`, `/MainUI/ChatAI` và `/api/chat` (`200 OK`, trái ma trận RBAC: Admin = Không).
   - Lecturer vẫn truy cập được `/MainUI/ViewEnrolledCourse` (`200 OK`, trái ma trận RBAC), nhưng lại bị chặn `403` tại `/MainUI/api/detect` ([ImageDetectionController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/ImageDetectionController.java#L35-L37)) dù ma trận RBAC ghi Lecturer = Có.
   - Guest mở được `GET /MainUI/ViewScore` (`200 OK`, [MainUiController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/MainUiController.java#L119-L127)).
9. **Xử lý lỗi & bảo mật ở AI Object Detection (`UC-AI-01`):**
   - Gửi dữ liệu thiếu/sai định dạng tới `/MainUI/api/detect` trả **HTTP 500** thay vì `400` ([ImageDetectionController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/ImageDetectionController.java#L130-L133)).
   - Flask `ai-service` ([server.py](../ai-service/app/server.py#L22-L58)) bật `CORS(app)` và không có xác thực khi gọi trực tiếp cổng `5000`; đồng thời [inference.py](../ai-service/src/inference.py#L123-L126) gọi `cv2.imread(image_input)` nếu chuỗi đầu vào không có prefix `data:` và dài `<= 260` ký tự (nguy cơ đọc file ảnh nội bộ server).

### Mức độ Thấp / Sai lệch Đặc tả (Low)
10. **Admin không có giao diện modal Tra cứu Từ vựng:** [MainUiController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/MainUiController.java#L71-L85) chuyển Admin về `/MainUI/ManageAccount`, trang này không nhúng modal `#vocab-dialog`.
11. **Khác biệt chi tiết so với đặc tả:**
    - `UC-AUTH-03`: Đặc tả cho phép CV `.pdf`/`.docx`/`.jpg`, nhưng [LecturerApplicationController.java](../EngMaster/src/main/java/com/DA/EngMaster/Controller/LecturerApplicationController.java#L88-L95) chỉ chấp nhận PDF (`%PDF-`) và thêm trường bắt buộc `specialization`, `confirmed`.
    - `UC-UTL-03` & `UC-UTL-04`: Đã gộp vào trang `/MainUI/Translate` (dùng Web Speech API của trình duyệt).
    - `UC-AI-01`: Dùng `yolov8s-oiv7.pt` + `yolov8s-worldv2.pt` thay vì `YOLOv8n` + COCO như tài liệu mô tả.
    - `UC-AI-02`: Câu từ chối ngoài phạm vi trả về bằng tiếng Anh thay vì câu tiếng Việt mẫu trong đặc tả.
    - `UC-ADM-01`: Chỉ liệt kê và quản lý `learner`/`lecturer` (ẩn tài khoản `admin`), không tạo bảng `Lecturer` riêng khi duyệt đơn.
