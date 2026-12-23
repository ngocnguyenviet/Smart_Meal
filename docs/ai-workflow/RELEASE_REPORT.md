# SmartMeal · Báo cáo nghiệm thu ngày 23/12/2026

**APPROVED cho bản debug thử nghiệm cục bộ.** Cả năm mốc M0–M4 đã được Codex duyệt. Các lỗi P0 và P1 đã xác nhận trong đợt kiểm tra đều có bản sửa và kết quả kiểm chứng. Chưa duyệt phân phối công khai.

| Thông tin | Giá trị |
|---|---|
| Nhánh | `smartmeal-multi-agent-dev` |
| Mã nguồn gốc | `e9e7d68e53de0b39a748ea4c05c5e0ba7fd0c1f3` |
| Mã nguồn tạo APK | `65341b936653355e8fd7b8731c3f31fcc2d473d1`. Commit bàn giao tiếp theo chỉ cập nhật tài liệu và ảnh kiểm thử. |
| Ứng dụng | `vn.smartmeal.app` · 0.4.0 (4) · min 26 · target 34 · compile 36 |
| APK debug cục bộ | `artifacts/SmartMeal-debug.apk` · 4.492.392 byte · không đưa vào Git |
| Đầu ra Gradle | `app/build/outputs/apk/debug/app-debug.apk` |
| SHA-256 của cả hai tệp và bản đã cài | `1169098fc6ee78aa351c58823b891a2b741ff5751a7703706c4c52593dfa16bd` |

## Từ bản gốc đến bản thử nghiệm

Bản gốc biên dịch được và đã có thực đơn tuần, hồ sơ, đi chợ mô phỏng, tủ lạnh và nhật ký ngoại tuyến. Gradle từng báo thành công dù nhận được 0 bài kiểm thử. Có thể tái hiện lỗi dừng ứng dụng khi dữ liệu ngân sách hỏng, mất bản nháp khi xoay, gợi ý vượt thời gian và nhật ký ẩn bữa cũ.

- **M1 · e079fb4** kiểm tra kiểu dữ liệu, giới hạn và ngày khi đọc, giữ riêng từng tài khoản khi tạo lại màn hình, giữ bữa thiếu công thức và ghi rõ tổng dinh dưỡng chưa đủ. Bộ chạy Android báo từng kết quả và hỗ trợ lọc bài. Giữ cách băm mật khẩu cục bộ, các cảnh báo sức khoẻ và công thức hiện có.
- **M2 · dd00533** lọc theo phút tự nấu và giá một phần trước khi xếp hạng món từ tủ lạnh. Mỗi gợi ý độc lập dùng ngân sách ngày làm mức trần. Thực đơn tuần vẫn kiểm tra tổng hai bữa. Tách lựa chọn mua theo danh sách và theo công thức. Nếu có số lượng âm, sai đơn vị hay vượt 99 gói thì từ chối cả lần thêm. Giá cửa hàng là dữ liệu mẫu.
- **M3 · 65341b9** giữ bản nháp tuỳ chỉnh qua xoay và khôi phục tác vụ. Tăng vùng chạm, điều chỉnh màn hình hẹp và chữ lớn, làm rõ trạng thái không có món phù hợp. Kiểm tra đầu vào ảnh, giới hạn kích thước giải mã, xử lý hướng ảnh và dùng lại ảnh xem trước trong phiên. Không thay hình nhận diện hoặc ảnh món ăn.
- **M4** đã thử nâng cấp bản debug cùng khoá trên máy ảo Android 14 ngoại tuyến. Cả ba tệp dữ liệu thử giữ nguyên từng byte theo SHA-256 sau khi mở lại. Đã kiểm tra chuyển tài khoản, đổi món, sửa hồ sơ, giỏ hàng, tủ lạnh, nhật ký, chặn camera, huỷ chụp và khôi phục tiến trình. Xem [các bước và ảnh thực tế](TEST_REPORT.md).

Giữ Java và Android Views, không đổi cấu trúc lưu trữ, quyền, thư viện, định danh hoặc dải Android. Không thêm dịch vụ bên ngoài. Dùng máy ảo riêng để cài thử. Tránh cài đè bản demo đã ký bằng khoá khác hoặc gỡ ứng dụng chứa dữ liệu cần giữ.

## Điều phối và kiểm thử

Orca `run_816f62f7f1ff` đã hoàn tất sáu tác vụ, gồm hai lần yêu cầu sửa. Antigravity dùng Gemini 4 Neon High cho M1 và M2, Gemini Helium High cho M3. Codex điều phối và kiểm tra lại từng mốc. Phiên đánh giá độc lập dùng GPT-6.3 Astra Extra High. Không có sự cố hết hạn mức hay chuyển giao triển khai cho Codex. Xem [nhật ký duyệt](REVIEW_LOG.md) và [tiến độ](PROGRESS.md).

- Build ứng dụng và APK kiểm thử đạt. Lần gộp tác vụ bị ngắt với mã 143. Chạy lại tuần tự thành công. Gradle connected và ADB cùng đạt 23/23 bài, không cộng hai lần. Không có bài kiểm thử JVM. AGP thiếu logcat theo từng bài.
- Lint có 0 lỗi và 3 cảnh báo về target SDK, bản Gradle và EXIF của nền tảng. Đã xác minh chữ ký debug v2, căn chỉnh và tính toàn vẹn APK. Không tạo khoá phát hành, không build bản release, không đẩy Git hoặc phát tán APK.

## Trước khi phát hành

1. Xác minh quyền sử dụng hoặc thay thế [18 ảnh nguyên liệu](ASSET_MANIFEST.md). Thống nhất khoá ký, phiên bản và đường nâng cấp. Kết quả cài đè chỉ áp dụng cho hai bản debug cùng khoá.
2. Thử trên Android 8.0–8.1, Android 15 trở lên và thiết bị thật. Kiểm tra thêm nhà cung cấp ảnh từ chối quyền đọc, ứng dụng ngoài bị thiếu, EXIF và bàn phím. Cân nhắc AndroidX ExifInterface sau khi đánh giá tương thích.
3. Đo độ trễ lúc đọc ảnh lớn lần đầu trên luồng giao diện. Cải thiện ô lịch rộng khoảng 38 dp ở màn hình 320 dp. Bổ sung kiểm thử JVM cho logic độc lập với Android.
4. Giữ đơn vị gốc theo danh mục và thao tác cập nhật tồn kho thủ công. Chỉ mở rộng quy đổi hoặc tự động trừ kho sau khi thống nhất quy tắc với chủ dự án.
