import { state } from "../data.js";

export const ctx = {
  local: {},
  data: {}, // hasil fetch dari backend untuk halaman yang sedang tampil
  reload() {},
  rerender() {},
  navigate() {},
  refreshPartial() {},
};

export const esc = (value) =>
  String(value).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);

export const pad2 = (n) => String(n).padStart(2, "0");
export const option = (value, label, selected) =>
  `<option value="${esc(value)}"${selected ? " selected" : ""}>${esc(label)}</option>`;

export const isEn = () => state.language === "en";

export const initials = (name) =>
  String(name ?? "").split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join("");

const HARI = { id: ["Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"], en: ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"] };
const BULAN = { id: ["Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"], en: ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"] };

// "2026-12-17" -> "Kamis, 17 Des 2026" (atau "Thursday, 17 Dec 2026")
export function formatTanggal(iso) {
  const [y, m, d] = iso.split("-").map(Number);
  const lang = isEn() ? "en" : "id";
  return `${HARI[lang][new Date(y, m - 1, d).getDay()]}, ${d} ${BULAN[lang][m - 1]} ${y}`;
}

// ("13:30", "14:30", 60) -> "13.30 - 14.30 WIB (60 Menit)"
export function formatWaktu(mulai, selesai, durasi) {
  const jam = (t) => t.slice(0, 5).replace(":", ".");
  return `${jam(mulai)} - ${jam(selesai)} WIB (${durasi} ${isEn() ? "Minutes" : "Menit"})`;
}

// Tanggal Senin dari minggu yang memuat tanggal d (format "YYYY-MM-DD")
export function seninMinggu(d = new Date()) {
  const x = new Date(d);
  x.setDate(x.getDate() - ((x.getDay() + 6) % 7));
  return `${x.getFullYear()}-${pad2(x.getMonth() + 1)}-${pad2(x.getDate())}`;
}

export const logoutButton = () =>
  `<button class="nav-link nav-link--logout" data-action="logout" type="button">Keluar</button>`;

export function languageToggle(src, className = "") {
  const en = isEn();
  return `<button aria-label="${en ? "Ganti ke Bahasa Indonesia" : "Switch to English"}"
    class="language-toggle ${className}" data-action="toggle-lang"
    title="${en ? "Bahasa Indonesia" : "English"}" type="button">
    <img alt="" class="language-icon" src="${src}"><span>${en ? "ID" : "EN"}</span></button>`;
}

export function navButton(active, label, path, extra = "") {
  return `<button ${active ? 'aria-current="page"' : ""} class="nav-link${active ? " nav-link--active" : ""}"
    data-nav="${path}" type="button">${label}</button>`;
}

export function lecturerHeader(active, assetSet = "lecturer_dashboard") {
  const items = [
    ["dashboard", "Dashboard Dosen", "/dashboard/dosen"],
    ["groups", "Kelola Kelompok", "/dosen/kelola-kelompok"],
    ["matrix", "Matriks Ketersediaan Waktu", "/dosen/matriks"],
    ["schedule", "Penjadwalan Presentasi", "/dosen/penjadwalan"],
  ];
  const prefix = `/assets/features/${assetSet}`;
  const current = items.find(([id]) => id === active)?.[2];
  return `
  <header class="dashboard-header lecturer-header">
    <button class="brand brand-button" data-nav="/dashboard/dosen" type="button">
      <img alt="" src="${prefix}/7f1dc.svg"><span>APJTPB</span>
    </button>
    <nav aria-label="Navigasi dosen">
      ${languageToggle(`${prefix}/e1c1f.svg`)}
      <select aria-label="Navigasi dosen mobile" class="mobile-lecturer-nav" data-change="nav-select">
        ${items.map(([, label, path]) => option(path, label, path === current)).join("")}
      </select>
      ${items.map(([id, label, path]) => navButton(active === id, label, path)).join("")}
      ${logoutButton()}
    </nav>
  </header>`;
}