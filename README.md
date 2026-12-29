# Phượng Hoàng Trùng Sinh — Trợ Lý Web & Android

Bộ công cụ hỗ trợ chơi nhanh **Tháng 1 → Tháng 6+** (có thể chỉnh Năm/Tháng đích sau 6 tháng đầu) theo hướng **hợp lệ**, không sửa file save hay APK gốc.

## Cấu trúc repo
- **`web/phuong-hoang-helper.user.js`** (v2.4.1) — Userscript chạy trực tiếp trên `https://trungsinhgame.com/` (PC Chrome/Edge/Firefox, Android Kiwi/Edge, iOS Userscripts).
- **`web/phuong_hoang_helper.html`** — Trang web độc lập gồm cẩm nang sự kiện, mô phỏng T1–T6 và nút **Tải `.user.js` / Copy Bookmarklet 1 chạm**.
- **`PhuongHoangHelperAndroid/`** — Ứng dụng Android (Kotlin) dùng **`AccessibilityService` + Overlay nút nổi** cho bản game chính thức trên CH Play (`com.phuonghoang.phoenixreborn`).

## Tính năng chính
- **Dàn đều cả 7 tiêu chí:** *Dung mạo, Trí tuệ, Tài nghệ, Hoạt ngôn, Công trạng, Uy danh, Ân điển*.
- **Sức khỏe < 40 → Y quan:** tự động bỏ qua nếu hết bạc / nút Y quan bị khóa.
- **Sự kiện có `%`:** tự chọn tỉ lệ cao nhất; không có `%` thì tự bỏ qua.
- **Chỉnh Năm đích / Tháng đích** ngay trên bảng điều khiển (`0` = chạy tự do).
- **Chế độ Buông xuôi:** tắt Y quan, chọn `%` thấp nhất và bấm `+1 THÁNG` liên tục để HP tự tụt về 0 (nhận `+1 điểm luân hồi`).
- **Tự vẽ tranh 10/10 đề** (dùng `PointerEvent` trên Web và `dispatchGesture()` trên Android).
- **Tự chơi Đánh đàn (Guqin) & XO (Caro 11×11)** trên bản Web.
- **Tự bỏ qua/nhận nhanh** rương đồ & quà.
- **Hoa khôi Tháng 6:** tự thử phối đồ → `Tham gia` → `Skip miễn phí`; **được sủng** báo chuông & rung.
- **Câu cá:** tự dừng và báo chuông gọi bạn vào tự câu.

## Cách lấy file `.apk` Android (không cần Android Studio)
1. Vào tab **Actions** trên repo GitHub này.
2. Mở lượt chạy **Build Android APK** mới nhất (có thể bấm **Run workflow** để chạy lại).
3. Tải artifact **`phuong-hoang-helper-debug-apk`** về giải nén và cài file `app-debug.apk`.
4. Cấp quyền **Hiển thị trên ứng dụng khác** và **Dịch vụ Trợ năng**, sau đó bấm **3. Bật nút nổi & Mở game chơi** (`com.phuonghoang.phoenixreborn`).

> Lưu ý: Nếu màn hình nào trên bản CH Play không lộ text cho `AccessibilityService`, có thể mở rộng thêm **ML Kit OCR tiếng Việt** ở bước tiếp theo.
