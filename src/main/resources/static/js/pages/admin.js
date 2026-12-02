// =====================================================================
// HALAMAN ADMIN: Pengelolaan Data (mahasiswa, dosen) + Pengelolaan Jadwal
// Pemilik: Alfon
// Route: /admin/data  dan  /admin/jadwal
// =====================================================================
import { ctx, esc, isEn, languageToggle, navButton, logoutButton } from "./shared.js";

function adminHeader(active) {
  const prefix = `/assets/features/admin_${active}`;
  return `
  <header class="dashboard-header admin-header">
    <div class="brand"><img alt="" src="${prefix}/7f1dc.svg"><span>APJTPB</span></div>
    <nav aria-label="Navigasi admin">
      ${languageToggle(`${prefix}/e1c1f.svg`)}
      ${navButton(active === "data", "Pengelolaan<br>Data", "/admin/data")}
      ${navButton(active === "schedule", "Pengelolaan<br>Jadwal", "/admin/jadwal")}
      ${logoutButton()}
    </nav>
  </header>`;
}

function uploadPanel(key, label, assetSet) {
  const L = ctx.local;
  L.uploads ??= {};
  const u = L.uploads[key] ?? {};
  const en = isEn();
  return `
  <section class="upload-section">
    <h2>${label}</h2>
    <label class="upload-dropzone">
      <input accept=".xlsx,.xls,.csv" data-change="upload-file" data-key="upload-${key}" data-panel="${key}" type="file">
      <img alt="" src="/assets/features/${assetSet}/91823.svg">
      <strong>${u.result ? esc(u.result.fileName) : "Masukan file"}</strong>
      ${u.result ? `<span>${u.result.rows} ${en ? "rows" : "baris"} • ${u.result.columns.length} ${en ? "columns detected" : "kolom terdeteksi"}</span>` : ""}
      ${u.error ? `<span>${esc(u.error)}</span>` : ""}
    </label>
    <button ${u.result ? "" : "disabled"} data-action="upload-save" data-panel="${key}" type="button">${u.saved ? "Tersimpan" : "Simpan"}</button>
  </section>`;
}

export function adminDataPage() {
  return `
  <main class="dashboard-page admin-page">
    ${adminHeader("data")}
    <section class="admin-content">
      <h1>Pengelolaan Data</h1>
      ${uploadPanel("mahasiswa", "Data Mahasiswa", "admin_data")}
      ${uploadPanel("dosen", "Data Dosen", "admin_data")}
    </section>
  </main>`;
}

export function adminSchedulePage() {
  return `
  <main class="dashboard-page admin-page">
    ${adminHeader("schedule")}
    <section class="admin-content">
      <h1>Pengelolaan Jadwal</h1>
      ${uploadPanel("jadwal", "Data Jadwal Mata Kuliah", "admin_schedule")}
    </section>
  </main>`;
}

// Daftar route milik file ini (didaftarkan di js/routes.js)
export const routes = {
  "/admin/data": adminDataPage,
  "/admin/jadwal": adminSchedulePage,
};