import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import Parser from 'rss-parser';
import { GoogleGenAI } from '@google/genai';
import { renderPreview } from './render-preview.mjs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const DOCS_DIR = path.resolve(__dirname, '../docs');
const OUTPUT_JSON = path.join(DOCS_DIR, 'ai-events.json');
const TIMEZONE = 'Asia/Ho_Chi_Minh';
const MODEL_NAME = 'gemini-3.5-flash-lite';
const FETCH_TIMEOUT_MS = 15_000;

const RSS_SOURCES = [
  { name: 'OpenAI', url: 'https://openai.com/news/rss.xml' },
  { name: 'Google AI', url: 'https://blog.google/technology/ai/rss/' },
  { name: 'Google DeepMind', url: 'https://deepmind.google/blog/rss.xml' },
  { name: 'Hugging Face', url: 'https://huggingface.co/blog/feed.xml' },
  { name: 'TechCrunch AI', url: 'https://techcrunch.com/category/artificial-intelligence/feed/' },
  { name: 'The Verge AI', url: 'https://www.theverge.com/rss/ai-artificial-intelligence/index.xml' },
  {
    name: 'Hacker News',
    url: 'https://hnrss.org/newest?q=AI+OR+LLM+OR+Gemini+OR+OpenAI+OR+Claude&points=100',
  },
];

function loadLocalEnv() {
  const envPath = path.join(__dirname, '.env');
  if (!fs.existsSync(envPath)) return;
  const lines = fs.readFileSync(envPath, 'utf-8').split(/\r?\n/);
  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#')) continue;
    const eqIdx = trimmed.indexOf('=');
    if (eqIdx === -1) continue;
    const key = trimmed.slice(0, eqIdx).trim();
    let val = trimmed.slice(eqIdx + 1).trim();
    if ((val.startsWith('"') && val.endsWith('"')) || (val.startsWith("'") && val.endsWith("'"))) {
      val = val.slice(1, -1);
    }
    if (!process.env[key]) {
      process.env[key] = val;
    }
  }
}

function getVietnamDateParts(date = new Date()) {
  const fmt = new Intl.DateTimeFormat('en-CA', {
    timeZone: TIMEZONE,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });
  const parts = Object.fromEntries(fmt.formatToParts(date).map((p) => [p.type, p.value]));
  const hour = parts.hour === '24' ? '00' : parts.hour;
  return {
    year: Number(parts.year),
    month: Number(parts.month),
    day: Number(parts.day),
    todayStr: `${parts.year}-${parts.month}-${parts.day}`,
    updatedAt: `${parts.year}-${parts.month}-${parts.day} ${hour}:${parts.minute}`,
  };
}

function getIsoWeekInfo(year, month, day) {
  const d = new Date(Date.UTC(year, month - 1, day));
  const dayNum = d.getUTCDay() || 7; // Mon=1 .. Sun=7
  const monday = new Date(d);
  monday.setUTCDate(d.getUTCDate() - (dayNum - 1));
  const sunday = new Date(monday);
  sunday.setUTCDate(monday.getUTCDate() + 6);

  const thursday = new Date(monday);
  thursday.setUTCDate(monday.getUTCDate() + 3);
  const yearStart = new Date(Date.UTC(thursday.getUTCFullYear(), 0, 1));
  const weekNo = Math.ceil(((thursday - yearStart) / 86_400_000 + 1) / 7);

  const fmtDm = (dt) =>
    `${String(dt.getUTCDate()).padStart(2, '0')}/${String(dt.getUTCMonth() + 1).padStart(2, '0')}`;

  return {
    weekNo,
    monday,
    sunday,
    label: `Tuần ${weekNo} (${fmtDm(monday)} – ${fmtDm(sunday)})`,
  };
}

async function fetchWithTimeout(url, options = {}, timeoutMs = FETCH_TIMEOUT_MS) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      ...options,
      signal: controller.signal,
      headers: {
        'User-Agent': 'AI-Radar-Widget/1.0 (+https://github.com/)',
        ...(options.headers || {}),
      },
    });
    if (!res.ok) {
      throw new Error(`HTTP ${res.status} for ${url}`);
    }
    return res;
  } finally {
    clearTimeout(timer);
  }
}

async function fetchSingleRss(source, parser) {
  const res = await fetchWithTimeout(source.url, {
    headers: { Accept: 'application/rss+xml, application/xml, text/xml, */*' },
  });
  const xml = await res.text();
  const feed = await parser.parseString(xml);
  const cutoffMs = Date.now() - 16 * 24 * 60 * 60 * 1000;

  return (feed.items || [])
    .map((item) => {
      const rawDate = item.isoDate || item.pubDate || '';
      const ts = rawDate ? Date.parse(rawDate) : Date.now();
      return {
        source: source.name,
        title: (item.title || '').trim(),
        url: (item.link || '').trim(),
        date: Number.isNaN(ts) ? '' : new Date(ts).toISOString().slice(0, 10),
        ts: Number.isNaN(ts) ? Date.now() : ts,
        summary: (item.contentSnippet || item.content || '').replace(/\s+/g, ' ').trim().slice(0, 220),
      };
    })
    .filter((item) => item.title && item.url && item.ts >= cutoffMs)
    .slice(0, 12);
}

async function fetchAllRssNews() {
  const parser = new Parser({ timeout: FETCH_TIMEOUT_MS });
  const results = await Promise.allSettled(
    RSS_SOURCES.map((source) => fetchSingleRss(source, parser))
  );

  const items = [];
  results.forEach((result, idx) => {
    const srcName = RSS_SOURCES[idx].name;
    if (result.status === 'fulfilled') {
      console.log(`[RSS] ${srcName}: ${result.value.length} mục`);
      items.push(...result.value);
    } else {
      console.warn(`[RSS] Lỗi nguồn ${srcName}: ${result.reason?.message || result.reason}`);
    }
  });

  return items.sort((a, b) => b.ts - a.ts);
}

function parseSimpleYamlEntry(yamlText) {
  const getField = (name) => {
    const match = yamlText.match(new RegExp(`^\\s*${name}:\\s*["']?([^"'\\r\\n]+)["']?`, 'm'));
    return match ? match[1].trim() : '';
  };
  return {
    title: getField('title') || getField('name'),
    fullName: getField('full_name'),
    start: getField('start') || getField('date'),
    end: getField('end'),
    place: getField('place') || getField('city'),
    link: getField('link') || getField('url'),
    deadline: getField('deadline'),
  };
}

async function fetchHuggingFaceAiDeadlines(todayStr) {
  const nowMs = Date.parse(`${todayStr}T00:00:00Z`);
  const horizonMs = nowMs + 45 * 24 * 60 * 60 * 1000;
  const events = [];

  try {
    const listRes = await fetchWithTimeout(
      'https://api.github.com/repos/huggingface/ai-deadlines/contents/src/data/conferences',
      { headers: { Accept: 'application/vnd.github+json' } }
    );
    const files = await listRes.json();
    const ymlFiles = Array.isArray(files)
      ? files.filter((f) => f.name?.endsWith('.yml') && f.download_url).slice(0, 35)
      : [];

    const fetched = await Promise.allSettled(
      ymlFiles.map(async (file) => {
        const res = await fetchWithTimeout(file.download_url, {}, 10_000);
        const text = await res.text();
        return parseSimpleYamlEntry(text);
      })
    );

    for (const res of fetched) {
      if (res.status !== 'fulfilled') continue;
      const entry = res.value;
      const dateStr = entry.start || entry.deadline;
      const ts = Date.parse(dateStr);
      if (!entry.title || Number.isNaN(ts)) continue;
      if (ts >= nowMs - 3 * 86_400_000 && ts <= horizonMs) {
        events.push({
          source: 'AI Deadlines',
          title: entry.fullName ? `${entry.title} — ${entry.fullName}` : entry.title,
          date: new Date(ts).toISOString().slice(0, 10),
          place: entry.place,
          url: entry.link || 'https://huggingface.co/spaces/huggingface/ai-deadlines',
        });
      }
    }
    console.log(`[Events] huggingface/ai-deadlines: ${events.length} sự kiện sắp tới`);
  } catch (err) {
    console.warn(`[Events] Không lấy được huggingface/ai-deadlines: ${err.message}`);
  }

  return events;
}

async function fetchUpcomingEventsWithGrounding(ai, todayStr) {
  const prompt = `Hôm nay là ${todayStr} (múi giờ Asia/Ho_Chi_Minh).
Hãy dùng Google Search để tìm các sự kiện, hội thảo, keynote, hackathon, hoặc lịch ra mắt sản phẩm/model AI đáng chú ý sẽ diễn ra trong 4 tuần tới (từ ${todayStr} trở đi).
Ưu tiên:
1. Các hội thảo & keynote AI quốc tế lớn (OpenAI, Google, Anthropic, Meta, NVIDIA, Microsoft, NeurIPS/ICML/ICLR/CVPR, AWS, Apple, v.v.).
2. Các sự kiện, hội thảo, meetup AI đáng chú ý tại Việt Nam và Đông Nam Á nếu có.

Liệt kê tối đa 10 sự kiện thật, có ngày cụ thể (YYYY-MM-DD hoặc DD/MM/YYYY), tên sự kiện, đơn vị tổ chức/nguồn và URL chính thức nếu tìm thấy.`;

  try {
    const response = await ai.models.generateContent({
      model: MODEL_NAME,
      contents: prompt,
      config: {
        tools: [{ googleSearch: {} }],
      },
    });
    const text = response.text || '';
    console.log(`[Events] Gemini Search Grounding: nhận ${text.length} ký tự`);
    return text;
  } catch (err) {
    console.warn(`[Events] Lỗi Gemini Search Grounding: ${err.message}`);
    return '';
  }
}

function extractJsonText(rawText) {
  const trimmed = String(rawText || '').trim();
  const fenced = trimmed.match(/```(?:json)?\s*([\s\S]*?)```/i);
  if (fenced) return fenced[1].trim();
  const start = trimmed.indexOf('{');
  const end = trimmed.lastIndexOf('}');
  if (start !== -1 && end !== -1 && end > start) {
    return trimmed.slice(start, end + 1);
  }
  return trimmed;
}

function normalizeOutput(parsed, dateParts, thisWeekInfo, lastWeekInfo) {
  const validTags = new Set(['release', 'tool', 'event', 'news']);
  const defaults = {
    this_week: { label: thisWeekInfo.label, max: 6 },
    upcoming: { label: 'Các tuần tới', max: 6 },
    last_week: { label: lastWeekInfo.label, max: 5 },
  };

  const incomingById = new Map();
  if (Array.isArray(parsed?.weeks)) {
    for (const w of parsed.weeks) {
      if (w && typeof w.id === 'string') {
        incomingById.set(w.id, w);
      }
    }
  }

  const weeks = ['this_week', 'upcoming', 'last_week'].map((id) => {
    const rawWeek = incomingById.get(id) || {};
    const rawItems = Array.isArray(rawWeek.items) ? rawWeek.items : [];
    const items = rawItems
      .slice(0, defaults[id].max)
      .map((item) => {
        const tag = String(item?.tag || 'news').toLowerCase();
        let title = String(item?.title || '').replace(/\s+/g, ' ').trim();
        if (title.length > 65) {
          title = `${title.slice(0, 62).trimEnd()}...`;
        }
        let url = String(item?.url || '').trim();
        if (!/^https?:\/\//i.test(url)) {
          url = 'https://huggingface.co/spaces/huggingface/ai-deadlines';
        }
        return {
          date: String(item?.date || '--/--').trim(),
          title,
          tag: validTags.has(tag) ? tag : 'news',
          source: String(item?.source || 'AI News').trim(),
          url,
        };
      })
      .filter((item) => item.title.length > 0);

    return {
      id,
      label: String(rawWeek.label || defaults[id].label).trim(),
      items,
    };
  });

  return {
    updatedAt: dateParts.updatedAt,
    timezone: TIMEZONE,
    weeks,
  };
}

async function curateWithGemini(ai, { todayStr, updatedAt, thisWeekInfo, lastWeekInfo, rssItems, hfEvents, groundedEventsText }) {
  const rawPayload = {
    rss_news_and_releases: rssItems.slice(0, 45).map(({ source, title, date, url, summary }) => ({
      source,
      title,
      date,
      url,
      summary,
    })),
    open_source_upcoming_events: hfEvents.slice(0, 20),
    web_search_upcoming_events: groundedEventsText.slice(0, 4000),
  };

  const prompt = `Bạn là biên tập viên công nghệ AI. Từ danh sách tin tức và sự kiện thô bên dưới (ngày hiện tại theo múi giờ Asia/Ho_Chi_Minh là ${todayStr}):
1. Khử trùng lặp các tin cùng chủ đề, chỉ giữ tin/sự kiện thực sự quan trọng (ra mắt model mới, cập nhật tool AI nổi bật, hội thảo/keynote/sự kiện AI lớn).
2. Phân loại mỗi mục vào đúng 1 trong 4 tag: "release" (ra mắt model/API), "tool" (công cụ/app AI mới), "event" (hội thảo/sự kiện sắp diễn ra), "news" (tin tức quan trọng khác).
3. Viết tiêu đề bằng tiếng Việt ngắn gọn, súc tích (tối đa 65 ký tự) để hiển thị vừa 1–2 dòng trên widget điện thoại; giữ nguyên tên riêng, tên model và tên sản phẩm tiếng Anh.
4. Gom nhóm theo Tuần ISO (Thứ 2 – Chủ nhật) gồm 3 nhóm theo thứ tự ưu tiên:
   - "this_week": Tuần hiện tại — nhãn gợi ý "${thisWeekInfo.label}" (tối đa 6 mục mới nhất).
   - "upcoming": Các tuần tới — tập trung vào lịch sự kiện/hội thảo/ra mắt sắp diễn ra (tối đa 6 mục).
   - "last_week": Tuần trước — nhãn gợi ý "${lastWeekInfo.label}" (tối đa 5 mục nổi bật nhất).
5. Chỉ trả về JSON đúng schema sau, không giải thích thêm:

{
  "updatedAt": "${updatedAt}",
  "timezone": "Asia/Ho_Chi_Minh",
  "weeks": [
    {
      "id": "this_week",
      "label": "${thisWeekInfo.label}",
      "items": [
        {
          "date": "DD/MM",
          "title": "Tiêu đề ngắn gọn <= 65 ký tự",
          "tag": "release",
          "source": "OpenAI",
          "url": "https://..."
        }
      ]
    },
    {
      "id": "upcoming",
      "label": "Các tuần tới",
      "items": []
    },
    {
      "id": "last_week",
      "label": "${lastWeekInfo.label}",
      "items": []
    }
  ]
}

DỮ LIỆU THÔ:
${JSON.stringify(rawPayload, null, 2)}`;

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: {
      responseMimeType: 'application/json',
      temperature: 0.2,
    },
  });

  const jsonText = extractJsonText(response.text);
  return JSON.parse(jsonText);
}

async function main() {
  loadLocalEnv();

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    console.error('[ERROR] Thiếu biến môi trường GEMINI_API_KEY. Hãy tạo backend/.env hoặc cấu hình GitHub Secrets.');
    process.exit(1);
  }

  const ai = new GoogleGenAI({ apiKey });
  const dateParts = getVietnamDateParts();
  const thisWeekInfo = getIsoWeekInfo(dateParts.year, dateParts.month, dateParts.day);
  const lastWeekDate = new Date(Date.UTC(dateParts.year, dateParts.month - 1, dateParts.day - 7));
  const lastWeekInfo = getIsoWeekInfo(
    lastWeekDate.getUTCFullYear(),
    lastWeekDate.getUTCMonth() + 1,
    lastWeekDate.getUTCDate()
  );

  console.log(`[AI Radar] Bắt đầu cập nhật ngày ${dateParts.todayStr} (${TIMEZONE})`);

  const [rssRes, hfRes, groundingRes] = await Promise.allSettled([
    fetchAllRssNews(),
    fetchHuggingFaceAiDeadlines(dateParts.todayStr),
    fetchUpcomingEventsWithGrounding(ai, dateParts.todayStr),
  ]);

  const rssItems = rssRes.status === 'fulfilled' ? rssRes.value : [];
  const hfEvents = hfRes.status === 'fulfilled' ? hfRes.value : [];
  const groundedEventsText = groundingRes.status === 'fulfilled' ? groundingRes.value : '';

  if (rssItems.length === 0 && hfEvents.length === 0 && !groundedEventsText) {
    throw new Error('Không thu thập được dữ liệu từ bất kỳ nguồn nào.');
  }

  const curated = await curateWithGemini(ai, {
    todayStr: dateParts.todayStr,
    updatedAt: dateParts.updatedAt,
    thisWeekInfo,
    lastWeekInfo,
    rssItems,
    hfEvents,
    groundedEventsText,
  });

  const normalized = normalizeOutput(curated, dateParts, thisWeekInfo, lastWeekInfo);

  fs.mkdirSync(DOCS_DIR, { recursive: true });
  fs.writeFileSync(OUTPUT_JSON, `${JSON.stringify(normalized, null, 2)}\n`, 'utf-8');
  console.log(`[AI Radar] Đã ghi ${OUTPUT_JSON}`);

  renderPreview(normalized);
  console.log('[AI Radar] Hoàn tất cập nhật!');
}

main().catch((err) => {
  console.error('[AI Radar] Lỗi nghiêm trọng:', err);
  process.exit(1);
});
