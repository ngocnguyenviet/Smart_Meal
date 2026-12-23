# Nhật ký thay đổi

## Chưa phát hành · 2026-12-23

Các thay đổi sau bản demo 0.4.0 giữ nguyên tên gói, phiên bản, định dạng dữ liệu và Android tối thiểu 8.0.

- Khắc phục lỗi khởi động do tuỳ chỉnh lưu sai kiểu hoặc ngoài phạm vi. Giữ riêng dữ liệu khách, tài khoản và tác vụ đăng nhập khi màn hình tạo lại.
- Giữ bữa cũ thiếu thông tin món trong nhật ký và ghi rõ phần dinh dưỡng chưa tính.
- Lọc gợi ý tủ lạnh theo thời gian nấu và giá một phần trước khi xếp hạng. Giữ lựa chọn đi chợ độc lập với công thức. Kiểm tra toàn bộ danh sách trước khi thêm vào giỏ.
- Giữ bản nháp tuỳ chỉnh khi xoay máy, tăng vùng chạm của nhiều nút, điều chỉnh bố cục cho màn hình hẹp và chữ lớn.
- Kiểm tra dữ liệu camera và ảnh đã chọn, giới hạn kích thước giải mã, đọc hướng EXIF, dùng lại ảnh xem trước của phiên hiện tại. Hỗ trợ ghi tay nếu không mở được ứng dụng ngoài.
- Báo kết quả từng bài kiểm thử Android qua Gradle và ADB. Xem [báo cáo kiểm thử](docs/ai-workflow/TEST_REPORT.md).

## 0.4.0-demo

Thêm tủ lạnh cá nhân, gợi ý từ nguyên liệu sẵn có và danh sách đi chợ đã trừ tồn kho.
