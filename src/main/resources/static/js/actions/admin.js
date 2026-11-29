// =====================================================================
// AKSI: Import Excel (halaman Admin)
// Pemilik: Alfon
// Digabung ke objek `actions` dan `changeHandlers` di app.js
// =====================================================================
import { ctx } from "../pages/shared.js";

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
  const workbook = XLSX.read(await file.arrayBuffer(), { type: "array" });
  const sheet = workbook.Sheets[workbook.SheetNames[0]];
  const rows = XLSX.utils.sheet_to_json(sheet, { defval: "" });
  return { fileName: file.name, rows: rows.length, columns: rows[0] ? Object.keys(rows[0]) : [] };
}

export const clickActions = {
  "upload-save"(el) {
    const u = ctx.local.uploads?.[el.dataset.panel];
    if (u?.result) {
      u.saved = true; // TODO: kirim ke backend (POST /api/import/...) setelah PostgreSQL terpasang
      ctx.rerender();
    }
  },
};

export const changeHandlers = {
  async "upload-file"(el) {
    const file = el.files?.[0];
    if (!file) return;
    const L = ctx.local;
    L.uploads ??= {};
    try {
      L.uploads[el.dataset.panel] = { result: await readExcel(file), saved: false };
    } catch (err) {
      L.uploads[el.dataset.panel] = { error: "Gagal membaca file. Pastikan formatnya .xlsx, .xls, atau .csv." };
    }
    ctx.rerender();
  },
};
