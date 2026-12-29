# SmartMeal — Báo cáo dự án CH2021

**Nhóm 6 · Đổi mới sáng tạo và khởi nghiệp · Đại học Bách khoa Hà Nội**  
**Bản phát hành làm căn cứ** `0.4.0` · mã nguồn `e9e7d68` · tag `v0.4.0-demo`.  
**Cập nhật triển khai** 17/12/2026 · mã nguồn `0.5.0` đang thử nghiệm.

## Tóm tắt

SmartMeal là ứng dụng Android giúp người dùng lên thực đơn món Việt theo ngân sách và thời gian nấu, tận dụng nguyên liệu đang có và ghi lại bữa ăn. Sáu cuộc phỏng vấn của nhóm ghi nhận tình trạng mua dư, thay đổi lịch nấu và khó cân đối chi phí. Bản phát hành `0.4.0` có thực đơn trưa và tối trong bảy ngày, tủ lạnh cá nhân, danh sách phần nguyên liệu còn thiếu, giỏ hàng mẫu và nhật ký ngoại tuyến. Mã nguồn `0.5.0` bổ sung cách tiếp nhận và lưu ảnh cùng đường xử lý cho mô hình nhận diện cục bộ trong bản kiểm thử. Bản dựng mặc định tiếp tục cho người dùng xác nhận món và số phần bằng tay. Đối chiếu kcal theo nguồn và đánh giá mô hình bằng ảnh thật là các hạng mục kiểm chứng của `0.5`. [BMC của Nhóm 6](../Nhom6_Phan_tich_KH_va_BMC_SmartMeal.pdf) · [Bản phát hành 0.4.0](https://github.com/ngocnguyenviet/Smart_Meal/releases/tag/v0.4.0-demo)

## 1. Bài toán và phân khúc khách hàng

Nhóm tổng hợp sáu phiếu phỏng vấn về việc tự nấu, mua nguyên liệu và đổi lịch ăn khi bận. Người tham gia mô tả tình huống mua theo cảm tính, bỏ bữa đã định nấu khi phát sinh việc và để nguyên liệu thừa trong tủ lạnh. Việc tìm công thức qua mạng hoặc hỏi người quen giúp có thêm ý tưởng, nhưng vẫn đòi hỏi ghép món, tính lượng và ước lượng giá. Các số đếm dưới đây mô tả sáu phiếu, với trọng tâm là người trẻ ở trọ có bếp và tủ lạnh. [Phân tích khách hàng của Nhóm 6, trang 1](../Nhom6_Phan_tich_KH_va_BMC_SmartMeal.pdf)

| Quan sát từ phỏng vấn | Kết quả trong mẫu | Hệ quả đối với thiết kế |
| --- | ---: | --- |
| Từng lãng phí nguyên liệu hoặc vượt ngân sách dự kiến | 6/6 | Cho nhập ngân sách và xem chi phí ước tính theo ngày. |
| Từng bỏ kế hoạch tự nấu để đặt đồ ngoài khi phát sinh việc | 6/6 | Cho chọn tự nấu hoặc ăn ngoài riêng cho mỗi bữa. |
| Từng để hỏng thực phẩm, chủ yếu rau củ quả | 5/6 | Ghi lượng đang có và trừ khi lập danh sách mua. |
| Ưu tiên tiết kiệm chi phí ăn uống | 5/6 | Giữ giá ước tính và quy cách gói rõ ràng để người dùng tự quyết. |
| Muốn hạn chế đồ thừa hoặc ăn đủ dinh dưỡng | 4/6 cho mỗi mong muốn | Gợi ý món từ tồn kho, hiển thị ước tính cho bữa đã chọn. |
| Muốn giảm thời gian nghĩ món | 3/6 | Tạo gợi ý theo tuần và hỗ trợ đổi từng món. |

**Phân khúc khởi đầu** là sinh viên và người trẻ ở trọ có điều kiện tự nấu, xen kẽ ăn ngoài và chủ động chi cho bữa ăn. Chân dung trong báo cáo phỏng vấn mô tả người 18–24 tuổi và lấy 50.000–120.000 đồng/ngày làm khoảng ngân sách thường gặp trong mẫu. Dải tuổi rộng hơn trong BMC là phạm vi dự kiến khi tiếp cận khách hàng. **Phân khúc mở rộng** là người đi làm bận rộn muốn giảm thời gian lập kế hoạch. Nhóm cần phỏng vấn và thử nghiệm riêng với họ vì số liệu hiện có xuất phát từ mẫu nhỏ. Nhà bán lẻ là phân khúc đối tác tiềm năng trong mô hình mua sắm. [Phân tích khách hàng và BMC, trang 1–2](../Nhom6_Phan_tich_KH_va_BMC_SmartMeal.pdf)

Nếu cần ước lượng thị trường, có thể áp dụng khung PAM, TAM, SAM và SOM của học phần. Để tính từ dưới lên, xác định số người phù hợp trong địa bàn thử nghiệm, giá trị giao dịch trung bình và số giao dịch mỗi năm. Với thuê bao, dùng giá thuê bao và số tháng trả tiền có căn cứ. Với cửa hàng, phân biệt giá trị hàng bán với phần hoa hồng của SmartMeal. Sáu phiếu cung cấp thông tin về vấn đề và hành vi, chưa đủ đầu vào để tính quy mô thị trường hay tỷ lệ trả tiền. [Bài giảng Thị trường và phân khúc khách hàng, trang 13–14](<../BL_CH2021_0704_Thi truong va phan khuc KH.pdf>)

## 2. Sản phẩm và hành trình người dùng

Người dùng chọn tiếp tục dưới dạng khách hoặc tạo tài khoản trên máy, sau đó có thể thiết lập hồ sơ. Các tùy chọn thực đơn gồm ngân sách chung cho **hai bữa của một người trong ngày**, thời gian tối đa cho mỗi bữa tự nấu và lịch tự nấu hoặc ăn ngoài theo bữa. Từ thực đơn, người dùng xem công thức, đổi món, ghi nguyên liệu trong tủ lạnh và kiểm tra phần cần mua. Sau khi ăn, họ có thể chụp hoặc chọn ảnh rồi lưu món và khẩu phần vào nhật ký. Các con số trên thẻ món ứng với một phần. Danh sách đi chợ của cả tuần cộng nhu cầu của các bữa tự nấu. [Kịch bản sử dụng và ảnh màn hình](../README.md#kịch-bản-trình-diễn)

```mermaid
flowchart TD
    Open["Mở SmartMeal"] --> Account["Tiếp tục dạng khách hoặc đăng nhập trên máy"]
    Account --> Setup["Nhập ngân sách, thời gian nấu và lịch ăn ngoài"]
    Setup --> Plan["Xem thực đơn trưa và tối trong 7 ngày"]
    Plan --> Recipe["Xem công thức hoặc đổi món"]
    Plan --> Pantry["Nhập lượng nguyên liệu trong tủ lạnh"]
    Pantry --> Suggest["Xem tối đa ba món gợi ý theo số khẩu phần"]
    Recipe --> Grocery["Cộng nhu cầu theo ngày hoặc tuần và trừ tồn kho"]
    Pantry --> Grocery
    Suggest --> Recipe
    Grocery --> Cart["So sánh giỏ mẫu và thử đặt đơn"]
    Grocery --> Share["Sao chép hoặc chia sẻ danh sách ra ngoài"]
    Account --> Journal["Chụp hoặc chọn ảnh bữa ăn"]
    Journal --> Confirm["Xác nhận tên món và số phần"]
    Confirm --> Save["Lưu ảnh và kcal ước tính vào nhật ký"]
```

**Ví dụ xuyên suốt.** Một sinh viên đặt giới hạn 70.000 đồng/ngày và 20 phút cho mỗi bữa tự nấu. Bạn mở danh sách đi chợ cho ngày có hai công thức cần tổng cộng 120 g gạo và nhập 80 g đã có. Ứng dụng hiển thị còn thiếu 40 g. Khi chọn thêm vào giỏ, hàng được tính theo quy cách của cửa hàng. Nếu chọn mua gói 1 kg, chi phí giỏ tính cả gói và phí giao, còn giá trên thẻ món là ước tính cho phần nguyên liệu đã dùng. Việc xem danh sách và thêm hàng vào giỏ giữ nguyên 80 g trong tủ lạnh. Người dùng tự cập nhật lượng thực tế sau khi nấu. [Luồng tủ lạnh và giỏ hàng](../README.md#có-gì-trong-tủ-lạnh) · [Mã xử lý quy cách gói](../app/src/main/java/vn/smartmeal/app/Market.java)

## 3. Kiến trúc bản Android 0.4.0

| Thành phần | Công nghệ và cấu hình tại `e9e7d68` |
| --- | --- |
| Nền tảng và giao diện | Android native, ứng dụng `vn.smartmeal.app`. Java 17, màn hình dựng bằng Android Views và tài nguyên Android. `minSdk 26` (Android 8.0), `targetSdk 34`, `compileSdk 36`. |
| Biên dịch | Gradle Wrapper 9.3.1 và Android Gradle Plugin 9.1.1. Cấu hình phát hành demo gồm `versionName 0.4.0` và `versionCode 4`. |
| Danh mục | `MealPlanner` và `Recipes` chứa 33 món và công thức. Tài nguyên ứng dụng có 65 ảnh nguyên liệu. Thời gian nấu, chi phí và dưỡng chất là dữ liệu đại diện dùng trong bản demo. |
| Xử lý | `MainActivity` điều phối các màn hình. `MealPlanner` tạo thực đơn, `Pantry` quản lý lượng nguyên liệu, `Market` quản lý cửa hàng mẫu và `MealJournal` lưu bữa ăn. `UserProfile` lưu tùy chọn hồ sơ và tính mốc năng lượng tham khảo. |
| Lưu trữ | `SharedPreferences` cho dữ liệu cục bộ của khách và từng tài khoản, có trường JSON cho hồ sơ, nhật ký và dữ liệu mua sắm. Ảnh bữa ăn lưu trong thư mục riêng của ứng dụng sau khi ghi bữa. |
| Tài khoản và quyền | Đăng nhập cục bộ. Mật khẩu dùng PBKDF2-HMAC-SHA256 với salt ngẫu nhiên riêng, 600.000 vòng lặp theo cấu hình của bản này. Máy ảnh mở qua Android Intent. Danh sách chia sẻ qua cơ chế của Android. |

Nguồn kiểm tra cấu hình và triển khai ở [app/build.gradle](../app/build.gradle), [build.gradle](../build.gradle), [Gradle Wrapper](../gradle/wrapper/gradle-wrapper.properties) và [Accounts.java](../app/src/main/java/vn/smartmeal/app/Accounts.java). Phạm vi lưu trữ là một thiết bị. Bản demo lưu phiên đăng nhập cục bộ và dữ liệu mất khi gỡ ứng dụng hoặc xóa dữ liệu ứng dụng. Dùng dữ liệu giả trong bài trình diễn. [Tài khoản và hồ sơ](../README.md#tài-khoản-và-hồ-sơ)

```mermaid
flowchart LR
    User["Người dùng"] --> UI["Android Views và MainActivity"]
    subgraph Device["SmartMeal trên thiết bị"]
        UI --> Accounts["Accounts và UserProfile"]
        UI --> Planner["MealPlanner"]
        UI --> Pantry["Pantry"]
        UI --> Market["Market"]
        UI --> Journal["MealJournal"]
        Planner --> Catalog["Danh mục món và công thức đóng gói"]
        Pantry --> Catalog
        Journal --> Catalog
        Pantry -->|"Lượng cần mua"| Market
        Accounts --> Prefs[("SharedPreferences theo tài khoản")]
        Planner --> Prefs
        Pantry --> Prefs
        Market --> Prefs
        Journal --> Prefs
        Journal --> Files[("Tệp ảnh riêng của ứng dụng")]
    end
    UI -->|"Intent camera và chọn ảnh"| Media["Ứng dụng camera hoặc thư viện ảnh"]
    UI -->|"Chia sẻ hoặc mở liên kết"| External["Ứng dụng ngoài SmartMeal"]
```

### 3.1. Chọn món theo ràng buộc

`MealPlanner` lọc món tự nấu theo thời gian, tách danh sách cho từng loại bữa rồi xét các cặp trưa và tối. Cặp có tổng giá ước tính vượt ngân sách bị loại. Các cặp hợp lệ được chấm điểm để giảm lặp món, giảm trùng nguyên liệu chính và xét thêm tùy chọn hồ sơ, mục tiêu và ngày tập. Chương trình chọn tuần theo thứ tự từng ngày và giữ số lần món đã xuất hiện để ảnh hưởng đến ngày sau. Khi thiếu phương án phù hợp, ứng dụng hiển thị lý do về thời gian hoặc ngân sách. Đây là phép xếp hạng theo quy tắc trên danh mục mẫu. Giá bán tại cửa hàng và mức sử dụng nguyên liệu trong cả tuần cần dữ liệu và phép đánh giá riêng nếu muốn tối ưu các đại lượng đó. [MealPlanner.java](../app/src/main/java/vn/smartmeal/app/MealPlanner.java) · [UserProfile.java](../app/src/main/java/vn/smartmeal/app/UserProfile.java)

### 3.2. Tủ lạnh, danh sách và cửa hàng mẫu

Tủ lạnh lưu tên, số lượng và đơn vị chuẩn của nguyên liệu như g, ml hoặc quả. Với từng món, ứng dụng nhân định lượng theo số phần, tính mức đáp ứng và ưu tiên món đủ nguyên liệu. Khi còn thiếu, điểm xếp hạng xét độ đầy đủ của lượng có sẵn và ưu tiên thực phẩm chính hơn gia vị. Mỗi lần hiển thị tối đa ba gợi ý. Danh sách mua cộng nhu cầu cùng tên và đơn vị trước khi trừ tồn kho một lần. Mỗi lượng còn thiếu được chặn ở mức tối thiểu bằng 0. Nếu mua theo gói, số gói được làm tròn lên theo quy cách. [Pantry.java](../app/src/main/java/vn/smartmeal/app/Pantry.java) · [Market.java](../app/src/main/java/vn/smartmeal/app/Market.java)

Ba gian hàng tại các khu vực minh họa ở Hà Nội cho phép so sánh tiền hàng và phí giao. Đổi cửa hàng cập nhật giá mặt hàng chung và bỏ sản phẩm riêng không có ở cửa hàng mới. Đơn mẫu giữ danh sách hàng, giá và phí tại thời điểm đặt. Người dùng chủ động chuyển trạng thái qua **Đã tiếp nhận → Đang giao → Đã giao**. Màn hình đăng sản phẩm và thống kê hoa hồng minh họa phía người bán trên thiết bị. Người dùng cũng có thể mở trang WinMart, tìm siêu thị trên Google Maps hoặc tự chia sẻ danh sách cho cửa hàng. Trong luồng bên ngoài, người dùng chọn nơi gửi, chọn hàng và hoàn tất giao dịch ở ứng dụng hoặc website đích. [Kịch bản mua sắm và phạm vi tích hợp](../README.md#mua-sắm-và-phạm-vi-tích-hợp)

## 4. Dinh dưỡng và cơ sở khoa học

**Năng lượng duy trì tham khảo.** `UserProfile` dùng phương trình *Estimated Energy Requirement* (EER) dành cho người từ 19 tuổi trong bảng của Health Canada. Biến đầu vào gồm tuổi, giới tính, chiều cao, cân nặng và mức hoạt động tự khai. Kết quả được làm tròn đến 10 kcal/ngày. Người dùng có thể tắt ước tính. Ứng dụng bỏ qua phép tính cho hồ sơ dưới 19 tuổi hoặc khi thiếu giới tính. Đây là tham chiếu về năng lượng cả ngày. Mốc khoảng một nửa giá trị này trong bộ chọn món là quy tắc thử nghiệm để xếp hạng hai bữa. Mục tiêu tăng, giữ hoặc giảm cân do người dùng chọn, và ứng dụng dùng mục tiêu để ưu tiên phương án trong danh mục. Việc dùng mốc tham khảo và quy tắc xếp hạng cần được phân biệt với kê đơn hoặc thẩm định dinh dưỡng cá nhân. [NASEM, *Dietary Reference Intakes for Energy* (2023)](https://doi.org/10.17226/26818) · [Health Canada, bảng phương trình EER](https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/dietary-reference-intakes/tables/equations-estimate-energy-requirement.html) · [Mã hồ sơ](../app/src/main/java/vn/smartmeal/app/UserProfile.java)

**Năng lượng của món đã ghi.** Bản `0.4.0` lấy kcal và macro mẫu của món đã chọn, nhân với số phần do người dùng xác nhận. Với cơm đậu hũ sốt cà chua, danh mục của bản này ghi 445 kcal/phần. Chọn 1,5 phần cho 667,5 kcal trước khi làm tròn và hiển thị khoảng 668 kcal. Con số này minh họa phép tính đang chạy. Giá trị thực tế còn phụ thuộc vào định lượng, khối lượng ăn được, dầu, gia vị và cách nấu. Biểu đồ thực đơn chỉ cộng bữa trưa và tối đang được lên kế hoạch. Nhật ký cộng các bữa đã ghi. Hồ sơ đối chiếu kcal cần truy nguyên công thức, đơn vị và nguồn thành phần cho từng món được rà soát. [Danh mục món trong 0.4.0](../app/src/main/java/vn/smartmeal/app/MealPlanner.java) · [Bảng đối chiếu kcal](doi-chieu-kcal.md)

**Nhận diện ảnh và ước lượng khẩu phần.** VinaFood21 giới thiệu 13.950 ảnh thuộc 21 lớp món Việt, phù hợp để tham khảo cách định nghĩa lớp và đánh giá phân loại. Nutrition5k cung cấp khoảng 5.000 món với dữ liệu hình ảnh, khối lượng thành phần và chú thích dinh dưỡng, minh họa dữ liệu bổ sung cần có cho bài toán định lượng. Một tổng quan hệ thống về đánh giá khẩu phần bằng ảnh ghi nhận sự khác biệt giữa bộ dữ liệu và cách báo cáo sai số của các nghiên cứu. Vì thế, kế hoạch SmartMeal tách việc đề xuất tên món, xác nhận lượng ăn và tra kcal thành các bước có thể kiểm tra riêng. Chỉ số của các công trình tham khảo thuộc điều kiện nghiên cứu của từng công trình. [Nguyen và cộng sự, VinaFood21 (2021)](https://arxiv.org/abs/2108.02929) · [Thames và cộng sự, Nutrition5k (CVPR 2021)](https://arxiv.org/abs/2103.03375) · [Shonkoff và cộng sự, tổng quan hệ thống (2023)](https://pubmed.ncbi.nlm.nih.gov/38060823/)

## 5. Kết quả kiểm thử 0.4.0

| Phép kiểm trên bản phát hành | Kết quả ghi nhận |
| --- | --- |
| Build ứng dụng, build gói kiểm thử và chạy `lintDebug` | Thành công. Lint báo 0 lỗi và 2 cảnh báo đã có. |
| Instrumentation trên máy ảo Android 14, API 34, `x86_64` | Hoàn tất với `INSTRUMENTATION_CODE: -1`. Bộ kiểm tra chợ, công thức, tài khoản, hồ sơ và tủ lạnh đều báo đạt. |
| Kiểm tra tương tác với danh sách theo ngày | Nhu cầu 120 g gạo, tồn 80 g, màn hình ghi còn thiếu 40 g. |
| Kiểm tra tương tác với danh sách cả tuần | Nhu cầu 480 g. Tồn 80 g cho 400 g còn thiếu, đổi tồn thành 120 g cho 360 g, xóa gạo khỏi tủ lạnh trở về 480 g. |
| Đối chiếu gói phát hành | Mã băm SHA-256 của APK tải từ bản phát hành được đối chiếu khớp với APK đã kiểm tra. |

Có thể chạy lại bộ kiểm thử theo README. `MarketChecks` gọi `AccountChecks` và `PantryChecks`, kiểm tra cách ly hồ sơ, mức giá và số gói, thay đổi trạng thái đơn, gợi ý theo số phần và việc trừ tồn kho. Các phép kiểm trên xác nhận hoạt động kỹ thuật trong môi trường đã chạy. Mức tiết kiệm tiền, lượng thực phẩm bỏ đi, độ chính xác dinh dưỡng và mức sẵn sàng chi trả cần phương pháp đo riêng. Các ảnh trong `docs/demo` minh họa màn hình sản phẩm. [Cách tái lập kiểm thử](../README.md#kiểm-tra-trên-máy-ảo) · [MarketChecks.java](../app/src/androidTest/java/vn/smartmeal/app/MarketChecks.java) · [PantryChecks.java](../app/src/androidTest/java/vn/smartmeal/app/PantryChecks.java)

## 6. Mô hình kinh doanh và kế hoạch đo lường

| Thành phần BMC | Định hướng của SmartMeal |
| --- | --- |
| Phân khúc khách hàng | Sinh viên, người trẻ ở trọ có bếp và tủ lạnh là nhóm đầu. Người đi làm bận rộn và cửa hàng thực phẩm là nhóm kiểm chứng tiếp theo. |
| Giá trị đề xuất | Gợi ý món Việt phù hợp thời gian và ngân sách, tính lượng cần mua dựa trên tồn kho, hỗ trợ ghi bữa. |
| Kênh | APK demo cho thử nghiệm học phần. Nhóm sinh viên, cộng đồng ký túc xá và mạng xã hội là kênh tiếp cận dự kiến. |
| Quan hệ khách hàng | Tự thiết lập, tự xem thực đơn và điều chỉnh. Phỏng vấn sau thử nghiệm để phát hiện điểm vướng. |
| Dòng doanh thu | Freemium, thuê bao Plus, gói lượt nhận diện và hoa hồng trên đơn đã giao là giả thuyết. Tài trợ B2B là phương án dài hạn nêu trong BMC ban đầu. |
| Nguồn lực | Mã Android, danh mục món Việt, hồ sơ nguồn kcal và tài sản hình ảnh có ghi công. Đội kỹ thuật và đối tác chịu trách nhiệm chuẩn hóa dữ liệu khi mở rộng. |
| Hoạt động | Duy trì danh mục và các quy tắc thực đơn, kiểm thử ứng dụng, kiểm chứng nhu cầu và rà soát dữ liệu. Tích hợp cửa hàng và vận hành giao dịch thuộc giai đoạn thí điểm riêng. |
| Đối tác | Có thể tiếp cận một cửa hàng gần trường để thống nhất quy cách gói, giá và giao nhận. Các chuỗi được nêu trong BMC là đối tác tiềm năng. |
| Cơ cấu chi phí | Công phát triển, kiểm thử, cập nhật nội dung và hỗ trợ. Nếu triển khai nhận diện, phát sinh chi phí dữ liệu, gán nhãn, huấn luyện, kiểm thử thiết bị và phân phối mô hình. Nếu giao dịch thật, cần tính vận hành đối tác và đối soát. |

Nguồn cho phương án kinh doanh ban đầu là [BMC Nhóm 6, trang 2](../Nhom6_Phan_tich_KH_va_BMC_SmartMeal.pdf). Phương án dưới đây chuyển các con số trong BMC thành giả thuyết có cách kiểm tra.

- **Plus.** Bản demo cho xem thử macro trong nhật ký. Thử hai mức 19.000 và 29.000 đồng/tháng với nhóm đã dùng app, ghi tỷ lệ đăng ký quan tâm theo từng mức. Việc đăng ký quan tâm là tín hiệu ban đầu. Thuê bao và gói lượt nhận diện cần đánh giá tiếp bằng hành vi trả tiền và chi phí duy trì. [Giả thuyết doanh thu trong README](../README.md#giả-thuyết-doanh-thu)
- **Hoa hồng.** BMC ban đầu giả định hoa hồng liên kết 3–8%. Màn hình minh họa dùng 5% tiền hàng cho đơn đã giao, cửa hàng chịu hoa hồng. Với 129.000 đồng tiền hàng và 12.000 đồng phí giao, khách trả 141.000 đồng, nền tảng tính 6.450 đồng, và cửa hàng còn 122.550 đồng tiền hàng trước các chi phí khác. Đây là ví dụ mô phỏng. Khi có cửa hàng thử nghiệm, đo tỷ lệ danh sách chuyển thành đơn giao thành công, mua lại, hủy và chi phí hỗ trợ trên mỗi đơn. [Mô hình hoa hồng mẫu](../README.md#giả-thuyết-doanh-thu)
- **Thử nghiệm giá trị sản phẩm.** Tổ chức pilot 7 ngày theo phân khúc. Ghi thời gian lập thực đơn, số ngày dùng, lần đổi món, số lượt chụp kết thúc bằng bữa đã lưu và lượng thực phẩm bỏ đi theo cách đo thống nhất. Dùng dữ liệu này để đánh giá giá trị sử dụng. Điều tra về giá hoặc quy mô thị trường cần ghi mẫu và mẫu số riêng. [Các mốc kiểm chứng](../README.md#các-mốc-kiểm-chứng)

## 7. Tiến độ triển khai và điều kiện đánh giá 0.5

### 7.1. Tính năng trong mã nguồn thử nghiệm

**Bản dựng.** Mã nguồn nâng lên `versionName 0.5.0`, `versionCode 5` và giữ mức tối thiểu Android API 26. Luồng ảnh dùng AndroidX Core `1.13.1` và ExifInterface `1.4.1`. Phần gợi ý dùng `com.google.mlkit:image-labeling-custom:17.0.3` với mô hình TensorFlow Lite cục bộ. Bản dựng mặc định không đưa mô hình đề xuất món vào APK. Để thử nội bộ, cấu hình Gradle `smartmealVisionAssets` chỉ thêm thư mục tài nguyên được chỉ định vào biến thể `debug`. Bộ tài nguyên gồm `vision/meals.tflite` và `vision/threshold.txt`. Ứng dụng mở hai tệp từ tài nguyên của APK, xử lý trên thiết bị và giữ luồng tra món thủ công nếu bộ tài nguyên thiếu hoặc không đọc được. [Cấu hình Gradle](../app/build.gradle) · [Mã tích hợp mô hình](../app/src/main/java/vn/smartmeal/app/MealPhotoModel.java) · [Tài liệu ML Kit về mô hình tùy chỉnh](https://developers.google.com/ml-kit/vision/image-labeling/custom-models/android)

**Tiếp nhận ảnh.** Khi bấm **Chụp ảnh**, ứng dụng tạo tệp tạm trong `cache/meal_camera/` và cấp cho ứng dụng camera quyền tạm thời trên URI của tệp đó. `FileProvider` chỉ khai báo thư mục cache dành cho ảnh đang chụp. Khi xử lý xong hoặc hủy, SmartMeal thu hồi quyền URI và xóa tệp chụp tạm. Luồng cũng có thể dùng ảnh thu nhỏ do camera trả về và có lựa chọn **Chọn ảnh**. Ảnh đầu vào được xử lý hướng hiển thị, giới hạn cạnh dài tối đa 1.024 px và mã hóa lại thành JPEG từ điểm ảnh, không sao chép EXIF của ảnh gốc vào nhật ký. Ảnh sau khi lưu bữa thuộc khu vực riêng của ứng dụng theo tài khoản. [Mã luồng ảnh](../app/src/main/java/vn/smartmeal/app/MainActivity.java) · [Phạm vi `FileProvider`](../app/src/main/res/xml/meal_camera_paths.xml) · [Tài liệu AndroidX FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider)

**Ghi bữa.** Trong bản kiểm thử có mô hình, nút **Gợi ý món từ ảnh** hiện sau khi có ảnh. Danh mục thử gồm phở bò, phở gà, bún thịt nướng, bún riêu cua, cơm tấm sườn, bánh mì thịt nướng, xôi gà xé, gỏi cuốn tôm thịt, hủ tiếu Nam Vang và mì Quảng gà. Bộ lọc chấp nhận mã của mười món này và nhãn ngoài phạm vi `other`. Nếu nhãn đứng đầu là `other` hoặc điểm của nhãn đứng đầu thấp hơn ngưỡng, ứng dụng hướng người dùng về tìm món theo tên. Sau khi vượt ngưỡng, ứng dụng có thể đưa tối đa ba đề xuất khác nhau. Người dùng vẫn xác nhận tên món và điều chỉnh số phần trước khi bấm **Lưu vào nhật ký**. Mô hình chỉ gợi ý tên món. Giá trị kcal dựa trên mục trong danh mục và số phần đã chọn. [Danh sách nhãn và bộ lọc](../app/src/main/java/vn/smartmeal/app/MealPhotoModel.java) · [Màn hình ghi bữa](../app/src/main/java/vn/smartmeal/app/MainActivity.java)

```mermaid
flowchart TD
    Start["Mở Ghi bữa ăn"] --> HavePhoto{"Có ảnh chụp hoặc ảnh đã chọn?"}
    HavePhoto -->|"Có"| Prepare["Chuẩn hóa ảnh và mã hóa lại thành JPEG"]
    HavePhoto -->|"Không"| Manual["Tìm món theo tên"]
    Prepare --> Model{"Mở được mô hình và ngưỡng từ tài nguyên APK?"}
    Model -->|"Có"| Suggest["Bấm Gợi ý món từ ảnh"]
    Model -->|"Không"| Manual
    Suggest --> Accept{"Kết quả nhận diện vượt điều kiện hiển thị?"}
    Accept -->|"Có"| Check["Chọn trong tối đa ba gợi ý hoặc tìm theo tên"]
    Accept -->|"Không"| Manual
    Manual --> Portion["Xác nhận tên món và kiểm tra số phần"]
    Check --> Portion
    Portion --> Save["Tra kcal theo món và lưu nhật ký"]
```

### 7.2. Bằng chứng cần có trước khi đưa mô hình vào bản phân phối

Mô hình ứng viên cần dữ liệu ảnh thật có nhãn đúng mười món đã định nghĩa và nhóm ảnh ngoài phạm vi. Công cụ huấn luyện kê khai nguồn, quyền sử dụng và nhóm nguồn của từng ảnh. Công cụ chặn ảnh trùng theo SHA-256, chặn nhóm nguồn xuất hiện ở nhiều tập, và kiểm tra đủ số ảnh tối thiểu. Cấu hình yêu cầu số ảnh tối thiểu cho mỗi lớp món lần lượt là 10 ảnh huấn luyện, 5 ảnh chọn ngưỡng và 15 ảnh kiểm tra. Lớp ngoài phạm vi yêu cầu lần lượt 10, 40 và 40 ảnh. Đây là yêu cầu của quy trình, chưa phải số ảnh đã thu thập. [Công cụ chuẩn bị dữ liệu và huấn luyện](../tools/vision/train.py)

Mã huấn luyện dùng Python, TensorFlow và MobileNetV3Small để tạo mô hình TensorFlow Lite, chọn ngưỡng trên tập xác thực rồi xuất `evaluation.json` với kết quả trên tập kiểm tra. Bản dựng nội bộ cũng có thể dùng một mô hình kiểm soát tổng hợp có điểm cố định để kiểm tra khâu nạp mô hình và luồng giao diện. Kết quả từ tài nguyên kiểm soát chỉ chứng minh khả năng tích hợp. Đối chiếu kcal kiểm tra song song nguồn thành phần, khối lượng ăn được, định lượng công thức và cách quy đổi về một phần. [Mã đánh giá mô hình](../tools/vision/train.py) · [Thiết kế thử nghiệm nhận diện](thu-nghiem-nhan-dien.md) · [Đối chiếu kcal](doi-chieu-kcal.md)

| Điều kiện | Cách đo đề xuất | Tình trạng báo cáo |
| --- | --- | --- |
| Top-3 **≥ 80%** trên ảnh món thuộc danh mục thử | Tỷ lệ ảnh kiểm tra có nhãn đúng trong tối đa ba đề xuất. Ảnh bị từ chối vẫn tính vào mẫu số nếu nhãn thật thuộc danh mục thử. | Ngưỡng đặt trước, cần kết quả từ ảnh thật. |
| Đề xuất sai trên ảnh ngoài danh mục **≤ 10%** | Tỷ lệ ảnh ngoài phạm vi mà hệ thống vẫn hiển thị đề xuất sau khi áp dụng ngưỡng từ chối. Ghi rõ cỡ mẫu và mẫu số của tập ngoài danh mục. | Ngưỡng đặt trước, cần dữ liệu ngoài danh mục và kết quả thực. |
| Trung vị thời gian ghi bữa giảm **≥ 20%** qua thử nghiệm ghép cặp **10 người** | So sánh ghi thủ công và ghi có gợi ý với cùng người dùng, đo từ bắt đầu đến khi lưu đúng món và số phần. Giữ cùng điểm đầu và cuối ở cả hai luồng. | Mục tiêu trải nghiệm, cần ghi thời gian và lỗi trong thử nghiệm. |
| Giá trị dinh dưỡng có thể đối chiếu | Ghi nguồn cho thành phần theo 100 g hoặc quy cách tương đương, công thức, lượng ăn được, khẩu phần và mức độ tin cậy. Đánh dấu giá trị còn cần xác minh. | Tiến độ từng món nằm trong bảng đối chiếu. |

Báo cáo kết quả `0.5` cần kèm cỡ mẫu, danh sách lớp, điều kiện chụp, thiết bị, cách chia tập, số ảnh bị từ chối và kết quả của từng phép đo. Tại mốc cập nhật này, ba ngưỡng nhận diện và thời gian ở trên là tiêu chí nghiệm thu. Phần kết quả kiểm thử đã ghi nhận nằm ở mục 5 và thuộc bản phát hành `0.4.0`. [Thiết kế thử nghiệm nhận diện](thu-nghiem-nhan-dien.md)

## 8. Kết luận và tài liệu bàn giao

Bản `0.4.0` hiện thực hóa quy trình từ chọn bữa, tận dụng tồn kho, lập danh sách phần thiếu đến ghi bữa ăn trên Android. Các phép kiểm của bản phát hành xác nhận những quy tắc và thao tác đã chạy. Mã nguồn `0.5.0` có luồng ảnh cập nhật và khả năng nạp mô hình cục bộ cho kiểm thử. Quyết định đưa mô hình vào bản phân phối cần kết quả trên ảnh thật và thử nghiệm ghi bữa ghép cặp. Việc thương mại hóa còn phụ thuộc vào kết quả xác thực nhu cầu, thử giá và thỏa thuận vận hành với cửa hàng.

- **Trình diễn** gồm APK và hướng dẫn, ảnh màn hình, kịch bản tủ lạnh, giỏ mẫu và nhật ký. [Bản phát hành 0.4.0](https://github.com/ngocnguyenviet/Smart_Meal/releases/tag/v0.4.0-demo) · [README](../README.md)
- **Khảo sát và khung môn học** gồm bản tổng hợp phỏng vấn và BMC, cùng bài giảng về quy mô và phân khúc thị trường. [BMC Nhóm 6](../Nhom6_Phan_tich_KH_va_BMC_SmartMeal.pdf) · [Bài giảng CH2021](<../BL_CH2021_0704_Thi truong va phan khuc KH.pdf>)
- **Nguồn minh họa** gồm nguồn ảnh nguyên liệu và mô tả tạo ảnh món ăn. Trong danh mục 65 ảnh nguyên liệu của `0.4.0`, có 18 ảnh chưa xác minh quyền phân phối lại, cần được rà soát trước khi đưa vào bản phân phối công khai. [Nguồn ảnh 01–32](nguon-anh-1.md) · [Nguồn ảnh 33–65](nguon-anh-2.md) · [Ảnh món ăn](anh-mon-an.md)
