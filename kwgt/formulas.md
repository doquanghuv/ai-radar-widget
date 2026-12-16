# Bộ công thức KWGT dự phòng cho AI Radar

Nếu bạn muốn tự thiết kế widget bằng **KWGT** thay vì cài file `.apk`, hãy dùng các công thức `$wg(...)$` dưới đây.

> **Lưu ý:** Thay `<USERNAME>` bằng tên tài khoản GitHub của bạn (hoặc tạo một Global Variable tên `gv(url)` có giá trị `https://<USERNAME>.github.io/ai-radar-widget/ai-events.json` rồi thay URL trong công thức bằng `gv(url)`).

---

## 1. Thông tin chung & Nhãn tuần

- **Thời gian cập nhật gần nhất:**
  ```text
  $wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .updatedAt)$
  ```
- **Nhãn Tuần hiện tại (`weeks[0]`):**
  ```text
  $wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].label)$
  ```
- **Nhãn Tuần tới / Sắp tới (`weeks[1]`):**
  ```text
  $wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].label)$
  ```

---

## 2. Top 5 mục Tuần hiện tại (`this_week` — `weeks[0]`)

### Mục 1
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].title)$`
- **Gộp 1 dòng:**
  ```text
  $wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].date)$ [$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].tag))$] $wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].title)$
  ```

### Mục 2
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[1].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[1].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[1].title)$`

### Mục 3
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[2].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[2].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[2].title)$`

### Mục 4
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[3].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[3].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[3].title)$`

### Mục 5
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[4].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[4].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[4].title)$`

---

## 3. Top 5 mục Tuần tới / Sắp diễn ra (`upcoming` — `weeks[1]`)

### Mục 1
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[0].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[0].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[0].title)$`

### Mục 2
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[1].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[1].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[1].title)$`

### Mục 3
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[2].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[2].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[2].title)$`

### Mục 4
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[3].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[3].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[3].title)$`

### Mục 5
- **Ngày:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[4].date)$`
- **Tag:** `$tc(up, wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[4].tag))$`
- **Tiêu đề:** `$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[1].items[4].title)$`

---

## 4. Mở link khi chạm vào mục (Touch Action)

Trên mỗi dòng trong KWGT, vào tab **Touch** → **Add (+)** → **Open Link** → dán công thức URL tương ứng (ví dụ mục 1 tuần này):
```text
$wg("https://<USERNAME>.github.io/ai-radar-widget/ai-events.json", json, .weeks[0].items[0].url)$
```

---

## 5. Cài đặt chu kỳ cập nhật mạng (Network Refresh)

1. Mở app **KWGT** → nhấn menu `☰` góc trái trên → **Settings**.
2. Chọn **Network Refresh** → đặt thành **Every 2 hours** hoặc **Every 4 hours** (khuyến nghị **Every 4 hours** để tiết kiệm pin vì feed cập nhật hằng ngày lúc 07:00).
3. Muốn thêm nút làm mới thủ công trên widget: tạo 1 icon Refresh → tab **Touch** → **Kustom Action** → **Force RSS/Text/XML Update**.
