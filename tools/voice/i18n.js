// The app's Arabic -> English rules, identical to data/I18n.kt. Used by build_catalog.js.
// Run it to list every Arabic text in the code that has no English yet:  node tools/voice/i18n.js
const fs = require("fs"), path = require("path");
const ROOT = path.resolve(__dirname, "..", ".."), SRC = path.join(ROOT, "app/src/main/java/com/amq/bulbulwords");
const walk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : e.name.endsWith(".kt") ? [path.join(d, e.name)] : []);
const hasArabic = s => /[\u0621-\u064A\u0671-\u06D3]/.test(s);
const bare = s => s.split(" ").map(w => w.replace(/^ال/, "")).join(" "); // without "the": undoes arDef
const exact = new Map(), templates = [], words = new Map();
for (const line of fs.readFileSync(path.join(ROOT, "app/src/main/assets/i18n/en.tsv"), "utf8").split(/\r?\n/)) {
  const tab = line.indexOf("\t"); if (tab <= 0 || line[0] === "#") continue;
  const ar = line.slice(0, tab), en = line.slice(tab + 1).trim();
  if (!ar.includes("{}")) { exact.set(ar, en); continue; }
  const parts = ar.split("{}");
  templates.push({ ar, en, parts, size: parts.join("").length, rx: new RegExp("^" + parts.map(p => p.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")).join("(.+?)") + "$") });
}
templates.sort((a, b) => b.size - a.size);
for (const f of fs.readdirSync(path.join(SRC, "data")).filter(f => /^Words\w*\.kt$/.test(f)))
  for (const m of fs.readFileSync(path.join(SRC, "data", f), "utf8").matchAll(/\b\w+\(\s*"\w+"\s*,\s*(?:Category\.\w+\s*,\s*)?"[^"]*"\s*,\s*"([^"]*)"\s*,\s*"([^"]*)"/g)) for (const k of [m[1], bare(m[1])]) if (!words.has(k)) words.set(k, m[2]);

function fill(en, args) {
  let out = "", at = 0;
  for (const m of en.matchAll(/\{(l|=)?(\d)\}/g)) {
    out += en.slice(at, m.index); at = m.index + m[0].length;
    const raw = args[+m[2]]; if (m[1] === "=") { out += raw; continue; }
    let v = hasArabic(raw) ? find(raw) ?? raw : raw;
    if (m[1] === "l" && v.length > 1 && !/\p{Lu}/u.test(v[1])) v = v[0].toLowerCase() + v.slice(1);
    if (/\bthe (\w+ )?$/i.test(out)) v = v.replace(/^the /i, "");
    out += v;
  }
  return out + en.slice(at);
}
function whole(s) {
  if (exact.has(s)) return exact.get(s);
  for (const t of templates) { const m = t.rx.exec(s); if (m) return fill(t.en, m); }
  if (words.has(s)) return words.get(s);
  return exact.get(bare(s)) ?? words.get(bare(s));
}
function find(s) {
  if (exact.has(s)) return exact.get(s);
  const b = /^([^\p{L}]*)(\p{L}.*\p{L}|\p{L})([^\p{L}]*)$/u.exec(s);
  if (b && exact.has(b[2])) return b[1] + exact.get(b[2]) + b[3].replace(/؟/g, "?").replace(/،/g, ",");
  const w = whole(s); if (w != null) return w;
  for (const rx of [/^([^\p{L}]*)(.*[\p{L}\u064B-\u0655!؟.،…:)])(.*)$/u, /^([^\p{L}]*)(.*[\p{L}\u064B-\u0655])(.*)$/u]) {
    const m = rx.exec(s); if (!m || m[2] === s) continue;
    const c = whole(m[2]); if (c != null) return m[1] + c + m[3].replace(/؟/g, "?").replace(/،/g, ",");
  }
  const parts = s.split(/(?<=[!؟.،:]) /); if (parts.length < 2) return null;
  const out = parts.map(p => hasArabic(p) ? find(p) : p);
  return out.some(p => p == null) ? null : out.join(" ");
}
module.exports = { find, hasArabic, exact, templates, words };

if (require.main === module) {
  // String literals with every ${...} replaced by {}.
  const strings = src => {
    const out = []; let i = 0;
    const str = () => { let s = ""; i++; while (i < src.length) { const c = src[i];
      if (c === "\\") { if (src[i + 1] === "u") { s += String.fromCharCode(parseInt(src.substr(i + 2, 4), 16)); i += 6; } else { s += src[i + 1] === "n" ? "\n" : src[i + 1]; i += 2; } continue; }
      if (c === '"') { i++; return s; }
      if (c === "$" && src[i + 1] === "{") { i += 2; code(true); s += "{}"; continue; }
      const v = c === "$" && /^\$[A-Za-z_]\w*/.exec(src.slice(i, i + 60)); if (v) { i += v[0].length; s += "{}"; continue; }
      s += c; i++; } return s; };
    const code = inner => { let d = 0; while (i < src.length) { const c = src[i];
      if (c === "/" && src[i + 1] === "/") { while (i < src.length && src[i] !== "\n") i++; continue; }
      if (c === "/" && src[i + 1] === "*") { i = src.indexOf("*/", i) + 2; continue; }
      if (c === "'") { i += src[i + 1] === "\\" ? (src[i + 2] === "u" ? 8 : 4) : 3; continue; }
      if (c === '"') { const at = i, s = str(); out.push([s, src.slice(0, at).split("\n").length]); continue; }
      if (inner && c === "{") d++; if (inner && c === "}") { if (!d) { i++; return; } d--; } i++; } };
    code(false); return out;
  };
  let bad = 0, all = new Set();
  for (const f of walk(SRC).filter(f => !/(Words[A-G]|Tips|I18n)\.kt$/.test(f))) {
    const src = fs.readFileSync(f, "utf8").replace(/\r/g, ""), lines = src.split("\n");
    for (const [s, ln] of strings(src)) {
      if (!hasArabic(s) || all.has(s)) continue; all.add(s);
      const en = find(s.replace(/\{\}/g, "7"));
      if (en != null && !hasArabic(en)) continue;
      bad++; console.log(`${path.basename(f)}:${ln}  ${s}   | ${lines[ln - 1].trim().slice(0, 90)}`);
    }
  }
  console.log(`${all.size} Arabic texts in the code, ${bad} to look at`);
}
