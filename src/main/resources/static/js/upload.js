// =====================================================================
// IMPORT EXCEL (dipakai halaman Admin: Pengelolaan Data & Pengelolaan Jadwal)
// Pemilik: Alfon
// Cara pakai: initUploadPanel(document.querySelector(".upload-section"))
// Tiap <section class="upload-section"> punya data-kind="mahasiswa" | "dosen" | "jadwal"
// dan tombol Simpan mengirimnya ke POST /api/admin/import/{kind}.
// =====================================================================
import { applyLanguage, isEn } from "./common.js";
import { api } from "./api.js";

// ---------- Excel (SheetJS dimuat saat dibutuhkan) ----------
let xlsxPromise;
function loadXLSX() {
  xlsxPromise ??= new Promise((resolve, reject) => {
    if (window.XLSX) return resolve(window.XLSX);
    const script = document.createElement("script");
    script.src = "/js/vendor/xlsx.full.min.js";
    script.onload = () => resolve(window.XLSX);
    script.onerror = () => reject(new Error("Gagal memuat pustaka Excel"));
    document.head.appendChild(script);
  });
  return xlsxPromise;
}

async function readExcel(file) {
  const XLSX = await loadXLSX();
  // dateNF: sel bertipe tanggal di Excel dikirim sebagai "2026-12-15" (bukan "12/15/26" gaya Amerika),
  //         dipakai import jadwal ujian.
  // raw: isi file .csv dibaca apa adanya sebagai teks (mis. "05/12/2026" tidak ditebak sebagai 12 Mei).
  const workbook = XLSX.read(await file.arrayBuffer(), { type: "array", dateNF: "yyyy-mm-dd", raw: true });
  const sheet = workbook.Sheets[workbook.SheetNames[0]];
  // raw:false = nilai diambil sebagai teks seperti yang tampil di Excel (jam "13:00", NPM tidak jadi angka ilmiah)
  const rows = XLSX.utils.sheet_to_json(sheet, { defval: "", raw: false });
  return { fileName: file.name, rows: rows.length, columns: rows[0] ? Object.keys(rows[0]) : [], data: rows };
}

export function initUploadPanel(section) {
  const input = section.querySelector('input[type="file"]');
  const nameEl = section.querySelector("[data-file-name]");
  const infoEl = section.querySelector("[data-file-info]");
  const errorEl = section.querySelector("[data-file-error]");
  const saveButton = section.querySelector("[data-save]");
  const defaultName = nameEl.textContent;

  const kind = section.dataset.kind;
  let result = null;
  let error = "";
  let saved = false;
  let saving = false;
  let summary = null; // { baru, diperbarui } dari server (import mahasiswa/dosen)

  function render() {
    const en = isEn();
    nameEl.textContent = result ? result.fileName : defaultName;
    infoEl.hidden = !result;
    infoEl.textContent = result
      ? `${result.rows} ${en ? "rows" : "baris"} • ${result.columns.length} ${en ? "columns detected" : "kolom terdeteksi"}` +
        (saved && summary
          ? ` • ${summary.baru} ${en ? "new" : "baru"}, ${summary.diperbarui} ${en ? "updated" : "diperbarui"}`
          : "")
      : "";
    errorEl.hidden = !error;
    errorEl.textContent = error;
    saveButton.disabled = !result || saved || saving;
    saveButton.textContent = saving ? "Menyimpan..." : saved ? "Tersimpan" : "Simpan";
    applyLanguage();
  }

  input.addEventListener("change", async () => {
    const file = input.files?.[0];
    if (!file) return;
    saved = false;
    summary = null;
    try {
      result = await readExcel(file);
      error = "";
    } catch {
      result = null;
      error = "Gagal membaca file. Pastikan formatnya .xlsx, .xls, atau .csv.";
    }
    render();
  });

  saveButton.addEventListener("click", async () => {
    if (!result || saving || saved) return;
    saving = true;
    error = "";
    render();
    try {
      const res = await api.post(`/api/admin/import/${kind}`, { namaFile: result.fileName, baris: result.data });
      summary = res && res.baru !== undefined ? res : null;
      saved = true;
    } catch (err) {
      error = err.message; // mis. "Baris data ke-3: kolom 'email' kosong"
    }
    saving = false;
    render();
  });

  // teks info dibuat oleh JS, jadi perlu dibuat ulang saat bahasa diganti
  document.addEventListener("apjtpb:languagechange", render);
}
