// Builds voice/VOICES.csv: every text the app speaks (Arabic and English) with the recording file name
// the app looks for in app/src/main/assets/voice/. Run from the repo root:  node tools/voice/build_catalog.js
// The file name rule must stay identical to VoiceBank.kt (normalize + CRC32).
const fs = require("fs"), path = require("path");
const ROOT = path.resolve(__dirname, "..", "..");
const SRC = path.join(ROOT, "app/src/main/java/com/amq/bulbulwords");
const OUT = path.join(ROOT, "voice");
const ASSETS = path.join(ROOT, "app/src/main/assets/voice");

// ── Same rule as VoiceBank.normalize/key ──
const normalize = t => t.replace(/\s+/g, " ").replace(/[^\p{L}\p{M}\p{N} ]/gu, " ").replace(/ +/g, " ").trim().toLowerCase();
const TABLE = new Int32Array(256).map((_, n) => { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; return c; });
function crc32(str) { let c = -1; for (const b of Buffer.from(str, "utf8")) c = TABLE[(c ^ b) & 0xff] ^ (c >>> 8); return ((c ^ -1) >>> 0).toString(16).padStart(8, "0"); }
const fileKey = (text, lang) => `${lang}_${crc32(normalize(text))}`;

const walk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : e.name.endsWith(".kt") ? [path.join(d, e.name)] : []);
const hasAr = s => /[\u0600-\u06FF]/.test(s);
const rel = f => path.relative(ROOT, f).replace(/\\/g, "/");

const rows = new Map(); // key -> row
function add(text, lang, kind, src) {
  if (!text) return;
  const n = normalize(text);
  if (!n || (lang === "ar" && !hasAr(n)) || (lang === "en" && !/[a-z]/.test(n))) return;
  const k = fileKey(n, lang);
  const r = rows.get(k);
  if (r) { if (KIND_RANK[kind] < KIND_RANK[r.kind]) r.kind = kind; if (r.src.length < 3 && !r.src.includes(src)) r.src.push(src); return; }
  rows.set(k, { file: k, lang, text: text.trim(), kind, src: [src] });
}
const KIND_RANK = { word: 0, "word-the": 1, sound: 2, haraka: 3, spoken: 4, piece: 5, data: 6 };
const arDef = s => s.trim().split(" ").filter(Boolean).map(w => w.startsWith("ال") ? w : "ال" + w).join(" ");

// String literals with their ${...} slots split out (handles nested quotes inside ${}).
function literals(s) {
  const out = [];
  for (let i = 0; i < s.length; i++) {
    if (s[i] !== '"') continue;
    if (s.startsWith('"""', i)) { const e = s.indexOf('"""', i + 3); i = e < 0 ? s.length : e + 2; continue; }
    let j = i + 1, parts = [""], slots = 0;
    while (j < s.length && s[j] !== '"' && s[j] !== "\n") {
      if (s[j] === "\\") { parts[parts.length - 1] += s[j + 1] === "n" ? " " : s[j + 1]; j += 2; continue; }
      if (s[j] === "$" && s[j + 1] === "{") { // skip balanced ${ ... }
        let depth = 1, k = j + 2;
        while (k < s.length && depth) { if (s[k] === "{") depth++; else if (s[k] === "}") depth--; else if (s[k] === '"') { k++; while (k < s.length && s[k] !== '"') k++; } k++; }
        parts.push(""); slots++; j = k; continue;
      }
      if (s[j] === "$" && /[a-zA-Z_]/.test(s[j + 1] || "")) { let k = j + 1; while (/[\w.]/.test(s[k])) k++; parts.push(""); slots++; j = k; continue; }
      parts[parts.length - 1] += s[j]; j++;
    }
    out.push({ at: i, end: j, parts, slots, raw: s.slice(i + 1, j) });
    i = j;
  }
  return out;
}
const lineOf = (s, at) => s.slice(0, at).split("\n").length;

// 1. Vocabulary: every word in both languages, the Arabic definite form used inside sentences, and the sounds.
for (const f of walk(path.join(SRC, "data")).filter(f => /Words\w*\.kt$/.test(f))) {
  const s = fs.readFileSync(f, "utf8");
  // id, optional category, emoji, Arabic, English, optional sound (WordsG has no category argument)
  for (const m of s.matchAll(/\b\w+\(\s*"(\w+)"\s*,\s*(?:Category\.(\w+)\s*,\s*)?"([^"]*)"\s*,\s*"([^"]*)"\s*,\s*"([^"]*)"(?:\s*,\s*(?:sound\s*=\s*)?"([^"]*)")?/g)) {
    const [, id, cat, , ar, en, snd] = m, src = rel(f) + ":" + lineOf(s, m.index) + " " + id;
    if (/\$/.test(id + ar + en)) continue;
    add(ar, "ar", "word", src); add(en, "en", "word", src);
    if (cat !== "NUMBERS" && cat !== "LETTERS") add(arDef(ar), "ar", "word-the", src);
    if (snd) add(snd, "ar", "sound", src);
  }
}
const EX = "tools/voice/build_catalog.js";
"Zero One Two Three Four Five Six Seven Eight Nine Ten".split(" ").forEach(t => add(t, "en", "word", "WordsF.kt"));
for (const c of "ABCDEFGHIJKLMNOPQRSTUVWXYZ") add(c, "en", "word", "WordsF.kt");

// 2. Code. Titles and labels that are only shown on screen are left out.
const SPEAK = /sayText\(|\.say\(|g7Speak\(|[^.\w]Prompt\(|praise\(|say\s*=/;
const SILENT_FILE = /[\\/](Tips|Developer|AdViews|Ads|ParentLock|Prefs|Word|Music|Keys|App|Games|Games1|Games4|GameKit|Instruments)\.kt$/;
const SILENT_LINE = /\bText\(|label\s*=|contentDescription|Toast|Button\(|GameDef\(|ActDef\(|Rounds\(|GameFrame\(|ActFrame\(|Picker\(|\bReward\(|RewardDialog\(|\bBeat\(|\bRoom\(|"harakat"|val forms|BigOption\("/;
const SILENT = new Set(["رحلة القطار", "اختر رفيقك", "شاراتي", "ورشة القطار", "اجمع نجومًا أكثر بالتعلّم واللعب!", "كلمة للوصول إلى", "كم المجموع؟", "تتبّع", "لوّن", "لوّن بالأرقام",
  "فجّر النجمة ال", "ء", "ال", "يا", "جملتي", "ما الوظيفة؟", "ماذا بعد؟", "كم عددها؟", "How many?", "أصوات", "البالونات", "العدّ", "الأشكال", "الألوان", "البازل", "٠١٢٣٤٥٦٧٨٩",
  "غرفة الدب", "غرفة القطة", "غرفة بلبل", "What is the job?", "الألوان المائية", "الرسم المضيء", "لوح الرسم", "هـ"].map(normalize));
const LEAD_EMOJI = /^[^\p{L}\p{M}\p{N}\s"'(؟?!.،,:]/u;
for (const f of walk(SRC).filter(f => !/data[\\/]Words/.test(f) && !SILENT_FILE.test(f) || /Audio\.kt$/.test(f))) {
  const s = fs.readFileSync(f, "utf8"), lines = s.split("\n");
  for (const L of literals(s)) {
    const ln = lineOf(s, L.at), line = lines[ln - 1] || "";
    if (/^\s*(import|package|@|\/\/|\*|\/\*)/.test(line)) continue;
    const spoken = SPEAK.test(line);
    if (!spoken && SILENT_LINE.test(line)) continue;
    const src = rel(f) + ":" + ln;
    for (const p of L.parts) {
      // Pieces lose the punctuation around the changing part.
      const t = L.slots ? p.replace(/^[^\p{L}\p{N}]+|[\s:،,.]+$/gu, "") : p.trim();
      const n = normalize(t);
      if (n.length < 2 || SILENT.has(n) || (!spoken && LEAD_EMOJI.test(t))) continue;
      const kind = L.slots ? "piece" : spoken ? "spoken" : "data";
      if (hasAr(t)) add(t, "ar", kind, src);
      else if (/^[A-Za-z][A-Za-z0-9' ,!?.\-]*$/.test(t) && (L.slots ? /[Ll]ang\.EN|g7En\(\)/.test(line + lines[ln - 2]) : /^[A-Z]/.test(t) && (hasAr(line) || /Games\d+\.kt$/.test(f)) && !/^[A-Z][A-Z]+$/.test(t))) add(t, "en", kind, src);
    }
  }
}

// 3. Parts the scan cannot see (nested in code or built at run time).
for (const l of ["ب", "ت", "د", "ر", "س", "م", "ن", "ل", "ك", "ف"]) for (const v of ["\u064E", "\u064F", "\u0650", "ا", "و", "ي"]) add(l + v, "ar", "haraka", "app/src/main/java/com/amq/bulbulwords/games/LearnGames.kt (HarakatGame)");
["ثم", "دنانير", "دينار", "فوق", "تحت", "داخل", "بجانب", "أمام", "خلف"].forEach(t => add(t, "ar", "piece", EX));
["the", "is", "then", "then the", "wants", "wants the", "Find the", "Put on the", "Give the baby", "and finally", "Find", "Say", "on", "under", "in", "next to", "in front of", "behind"].forEach(t => add(t, "en", "piece", EX));
["box", "chair", "sofa", "basket", "house", "bear", "ball", "cat", "dog", "apple", "three", "four", "five", "six"].forEach(t => add(t, "en", "word", EX));

// 3b. English version of every spoken Arabic text (the app says it when the language is English).
const I18N = require("./i18n.js"), TSV = "app/src/main/assets/i18n/en.tsv";
const spokenAr = [...rows.values()].filter(r => r.lang === "ar" && r.kind !== "haraka" && r.kind !== "word-the");
for (const r of spokenAr) {
  const en = I18N.find(r.text);
  if (en && !I18N.hasArabic(en)) add(en, "en", r.kind, TSV + " (" + r.text + ")");
}
// Sentences with a changing part: the fixed pieces around it. The changing part is a recorded word.
const arNorm = new Set(spokenAr.map(r => normalize(r.text)));
for (const t of I18N.templates) {
  const fixed = t.parts.map(normalize).filter(Boolean);
  if (!fixed.length || !fixed.every(p => arNorm.has(p)) || /\{=/.test(t.en)) continue;
  for (const p of t.en.split(/\{l?\d\}/)) if (/[a-z]/i.test(p)) add(p.replace(/^[^A-Za-z]+|[\s:,.]+$/g, ""), "en", "piece", TSV + " (" + t.ar + ")");
}

// 4. Output (UTF-8 with BOM so Excel shows Arabic correctly).
const have = new Set(fs.existsSync(ASSETS) ? fs.readdirSync(ASSETS).map(n => n.replace(/\.[^.]+$/, "")) : []);
const KIND_AR = { word: "كلمة", "word-the": "كلمة مع ال التعريف", sound: "صوت حيوان أو مركبة", haraka: "حرف مع حركة أو مد", spoken: "جملة كاملة", piece: "جزء من جملة", data: "عبارة داخل لعبة" };
const order = Object.keys(KIND_RANK);
const list = [...rows.values()].sort((a, b) => a.lang.localeCompare(b.lang) || order.indexOf(a.kind) - order.indexOf(b.kind) || a.text.localeCompare(b.text, "ar"));
const esc = v => /[",\n]/.test(v) ? `"${String(v).replace(/"/g, '""')}"` : v;
fs.mkdirSync(OUT, { recursive: true });
const csv = ["file,language,text,type,recorded,where"].concat(list.map(r => [r.file + ".mp3", r.lang === "ar" ? "العربية" : "English", r.text, KIND_AR[r.kind], have.has(r.file) ? "yes" : "", r.src.join(" | ")].map(esc).join(",")));
fs.writeFileSync(path.join(OUT, "VOICES.csv"), "\uFEFF" + csv.join("\r\n") + "\r\n");
const count = (lang, kind) => list.filter(r => r.lang === lang && (!kind || r.kind === kind)).length;
console.log(`VOICES.csv: ${list.length} lines (ar ${count("ar")}, en ${count("en")}), recorded ${list.filter(r => have.has(r.file)).length}`);
for (const k of order) console.log(`  ${k}: ar ${count("ar", k)}, en ${count("en", k)}`);
