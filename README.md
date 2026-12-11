# SmartMeal cho Android

SmartMeal giúp sinh viên và người đi làm bận rộn lên thực đơn món Việt theo ngân sách và thời gian nấu. Bản demo môn học nối thực đơn 7 ngày với nhật ký bữa ăn và luồng chụp ảnh để ghi bữa.

## Chạy bản demo

**Yêu cầu thiết bị.** Bản demo hỗ trợ Android 8.0 trở lên. Sau khi cài APK, tắt Wi-Fi và dữ liệu di động để trình diễn chế độ ngoại tuyến.

**Build từ mã nguồn.** Chuẩn bị JDK 17 trở lên, Android SDK 36 và Build Tools 36.0.0. Cần thiết bị Android có camera để thử thao tác chụp. Lần đồng bộ hoặc build đầu tiên có thể cần mạng để tải Gradle và bộ công cụ Android.

**Android Studio**

1. Mở thư mục chứa cấu hình Gradle của SmartMeal và đợi Gradle Sync hoàn tất.
2. Chọn cấu hình `app` và chọn thiết bị Android. Với điện thoại thật, bật USB debugging nếu kết nối qua cáp.
3. Chọn **Run** để cài và mở ứng dụng.

**Terminal**

Tại thư mục gốc của dự án, với Android SDK và `adb` đã được cấu hình, chạy các lệnh sau.

```bash
./gradlew assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Nếu `adb devices` liệt kê nhiều thiết bị, dùng `adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk` với mã thiết bị muốn cài. Mở SmartMeal từ danh sách ứng dụng.

## Kịch bản trình diễn

1. Mở **Tuỳ chỉnh**, nhập 70.000 đ/ngày cho hai bữa của một người và tối đa 20 phút nấu mỗi bữa.
2. Đặt một bữa trưa là **Ăn ngoài** và giữ bữa tối **Tự nấu**. Bấm **Cập nhật thực đơn**. Chọn ngày tương ứng, xem chi phí của cả hai bữa rồi thử **Đổi món** và **Danh sách đi chợ**.
3. Trong **Ghi bữa**, chụp ảnh một bữa ăn, chọn tên món rồi chỉnh số phần. Xem kcal ước tính trước khi lưu. Khẩu phần và công thức thực tế có thể làm thay đổi kết quả.
4. Mở **Nhật ký** để xem bữa vừa lưu và kcal đã ghi nhận.
5. Mở **Plus**, bấm **Bật xem thử Plus** rồi quay lại **Nhật ký** để xem protein, carb và chất béo. Mức 29.000 đ/tháng trên màn hình là giá giả thuyết.

Camera chụp ảnh thật ngay trên thiết bị. Người dùng tự chọn món và khẩu phần để app tra dữ liệu mẫu và tính kcal tại chỗ. Bản demo dùng dữ liệu cục bộ và mô phỏng gói Plus. Nhận diện món tự động qua API là một phương án thử nghiệm về sau. Nếu thử hướng đó, nhóm cần đo độ chính xác trên món Việt, chi phí cho mỗi bữa lưu thành công và khả năng ghi tay khi mạng gián đoạn.

## Các mốc kiểm chứng

| Mốc | Việc cần kiểm chứng |
| --- | --- |
| Demo ngoại tuyến | Chạy toàn bộ kịch bản với mạng tắt. Thử chụp ảnh trên điện thoại, xác nhận khẩu phần và kiểm tra bữa ăn còn trong Nhật ký sau khi mở lại app. |
| Thử nghiệm 7 ngày | Mời sinh viên ở trọ và người đi làm tham gia. Ghi số ngày họ thực sự dùng thực đơn, tỷ lệ ảnh chuyển thành bữa đã lưu và các lý do họ sửa món hoặc khẩu phần. So sánh kết quả giữa hai nhóm. |
| Thử doanh thu | Cho người đã dùng thử xem một đề xuất Plus ở mức 19.000đ hoặc 29.000đ/tháng và đo tỷ lệ đăng ký quan tâm. Công bố rõ đây là đăng ký nhận thông tin. Nếu thử API, đo cả chi phí xử lý lại và dùng kết quả để chọn số lượt chụp mỗi tháng. |

## Giả thuyết doanh thu

- **Miễn phí.** Thực đơn 7 ngày, ghi bữa thủ công và lưu ảnh trên máy. Nếu bổ sung nhận diện tự động, cho thử một số lượt để người dùng đánh giá tính năng.
- **SmartMeal Plus.** Xem macro, xu hướng theo tuần và thực đơn tự điều chỉnh theo lịch. Nếu thử nghiệm xác nhận người dùng cần nhận diện tự động, gộp thêm lượt nhận diện vào gói. Thử 19.000 đ và 29.000 đ/tháng theo BMC của nhóm rồi đo chi phí trên mỗi bữa ghi thành công trước khi quyết định giá và hạn mức.
- **Gói lượt nhận diện mua một lần.** Thử cho người ghi bữa không thường xuyên nếu họ ít quan tâm đến thuê bao.
- **Hoa hồng mua nguyên liệu.** Thử liên kết mua từ danh sách đi chợ khi đã có dữ liệu về nhu cầu và điều khoản đối tác.

Các mức giá đề xuất dựa trên tài liệu phân tích khách hàng và BMC của nhóm SmartMeal trong học phần CH2021.

## Ảnh minh họa

Ảnh trang kế hoạch được tạo bằng ImageGen tích hợp và lưu tại [vietnamese_lunch.webp](app/src/main/res/drawable-nodpi/vietnamese_lunch.webp).

> Use case: photorealistic-natural. Create a landscape photographic banner for the Vietnamese SmartMeal Android app. An overhead home-cooked Vietnamese lunch on a warm ivory matte tabletop, large ceramic plate of white rice with charred lemongrass chicken, fresh cucumber slices, pickled carrots, green herbs, and a little ceramic dipping bowl to the right. Place the food and most visual detail in the right two thirds of the image; leave clean ivory tabletop in left third. Realistic authentic ingredients, soft afternoon sunlight, clean editorial food photography, rich green and orange accents, youthful Vietnamese home kitchen. No text, no branding, no typography. Wide 3:2 horizontal composition, retain enough room for a shorter horizontal crop.
