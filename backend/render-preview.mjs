import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const DOCS_DIR = path.resolve(__dirname, '../docs');
const JSON_PATH = path.join(DOCS_DIR, 'ai-events.json');
const HTML_PATH = path.join(DOCS_DIR, 'index.html');

const TAG_META = {
  release: { label: 'Release', cls: 'tag-release' },
  tool: { label: 'Tool', cls: 'tag-tool' },
  event: { label: 'Event', cls: 'tag-event' },
  news: { label: 'News', cls: 'tag-news' },
};

const TAB_LABELS = {
  this_week: 'Tuần này',
  upcoming: 'Sắp tới',
  last_week: 'Tuần trước',
};

function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function safeUrl(url) {
  try {
    const parsed = new URL(String(url ?? ''));
    if (parsed.protocol === 'http:' || parsed.protocol === 'https:') {
      return parsed.href;
    }
  } catch {
    // ignore invalid URL
  }
  return '#';
}

function renderItem(item) {
  const tagKey = String(item.tag ?? 'news').toLowerCase();
  const tag = TAG_META[tagKey] || TAG_META.news;
  const href = escapeHtml(safeUrl(item.url));
  const date = escapeHtml(item.date || '--/--');
  const title = escapeHtml(item.title || 'Không có tiêu đề');
  const source = escapeHtml(item.source || '');

  return `
          <a class="event-card" href="${href}" target="_blank" rel="noopener noreferrer">
            <div class="event-meta">
              <span class="event-date">${date}</span>
              <span class="badge ${tag.cls}">${tag.label}</span>
              ${source ? `<span class="event-source">${source}</span>` : ''}
            </div>
            <div class="event-title">${title}</div>
          </a>`;
}

export function renderPreview(data) {
  let payload = data;
  if (!payload) {
    if (!fs.existsSync(JSON_PATH)) {
      throw new Error(`Không tìm thấy file ${JSON_PATH}`);
    }
    payload = JSON.parse(fs.readFileSync(JSON_PATH, 'utf-8'));
  }

  const weeks = Array.isArray(payload.weeks) ? payload.weeks : [];
  const updatedAt = escapeHtml(payload.updatedAt || '');
  const timezone = escapeHtml(payload.timezone || 'Asia/Ho_Chi_Minh');

  const tabsHtml = weeks
    .map((week, idx) => {
      const id = escapeHtml(week.id || `week_${idx}`);
      const shortName = escapeHtml(TAB_LABELS[week.id] || week.label || id);
      const count = Array.isArray(week.items) ? week.items.length : 0;
      return `<button class="tab-btn${idx === 0 ? ' active' : ''}" data-tab="${id}" type="button">${shortName} <span class="tab-count">${count}</span></button>`;
    })
    .join('\n          ');

  const sectionsHtml = weeks
    .map((week, idx) => {
      const id = escapeHtml(week.id || `week_${idx}`);
      const label = escapeHtml(week.label || TAB_LABELS[week.id] || '');
      const items = Array.isArray(week.items) ? week.items : [];
      const listHtml =
        items.length > 0
          ? items.map(renderItem).join('\n')
          : `<div class="empty-state">Chưa có mục nổi bật trong nhóm này.</div>`;

      return `
        <section class="week-panel${idx === 0 ? ' active' : ''}" id="panel-${id}" data-panel="${id}">
          <div class="week-heading">
            <h2>${label}</h2>
            <span class="week-sub">${items.length} mục</span>
          </div>
          <div class="event-list">
            ${listHtml}
          </div>
        </section>`;
    })
    .join('\n');

  const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>AI Radar — Tin tức &amp; Sự kiện AI theo tuần</title>
  <style>
    :root {
      --bg: #0b0d12;
      --surface: #12141a;
      --surface-hover: #191d26;
      --border: #242938;
      --text: #f3f4f6;
      --muted: #9ca3af;
      --accent: #3b82f6;
      --release-bg: rgba(59, 130, 246, 0.16);
      --release-fg: #60a5fa;
      --tool-bg: rgba(168, 85, 247, 0.16);
      --tool-fg: #c084fc;
      --event-bg: rgba(249, 115, 22, 0.16);
      --event-fg: #fb923c;
      --news-bg: rgba(156, 163, 175, 0.16);
      --news-fg: #d1d5db;
    }

    * {
      box-sizing: border-box;
      margin: 0;
      padding: 0;
    }

    body {
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
      background: var(--bg);
      color: var(--text);
      min-height: 100vh;
      line-height: 1.45;
      padding: 20px 14px 40px;
    }

    .container {
      max-width: 680px;
      margin: 0 auto;
    }

    .widget-shell {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 20px;
      padding: 18px;
      box-shadow: 0 18px 40px rgba(0, 0, 0, 0.45);
    }

    .header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 14px;
    }

    .brand {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .dot {
      width: 10px;
      height: 10px;
      border-radius: 50%;
      background: var(--accent);
      box-shadow: 0 0 12px var(--accent);
      flex-shrink: 0;
    }

    .brand h1 {
      font-size: 1.15rem;
      font-weight: 700;
      letter-spacing: -0.01em;
    }

    .updated {
      font-size: 0.78rem;
      color: var(--muted);
      text-align: right;
    }

    .tabs {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 6px;
      background: #0d0f14;
      padding: 4px;
      border-radius: 12px;
      border: 1px solid var(--border);
      margin-bottom: 16px;
    }

    .tab-btn {
      appearance: none;
      border: none;
      background: transparent;
      color: var(--muted);
      font-size: 0.85rem;
      font-weight: 600;
      padding: 8px 6px;
      border-radius: 9px;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 5px;
      transition: background 0.15s ease, color 0.15s ease;
    }

    .tab-btn.active {
      background: #232836;
      color: var(--text);
    }

    .tab-count {
      font-size: 0.72rem;
      opacity: 0.75;
    }

    .week-panel {
      display: none;
    }

    .week-panel.active {
      display: block;
    }

    .week-heading {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      margin-bottom: 10px;
      padding: 0 2px;
    }

    .week-heading h2 {
      font-size: 0.9rem;
      font-weight: 600;
      color: var(--muted);
    }

    .week-sub {
      font-size: 0.78rem;
      color: var(--muted);
    }

    .event-list {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .event-card {
      display: block;
      text-decoration: none;
      color: inherit;
      background: #161922;
      border: 1px solid #202534;
      border-radius: 12px;
      padding: 11px 13px;
      transition: background 0.15s ease, border-color 0.15s ease, transform 0.12s ease;
    }

    .event-card:hover {
      background: var(--surface-hover);
      border-color: #323a50;
      transform: translateY(-1px);
    }

    .event-meta {
      display: flex;
      align-items: center;
      gap: 7px;
      margin-bottom: 5px;
      flex-wrap: wrap;
    }

    .event-date {
      font-size: 0.75rem;
      font-weight: 600;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
    }

    .badge {
      font-size: 0.68rem;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.03em;
      padding: 2px 7px;
      border-radius: 999px;
    }

    .tag-release { background: var(--release-bg); color: var(--release-fg); }
    .tag-tool { background: var(--tool-bg); color: var(--tool-fg); }
    .tag-event { background: var(--event-bg); color: var(--event-fg); }
    .tag-news { background: var(--news-bg); color: var(--news-fg); }

    .event-source {
      font-size: 0.74rem;
      color: var(--muted);
      margin-left: auto;
    }

    .event-title {
      font-size: 0.94rem;
      font-weight: 500;
      color: var(--text);
    }

    .empty-state {
      text-align: center;
      color: var(--muted);
      font-size: 0.88rem;
      padding: 28px 12px;
      border: 1px dashed var(--border);
      border-radius: 12px;
    }

    .footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: 14px;
      padding-top: 12px;
      border-top: 1px solid var(--border);
      font-size: 0.76rem;
      color: var(--muted);
    }

    .footer a {
      color: #60a5fa;
      text-decoration: none;
    }

    .footer a:hover {
      text-decoration: underline;
    }
  </style>
</head>
<body>
  <main class="container">
    <div class="widget-shell">
      <header class="header">
        <div class="brand">
          <span class="dot" aria-hidden="true"></span>
          <h1>AI Radar</h1>
        </div>
        <div class="updated">Cập nhật: ${updatedAt}<br />${timezone}</div>
      </header>

      <nav class="tabs" role="tablist" aria-label="Chọn tuần">
          ${tabsHtml}
      </nav>

      ${sectionsHtml}

      <footer class="footer">
        <span>Tự động tổng hợp hằng ngày</span>
        <a href="./ai-events.json" target="_blank" rel="noopener noreferrer">Xem JSON Feed &rarr;</a>
      </footer>
    </div>
  </main>

  <script>
    const buttons = document.querySelectorAll('.tab-btn');
    const panels = document.querySelectorAll('.week-panel');
    buttons.forEach((btn) => {
      btn.addEventListener('click', () => {
        const target = btn.dataset.tab;
        buttons.forEach((b) => b.classList.toggle('active', b === btn));
        panels.forEach((p) => p.classList.toggle('active', p.dataset.panel === target));
      });
    });
  </script>
</body>
</html>
`;

  fs.mkdirSync(DOCS_DIR, { recursive: true });
  fs.writeFileSync(HTML_PATH, html, 'utf-8');
  console.log(`[render-preview] Đã tạo ${HTML_PATH}`);
  return HTML_PATH;
}

if (process.argv[1] && path.resolve(process.argv[1]) === __filename) {
  renderPreview();
}
