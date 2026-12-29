# Phượng Hoàng Trợ Lý (Android — AccessibilityService)

Ứng dụng trợ lý chạy trên **bản game chính thống tải từ CH Play** bằng `AccessibilityService` + **nút nổi (`OverlayService`)**. Không can thiệp vào APK gốc hay file save.

## Tính năng đã chuyển từ bản Web v2.4.1
- **⚖️ Dàn đều cả 7 tiêu chí** (*Dung mạo, Trí tuệ, Tài nghệ, Hoạt ngôn, Công trạng, Uy danh, Ân điển*).
- **HP < 40 → Y quan** (nếu hết bạc / nút khóa thì **tự skip**, rèn tiếp bình thường).
- **Chỉnh Năm đích / Tháng đích** sau 6 tháng đầu (`0` = chạy tự do).
- **Sự kiện có `%`:** chọn **% cao nhất**; không có `%` thì bỏ qua.
- **💀 Buông xuôi:** tắt Y quan, chọn **% thấp nhất**, spam **`+1 THÁNG`** để HP tự tụt về 0.
- **🎁 Tự bỏ qua/nhận nhanh** rương đồ & thông báo quà.
- **🖌 Tự vẽ tranh 10/10 đề** bằng `dispatchGesture()` theo đúng bộ 10 nét SVG (`PaintingPaths.kt`).
- **Hoa khôi T6:** tự thử phối đồ → bấm `Tham gia` → `Skip miễn phí`; **được sủng** (`Thị tẩm` / `Nhận Rương Ngọc`) báo chuông & rung.
- **🎣 Câu cá:** phát chuông & rung gọi bạn vào tự câu.

## Cách build ra file `.apk`
1. Mở **Android Studio** (bản Hedgehog / Iguana / Jellyfish / Koala trở lên).
2. Chọn **Open** → trỏ tới thư mục `PhuongHoangHelperAndroid/`.
3. Đợi Gradle sync xong → **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Copy file `app/build/outputs/apk/debug/app-debug.apk` vào điện thoại Android và cài đặt.

## Cách sử dụng
1. Mở app **Phượng Hoàng Trợ Lý**.
2. Package name mặc định đã điền sẵn **`com.phuonghoang.phoenixreborn`** (bản CH Play chính thức). Bấm nút 3 sẽ tự bật nút nổi và mở thẳng game.
3. Chỉnh **Năm đích / Tháng đích**, ngưỡng **HP < 40**, tốc độ và các checkbox → bấm **Lưu cấu hình**.
4. Bấm **1. Cấp quyền Hiển thị trên ứng dụng khác** → bật cho phép.
5. Bấm **2. Bật Dịch vụ Trợ năng (Accessibility)** → bật **Phượng Hoàng Trợ Lý T1–T6**.
6. Bấm **3. Bật nút nổi & Mở game chơi** → mở game và bấm **▶ Chạy Auto** trên nút nổi.

> **Lưu ý:** Nếu bản CH Play render một số màn hoàn toàn bằng Canvas/OpenGL (không lộ text qua `AccessibilityNodeInfo`), hãy nhắn mình biết màn nào không tự nhận để mình gắn thêm bước chụp màn hình + **ML Kit OCR tiếng Việt** đọc trực tiếp chữ trên ảnh.
