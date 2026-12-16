# AI Radar Widget

Hệ thống tự động tổng hợp **tin tức, bản phát hành model/tool AI mới nhất** và **lịch sự kiện AI sắp diễn ra** theo tuần, tự chạy hằng ngày lúc **07:00 sáng (giờ VN)** qua GitHub Actions và hiển thị trực tiếp lên màn hình chính Android.

## Các bước triển khai (5 phút)

### 1. Tạo repo và push mã nguồn lên GitHub
```bash
git init
git add .
git commit -m "init: AI Radar Widget"
git branch -M main
git remote add origin https://github.com/<USERNAME>/ai-radar-widget.git
git push -u origin main
```

### 2. Bật GitHub Pages (thư mục `/docs`)
1. Vào repo trên GitHub → **Settings** → **Pages**.
2. Ở mục **Build and deployment** → **Source**: chọn **Deploy from a branch**.
3. Chọn branch **`main`** và thư mục **`/docs`** → nhấn **Save**.
4. Sau ~1 phút, dữ liệu sẽ sẵn sàng tại:
   - Trang xem nhanh: `https://<USERNAME>.github.io/ai-radar-widget/`
   - JSON Feed cho Widget: `https://<USERNAME>.github.io/ai-radar-widget/ai-events.json`

### 3. Thêm `GEMINI_API_KEY` vào GitHub Secrets
1. Lấy API key miễn phí tại [Google AI Studio](https://aistudio.google.com/apikey).
2. Vào repo → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**.
3. Name: `GEMINI_API_KEY` → Value: dán API key của bạn → **Add secret**.

### 4. Chạy Workflow cập nhật dữ liệu & build file `.apk`
1. Vào tab **Actions** trên GitHub:
   - Chọn **Daily AI Radar Update** → **Run workflow** để tạo dữ liệu AI thật đầu tiên (từ hôm sau sẽ tự chạy lúc 07:00 sáng giờ VN).
   - Chọn **Build Android Widget APK** → **Run workflow** để build app Android.
2. Khi **Build Android Widget APK** chạy xong, kéo xuống mục **Artifacts**, tải về **`ai-radar-widget-apk`** (bên trong có file `ai-radar-widget.apk`).

### 5. Cài lên điện thoại Android & thêm Widget
1. Chép và cài `ai-radar-widget.apk` lên điện thoại Android (cho phép cài từ nguồn không xác định nếu được hỏi).
2. Mở app **AI Radar**, nhập URL:
   `https://<USERNAME>.github.io/ai-radar-widget/ai-events.json`
   rồi bấm **Lưu & Đồng bộ ngay**.
3. Ra màn hình chính → nhấn giữ vùng trống → **Widgets** → kéo **AI Radar** ra màn hình chính.

> **Dự phòng KWGT:** Nếu thích tự tùy biến giao diện bằng KWGT, xem sẵn bộ công thức tại [kwgt/formulas.md](kwgt/formulas.md).
