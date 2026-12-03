# Mã hóa giao diện và làm rối JavaScript (bản 36g)

## Nói thật trước
**Không có mã hóa nào không thể phá** khi app phải tự giải mã để chạy — chìa khóa luôn nằm trong APK
dưới dạng nào đó. Việc này không chặn được người quyết tâm và rành kỹ thuật. Nó chỉ **xóa bỏ cách lục dễ nhất**:
giải nén APK (như mở một tệp zip) rồi đọc thẳng `assets/index.html`. Từ bản này, cách đó không còn dùng được nữa,
còn gỡ bằng cách khác (chạy app và bẫy bộ nhớ lúc nó giải mã) thì vẫn làm được, chỉ tốn công hơn nhiều.

## App vẫn chạy y hệt
Mình đã chạy lại toàn bộ bài đo thật (PERFORMANCE, ENDURANCE, Lịch sử, So sánh, Chi tiết, Cài đặt, LAB 6 mục,
NOR-AI, Gửi kết quả ẩn danh, 9 ngôn ngữ) trên bản đã làm rối: **0 trong 20 màn hình khác biệt** so với bản
trước khi làm rối. Chỉ phần build Java/Gradle chưa chạy thật ở đây, build trên GitHub Actions mới biết chắc.

## Đã làm
1. **Làm rối JavaScript**: mỗi lần build, workflow tự tách từng khối `<script>` trong giao diện, bỏ hết khoảng
   trắng và chú thích (không đổi tên biến/hàm, vì giao diện gọi chéo giữa các khối và từ các nút bấm theo tên).
   Giảm khoảng 6% dung lượng, khó đọc hơn nhiều so với bản có thụt lề rõ ràng trước đây.
2. **Mã hóa cả tệp giao diện**: kết quả ở bước 1 được mã hóa bằng AES-256-GCM thành `app/src/main/assets/ui.bin`.
   Tệp `index.html` dạng chữ thường **không còn trong APK** nữa.
3. **App tự giải mã trong bộ nhớ lúc mở**, rồi mới đưa vào WebView. Giải mã lỗi thì màn hình báo rõ, không im lặng.
4. **Phát hiện bị sửa tay**: định dạng mã hóa (AES-GCM) tự phát hiện nếu ai đó sửa dù chỉ 1 byte trong `ui.bin`
   — app sẽ từ chối mở thay vì chạy sai.
5. Khóa giải mã không phải một chuỗi duy nhất mà được ghép từ 2 dãy số cố định (XOR rồi băm SHA-256), để không
   hiện ra như một "mật khẩu" rõ ràng nếu ai đó rà tên biến trong code đã dịch ngược.

## Nguồn giao diện giờ nằm ở đâu
- **Trước đây**: `app/src/main/assets/index.html` — sửa trực tiếp, cách Claude vẫn vá bấy lâu.
- **Từ bản này**: file dễ đọc vẫn là `norbench-android.html` **ở gốc kho**, y như trước — Claude vẫn vá tệp này
  bình thường, không đổi cách làm việc.
- Lúc build, workflow tự: chép `norbench-android.html` vào `app/ui-source/index.html` → làm rối → Gradle mã hóa
  thành `app/src/main/assets/ui.bin`. Ba bước này **tự động**, bạn không cần làm gì thêm khi nhận bản vá mới.

## Kiểm sau khi cài
1. Chạm huy hiệu "3.5 Beta": app vẫn mở bình thường, dòng VERSION vẫn đúng như trước.
2. Actions, bấm lần build mới nhất, xem có 2 bước "Cài esbuild" và "Làm rối giao diện" chạy không lỗi.
3. Nếu build Java báo lỗi (ví dụ thiếu `javax.crypto`), chụp log gửi mình — phần này chưa build thật ở máy mình.

## Nếu một ngày muốn gỡ bỏ
Xóa tác vụ `encryptUi` trong `app/build.gradle`, đổi `MainActivity.java` dòng tải trang về
`web.loadUrl("file:///android_asset/index.html")`, và để workflow chép thẳng vào `assets/index.html` như cũ.
