# Thử nghiệm gợi ý món từ ảnh trên Android

## Luồng SmartMeal 0.5.0

**Ghi bữa** mở camera của thiết bị hoặc trình chọn ảnh. Android cấp quyền ghi tạm thời cho camera trong một thư mục cache riêng. SmartMeal chỉnh chiều ảnh theo EXIF, thu nhỏ cạnh dài xuống tối đa 1.024 px và tạo JPEG mới bỏ metadata gốc. Khi lưu bữa, app lưu bản JPEG trong vùng dữ liệu của hồ sơ hiện tại.

Bản dựng nội bộ có mô hình sẽ hiện **Gợi ý món từ ảnh** sau khi có ảnh. ML Kit chạy mô hình TensorFlow Lite đóng gói trong APK. App hiển thị tối đa ba tên món lấy từ danh mục. Nếu mô hình lỗi, điểm cao nhất dưới ngưỡng hoặc lớp `other` đứng đầu, người dùng có thể tìm món theo tên như trước. Kết quả từ một yêu cầu cũ bị bỏ qua khi thay ảnh hoặc đổi hồ sơ. Người dùng xác nhận món và số phần trước khi lưu. Kcal vẫn bằng kcal một phần trong danh mục nhân số phần đã chọn. [ML Kit cho Android](https://developers.google.com/ml-kit/vision/image-labeling/custom-models/android) · [Đối chiếu kcal](doi-chieu-kcal.md)

Bản dựng mặc định có camera, chọn ảnh và ghi món thủ công. Mô hình đánh giá chỉ có thể được đưa vào bản `debug` qua tham số Gradle. App bỏ quyền `INTERNET` khỏi manifest hợp nhất. Tải các thư viện khi build lần đầu và tải trọng số MobileNetV3 khi huấn luyện lần đầu là các bước riêng trên máy phát triển.

## Phạm vi tập ảnh

| Mã lớp | Món trong app |
| --- | --- |
| `beef-pho` | Phở bò |
| `chicken-pho` | Phở gà |
| `grilled-pork-noodles` | Bún thịt nướng |
| `crab-noodle-soup` | Bún riêu cua |
| `broken-rice-pork` | Cơm tấm sườn |
| `grilled-pork-sandwich` | Bánh mì thịt nướng |
| `chicken-sticky-rice` | Xôi gà |
| `shrimp-pork-rolls` | Gỏi cuốn tôm thịt |
| `nam-vang-noodles` | Hủ tiếu Nam Vang |
| `turmeric-noodles` | Mì Quảng |
| `other` | Món ngoài danh sách, một ảnh có nhiều món, ảnh vật dụng hoặc phi thực phẩm |

Thu ảnh chụp thật có nguồn và bằng chứng cho phép sử dụng. Mỗi quán, buổi chụp hoặc nhóm ảnh chụp cùng đĩa cần đi cùng một tập. Kiểm tra thủ công nhãn đúng biến thể, quyền sử dụng, các ảnh gần trùng, ảnh có người hoặc thông tin cá nhân trước khi chạy. Script phát hiện ảnh trùng tệp và `source_group` xuất hiện ở nhiều tập. Ảnh minh họa giao diện và ảnh kiểm soát tổng hợp được giữ ngoài tập đo.

| Tập | Số ảnh tối thiểu | Mục đích |
| --- | --- | --- |
| `train` | 10/món và 10 `other` | Huấn luyện phần phân loại trên MobileNetV3 Small với backbone đóng băng. Đây là mức tối thiểu để chạy, cần nhiều ảnh nếu món đa dạng. |
| `validation` | 5/món và 40 `other` | Chọn ngưỡng xác suất thấp nhất vẫn giữ tỷ lệ gợi ý nhầm ngoài danh sách ở mức tối đa 10%. |
| `test` | 15/món và 40 `other` | Đánh giá một lần khi mô hình và ngưỡng đã được khóa, trên ít nhất 190 ảnh. |

Các bộ ảnh đã xem có nhãn chung như phở, xôi hoặc hủ tiếu và chưa cung cấp đủ toàn bộ 10 nhãn đúng biến thể kèm nguồn ảnh theo nhóm. VinaFood21 là nghiên cứu tham khảo về phân loại món Việt. [HoagMin Vietnamese StreetFood](https://huggingface.co/datasets/HoagMin/Vietnamese_StreetFood_Dataset) · [30VNFoods cleaned](https://huggingface.co/datasets/jeandeanny/30vn-food-clean) · [VinaFood21](https://arxiv.org/abs/2108.02929)

## Huấn luyện, đo và cài thử

Đặt dữ liệu ngoài Git. Tạo CSV UTF-8 với dòng tiêu đề dưới đây. Đường dẫn ảnh tương đối tính từ vị trí tệp CSV. `source` ghi nguồn từ người chụp hoặc URL gốc, `license` ghi giấy phép hoặc mã hồ sơ đồng ý. Mỗi `source_group` là mã nhóm ổn định của các ảnh liên quan.

```csv
path,meal_id,split,source_group,source,license
```

Từ thư mục dự án, dùng Python 3.11 trên Linux x86_64.

```bash
python3.11 -m venv .gradle/vision-venv
.gradle/vision-venv/bin/python -m pip install -r tools/vision/requirements.txt
TF_NUM_INTRAOP_THREADS=2 TF_NUM_INTEROP_THREADS=1 OMP_NUM_THREADS=2 \
  .gradle/vision-venv/bin/python tools/vision/train.py /duong-dan/dataset.csv .gradle/vision-pilot
```

Lệnh tạo `vision/meals.tflite`, `vision/threshold.txt` và `evaluation.json` trong thư mục đầu ra mới. Báo cáo ghi số ảnh, số lần từ chối, số an toàn sai trên ảnh ngoài danh sách, ngưỡng và dấu vân tay của manifest. Chương trình trả mã `1` khi bộ kiểm thử ảnh chưa đạt. Bản dựng nội bộ vẫn có thể dùng kết quả để phân tích lỗi. Giữ lại tập kiểm thử mới nếu dùng ảnh tập `test` để sửa mô hình hoặc chọn ngưỡng cho vòng tiếp theo.

### Điều kiện dùng trong bản demo

1. **Đúng món trong ba kết quả đầu từ 80%**. Mẫu số gồm mọi ảnh thuộc 10 lớp trong tập `test`, kể cả lúc app từ chối.
2. **Gợi ý nhầm tối đa 10% trên ảnh `other`**. Mẫu số gồm cả ảnh món ngoài danh sách, ảnh có nhiều món và ảnh phi thực phẩm.
3. **Giảm ít nhất 20% thời gian ghi bữa**. Mời 10 người thuộc cả hai nhóm mục tiêu. Mỗi người ghi bữa theo hai cách trên các nhiệm vụ tương đương. Đổi thứ tự giữa hai nhóm để giảm hiệu ứng làm quen. Đo từ khi ảnh sẵn sàng đến khi lưu món và khẩu phần đúng, tính cả lúc phải chuyển sang tìm tay. Lưu mã người tham gia, thứ tự, thời gian từng tác vụ, số lượt tìm tay và số lần chọn sai. Tính `1 − trung vị(thời gian có gợi ý) / trung vị(thời gian ghi tay)`.
4. **Xác nhận trên điện thoại Android khi ngoại tuyến**. Chụp ảnh, chọn ảnh xoay, hủy thao tác, thử ảnh nhiều món, đổi ảnh ngay khi đang xử lý và lưu lại sau khi chỉnh món cùng số phần. Ghi mẫu điện thoại và phiên bản Android khi chạy. So sánh kết quả trên máy thật với một phần ảnh kiểm thử của mô hình đã xuất.

### Kiểm tra tích hợp bằng mô hình kiểm soát

Mô hình kiểm soát trả ba mã cố định để xác minh ML Kit, ánh xạ tên món và luồng xác nhận. Chỉ dùng trong bản dựng cục bộ phục vụ kiểm thử.

```bash
.gradle/vision-venv/bin/python tools/vision/train.py --control .gradle/vision-control
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest \
  -PsmartmealVisionAssets=.gradle/vision-control
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e vision_control true vn.smartmeal.app.test/vn.smartmeal.app.MarketChecks
```

Chạy lại lệnh Gradle và cài lại APK không kèm tham số `smartmealVisionAssets` sau khi kiểm thử. Thư mục `.gradle/vision-control` được loại khỏi Git. Khi đã có tập ảnh đủ điều kiện, thay đường dẫn mô hình kiểm soát bằng `.gradle/vision-pilot` trong lệnh build nội bộ và bỏ tham số `-e vision_control true` khi chạy kiểm thử.

**Trạng thái đánh giá**. Chưa có tập ảnh món thật đạt yêu cầu, kết quả thí điểm 10 người hoặc kiểm tra nhận diện trên điện thoại Android. Bản dựng mặc định giữ nút chọn món thủ công.
