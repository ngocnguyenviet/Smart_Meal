# SmartMeal cho Android

SmartMeal giúp sinh viên và người đi làm bận rộn lên thực đơn món Việt theo ngân sách và thời gian nấu. Bản demo 0.4.0 thêm tủ lạnh cá nhân, gợi ý món theo nguyên liệu đang có và tự tính phần còn thiếu khi đi chợ.

<img src="docs/demo/chao-mung.png" alt="Đăng nhập hoặc tiếp tục dưới dạng khách" width="214"> <img src="docs/demo/muc-tieu.png" alt="Lựa chọn mục tiêu" width="214"> <img src="docs/demo/tong-ket.png" alt="Biểu đồ dinh dưỡng 7 ngày" width="214">

<img src="docs/demo/thuc-don.png" alt="Thực đơn trong ngày" width="214"> <img src="docs/demo/cong-thuc.png" alt="Công thức" width="214"> <img src="docs/demo/nguyen-lieu.png" alt="Ảnh từng sản phẩm trong mục Đi chợ" width="214">

## Bản sửa đang thử nghiệm

Mã nguồn hiện tại giữ phiên bản 0.4.0 (mã 4) và tên gói `vn.smartmeal.app`. Xem [nhật ký thay đổi](CHANGELOG.md), [kết quả kiểm thử](docs/ai-workflow/TEST_REPORT.md) và [báo cáo nghiệm thu](docs/ai-workflow/RELEASE_REPORT.md) cho bản debug cục bộ. Liên kết tải bên dưới vẫn trỏ tới bản demo đã phát hành trước các sửa đổi này.

- Tuỳ chỉnh giữ dữ liệu đang nhập khi xoay màn hình. Bấm **Cập nhật thực đơn** để lưu. Quay lại để bỏ thay đổi.
- Gợi ý tủ lạnh dùng thời gian tự nấu của công thức, kể cả món thường mua ngoài. Giá tham khảo mỗi phần được so với ngân sách cả ngày. Khi lập thực đơn, tổng giá hai bữa mới là số được so với ngân sách. Tăng số phần nấu chỉ nhân lượng nguyên liệu.
- Nếu có mặt hàng vượt 99 gói hoặc sai đơn vị, cả lần thêm bị từ chối. Điều chỉnh số gói hoặc bỏ chọn mặt hàng rồi thử lại. Lựa chọn trong danh sách tuần được giữ riêng khi xem công thức từ tủ lạnh.
- Nhật ký vẫn hiển thị bữa có món đã rời danh mục. Tổng dinh dưỡng chỉ tính những bữa còn dữ liệu và cho biết khi nào thiếu thông tin.

## Chạy bản demo

[Tải SmartMeal-demo.apk](https://github.com/ngocnguyenviet/Smart_Meal/releases/download/v0.4.0-demo/SmartMeal-demo.apk) · [Thông tin phiên bản 0.4.0](https://github.com/ngocnguyenviet/Smart_Meal/releases/tag/v0.4.0-demo)

Bản demo hỗ trợ Android 8.0 trở lên. Các chức năng chính và gian hàng mẫu chạy ngoại tuyến. Mở trang WinMart hoặc tìm siêu thị trên Google Maps cần có mạng và ứng dụng phù hợp trên thiết bị.

**Cài mới 0.4.0**. APK phát hành dùng khóa ký demo mới. Hãy dùng thiết bị hoặc máy ảo khác nếu muốn tiếp tục giữ dữ liệu trên bản 0.3.0. Gỡ bản đã cài sẽ xóa hồ sơ và nhật ký trên thiết bị.

**Build từ mã nguồn.** Chuẩn bị JDK 17 trở lên, Android SDK 36 và Build Tools 36.0.0. Cần thiết bị Android có camera để thử thao tác chụp. Lần đồng bộ hoặc build đầu tiên có thể cần mạng để tải Gradle và bộ công cụ Android.

**Android Studio**

1. Mở thư mục chứa cấu hình Gradle của SmartMeal và đợi Gradle Sync hoàn tất.
2. Chọn cấu hình `app` và chọn thiết bị Android. Với điện thoại thật, bật USB debugging nếu kết nối qua cáp.
3. Chọn **Run** để cài và mở ứng dụng.

**Terminal**

Tại thư mục gốc của dự án, đặt `ANDROID_HOME` trỏ tới Android SDK và thêm `$ANDROID_HOME/platform-tools` vào `PATH`. Dùng máy ảo thử nghiệm riêng. Chỉ cài đè khi ứng dụng đã cài dùng cùng khóa debug. Nếu chữ ký khác, giữ nguyên ứng dụng và chuyển sang máy ảo khác.

```bash
./gradlew assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n vn.smartmeal.app/.MainActivity
```

Nếu có nhiều thiết bị, thêm `-s SERIAL` ngay sau `adb` trong các lệnh cài và mở app. Trên máy ảo, đợi `adb shell getprop sys.boot_completed` trả về `1` trước khi cài. Có thể chọn camera mô phỏng hoặc webcam trong cấu hình máy ảo.

## Tài khoản và hồ sơ

[Đăng nhập](docs/demo/dang-nhap.png) · [Ngày sinh](docs/demo/ngay-sinh.png) · [Cân nặng](docs/demo/can-nang.png) · [Vận động](docs/demo/van-dong.png) · [Hồ sơ](docs/demo/ho-so.png) · [Số đo và lịch tập](docs/demo/ho-so-chi-tiet.png) · [Sửa nhanh](docs/demo/chinh-sua.png)

**Tài khoản trên máy**. Chọn **Tạo tài khoản**, đặt tên hiển thị, nhập email và mật khẩu từ 8 đến 128 ký tự. Với bản demo nên dùng dữ liệu giả. Mật khẩu được băm bằng PBKDF2-HMAC-SHA256 với salt riêng. Phiên được ghi nhớ đến khi đăng xuất ở cuối tab **Hồ sơ**. Ứng dụng không gửi email, đồng bộ đám mây hay hỗ trợ khôi phục mật khẩu. Hồ sơ và nhật ký lưu trong vùng dữ liệu riêng của ứng dụng, gỡ app hoặc xoá dữ liệu sẽ làm mất các tài khoản cục bộ.

**Dữ liệu từ bản cũ**. Chọn **Tiếp tục với tư cách khách** để xem thực đơn, giỏ hàng và nhật ký đã có trên cùng thiết bị. Hồ sơ khách tách biệt với tài khoản mới. Nếu đã bấm **Để sau**, vào **Hồ sơ → Thiết lập hồ sơ**.

### Ba chặng thiết lập

1. Chọn giới tính hoặc bỏ qua, chọn ngày sinh, chiều cao và cân nặng. Có thể nhập vòng eo và tỷ lệ mỡ nếu đã biết. Chọn tần suất tập và mức vận động.
2. Chọn giảm, giữ hoặc tăng cân và xác nhận cân nặng đích. Đây là mốc theo dõi do người dùng đặt.
3. Chọn kiểu ăn, môn tập, kinh nghiệm, mức ưu tiên đạm và các ngày tập. Xem trước hai bữa mỗi ngày, sau đó chọn **Áp dụng thực đơn**. Để sửa nhanh, vào **Hồ sơ → Chỉnh sửa hồ sơ**, chọn mục, bấm **Xem kết quả** và áp dụng. Khi áp dụng, ứng dụng tạo lại gợi ý cho tuần hiện tại, giữ các giới hạn về giá, thời gian nấu và lịch ăn ngoài.

### Hiểu các con số

Ước tính năng lượng duy trì cả ngày dùng [phương trình DRI của Health Canada cho người từ 19 tuổi](https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/dietary-reference-intakes/tables/equations-estimate-energy-requirement.html), theo tuổi, giới tính, chiều cao, cân nặng và mức hoạt động tự chọn. Có thể tắt ở phần **Số đo bổ sung**. Khi mang thai, cho con bú hoặc ăn theo chỉ định y tế, hãy bỏ qua ước tính. Ứng dụng không dùng công thức này cho người dưới 19 tuổi hoặc khi bỏ qua giới tính.

Biểu đồ chỉ cộng đạm, chất béo, carb và năng lượng của hai món trong thực đơn trưa và tối. Nhật ký cộng các phần ăn thực sự đã ghi. Bộ chọn món giữ giới hạn chi phí và thời gian, cân nhắc độ đa dạng rồi ưu tiên theo sở thích, lịch tập và mục tiêu. Mốc so sánh hai bữa bằng khoảng một nửa năng lượng duy trì là giả định để xếp hạng trong bản demo. Ứng dụng không tự đặt mức thâm hụt calo. Vòng eo, tỷ lệ mỡ, tiền sử cân nặng và kinh nghiệm tập được lưu để tham khảo.

## Kịch bản trình diễn

### Có gì trong tủ lạnh?

1. Trong **Thực đơn** hoặc **Đi chợ**, mở **Có gì trong tủ lạnh?**. Chọn **Thêm nguyên liệu**, tìm `gao` hoặc `gạo` rồi nhập 80 g. Có thể thêm trứng theo quả, dầu ăn theo ml hoặc chọn **Sửa** để cập nhật số lượng.
2. Chọn số khẩu phần rồi xem tối đa ba món từ danh mục công thức. App ưu tiên món đủ nguyên liệu, sau đó xếp theo lượng và loại nguyên liệu đang có. Chạm vào món để xem công thức đầy đủ và phần còn thiếu cho số khẩu phần đã chọn.
3. Mở **Đi chợ → Danh sách đi chợ** và chọn ngày hoặc **Cả tuần**. App cộng nhu cầu của các món tự nấu rồi trừ tồn kho một lần. Nếu cần 120 g gạo và có 80 g, danh sách ghi 40 g. Khi thêm vào giỏ mẫu, cửa hàng vẫn bán theo quy cách đóng gói.

Tủ lạnh được lưu riêng cho khách hoặc từng tài khoản trên thiết bị. Việc xem gợi ý, sao chép danh sách hay thêm hàng vào giỏ giữ nguyên lượng tồn. Dùng **Sửa** để cập nhật lại sau khi nấu.

### Thực đơn, nhật ký và giỏ hàng

1. Mở **Tuỳ chỉnh**, nhập 70.000 đ/ngày cho hai bữa của một người và tối đa 20 phút nấu mỗi bữa.
2. Đặt một bữa trưa là **Ăn ngoài** và giữ bữa tối **Tự nấu**. Bấm **Cập nhật thực đơn**, chọn ngày và thử **Đổi món**.
3. Chạm ảnh hoặc **Cách làm**. Tăng lên hai phần, xem lượng nguyên liệu thay đổi rồi bấm **Xem cách làm**. Chạm từng bước khi hoàn thành. Món ăn ngoài có công thức tham khảo để tự làm. Kcal và chi phí trên thẻ món tính theo một phần.
4. Kiểm tra lượng còn thiếu sau khi trừ tủ lạnh rồi bấm **Thêm vào giỏ mẫu**. Để mua cho nhiều bữa, dùng **Đi chợ → Danh sách đi chợ → Cả tuần**. Danh sách này tính các bữa tự nấu cho một người, bỏ qua bữa ăn ngoài và ngày thiếu thực đơn. Mỗi lần thêm sẽ tăng số gói trong giỏ.
5. So sánh tổng giá cả giỏ giữa ba cửa hàng, chọn nơi mua rồi chỉnh số gói. Giá món ăn chỉ tính phần nguyên liệu sử dụng. Giỏ hàng tính nguyên gói và phí giao.
6. Chọn **Tiếp tục đặt hàng**, nhập địa chỉ giả như “Ký túc xá A”, chọn **Đặt đơn demo**. Bấm **Mô phỏng bước tiếp theo** hai lần để chuyển từ đã tiếp nhận sang đang giao và đã giao. Xem lại tại **Đi chợ → Đơn hàng**.
7. Vào **Đi chợ**, chọn đúng cửa hàng vừa giao rồi bấm **Đăng sản phẩm**. Xem tiền hàng, hoa hồng và khoản cửa hàng nhận. Nhập thử “Cà chua bi”, 250 g, 20.000 đ và đăng. Sản phẩm mới chỉ có tại gian hàng đó trên thiết bị này.
8. Trong **Ghi bữa**, chụp ảnh, chọn món và khẩu phần rồi lưu. Mở **Nhật ký** xem kcal đã ghi. Mở **Hồ sơ → Xem SmartMeal Plus**, bấm **Bật xem thử Plus** rồi quay lại **Nhật ký** để xem protein, carb và chất béo.

## Mua sắm và phạm vi tích hợp

[Các bước chế biến](docs/demo/cach-lam.png) · [Gian hàng](docs/demo/di-cho.png) · [Đơn đã giao](docs/demo/giao-hang.png) · [Doanh thu mẫu](docs/demo/doanh-thu.png)

**Dùng với cửa hàng thật**. Bấm **Sao chép** hoặc **Chia sẻ danh sách** để tự chuyển tên và lượng nguyên liệu đã chọn cho cửa hàng. SmartMeal mở bảng chia sẻ của Android, người dùng tự chọn nơi gửi. Trong **Đi chợ**, có thể mở [WinMart](https://winmart.vn/) hoặc tìm siêu thị gần đây trên Google Maps. Người dùng tự chọn hàng và hoàn tất giao dịch bên ngoài SmartMeal.

**Dữ liệu mô phỏng**. Tên gian hàng, khu vực tại Hà Nội, giá, phí giao, thời gian và trạng thái đơn đều dùng để trình diễn. SmartMeal chưa đồng bộ tồn kho, nhận thanh toán, gửi đơn cho đối tác hay điều phối tài xế. Giỏ, sản phẩm tự đăng và lịch sử đơn lưu cục bộ. Không nhập thông tin cá nhân thật khi demo. Ứng dụng không yêu cầu quyền vị trí.

Để thử đơn thật, nhóm có thể làm việc với một cửa hàng gần trường, thống nhất quy cách gói, giá, bán kính giao và quy trình xác nhận đơn. Khi có thỏa thuận và kênh tích hợp, cần bổ sung tài khoản người bán, máy chủ quản lý tồn kho và đơn, xác nhận giá trước khi gửi, theo dõi giao hàng, hủy đơn và đối soát.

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
- **Hoa hồng trên đơn đã giao.** Thử mức 5% tiền hàng do cửa hàng trả, miễn phí đăng sản phẩm. Ví dụ với 129.000 đ tiền hàng và 12.000 đ phí giao, khách trả 141.000 đ. SmartMeal nhận 6.450 đ và cửa hàng nhận 122.550 đ trước các chi phí khác. Đây là giả thuyết của bản demo. Khi thử với đối tác, đo tỷ lệ danh sách chuyển thành đơn đã giao, mức mua lại, tỷ lệ hủy và chi phí hỗ trợ mỗi đơn.

Giá Plus tham khảo tài liệu phân tích khách hàng và BMC của nhóm SmartMeal trong học phần CH2021. Mức hoa hồng mẫu chưa được thỏa thuận với nhà bán lẻ.

## Kiểm tra trên máy ảo

Chạy trên máy ảo thử nghiệm đã khởi động. Bộ kiểm thử dùng vùng lưu trữ riêng, kiểm tra đăng ký, sai mật khẩu, cách ly tài khoản, hồ sơ, ảnh nguyên liệu, cá nhân hóa thực đơn, công thức, quy đổi gói, đổi cửa hàng, giỏ, đăng sản phẩm, hoa hồng và đơn hàng.

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w vn.smartmeal.app.test/vn.smartmeal.app.MarketChecks
```

Khi chạy toàn bộ, kiểm tra dòng `OK (23 tests)` cùng thông báo `SmartMeal pantry checks passed.`. Có thể thêm `-e class vn.smartmeal.app.InteractionChecks` sau `-w` để chỉ kiểm tra biểu mẫu và ảnh.

Nếu máy ảo thử nghiệm là thiết bị duy nhất trong `adb devices`, có thể chạy `./gradlew --max-workers=2 connectedDebugAndroidTest`. Gradle có thể gỡ ứng dụng sau khi kiểm thử. Chỉ dùng lệnh này trên máy ảo có thể bỏ dữ liệu. Xem kết quả XML trong `app/build/outputs/androidTest-results/connected/debug/`. Tác vụ `testDebugUnitTest` hiện chưa có bài kiểm thử JVM.

## Ảnh minh họa

[Xem toàn bộ 65 ảnh và tìm theo tên](docs/nguyen-lieu.html) bằng trình duyệt. Các ảnh nằm trong [drawable-nodpi](app/src/main/res/drawable-nodpi). Xem [nguồn và giấy phép ảnh 01–32](docs/nguon-anh-1.md) và [nguồn và giấy phép ảnh 33–65](docs/nguon-anh-2.md). Có 18 ảnh chưa xác minh được quyền phân phối lại. Cần kiểm tra hoặc thay các ảnh này trước khi phát hành công khai. Sản phẩm mới có tên trùng khớp nguyên liệu mặc định sẽ dùng ảnh tương ứng. Các tên khác dùng chữ viết tắt để tránh hiển thị sai nguyên liệu.

33 ảnh minh họa món ăn và hình giỏ đi chợ được tạo bằng ImageGen. Xem [mô tả tạo ảnh](docs/anh-mon-an.md). Ảnh [vietnamese_lunch.webp](app/src/main/res/drawable-nodpi/vietnamese_lunch.webp) được giữ làm ảnh dự phòng.

> Use case: photorealistic-natural. Create a landscape photographic banner for the Vietnamese SmartMeal Android app. An overhead home-cooked Vietnamese lunch on a warm ivory matte tabletop, large ceramic plate of white rice with charred lemongrass chicken, fresh cucumber slices, pickled carrots, green herbs, and a little ceramic dipping bowl to the right. Place the food and most visual detail in the right two thirds of the image; leave clean ivory tabletop in left third. Realistic authentic ingredients, soft afternoon sunlight, clean editorial food photography, rich green and orange accents, youthful Vietnamese home kitchen. No text, no branding, no typography. Wide 3:2 horizontal composition, retain enough room for a shorter horizontal crop.
