# EngMaster

Ứng dụng học tiếng Anh dùng Spring Boot, JDK 21 và MongoDB Atlas.

## Khởi chạy nhanh bằng 1 lệnh (Windows)

Từ thư mục gốc `D:\DA`, chỉ cần chạy một lệnh duy nhất để khởi động cả **AI Service** (`http://127.0.0.1:5000`) và **Spring Boot Web App** (`http://localhost:8080`):

- PowerShell:
  ```powershell
  .\start.ps1
  ```
- Command Prompt (CMD) hoặc click đúp:
  ```cmd
  start.bat
  ```

Các tùy chọn hỗ trợ:
- `.\start.ps1 -CheckOnly` — Kiểm tra trước JDK 21+, Python `.venv` trong `ai-service` và cổng `5000` / `8080` mà không khởi chạy server.
- `.\start.ps1 -SeparateWindows` — Mở 2 cửa sổ PowerShell riêng cho AI Service và Spring Boot để tiện theo dõi log.
- `.\start.ps1 -Port 8081` — Chạy web Java trên cổng tùy chọn (mặc định `8080`).

> Lưu ý: Script tự động tìm JDK 21+ (ví dụ `~/.jdks/ms-21*`, `Program Files\Java\jdk-21*`) và khởi động AI service trước, chờ `/health` trả `200` rồi mới chạy Spring Boot. Nhấn `Ctrl+C` ở chế độ mặc định để dừng cả hai tiến trình.

## Chạy thủ công trên Windows

1. Trong Atlas, tạo cluster, thêm IP hiện tại vào **IP Access List** và tạo tài khoản database có quyền đọc/ghi database `engmaster`. Vào **Connect → Drivers** để lấy chuỗi kết nối.
2. Trong PowerShell, chạy từ thư mục gốc của repo. Thay giá trị mẫu bằng URI của bạn.

   ```powershell
   cd .\EngMaster
   $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
   $env:MONGODB_URI = 'mongodb+srv://USERNAME:PASSWORD@CLUSTER.mongodb.net/?retryWrites=true&w=majority'
   .\mvnw.cmd spring-boot:run
   ```

   Nếu mật khẩu có ký tự đặc biệt như `@`, hãy mã hóa ký tự đó trong URI, ví dụ `%40`.

3. Mở [http://localhost:8080](http://localhost:8080).

Ứng dụng đọc khóa Gemini từ `GEMINI_API_KEY` và cấu hình gửi thư từ `MAIL_USERNAME`, `MAIL_PASSWORD`. Đặt các biến cần dùng trong cấu hình chạy IntelliJ hoặc trong cùng cửa sổ PowerShell chạy ứng dụng.

## Nhận diện đồ vật và sổ tay từ vựng

Chạy dịch vụ AI trong một cửa sổ PowerShell riêng, từ thư mục gốc của kho mã nguồn:

```powershell
cd .\ai-service
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe .\app\server.py
```

Spring Boot kết nối với Flask qua `http://127.0.0.1:5000`. Đặt `AI_SERVICE_URL` nếu dịch vụ chạy ở địa chỉ khác. Chọn **Nhận diện đồ vật** trên Dashboard học viên để nhận diện ảnh, lưu từ vào **Sổ tay từ vựng** và ôn tập với flashcards. Dịch vụ hỗ trợ 3 chế độ/trọng số trong `ai-service/models`: `yolov8s-oiv7.pt`, `yolov8s-worldv2.pt` và `yolov8-custom.pt` (model tự huấn luyện trên bộ dữ liệu `HomeObjects-3K`, 12 lớp đồ vật trong nhà). Ngoài ra, **Chat với AI** hỗ trợ lưu lịch sử hội thoại trên MongoDB và giữ ngữ cảnh đa lượt qua `conversationId`.

## Cấu hình lưu ảnh bìa và video bài giảng

Trong Cloudinary Console, lấy chuỗi `CLOUDINARY_URL` từ **Settings → API Keys**. Nếu chạy bằng IntelliJ, mở **Run → Edit Configurations → EngMasterApplication → Environment variables**, thêm biến `CLOUDINARY_URL` rồi chạy lại ứng dụng.

Nếu chạy bằng PowerShell, đặt biến trong cùng cửa sổ trước khi chạy Maven.

```powershell
$env:CLOUDINARY_URL = 'cloudinary://API_KEY:API_SECRET@CLOUD_NAME'
```

Ảnh bìa tải lên mới lưu trên Cloudinary. MongoDB lưu URL hiển thị và mã ảnh. Các ảnh cũ đã lưu trong MongoDB vẫn được trang danh sách khóa học đọc như trước.

Video bài giảng tải lên mới lưu dưới dạng tài nguyên có xác thực trên Cloudinary, với mã bắt đầu bằng `engmaster/lesson-videos/`. MongoDB lưu thông tin video, còn ứng dụng kiểm tra quyền học viên trước khi phát. Video đã lưu trong MongoDB vẫn phát được và sẽ chuyển sang Cloudinary nếu giảng viên tải video thay thế.

## Chuyển dữ liệu hiện có từ XAMPP

Chạy các lệnh sau trong thư mục `EngMaster`, cùng phiên PowerShell đã đặt `MONGODB_URI`. Bật MySQL trong XAMPP và dừng ứng dụng trong lúc chuyển dữ liệu. Dùng database đích còn trống cho lần chuyển đầu tiên.

```powershell
python -m pip install pymongo PyMySQL
python .\migrate_xampp_to_atlas.py
```

Script mặc định đọc database `EngMaster` từ `127.0.0.1:3306` bằng tài khoản `root` và hỏi mật khẩu MySQL. Nếu cấu hình XAMPP của bạn khác, đặt `MYSQL_DATABASE`, `MYSQL_HOST`, `MYSQL_PORT` hoặc `MYSQL_USER` trước khi chạy. Script giữ nguyên ID, liên kết, tiến độ và tệp đính kèm. Bạn có thể chạy lại nếu quá trình bị gián đoạn. Các bản ghi có cùng ID đã tồn tại được giữ nguyên.

Nếu MySQL có bảng `personal_vocab` từ nhánh `develop`, script cũng chuyển sổ tay của từng học viên. Sau khi kiểm tra số bản ghi được chuyển, chạy `.\mvnw.cmd spring-boot:run`. Bạn có thể tắt XAMPP khi chạy ứng dụng với Atlas.
