# Tài liệu Đặc tả Yêu cầu Chức năng Hệ thống Website Học Tiếng Anh EngMaster (MasterEnglish)
## Phục vụ Thiết kế và Tự động hóa Tạo Kịch bản Kiểm thử (Test Cases Generation for AI Agent)

---

## 1. Tổng quan Hệ thống và Mô hình Tác nhân (System & Actor Overview)

### 1.1. Giới thiệu Hệ thống
Hệ thống **MasterEnglish (EngMaster)** là nền tảng học tiếng Anh trực tuyến tích hợp công nghệ Trí tuệ Nhân tạo (AI). Hệ thống cung cấp các chức năng hỗ trợ toàn diện từ học từ vựng trực quan thông qua mô hình AI nhận diện đồ vật YOLOv8n, tra cứu từ điển, kiểm tra ngữ pháp, luyện phát âm/nghe bằng Voice-to-Text và Text-to-Voice, chatbot AI trả lời thắc mắc tiếng Anh, đến quản lý khóa học, tiến độ học tập, bài kiểm tra và thẻ ôn tập Flashcard.

### 1.2. Danh sách Tác nhân (Actors)
* **Khách / Người dùng chưa đăng nhập (Guest):** Người truy cập trang chủ giới thiệu, xem thông tin tổng quan website, thực hiện đăng ký hoặc đăng nhập.
* **Học viên (Learner / Student):** Người dùng có tài khoản người học, tham gia các khóa học, ôn tập flashcard, làm bài kiểm tra, tra từ vựng, nhận diện đồ vật qua AI, chat với AI, nộp đơn đăng ký trở thành giảng viên.
* **Giảng viên (Lecturer / Instructor):** Người dùng có quyền tạo và quản lý khóa học, chương học, bài kiểm tra, đồng thời có đầy đủ quyền sử dụng các công cụ học tập tiếng Anh.
* **Quản trị viên (Admin):** Người quản trị hệ thống, có quyền quản lý tài khoản (xem, xóa) và phê duyệt/từ chối hồ sơ đăng ký làm giảng viên của học viên.

### 1.3. Ma trận Phân quyền Tác nhân (Role-Based Access Control Matrix)

| Nhóm Chức năng / Use Case | Khách (Guest) | Học viên (Learner) | Giảng viên (Lecturer) | Quản trị viên (Admin) |
| :--- | :---: | :---: | :---: | :---: |
| **Đăng ký / Đăng nhập** | Có | Có | Có | Có |
| **Xem Trang chủ Giới thiệu** | Có | Có | Có | Có |
| **Tra cứu Từ vựng** | Không | Có | Có | Có |
| **Kiểm tra Ngữ pháp** | Không | Có | Có | Có |
| **Chuyển Giọng nói -> Văn bản** | Không | Có | Có | Có |
| **Đọc Văn bản (Text -> Voice)** | Không | Có | Có | Có |
| **Nhận diện Đồ vật AI (YOLOv8n)** | Không | Có | Có | Không |
| **Chat với AI** | Không | Có | Có | Không |
| **Tìm kiếm & Tham gia Khóa học** | Không | Có | Có | Không |
| **Quản lý Khóa học Đã Đăng ký** | Không | Có | Không | Không |
| **Làm Bài kiểm tra & Ôn Flashcard** | Không | Có | Không | Không |
| **Nộp Đơn Đăng ký Làm Giảng viên** | Không | Có | Không | Không |
| **Tạo Khóa học & Nội dung** | Không | Không | Có | Không |
| **Quản lý Khóa học Đã Tạo (Sửa/Xóa)** | Không | Không | Có | Không |
| **Quản lý Tài khoản (Xem/Xóa)** | Không | Không | Không | Có |
| **Phê duyệt Hồ sơ Giảng viên** | Không | Không | Không | Có |

---

## 2. Phân hệ 1: Xác thực & Quản lý Tài khoản (Authentication & Profile)

### UC-AUTH-01: Đăng ký Tài khoản (User Registration)
* **Mã chức năng:** `UC-AUTH-01`
* **Tác nhân:** Khách / Người dùng mới
* **Mục đích:** Cho phép người dùng mới tạo tài khoản cá nhân trên hệ thống MasterEnglish.
* **Điều kiện tiên quyết:** Người dùng chưa đăng nhập và truy cập trang đăng ký.
* **Dữ liệu đầu vào & Quy tắc ràng buộc:**
  * `Username` (Tên đăng nhập): Chuỗi ký tự, không chứa ký tự đặc biệt, không được trùng lặp trong CSDL.
  * `Email`: Đúng định dạng email (`example@domain.com`), chưa được đăng ký trong CSDL.
  * `Password` (Mật khẩu): Chuỗi ký tự, tối thiểu 6 ký tự.
* **Luồng xử lý chính (Happy Path):**
  1. Người dùng chọn nút "Register" trên trang chủ hoặc giao diện đăng nhập.
  2. Hệ thống hiển thị giao diện form đăng ký.
  3. Người dùng nhập đầy đủ `Username`, `Email`, `Password`.
  4. Người dùng nhấn nút "Register".
  5. Hệ thống kiểm tra tính hợp lệ và sự tồn tại của `Username`/`Email` trong CSDL.
  6. Hệ thống lưu tài khoản mới vào cơ sở dữ liệu với vai trò mặc định là `Learner`.
  7. Hệ thống hiển thị thông báo thành công và chuyển hướng người dùng về trang chủ/đăng nhập.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Thiếu thông tin:* Bỏ trống 1 trong các trường -> Hệ thống hiển thị thông báo yêu cầu nhập đầy đủ thông tin.
  * *E2 - Trùng Username/Email:* `Username` hoặc `Email` đã tồn tại -> Hệ thống thông báo "Tài khoản hoặc Email đã tồn tại" và yêu cầu nhập lại.
  * *E3 - Định dạng Email sai:* Email không hợp lệ -> Hệ thống thông báo lỗi định dạng.
* **Kết quả mong đợi:** Tài khoản mới được ghi nhận vào CSDL, người dùng có thể đăng nhập.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Đăng ký thành công với dữ liệu hợp lệ.
  * Negative: Đăng ký trùng Username; Đăng ký trùng Email; Để trống tất cả các trường; Nhập Email sai định dạng (`user@com`, `user.com`); Nhập mật khẩu ngắn dưới ngưỡng quy định.

---

### UC-AUTH-02: Đăng nhập Hệ thống (User Login)
* **Mã chức năng:** `UC-AUTH-02`
* **Tác nhân:** Học viên, Giảng viên, Admin
* **Mục đích:** Xác thực danh tính người dùng và cấp quyền truy cập các tính năng theo vai trò (Role).
* **Điều kiện tiên quyết:** Người dùng đã có tài khoản trên hệ thống.
* **Dữ liệu đầu vào:**
  * `Username` (Tên đăng nhập)
  * `Password` (Mật khẩu)
* **Luồng xử lý chính (Happy Path):**
  1. Người dùng truy cập trang Đăng nhập ("Login").
  2. Người dùng nhập `Username` và `Password`.
  3. Người dùng nhấn nút "Login".
  4. Hệ thống kiểm tra thông tin trong bảng `User` (so sánh thông tin mã hóa mật khẩu Hashed Password).
  5. Nếu chính xác, hệ thống khởi tạo phiên đăng nhập (HttpSession/Token) và kiểm tra `Role`:
     * Nếu `Role = Admin` -> Chuyển hướng đến Dashboard Quản trị (`Account Management`).
     * Nếu `Role = Lecturer` -> Chuyển hướng đến Trang chủ Giảng viên (`Make/View Course`).
     * Nếu `Role = Learner` -> Chuyển hướng đến Trang chủ Học viên (`Join/Enrolled Course`).
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Sai Username hoặc Password:* Hệ thống hiển thị thông báo "Tên đăng nhập hoặc mật khẩu không chính xác" và yêu cầu nhập lại.
  * *E2 - Tài khoản không tồn tại:* Hệ thống thông báo tài khoản không tồn tại.
* **Kết quả mong đợi:** Người dùng đăng nhập thành công và tiếp cận đúng giao diện tương ứng với quyền của mình.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Đăng nhập thành công với vai trò Admin, Lecturer, Learner.
  * Negative: Đăng nhập sai mật khẩu; Đăng nhập Username không tồn tại; Để trống Username/Password; Kiểm tra phân quyền truy cập URL khi chưa đăng nhập.

---

### UC-AUTH-03: Đăng ký Trở thành Giảng viên (Become a Lecturer Application)
* **Mã chức năng:** `UC-AUTH-03`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Học viên nộp hồ sơ xin cấp quyền Giảng viên để có thể tạo và quản lý khóa học.
* **Điều kiện tiên quyết:** Học viên đã đăng nhập tài khoản.
* **Dữ liệu đầu vào & Quy tắc ràng buộc:**
  * `Full Name` (Họ và tên): Chuỗi ký tự văn bản.
  * `Email`: Địa chỉ email liên hệ.
  * `Phone Number` (Số điện thoại): Chuỗi số điện thoại hợp lệ.
  * `Educational Level` (Trình độ học vấn): Chọn cấp bằng (Bằng Cử nhân/Bachelor, Thạc sĩ, v.v.).
  * `Teaching Experience` (Kinh nghiệm giảng dạy): Số năm kinh nghiệm (số nguyên >= 0).
  * `CV File` (Tệp hồ sơ): Đính kèm file (PDF/DOCX/JPG).
  * `Cover Letter` (Thư giới thiệu/Động lực): Chuỗi văn bản mô tả.
* **Luồng xử lý chính (Happy Path):**
  1. Học viên chọn chức năng "Become a Lecturer" từ trang chủ.
  2. Hệ thống hiển thị form "Apply to Become a Lecturer".
  3. Học viên nhập thông tin cá nhân, kinh nghiệm và tải lên tệp CV.
  4. Học viên nhấn nút "Submit Application".
  5. Hệ thống ghi nhận yêu cầu vào bảng `BecomeLecRequest` với trạng thái chờ duyệt (Pending).
  6. Hệ thống hiển thị thông báo "Gửi yêu cầu thành công, chờ admin phê duyệt".
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Bỏ trống trường bắt buộc:* Hệ thống cảnh báo thiếu thông tin bắt buộc.
  * *E2 - File CV sai định dạng/quá dung lượng:* Hệ thống thông báo lỗi tải tệp.
* **Kết quả mong đợi:** Yêu cầu đăng ký làm giảng viên được lưu thành công vào CSDL chờ Admin xử lý.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Nộp hồ sơ đăng ký giảng viên thành công với đầy đủ thông tin và CV file.
  * Negative: Nộp form bỏ trống CV; Nhập số năm kinh nghiệm âm; Nộp file CV sai định dạng (.exe, .zip).

---

## 3. Phân hệ 2: Quản trị Hệ thống & Phê duyệt (Admin Operations)

### UC-ADM-01: Quản lý Tài khoản Người dùng (Account Management)
* **Mã chức năng:** `UC-ADM-01`
* **Tác nhân:** Admin
* **Mục đích:** Cho phép Admin theo dõi danh sách tất cả tài khoản và thực hiện xóa tài khoản vi phạm.
* **Điều kiện tiên quyết:** Admin đã đăng nhập với quyền quản trị.
* **Dữ liệu đầu vào:** Thao tác chọn dòng tài khoản và nhấn nút Xóa ("Delete" / Biểu tượng Thùng rác).
* **Luồng xử lý chính (Happy Path):**
  1. Admin truy cập giao diện "Account Management".
  2. Hệ thống truy vấn CSDL và hiển thị danh sách tất cả người dùng (Name, Role, Email, Actions).
  3. Admin chọn một tài khoản cần xóa và nhấn biểu tượng Xóa.
  4. Hệ thống hiển thị hộp thoại xác nhận: *"Bạn có chắc chắn muốn xóa tài khoản này không?"*.
  5. Admin nhấn xác nhận.
  6. Hệ thống xóa tài khoản khỏi CSDL (bảng `User`), hiển thị thông báo "Xóa tài khoản thành công" và cập nhật danh sách.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Admin hủy thao tác:* Admin nhấn "Hủy" trong hộp thoại xác nhận -> Hệ thống giữ nguyên tài khoản.
* **Kết quả mong đợi:** Tài khoản bị xóa khỏi CSDL và không thể đăng nhập được nữa.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Xem danh sách tài khoản đầy đủ; Xóa tài khoản thành công sau khi xác nhận.
  * Negative: Kiểm tra không thể xóa chính tài khoản Admin đang đăng nhập; Hủy bỏ thao tác xóa tài khoản.

---

### UC-ADM-02: Phê duyệt Yêu cầu Trở thành Giảng viên (Instructor Application Approval)
* **Mã chức năng:** `UC-ADM-02`
* **Tác nhân:** Admin
* **Mục đích:** Admin duyệt hoặc từ chối đơn xin nâng cấp tài khoản thành Giảng viên của Học viên.
* **Điều kiện tiên quyết:** Admin đăng nhập thành công và có danh sách đơn xin làm giảng viên chưa duyệt.
* **Dữ liệu đầu vào:** Quyết định của Admin (Phê duyệt / Từ chối) trên từng dòng yêu cầu.
* **Luồng xử lý chính (Happy Path - Phê duyệt):**
  1. Admin truy cập giao diện "Instructor Approval".
  2. Hệ thống hiển thị danh sách các học viên nộp đơn (Number, Name, Email, Mobile, Educational Level, Experience, Cover Letter, Actions).
  3. Admin xem chi tiết CV/Cover Letter.
  4. Admin nhấn nút Phê duyệt (Dấu tích xanh / "Approve").
  5. Hệ thống gọi `UpdateRole(Lecturer)`, cập nhật trường `Role` của học viên thành `Lecturer` trong bảng `User`, tạo bản ghi thông tin giảng viên (`Lecturer`).
  6. Hệ thống hiển thị thông báo "Phê duyệt tài khoản trở thành giảng viên thành công".
* **Luồng thay thế (Alternative Path - Từ chối):**
  * 4b. Admin nhấn nút Từ chối (Biểu tượng Thùng rác / "Reject").
  * 5b. Hệ thống cập nhật trạng thái đơn là Từ chối, giữ nguyên Role `Learner` cho học viên, hiển thị thông báo "Đã từ chối đơn đăng ký".
* **Kết quả mong đợi:** Quyền người dùng được nâng cấp lên Giảng viên (nếu duyệt) hoặc giữ nguyên Học viên (nếu từ chối).
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Phê duyệt đơn thành công -> Học viên đăng nhập lại có giao diện Giảng viên.
  * Alternative: Từ chối đơn đăng ký -> Role của học viên không đổi.

---

## 4. Phân hệ 3: Quản lý Khóa học & Nội dung (Course Management)

### UC-CRS-01: Tạo Khóa học Mới (Create Course)
* **Mã chức năng:** `UC-CRS-01`
* **Tác nhân:** Giảng viên (Lecturer)
* **Mục đích:** Giảng viên khởi tạo khóa học mới kèm theo các Chương (Sessions) và Bài kiểm tra (Tests).
* **Điều kiện tiên quyết:** Giảng viên đã đăng nhập hệ thống.
* **Dữ liệu đầu vào & Quy tắc ràng buộc:**
  * `Course Name` (Tên khóa học): Chuỗi văn bản, không bỏ trống.
  * `Difficulty` (Độ khó): Chọn danh mục (Easy, Medium, Hard).
  * `Level` (Cấp độ): Chọn cấp độ (A1, A2, B1, B2, C1, C2).
  * `Course Description` (Mô tả khóa học): Chuỗi văn bản mô tả.
  * `Course Image` (Hình ảnh khóa học): Tải tệp hình ảnh (.png, .jpg).
  * Thông tin Chương (`Session Name`, `Number`, `Session Description`).
  * Thông tin Bài kiểm tra (`Test Name`, `Test Number`).
* **Luồng xử lý chính (Happy Path):**
  1. Giảng viên chọn chức năng "Make a Course" / "Create Course".
  2. Hệ thống hiển thị giao diện form tạo khóa học.
  3. Giảng viên điền đầy đủ Tên, Độ khó, Cấp độ, Mô tả và tải Ảnh đại diện khóa học.
  4. Giảng viên bấm nút "Create Course" / "Add Session" để thêm danh sách Chương học (Session).
  5. Giảng viên điền thông tin Bài test và bấm "Add Test" để thêm Bài kiểm tra vào khóa học.
  6. Hệ thống kiểm tra dữ liệu và lưu thông tin Khóa học, Chương, Bài test vào CSDL.
  7. Hệ thống hiển thị thông báo tạo khóa học thành công và chuyển đến trang Quản lý khóa học.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Thiếu Tên khóa học hoặc thông tin bắt buộc:* Hệ thống yêu cầu nhập đầy đủ thông tin.
* **Kết quả mong đợi:** Khóa học mới được lưu thành công vào CSDL và xuất hiện trên danh sách khóa học chung.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Tạo khóa học thành công với đầy đủ thông tin khóa học, chương và bài test.
  * Negative: Bỏ trống Tên khóa học; Tạo khóa học không có chương học nào; Upload file ảnh sai định dạng (.pdf).

---

### UC-CRS-02: Chỉnh sửa Khóa học (Edit Course)
* **Mã chức năng:** `UC-CRS-02`
* **Tác nhân:** Giảng viên (Lecturer)
* **Mục đích:** Cho phép Giảng viên cập nhật thông tin khóa học, thêm/sửa/xóa các Chương và Bài kiểm tra đã tạo.
* **Điều kiện tiên quyết:** Khóa học đã tồn tại và do chính Giảng viên đó tạo ra.
* **Dữ liệu đầu vào:** Thông tin khóa học cập nhật, yêu cầu thêm/sửa/xóa Session hoặc Test.
* **Luồng xử lý chính (Happy Path):**
  1. Giảng viên chọn giao diện "Manage Courses".
  2. Hệ thống hiển thị danh sách khóa học do Giảng viên quản lý.
  3. Giảng viên nhấn nút "Edit" tại khóa học mong muốn.
  4. Hệ thống hiển thị trang "Edit Course" chứa thông tin chi tiết khóa học, danh sách Sessions Overview và Tests Overview.
  5. Giảng viên chỉnh sửa Tên/Mô tả/Độ khó, hoặc nhấn biểu tượng Sửa/Thêm/Xóa Chương và Bài test.
  6. Giảng viên nhấn nút "Save".
  7. Hệ thống cập nhật dữ liệu trong CSDL và hiển thị thông báo "Cập nhật khóa học thành công".
* **Kết quả mong đợi:** Các thay đổi về khóa học được lưu trữ chính xác.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Sửa tên khóa học thành công; Thêm một chương học mới vào khóa học hiện có; Xóa một bài test khỏi khóa học.
  * Negative: Sửa tên khóa học thành chuỗi rỗng và lưu; Giảng viên A cố gắng sửa khóa học của Giảng viên B (Kiểm tra authorization).

---

### UC-CRS-03: Xóa Khóa học (Delete Course)
* **Mã chức năng:** `UC-CRS-03`
* **Tác nhân:** Giảng viên (Lecturer)
* **Mục đích:** Xóa hoàn toàn một khóa học khỏi hệ thống.
* **Điều kiện tiên quyết:** Giảng viên đang quản lý khóa học cần xóa.
* **Luồng xử lý chính (Happy Path):**
  1. Giảng viên vào trang "Manage Courses".
  2. Giảng viên nhấn nút "Delete" tại khóa học cần xóa.
  3. Hệ thống hiển thị cảnh báo: *"Bạn có chắc chắn muốn xóa khóa học này không?"*.
  4. Giảng viên nhấn Xác nhận ("OK").
  5. Hệ thống xóa khóa học cùng các Session/Test liên quan trong CSDL.
  6. Hệ thống hiển thị thông báo "Thông báo khóa học đã được xóa" và cập nhật lại giao diện.
* **Kết quả mong đợi:** Khóa học không còn xuất hiện trên hệ thống.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Xóa khóa học thành công sau khi xác nhận.
  * Negative: Hủy thao tác xóa khóa học; Kiểm tra ràng buộc khi học viên đang tham gia khóa học bị xóa.

---

### UC-CRS-04: Tìm kiếm & Tham gia Khóa học (Browse & Join Course)
* **Mã chức năng:** `UC-CRS-04`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Học viên xem danh sách các khóa học công khai, tìm kiếm/lọc theo cấp độ và đăng ký tham gia.
* **Điều kiện tiên quyết:** Học viên đã đăng nhập tài khoản.
* **Dữ liệu đầu vào:**
  * `Search Keyword` (Từ khóa tìm kiếm tên khóa học).
  * `Level Filter` (Bộ lọc cấp độ: All Level, A1, B1, Advanced...).
* **Luồng xử lý chính (Happy Path):**
  1. Học viên chọn chức năng "Join a Course" / "Available Courses".
  2. Hệ thống hiển thị danh sách các khóa học hiện có (Tên, Mô tả ngắn, Cấp độ, Số học viên).
  3. (Tùy chọn) Học viên gõ từ khóa tìm kiếm hoặc chọn cấp độ -> Hệ thống tự động lọc danh sách tương ứng.
  4. Học viên nhấn chọn một khóa học để xem thông tin chi tiết.
  5. Học viên nhấn nút "Enroll Now" / "Enroll in Course".
  6. Hệ thống kiểm tra học viên đã tham gia chưa:
     * Nếu chưa tham gia: Hệ thống ghi nhận đăng ký, tạo bản ghi tiến trình `Progress` cho học viên và hiển thị thông báo "Đăng ký khóa học thành công".
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Học viên đã đăng ký khóa học này trước đó:* Hệ thống thông báo "Học viên đã tham gia khóa học này" và chuyển hướng đến trang nội dung bài học.
* **Kết quả mong đợi:** Học viên được thêm vào danh sách lớp và có thể truy cập nội dung học.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Tìm kiếm khóa học theo tên thành công; Lọc khóa học theo Cấp độ A1; Bấm "Enroll Now" tham gia khóa học mới thành công.
  * Negative: Tìm kiếm với từ khóa không tồn tại -> Hiển thị danh sách rỗng; Bấm Enroll vào khóa học đã đăng ký trước đó.

---

### UC-CRS-05: Quản lý Khóa học Đã Đăng ký & Tiến trình (Enrolled Courses & Progress)
* **Mã chức năng:** `UC-CRS-05`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Cho phép học viên theo dõi danh sách các khóa học mình đang theo học, xem tiến trình phần trăm hoàn thành và hủy đăng ký nếu muốn.
* **Điều kiện tiên quyết:** Học viên đã đăng nhập và đã đăng ký ít nhất 1 khóa học.
* **Luồng xử lý chính (Happy Path):**
  1. Học viên chọn "View Enrolled Course" / "View your Course".
  2. Hệ thống hiển thị danh sách khóa học đã tham gia cùng thanh tiến trình học tập (`Progress Bar`, số Session/Test đã hoàn thành).
  3. Học viên chọn một khóa học -> Hệ thống hiển thị chi tiết các chương học, bài test và hoạt động hiện tại.
* **Luồng thay thế (Hủy khóa học):**
  1. Tại danh sách khóa học đã đăng ký, học viên nhấn nút "Delete Course" / "Hủy khóa học".
  2. Hệ thống yêu cầu xác nhận.
  3. Học viên nhấn Đồng ý -> Hệ thống xóa bản ghi `Progress` của học viên đối với khóa học đó và cập nhật lại giao diện.
* **Kết quả mong đợi:** Hiển thị chính xác tiến trình học hoặc xóa khóa học khỏi danh sách đã đăng ký.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Xem danh sách khóa học đã đăng ký kèm phần trăm tiến trình chính xác; Hủy đăng ký khóa học thành công.
  * Negative: Truy cập trang khi chưa đăng ký khóa học nào -> Hiển thị thông báo "Chưa đăng ký khóa học nào".

---

## 5. Phân hệ 4: Kiểm tra Đánh giá & Ôn tập (Assessment & Flashcard)

### UC-TST-01: Làm Bài kiểm tra Trắc nghiệm (Take Vocabulary / Course Test)
* **Mã chức năng:** `UC-TST-01`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Đánh giá mức độ ghi nhớ từ vựng và kiến thức của học viên qua các bài kiểm tra trắc nghiệm.
* **Điều kiện tiên quyết:** Học viên đã đăng ký khóa học và truy cập vào bài kiểm tra của khóa học đó.
* **Dữ liệu đầu vào:** Đáp án chọn cho từng câu hỏi (Option A, B, C, D), thao tác nhấn "Next Question", "Previous", "Submit Test".
* **Luồng xử lý chính (Happy Path):**
  1. Học viên chọn bài kiểm tra trong danh sách Session/Test của khóa học.
  2. Hệ thống hiển thị giao diện làm bài kiểm tra: Danh sách câu hỏi, đồng hồ đếm ngược thời gian (`Time Left`).
  3. Học viên chọn đáp án cho từng câu hỏi và nhấn "Next Question" để chuyển câu.
  4. Sau khi hoàn thành, học viên nhấn nút "Submit Test".
  5. Hệ thống thu nhận đáp án, chấm điểm tự động dựa trên đáp án đúng (`correct_answer`), ghi nhận điểm số (`current_score`) và thời gian làm bài vào CSDL.
  6. Hệ thống hiển thị kết quả điểm số và thông báo hoàn thành bài test.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Hết giờ làm bài:* Đồng hồ `Time Left` về 00:00:00 -> Hệ thống tự động nộp bài và chấm điểm các câu đã chọn.
* **Kết quả mong đợi:** Điểm số được ghi nhận chính xác vào tiến độ học tập (`Progress`).
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Làm bài và nộp bài thủ công thành công; Chọn đúng 100% câu hỏi -> Đạt điểm tối đa.
  * Edge/Boundary: Làm bài hết thời gian đếm ngược (Auto-submit); Nộp bài khi chưa chọn hết tất cả câu hỏi.

---

### UC-TST-02: Ôn tập Từ vựng qua Flashcard (Flashcard Learning)
* **Mã chức năng:** `UC-TST-02`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Học viên ôn tập từ vựng tương tác bằng thẻ ghi nhớ hai mặt (Từ tiếng Anh <-> Nghĩa tiếng Việt).
* **Điều kiện tiên quyết:** Học viên đã tham gia khóa học có tích hợp Flashcard.
* **Luồng xử lý chính (Happy Path):**
  1. Học viên truy cập vào nội dung khóa học/chương học đã đăng ký.
  2. Học viên chọn chức năng "Flashcard".
  3. Hệ thống lấy dữ liệu từ vựng (`Vocab`) từ LocalStorage / CSDL và hiển thị danh sách các thẻ Flashcard.
  4. Học viên nhấn vào từng thẻ để lật mặt xem nghĩa tiếng Việt hoặc từ tiếng Anh tương ứng (ví dụ: `head` <-> `đầu`, `mắt` <-> `eye`).
  5. Học viên chuyển qua lại giữa các thẻ từ vựng để ghi nhớ.
* **Kết quả mong đợi:** Các thẻ Flashcard hiển thị mượt mà, chính xác cặp từ vựng - nghĩa.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Hiển thị đúng danh sách flashcard của chương; Lật thẻ xem nghĩa thành công.
  * Negative: Chương học không có từ vựng nào -> Hiển thị thông báo không có dữ liệu flashcard.

---

## 6. Phân hệ 5: Các Tiện ích Học tập Tiếng Anh (English Utilities)

### UC-UTL-01: Tra cứu Từ vựng (Vocabulary Lookup / Look Up Vocab)
* **Mã chức năng:** `UC-UTL-01`
* **Tác nhân:** Học viên, Giảng viên
* **Mục đích:** Hỗ trợ tra cứu nhanh nghĩa của từ, phiên âm và ví dụ sử dụng.
* **Điều kiện tiên quyết:** Người dùng đã đăng nhập hệ thống.
* **Dữ liệu đầu vào:** `Keyword` (Từ vựng cần tra, ví dụ: "hello").
* **Luồng xử lý chính (Happy Path):**
  1. Người dùng chọn nút "Look Up Vocab" từ trang chủ.
  2. Hệ thống hiển thị cửa sổ "Vocabulary Checker".
  3. Người dùng nhập từ cần tra vào ô tìm kiếm và nhấn nút "Check Word".
  4. Hệ thống gửi yêu cầu đến API Từ điển (`VocabAPI` / CSDL `vocab`).
  5. Hệ thống hiển thị bảng kết quả gồm: Từ (`Word`), Nghĩa (`Meaning`), Phiên âm (`Phonetic`), Ví dụ cách dùng (`Usage`).
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Từ vựng không tồn tại:* Từ tra cứu không có trong từ điển -> Hệ thống hiển thị thông báo "Không tìm thấy từ vựng này trong từ điển".
* **Kết quả mong đợi:** Hiển thị kết quả tra cứu từ vựng đầy đủ thông tin.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Tra cứu từ tiếng Anh hợp lệ ("hello", "course") -> Trả về bảng thông tin nghĩa và phiên âm.
  * Negative: Tra cứu từ không có trong từ điển; Tra cứu ký tự đặc biệt hoặc chuỗi rỗng.

---

### UC-UTL-02: Kiểm tra Ngữ pháp (Grammar Check)
* **Mã chức năng:** `UC-UTL-02`
* **Tác nhân:** Học viên, Giảng viên
* **Mục đích:** Phân tích đoạn văn bản tiếng Anh người dùng nhập vào để phát hiện lỗi ngữ pháp, chính tả và gợi ý sửa.
* **Điều kiện tiên quyết:** Người dùng đã đăng nhập và mở giao diện Grammar Check.
* **Dữ liệu đầu vào:** `Input Text` (Đoạn văn bản tiếng Anh cần kiểm tra).
* **Luồng xử lý chính (Happy Path):**
  1. Người dùng chọn chức năng "Check Grammar".
  2. Hệ thống hiển thị giao diện gồm ô nhập `Input Text` và khung `Analysis Result`.
  3. Người dùng nhập đoạn văn bản tiếng Anh và nhấn nút "Check Grammar".
  4. Hệ thống gửi văn bản đến dịch vụ phân tích ngữ pháp (`GrammarAPI`).
  5. Nếu văn bản đúng ngữ pháp: Hệ thống thông báo "Văn bản đúng ngữ pháp".
  6. Nếu văn bản có lỗi: Hệ thống tô đỏ/đánh dấu lỗi sai và hiển thị danh sách các lỗi ngữ pháp kèm gợi ý chỉnh sửa tại ô `Analysis Result`.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Nhập chuỗi rỗng:* Bấm Check khi chưa nhập văn bản -> Hệ thống thông báo yêu cầu nhập văn bản.
* **Kết quả mong đợi:** Phân tích và hiển thị chính xác các lỗi ngữ pháp tiếng Anh.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Phân tích đoạn văn đúng ngữ pháp; Phân tích đoạn văn có lỗi sai ngữ pháp (ví dụ: "He go to school yesterday") -> Chỉ ra lỗi thì quá khứ.
  * Negative: Để trống ô văn bản; Nhập văn bản bằng tiếng Việt -> Hệ thống cảnh báo hoặc yêu cầu nhập tiếng Anh.

---

### UC-UTL-03: Chuyển Giọng nói sang Văn bản (Voice to Text / Speech Recognition)
* **Mã chức năng:** `UC-UTL-03`
* **Tác nhân:** Học viên, Giảng viên
* **Mục đích:** Thu âm giọng nói của người dùng qua micro và chuyển thành đoạn văn bản tiếng Anh tương ứng.
* **Điều kiện tiên quyết:** Thiết bị của người dùng có Micro và trình duyệt đã cấp quyền truy cập Micro.
* **Dữ liệu đầu vào:** Luồng âm thanh giọng nói (Audio input từ Micro) sau khi nhấn nút "Listen".
* **Luồng xử lý chính (Happy Path):**
  1. Người dùng chọn chức năng "Voice To Text".
  2. Hệ thống hiển thị giao diện "Voice to Text".
  3. Người dùng nhấn nút "Listen" và nói/đọc đoạn văn bản tiếng Anh vào Micro.
  4. Hệ thống thu âm và gửi dữ liệu giọng nói đến API xử lý `SpeechToTextAPI`.
  5. Hệ thống chuyển đổi âm thanh thành văn bản và hiển thị đoạn văn bản nhận diện được lên màn hình.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Người dùng từ chối quyền Micro:* Hệ thống hiển thị thông báo lỗi yêu cầu cấp quyền Micro.
  * *E2 - Âm thanh không rõ / Không có tiếng:* Hệ thống thông báo "Không nhận diện được giọng nói, vui lòng thử lại".
* **Kết quả mong đợi:** Văn bản hiển thị khớp với nội dung giọng nói người dùng vừa đọc.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Nói tiếng Anh rõ ràng -> Nhận diện chính xác văn bản.
  * Negative: Kiểm tra khi chặn quyền Micro; Kiểm tra khi giữ yên lặng không nói gì.

---

### UC-UTL-04: Đọc Văn bản / Chuyển Văn bản thành Giọng nói (Text to Voice / Speech Synthesis)
* **Mã chức năng:** `UC-UTL-04`
* **Tác nhân:** Học viên, Giảng viên
* **Mục đích:** Hệ thống phát âm thanh đọc đoạn văn bản tiếng Anh do người dùng nhập vào để hỗ trợ luyện nghe/phát âm.
* **Điều kiện tiên quyết:** Thiết bị có loa/tai nghe hoạt động bình thường.
* **Dữ liệu đầu vào:** `Text Input` (Đoạn văn bản cần đọc), Lựa chọn ngôn ngữ (`Choose Language`).
* **Luồng xử lý chính (Happy Path):**
  1. Người dùng chọn chức năng "Text To Voice".
  2. Người dùng nhập đoạn văn bản vào ô "Enter text here...".
  3. Người dùng chọn ngôn ngữ phát âm (ví dụ: English).
  4. Người dùng nhấn nút "Speak".
  5. Hệ thống gọi dịch vụ phát âm thanh và phát bài đọc văn bản qua loa của thiết bị.
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Ô văn bản rỗng:* Nhấn "Speak" khi chưa nhập chữ -> Hệ thống yêu cầu nhập văn bản.
* **Kết quả mong đợi:** Hệ thống phát âm thanh chuẩn xác theo đúng văn bản đã nhập.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Nhập đoạn văn tiếng Anh và bấm "Speak" -> Loa phát âm thanh bài đọc.
  * Negative: Để trống ô văn bản; Nhập chuỗi ký tự đặc biệt không thể phát âm.

---

## 7. Phân hệ 6: Tính năng Trí tuệ Nhân tạo AI (AI-Powered Core)

### UC-AI-01: Nhận diện Đồ vật Hỗ trợ Học Từ vựng (AI Object Detection YOLOv8n)
* **Mã chức năng:** `UC-AI-01`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Học viên tải ảnh chụp thực tế chứa các đồ vật, mô hình AI (YOLOv8n) tự động phân tích, vẽ khung bao (Bounding Box) và trả về danh sách từ vựng tiếng Anh tương ứng để hỗ trợ học tập trực quan.
* **Điều kiện tiên quyết:** Học viên đã đăng nhập và truy cập chức năng "Nhận diện đồ vật".
* **Dữ liệu đầu vào:** Tệp hình ảnh chứa đồ vật (.jpg, .png) tải lên từ máy tính hoặc chụp từ camera.
* **Quy trình xử lý AI của Hệ thống:**
  1. *Pre-processing:* Ảnh tải lên được resize về kích thước chuẩn `640x640` pixels, chuẩn hóa dải pixel `[0, 255]` -> `[0.0, 1.0]`.
  2. *Inference:* Mô hình `YOLOv8n` thực hiện lan truyền xuôi dự đoán Bounding Box và Confidence Score.
  3. *Post-processing:* Lọc qua Confidence Threshold và thuật toán Non-Maximum Suppression (NMS) để loại bỏ khung bao trùng lặp.
  4. *Metadata Mapping:* Ánh xạ `class_id` từ tập dữ liệu COCO thành từ vựng tiếng Anh chuẩn (ví dụ: `class 41` -> `cup`, `couch`, `potted plant`, `tv`).
* **Luồng xử lý chính (Happy Path):**
  1. Học viên vào giao diện "Nhận diện đồ vật hỗ trợ học từ vựng".
  2. Học viên tải ảnh chứa các đồ vật trong phòng/đời sống (ví dụ: ảnh phòng khách).
  3. Học viên nhấn nút "Nhận diện".
  4. Hệ thống gửi ảnh qua API YOLOv8, xử lý suy luận và trả về kết quả JSON.
  5. Màn hình hiển thị:
     * Ảnh kết quả với các Khung bao (Bounding Box) vẽ quanh đồ vật được phát hiện.
     * Danh sách các từ vựng tiếng Anh tương ứng kèm tỷ lệ phần trăm chính xác (Confidence Score, ví dụ: `potted plant 84%`, `tv 78%`, `couch 75%`).
     * Tổng số vật thể tìm thấy và thời gian xử lý AI (ví dụ: "Tìm thấy: 6 vật thể - Thời gian: 141.9 ms").
* **Luồng ngoại lệ & Lỗi (Exception Flows):**
  * *E1 - Ảnh không chứa đồ vật nào trong COCO dataset / Ảnh mờ:* AI không nhận diện được -> Hệ thống hiển thị thông báo "Không nhận diện được đồ vật nào trong ảnh, vui lòng thử lại với ảnh khác".
  * *E2 - File tải lên không phải là ảnh:* Tải file .pdf, .txt -> Hệ thống báo lỗi định dạng tệp.
* **Kết quả mong đợi:** Hiển thị chính xác tên từ vựng tiếng Anh và khung bao đồ vật trên ảnh.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Tải ảnh phòng khách rõ nét -> Nhận diện đúng sofa (`couch`), tivi (`tv`), cây cảnh (`potted plant`); Kiểm tra hiển thị Bounding Box và thanh tỷ lệ phần trăm tự tin.
  * Negative: Tải file không phải hình ảnh; Tải ảnh rỗng/hoàn toàn tối đen; Tải ảnh dung lượng quá lớn vượt giới hạn hệ thống.

---

### UC-AI-02: Trợ lý Hỏi đáp Tiếng Anh Thông minh (Chatbot AI Assistant)
* **Mã chức năng:** `UC-AI-02`
* **Tác nhân:** Học viên (Learner)
* **Mục đích:** Cung cấp hộp thoại trò chuyện trực tiếp với AI để học viên giải đáp các thắc mắc chuyên sâu về tiếng Anh (ngữ pháp, từ vựng, cách dùng câu).
* **Điều kiện tiên quyết:** Học viên truy cập giao diện "Chat with AI".
* **Dữ liệu đầu vào:** `User Message` (Tin nhắn/câu hỏi của học viên).
* **Quy tắc xử lý AI (System Prompt Restriction):**
  * Chatbot được cấu hình giới hạn phạm vi Lĩnh vực: Chỉ trả lời các nội dung liên quan đến Tiếng Anh và học ngoại ngữ.
  * Nếu tin nhắn KHÔNG liên quan đến tiếng Anh -> Hệ thống từ chối trả lời và nhắc nhở học viên hỏi đúng chủ đề.
* **Luồng xử lý chính (Happy Path):**
  1. Học viên chọn chức năng "Chat with AI".
  2. Hệ thống hiển thị cửa sổ trò chuyện Chatbot.
  3. Học viên nhập câu hỏi (ví dụ: *"Phân biệt giữa Present Perfect và Past Simple?"*) và nhấn "Send".
  4. Hệ thống phân tích nội dung tin nhắn.
  5. Hệ thống xác nhận nội dung liên quan đến tiếng Anh -> Gửi prompt tới AI Model -> AI trả về câu trả lời giải thích rõ ràng.
  6. Hệ thống hiển thị câu trả lời của AI trên giao diện chat.
* **Luồng thay thế (Từ chối câu hỏi ngoài phạm vi):**
  * 4b. Học viên hỏi câu hỏi không liên quan đến tiếng Anh (ví dụ: *"Thời tiết hôm nay thế nào?"* hoặc *"Viết code Python giúp tôi"*).
  * 5b. Hệ thống nhận diện nội dung ngoài phạm vi -> Trả về thông báo từ chối: *"Tôi là trợ lý học tiếng Anh, vui lòng chỉ hỏi các câu hỏi liên quan đến chủ đề học tiếng Anh."*.
* **Kết quả mong đợi:** Trả lời chính xác thắc mắc tiếng Anh và từ chối các câu hỏi ngoài phạm vi.
* **Gợi ý Test Cases cho AI Agent:**
  * Positive: Hỏi ngữ pháp tiếng Anh -> AI trả về lời giải thích chính xác; Hỏi nghĩa và cách dùng từ -> AI phản hồi tốt.
  * Negative / Security Filter: Hỏi về chủ đề lập trình, thời tiết, chính trị -> AI từ chối trả lời đúng theo quy tắc; Nhập tin nhắn rỗng.

---

## 8. Hướng dẫn & Chiến lược Tạo Test Cases dành cho AI Testing Agent

### 8.1. Cấu trúc Kịch bản Kiểm thử Standard (Test Case Format)
AI Testing Agent khi đọc tài liệu này cần sinh ra các kịch bản kiểm thử tuân theo bảng cấu trúc tiêu chuẩn sau:

| Trường Thông tin | Mô tả Chi tiết |
| :--- | :--- |
| **Test Case ID** | Mã kịch bản duy nhất (VD: `TC_AUTH_01_01`, `TC_AI_01_02`). |
| **Module / Feature** | Tên phân hệ & Tên chức năng kiểm thử. |
| **Test Title / Summary** | Tóm tắt mục tiêu của kịch bản test. |
| **Test Priority** | Mức độ ưu tiên (`High` / `Medium` / `Low`). |
| **Preconditions** | Các điều kiện cần thiết trước khi thực hiện test. |
| **Test Steps** | Các bước thao tác chi tiết từng bước. |
| **Test Data** | Dữ liệu đầu vào cụ thể được sử dụng trong kịch bản. |
| **Expected Result** | Kết quả kỳ vọng hệ thống phải đạt được. |
| **Test Category** | Loại kiểm thử (`Positive`, `Negative`, `Boundary`, `Authorization`, `Security`). |

### 8.2. Ma trận Bao phủ Kiểm thử Khuyến nghị (Test Coverage Strategy)
AI Agent cần đảm bảo quét qua 5 nhóm chiến lược kiểm thử cho toàn bộ hệ thống:

1. **Positive Functional Testing (Luồng thành công):** Kiểm thử với dữ liệu hợp lệ cho tất cả 16 Use Cases chính.
2. **Negative & Validation Testing (Luồng dữ liệu lỗi):** Kiểm thử để trống trường bắt buộc, nhập sai định dạng email, mật khẩu ngắn, tải tệp sai extension.
3. **Role-Based Access Security Testing (Kiểm thử Phân quyền):**
   * Học viên cố tình truy cập URL tạo khóa học của Giảng viên -> Kỳ vọng: Bị chặn (403 Forbidden).
   * Giảng viên A cố tình sửa/xóa khóa học của Giảng viên B -> Kỳ vọng: Bị chặn.
   * Khách/Học viên cố tình truy cập trang Admin Account Management -> Kỳ vọng: Bị chặn.
4. **AI Model Boundary & Exception Testing (Kiểm thử Biên & Lỗi Tính năng AI):**
   * Tải ảnh mờ/tối/không có vật thể -> AI trả về thông báo phù hợp không gây crash ứng dụng.
   * Chatbot hỏi câu hỏi vi phạm phạm vi -> Chatbot từ chối trả lời chính xác.
5. **UI & Cross-Browser Testing (Giao diện & Tương thích):** Kiểm thử hiển thị giao diện Responsive trên Mobile, Tablet, Desktop đối với các thành phần Bootstrap.
