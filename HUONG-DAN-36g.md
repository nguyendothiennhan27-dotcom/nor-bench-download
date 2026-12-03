# Gói 36g (thay 36f): mã hóa giao diện + làm rối JavaScript

Up như các lần trước: giải nén, up toàn bộ nội dung lên kho (nhớ thư mục `.github` và `scripts`),
chờ Actions xanh, tải APK, cài đè (khóa ký không đổi, không cần gỡ app).

## Đọc thêm
Chi tiết kỹ thuật và giới hạn thật của việc mã hóa: `BAO-MAT-MA-HOA.md`.

## Mới so với 36f
- Giao diện (HTML/JS) không còn nằm dạng chữ thường trong APK; bị làm rối rồi mã hóa AES-256-GCM.
- App vẫn chạy y hệt bản 36f (đã kiểm 0/20 khác biệt khi chạy lại toàn bộ bài đo thật).
- Build lâu hơn một chút (thêm bước tải esbuild và làm rối, khoảng 15-30 giây).

## Kiểm sau khi cài
1. App mở và chạy bình thường như các bản trước — không có gì đổi về giao diện người dùng.
2. Vào Actions xem bước "Làm rối giao diện" có dòng "Làm rối xong: 9 khối..." không (bấm vào bước để xem log).
3. Nếu app mở lên báo lỗi đỏ "Khong doc duoc giao dien", chụp màn hình gửi mình ngay — đây là lỗi
   ở phần giải mã, cần sửa gấp.

## Chưa kiểm
Phần Java (AssetCrypto, tác vụ Gradle encryptUi) chưa build và chưa chạy trên máy thật. Thuật toán mã hóa
(SHA-256 + AES-256-GCM, định dạng IV+bản mã+thẻ xác thực) đã kiểm bằng Node ở đây: giải mã đúng, giữ nguyên
chữ tiếng Việt, và phát hiện được khi sửa tay 1 byte.
