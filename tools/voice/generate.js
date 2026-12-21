// Generates the recordings listed in voice/VOICES.csv with ElevenLabs into app/src/main/assets/voice/.
//   node tools/voice/generate.js --lang ar --voice <voice_id> --limit 10     (add --dry to only count)
// The API key is read from the file .elevenlabs_key in your home folder, or else from ELEVENLABS_API_KEY; never from the repo.
// Existing files are skipped, so a stopped run continues where it left off.
const fs = require("fs"), path = require("path"), os = require("os");
const ROOT = path.resolve(__dirname, "..", ".."), OUT = path.join(ROOT, "app/src/main/assets/voice");
const arg = (n, d) => { const i = process.argv.indexOf("--" + n); return i < 0 ? d : process.argv[i + 1]; };
const lang = arg("lang", "ar"), voice = arg("voice"), limit = +arg("limit", Infinity), model = arg("model", "eleven_multilingual_v2");
const dry = process.argv.includes("--dry");

const rows = fs.readFileSync(path.join(ROOT, "voice/VOICES.csv"), "utf8").replace(/^\uFEFF/, "").split("\r\n").slice(1).filter(Boolean)
  .map(l => [...l.matchAll(/("(?:[^"]|"")*"|[^,]*)(?:,|$)/g)].map(m => m[1].replace(/^"|"$/g, "").replace(/""/g, '"')))
  .map(c => ({ file: c[0], text: c[2].replace(/[\p{Extended_Pictographic}\uFE0F\u200D]/gu, "").trim() }));
const todo = rows.filter(r => r.file.startsWith(lang + "_") && !fs.existsSync(path.join(OUT, r.file))).slice(0, limit);
console.log(`${lang}: ${todo.length} to generate, ${todo.reduce((n, r) => n + r.text.length, 0)} characters`);

async function speak(r, key) {
  for (let n = 0; ; n++) {
    const res = await fetch(`https://api.elevenlabs.io/v1/text-to-speech/${encodeURIComponent(voice)}?output_format=mp3_44100_64`, {
      method: "POST", headers: { "xi-api-key": key, "Content-Type": "application/json" },
      body: JSON.stringify({ text: r.text, model_id: model, voice_settings: { stability: 0.6, similarity_boost: 0.8 } }),
    });
    if (res.ok) {
      const tmp = path.join(OUT, r.file + ".part"); // never leave a half-written recording under the real name
      fs.writeFileSync(tmp, Buffer.from(await res.arrayBuffer())); fs.renameSync(tmp, path.join(OUT, r.file)); return;
    }
    const why = (await res.text()).slice(0, 300);
    if ((res.status === 429 || res.status >= 500) && n < 4) { await new Promise(k => setTimeout(k, 2000 * 2 ** n)); continue; }
    throw new Error(`${res.status} on "${r.text}": ${why}`);
  }
}
(async () => {
  if (dry) return;
  const file = path.join(os.homedir(), ".elevenlabs_key");
  const key = (fs.existsSync(file) ? fs.readFileSync(file, "utf8") : process.env.ELEVENLABS_API_KEY || "").trim();
  if (!key) throw new Error("No API key: save it in " + file);
  if (!voice) throw new Error("Missing --voice <voice_id>");
  fs.mkdirSync(OUT, { recursive: true });
  let done = 0;
  for (const r of todo) { await speak(r, key); if (++done % 25 === 0 || done === todo.length) console.log(`${done}/${todo.length}`); }
})().catch(e => { console.error("Stopped:", e.message); process.exitCode = 1; });
