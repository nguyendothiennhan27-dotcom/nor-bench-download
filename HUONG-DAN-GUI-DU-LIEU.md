# Bật tính năng "Gửi kết quả (ẩn danh)" bằng Google Form

Không cần máy chủ. Người dùng đo xong, app hỏi "Gửi ẩn danh?", họ bấm Gửi, kết quả rơi vào bảng Google Sheet của bạn.
Chưa làm các bước này thì tính năng tự ẩn, app chạy như bình thường.

## Bước 1. Tạo Form (làm trên máy tính, khoảng 5 phút)
1. Vào forms.google.com, chọn Form trống, đặt tên `nor-Bench hiệu chỉnh`.
2. Có đúng **1 câu hỏi**, loại **Đoạn** (Paragraph), tiêu đề `Kết quả`. Không bật "Bắt buộc".
3. Cài đặt (Settings) của Form: tắt "Thu thập địa chỉ email", tắt "Giới hạn 1 phản hồi", tắt yêu cầu đăng nhập.

## Bước 2. Lấy 2 mã
1. Bấm dấu ba chấm ở góc trên bên phải của Form, chọn **Nhận đường liên kết điền sẵn** (Get pre-filled link).
2. Gõ `abc` vào ô Kết quả, bấm **Nhận đường liên kết**, rồi sao chép đường liên kết.
3. Đường liên kết có dạng:
   `https://docs.google.com/forms/d/e/1FAIpQLSxxxxxxxx/viewform?usp=pp_url&entry.1234567890=abc`
   - **MÃ_FORM** là đoạn nằm giữa `/d/e/` và `/viewform` (ví dụ `1FAIpQLSxxxxxxxx`).
   - **entry** là đoạn `entry.1234567890`.

## Bước 3. Dán vào app
**Quan trọng:** tệp `nor_config.xml` chỉ được có **đúng một** dòng `nor_form_url` và **một** dòng `nor_form_entry`. Thêm dòng mới mà không xóa dòng cũ sẽ làm build đỏ với lỗi "Found item String/nor_form_url more than one time". Cách an toàn nhất: mở tệp, chọn hết, xóa, dán lại nguyên nội dung mẫu.
1. Trên GitHub mở tệp `app/src/main/res/values/nor_config.xml`, bấm biểu tượng bút chì để sửa.
2. Sửa đúng 2 dòng (thay MÃ_FORM và số entry của bạn):
   ```
   <string name="nor_form_url" translatable="false">https://docs.google.com/forms/d/e/MÃ_FORM/formResponse</string>
   <string name="nor_form_entry" translatable="false">entry.1234567890</string>
   ```
3. Commit, chờ Actions xanh, cài APK mới.

## Bước 4. Thử và xem kết quả
1. Mở app, Cài đặt phải có mục **Dữ liệu / Gửi kết quả (ẩn danh)**.
2. Đo xong, hộp thoại "Giúp hiệu chỉnh điểm" hiện ra. Bấm **Xem dữ liệu** để thấy đúng thứ sẽ gửi, rồi bấm **Gửi**.
3. Trong Form, tab **Phản hồi** (Responses), bấm biểu tượng Google Sheets để mở bảng. Mỗi dòng là một kết quả.
4. Cần phân tích thì tải bảng về dạng CSV và gửi cho mình.

## Dữ liệu gửi đi gồm
Kiểu máy, chip, GPU, số lõi, RAM, bản Android, bản app, chế độ đo, điểm và các số đo thô, độ lệch giữa 3 lần (nếu bật Đo lặp lại).
**Không gửi:** tên, tài khoản, vị trí, địa chỉ mạng, số IMEI hay bất kỳ mã nhận dạng máy nào. Mỗi kết quả chỉ gửi một lần.

## Cần biết
- Địa chỉ Form nằm trong APK nên ai tháo APK ra cũng thấy được. Người xấu có thể gửi số giả. Cách xử lý: cần nhiều lượt cho mỗi kiểu máy, lấy số ở giữa, bỏ các điểm lệch xa.
- Gửi thẳng vào Google Form là cách không chính thức của Google, sau này có thể bị đổi. Nếu hỏng thì mình đổi cách khác.
- Nên ghi một dòng trong bài đăng diễn đàn nói rõ app có mục gửi ẩn danh, mặc định hỏi trước.

## Mẫu bài đăng mời thử (sửa cho hợp diễn đàn)
> Mình đang làm app đo hiệu năng nor-Bench cho Android. Cần vài bạn chạy thử để chỉnh thang điểm.
> 1. Cài APK (link bên dưới). 2. Cài đặt, bật **Đo lặp lại: 3 lần**. 3. Bấm Bắt đầu, chờ xong.
> 4. Hộp thoại "Giúp hiệu chỉnh điểm" hiện ra: bấm **Xem dữ liệu** để xem app gửi gì, rồi **Gửi**.
> Chỉ gửi kiểu máy và số đo, không có thông tin cá nhân. Có thể chọn "Không bao giờ" trong Cài đặt.
> Bạn nào máy yếu hay máy rất mạnh thì càng quý. Cảm ơn nhiều!
