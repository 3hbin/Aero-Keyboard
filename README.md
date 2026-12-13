# Aero Keyboard v1.2

IME Android (Kotlin) giao diện Material 3.

## Đã có
- **Chỉnh chiều cao phím (dp)** trong Cài đặt (44–72dp)
- **Độ trong suốt** nền
- **Shift / Caps**, trang số & ký tự
- **Thanh công cụ**: Emoji · Clipboard · Mic · Dịch · Chỉnh văn bản · Đổi ngôn ngữ
- **Emoji** theo danh mục (mặt, người, động vật, đồ ăn, du lịch, đồ vật, ký hiệu, cờ) — số lượng phụ thuộc font hệ thống
- **Bảng ghi nhớ** clipboard (tối đa 30 mục)
- **Mic**: mở nhận dạng giọng nói hệ thống (cần quyền RECORD_AUDIO)
- **Dịch**: mở Google Translate với đoạn đang chọn / gần con trỏ
- **Chế độ một tay** (trái / đầy đủ / phải)
- **Giao diện** tối / sáng
- **Tiếng Việt Telex cơ bản** (s/f/r/x/j, aa, aw, ee, oo, ow, uw, dd)
- **Subtype** EN, VI, FR, DE, ES, JA, KO, ZH (layout đầy đủ từng ngôn ngữ còn mở rộng)

## Chưa / hạn chế
- Không ship đủ ~3700+ emoji sequence (cần font/emoji picker chuyên dụng)
- Mic chưa gắn trực tiếp kết quả vào ô nhập (IME hạn chế activity result) — dùng clipboard
- Dịch phụ thuộc trình duyệt / Google Translate
- Bàn phím **nổi (floating)** chưa có
- Layout đặc thù JA/KO/ZH chưa có engine riêng

## Build
JDK 17+, Gradle 8.9+:
```
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Ký bản phát hành (cập nhật app không cần gỡ cài)

Android chỉ cho phép **cập nhật đè** nếu APK mới ký cùng certificate với bản đang cài.

### Máy local
1. Giữ `aero-release.keystore` và `keystore.properties` **ngoài git** (đã có trong `.gitignore`).
2. Đặt hai file đó ở thư mục gốc project (cạnh `settings.gradle.kts`).
3. Build:
   ```bash
   ./gradlew assembleRelease
   ```
   APK: `app/build/outputs/apk/release/app-release.apk`

### Repo công khai
- **Không** commit `*.keystore`, `*.jks`, `keystore.properties`.
- Chỉ commit `keystore.properties.example`.
- Trên GitHub → Settings → Secrets and variables → Actions, thêm:
  - `AERO_KEYSTORE_BASE64` — nội dung `base64 -w0 aero-release.keystore`
  - `AERO_STORE_PASSWORD`
  - `AERO_KEY_ALIAS` (thường là `aero`)
  - `AERO_KEY_PASSWORD`
- Workflow sẽ tự build `app-release.apk` đã ký khi secret có sẵn.

### Lưu ý
- Mất keystore = **không** cập nhật được bản cũ; phải đổi `applicationId` hoặc gỡ app.
- Bản **debug** và **release** dùng key khác nhau — cài release lần đầu rồi mới cập nhật bằng release tiếp theo.
