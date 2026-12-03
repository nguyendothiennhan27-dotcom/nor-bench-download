# nor-Bench – vỏ Android

Vỏ Android mỏng: WebView chạy giao diện nor-Bench (nguồn ở `ui-source/index.html`, được làm rối rồi mã hóa thành `app/src/main/assets/ui.bin` lúc build — xem `BAO-MAT-MA-HOA.md`) cộng cầu nối `NorNative` (Java)
cho tên chip, nhiệt độ, xung nhịp, thông tin máy, sao chép và lưu tệp.

## Cập nhật giao diện (từ điện thoại cũng làm được)
1. Vào kho GitHub, **Add file → Upload files**, tải `norbench-android.html` mới lên **thư mục gốc** của kho
   (ngang hàng với `build.gradle`, đúng tên `norbench-android.html`, ghi đè bản cũ), bấm **Commit changes**.
2. Tab **Actions** tự build (2 đến 3 phút). Xong, vào mục **Releases** (cột phải trang chính của kho) tải
   `nor-bench-<số>.apk` và cài đè lên bản cũ. Dữ liệu và lịch sử được giữ.

## Đổi biểu tượng
Thay `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` (PNG 432×432, nền trong suốt, hình đặt trong
vùng giữa khoảng 288×288) và/hoặc màu nền trong `app/src/main/res/values/colors.xml`.

## Khóa ký riêng (bản 36b trở đi)
1. Vào kho: Settings, Secrets and variables, Actions, New repository secret. Tên `NOR_KEY_PASS`, giá trị là mật khẩu
   từ 12 ký tự trở lên (ghi ra giấy cất kỹ, mất là không cập nhật đè được nữa).
2. Lần build đầu sau đó, workflow tự tạo khóa `app/nor-release.p12` (mã hóa bằng mật khẩu trên) và lưu vào kho.
   Các lần sau dùng lại khóa này. Không xóa tệp `nor-release.p12`.
3. Chưa đặt `NOR_KEY_PASS` thì build vẫn chạy bằng khóa tạm cũ `nor-bench.keystore`; nhưng người cài sẽ phải gỡ app
   thêm một lần khi chuyển sang khóa riêng. Vì vậy đặt mật khẩu TRƯỚC khi cài bản đầu tiên.

## Lõi C++ (G0)
`app/src/main/cpp/`: lõi `norcore` đọc cấu trúc nhân CPU, chỉ để chứng minh build NDK chạy được.
Không nạp được thì app tự dùng bài đo JavaScript. Logic thuần kiểm bằng `tests/native_logic_test.cpp` (g++ trên máy tính).
