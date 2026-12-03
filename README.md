# Trọ thông minh — Android

Ứng dụng Android native bằng Kotlin + Jetpack Compose, dành cho chủ nhà trọ.

## Chạy bằng Android Studio

1. Cài Android Studio, gồm Android SDK, Android Emulator và SDK Platform **Android 15 / API 35**.
2. Chọn **Open**, mở chính thư mục `mobileapp` chứa `settings.gradle.kts`.
3. Trong **Settings → Build, Execution, Deployment → Build Tools → Gradle**, chọn **Gradle JDK 17** (hoặc JDK tương thích của Android Studio). Dự án dùng Gradle Wrapper 8.11.1 và Android Gradle Plugin 8.9.2.
4. Đợi **Gradle Sync** tải các thư viện. Lần đầu cần Internet. Nếu được hỏi cài SDK/Build Tools 35, chọn cài đặt và xem/đồng ý giấy phép trong Android Studio.
5. Mở **Tools → Device Manager → Create Virtual Device**, chọn Pixel và system image API 35, khởi động máy ảo.
6. Chọn cấu hình **app**, chọn máy ảo, nhấn **Run ▶**.

### Chạy lại bằng PowerShell trên Windows

Sau khi đã cài môi trường, hai script sau tự đọc `JAVA_HOME` và `ANDROID_HOME` của tài khoản Windows. Cách này cũng tránh lỗi của `gradlew.bat` khi thư mục dự án có dấu tiếng Việt.

```powershell
# Build APK debug
.\scripts\Build-Android.ps1

# Build, mở máy ảo TroThongMinh_API35, cài APK và chạy ứng dụng
.\scripts\Run-Android.ps1

# Chạy APK đã build mà không build lại
.\scripts\Run-Android.ps1 -SkipBuild
```

Script dùng riêng máy ảo ở cổng `5580`, không tự chọn điện thoại thật hay máy ảo khác. Máy ảo cần được tạo một lần bằng Device Manager với tên `TroThongMinh_API35`, Android API 35 x86_64.

Trên Windows, nếu đường dẫn mã nguồn có dấu, Gradle tự đặt file build trong `%LOCALAPPDATA%\Android\builds\TroThongMinh-<mã thư mục>\app`. Script chạy app tự tìm đúng vị trí này. Mã nguồn vẫn ở thư mục ban đầu. Có thể dùng lối tắt **Tro thong minh** trên Desktop để mở APK đã build trên máy ảo.

Ứng dụng hỗ trợ Android 8.0 / API 26 trở lên. Không cần API key, Firebase hoặc server.

### Dùng OCR trên máy ảo

- Kéo ảnh công tơ vào máy ảo, rồi vào **Điện nước → Ghi chỉ số / OCR → Chọn ảnh**. Nếu ảnh chưa xuất hiện trong thư viện, mở ứng dụng Files của máy ảo và tìm trong Downloads.
- Hoặc cấu hình camera của máy ảo trong Device Manager và dùng **Chụp ảnh**. Camera giả lập mặc định thường không có công tơ; chọn ảnh là cách kiểm tra thuận tiện hơn.
- Chọn ô Điện hoặc Nước, chạm chỉ số OCR phù hợp để điền. **Kiểm tra lại trước khi lưu**, vì số seri có thể được nhận dạng như chỉ số.
- Dùng ML Kit Text Recognition với model Latin đóng gói trong ứng dụng, không cần tải model ở lần chạy đầu. Chưa hỗ trợ công tơ kim, OCR CCCD/hợp đồng hoặc xác thực độ chính xác tự động. Chỉ số hiện là số nguyên; không tự ghép hay làm tròn số thập phân.

## Chức năng

- **Tổng quan:** tiền đã thu theo tháng hóa đơn, số phòng, hợp đồng đang mở, công nợ và hợp đồng hết hạn.
- **Phòng:** thêm/sửa tên, tiền thuê, đơn giá điện nước và chỉ số công tơ ban đầu.
- **Người thuê:** thêm/sửa họ tên, số điện thoại; xem lịch sử hợp đồng.
- **Hợp đồng:** liên kết phòng và người thuê, ngày bắt đầu/kết thúc, tiền cọc; kết thúc hợp đồng với ngày trả phòng.
- **Điện nước:** nhập tay hoặc OCR, lưu theo phòng/tháng, sửa tháng mới nhất khi chưa lập hóa đơn.
- **Hóa đơn:** tiền thuê + điện tiêu thụ × đơn giá + nước tiêu thụ × đơn giá; xác nhận thanh toán toàn bộ.
- **SQLite:** dữ liệu bền vững sau khi tắt/mở ứng dụng; thao tác database chạy trên IO dispatcher. Không có dữ liệu mẫu tự tạo.

## Luồng kiểm tra thủ công

1. Thêm phòng P101: thuê `2500000`, điện `3500`, nước `15000`, chỉ số đầu điện `1000`, nước `100`.
2. Thêm người thuê thử nghiệm và tạo hợp đồng bắt đầu trong tháng hiện tại.
3. Ghi chỉ số tháng hiện tại: điện `1100`, nước `105` (nhập tay hoặc chọn số từ ảnh OCR).
4. Lập hóa đơn cho P101 trong tháng đó. Tổng phải là **2.925.000 đ**.
5. Thử lập hóa đơn lần hai: phải bị chặn. Thử sửa chỉ số đã lập hóa đơn: phải bị chặn.
6. Xác nhận đã thu đủ tiền. Kiểm tra Tổng quan và tắt/mở lại ứng dụng để kiểm tra dữ liệu.
7. Thử ảnh không chứa chữ số, ảnh có nhiều số, hủy chọn ảnh, nhập chỉ số giảm và nhập ngày/tháng sai.

## Quy tắc nghiệp vụ bản đầu

- Một phòng và một người thuê chỉ có tối đa một hợp đồng đang mở. Hợp đồng quá hạn vẫn cần kết thúc thủ công; không tự xóa lịch sử.
- Chỉ số đầu tiên phải ở tháng bắt đầu hợp đồng. Sau đó ghi liên tục từng tháng, kể cả tháng phòng trống nếu cần duy trì lịch sử công tơ. Không ghi tháng tương lai, không giảm chỉ số, không bỏ qua tháng.
- Phải nhập đúng chỉ số ban đầu của phòng trước khi ghi tháng đầu. Không thể sửa chỉ số ban đầu sau khi đã ghi điện nước.
- Hóa đơn cần đúng một hợp đồng áp dụng trong tháng. Nếu đổi người thuê trong cùng tháng, ứng dụng yêu cầu đối soát riêng và không tự chia tiền.
- Tiền phòng tính **trọn tháng**; chưa chia theo ngày, tính phụ phí, khấu trừ cọc hay nhận thanh toán một phần. Tiền cọc chỉ là bản ghi theo dõi.
- Hóa đơn chốt tiền phòng, đơn giá và mức tiêu thụ tại thời điểm lập. Sửa giá phòng chỉ áp dụng cho hóa đơn lập sau. Chưa có luồng hủy/sửa hóa đơn hoặc hoàn tác thanh toán.
- Giới hạn mỗi giá trị nhập: 0–999.999.999, số nguyên, không dấu phân cách.
- Tiền đã thu trên Tổng quan được nhóm theo **tháng hóa đơn**, chưa phải báo cáo dòng tiền theo ngày thu thực tế.

## Dữ liệu và giới hạn

Dữ liệu nằm trong database SQLite nội bộ `rental.db`. Chưa có đăng nhập, phân quyền, đồng bộ cloud, xuất/sao lưu hoặc khôi phục. Gỡ ứng dụng hoặc Clear storage sẽ mất dữ liệu; bản này phù hợp thử nghiệm trên máy ảo trước khi dùng thực tế. Android Auto Backup đã tắt. Ảnh chụp chỉ nằm tạm trong cache và các ảnh quá một ngày được dọn khi chụp ảnh mới. Văn bản OCR không lưu vào database.

## Cấu trúc mã nguồn

```text
app/src/main/java/vn/quan/trothongminh/
  MainActivity.kt          # Activity và theme sáng/tối
  RentalViewModel.kt       # StateFlow, tác vụ IO và thông báo
  domain/Models.kt         # Model, tính tiền và tách ứng viên OCR
  data/RentalRepository.kt # SQLite, giao dịch, ràng buộc nghiệp vụ
  ocr/MeterOcr.kt          # ML Kit
  ui/                     # Màn hình Compose và biểu mẫu
```

## Kiểm tra tự động

Sau khi có JDK và Android SDK:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
# Khi đã khởi động máy ảo:
.\gradlew.bat connectedDebugAndroidTest
```

Nếu đường dẫn Windows có dấu, dùng:

```powershell
.\scripts\Build-Android.ps1 -Tasks testDebugUnitTest,lintDebug,assembleDebug
.\scripts\Build-Android.ps1 -Tasks connectedDebugAndroidTest
```

- Unit test: tính tiền, chỉ số giảm, tràn số, ngày/tháng sai và tách số OCR.
- Instrumentation test: SQLite, hóa đơn trùng, chốt đơn giá, hợp đồng trùng, chỉ số sai, bỏ tháng, thanh toán sau khi mở lại database và ML Kit nhận dạng chỉ số từ ảnh chữ số được tạo trong test. Các test dùng database riêng, không xóa dữ liệu ứng dụng.
- Đã parse thành công cả 3 file XML và thực thi 7 câu lệnh tạo schema bằng SQLite; kiểm tra trực tiếp ràng buộc hợp đồng đang mở, chỉ số trùng tháng và khóa ngoại đều qua.
- Môi trường Windows đã được cài Android Studio, JDK 17, SDK / Build Tools 35, ADB và Android Emulator. APK debug đã build, cài và mở thành công trên máy ảo Android 15 / API 35.
- `testDebugUnitTest`: **12 test qua**. `lintDebug`: qua, không có lỗi; còn các cảnh báo về phiên bản thư viện và cấu hình ứng dụng. Gradle Wrapper đã được kiểm tra SHA256 theo nguồn chính thức.
- `connectedDebugAndroidTest`: **7 test qua** trên máy ảo Android 15 / API 35, gồm 6 test SQLite và 1 test OCR thực bằng model ML Kit đóng gói. Test OCR dùng ảnh chữ số nhân tạo, chưa chứng minh độ chính xác trên ảnh công tơ ngoài thực tế.

## Tài liệu nguồn

- [Tương thích AGP 8.9: Gradle 8.11.1, JDK 17, API 35](https://developer.android.com/build/releases/agp-8-9-0-release-notes)
- [Compose Compiler Gradle Plugin](https://developer.android.com/develop/ui/compose/compiler)
- [ML Kit Text Recognition trên Android](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
