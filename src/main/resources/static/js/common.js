import { state, setLanguage } from "./state.js";
import { translateVisibleDocument } from "./i18n.js";
import { api, setUnauthorizedHandler } from "./api.js";

export const pad2 = (n) => String(n).padStart(2, "0");
export const isEn = () => state.language === "en";

// bahasa 
function updateLanguageToggles() {
  const en = isEn();
  document.querySelectorAll('[data-action="toggle-lang"]').forEach((button) => {
    button.setAttribute("aria-label", en ? "Ganti ke Bahasa Indonesia" : "Switch to English");
    button.title = en ? "Bahasa Indonesia" : "English";
    button.querySelector("span").textContent = en ? "ID" : "EN";
  });
}

export function applyLanguage(root = document.body) {
  translateVisibleDocument(state.language, root);
  updateLanguageToggles();
}


export function cloneTpl(id) {
  return document.getElementById(id).content.firstElementChild.cloneNode(true);
}


export function fill(root, data) {
  const targets = (selector) => [...(root.matches(selector) ? [root] : []), ...root.querySelectorAll(selector)];
  for (const [key, value] of Object.entries(data)) {
    targets(`[data-f="${key}"]`).forEach((el) => (el.textContent = value));
    targets(`[data-append="${key}"]`).forEach((el) => el.append(String(value)));
  }
  return root;
}

// Ganti teks yang berada di depan elemen anak 
export function setLeadingText(el, text) {
  const node = document.createTextNode(text);
  if (el.firstChild?.nodeType === 3) el.firstChild.replaceWith(node);
  else el.prepend(node);
}

export function keepFocus(render) {
  const key = document.activeElement?.dataset?.key;
  render();
  if (key) document.querySelector(`[data-key="${CSS.escape(key)}"]`)?.focus();
}

export function navigate(url) {
  window.location.href = url;
}

// format data dari backend 
const HARI = {
  id: ["Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"],
  en: ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"],
};
const BULAN = {
  id: ["Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"],
  en: ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"],
};


export function formatTanggal(iso) {
  const [y, m, d] = iso.split("-").map(Number);
  const lang = isEn() ? "en" : "id";
  return `${HARI[lang][new Date(y, m - 1, d).getDay()]}, ${d} ${BULAN[lang][m - 1]} ${y}`;
}


export function formatWaktu(mulai, selesai, durasi) {
  const jam = (t) => t.slice(0, 5).replace(":", ".");
  return `${jam(mulai)} - ${jam(selesai)} WIB (${durasi} ${isEn() ? "Minutes" : "Menit"})`;
}


export const initials = (name) =>
  String(name ?? "").split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join("");

// tanggal (format ISO "YYYY-MM-DD")
export function isoLokal(d) {
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
}
function dariIso(iso) {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(y, m - 1, d);
}
export function tambahHari(iso, n) {
  const d = dariIso(iso);
  d.setDate(d.getDate() + n);
  return isoLokal(d);
}
// Tanggal Senin pada minggu yang memuat iso
export function seninMinggu(iso = isoLokal(new Date())) {
  const dow = dariIso(iso).getDay(); // 0 = Minggu
  return tambahHari(iso, dow === 6 ? 2 : dow === 0 ? 1 : 1 - dow);
}
// "2026-12-14" -> "Senin" / "Monday"
export const namaHari = (iso) => HARI[isEn() ? "en" : "id"][dariIso(iso).getDay()];
// "2026-12-14" -> "14 Des" / "14 Dec"
export const tanggalPendek = (iso) => {
  const d = dariIso(iso);
  return `${d.getDate()} ${BULAN[isEn() ? "en" : "id"][d.getMonth()]}`;
};

// Tampilkan / hapus pesan 
export function setMessage(el, text) {
  el.textContent = text ?? "";
  el.style.color = "#b3261e";
  if (text) applyLanguage(el);
}

// Pesan kosong di dalam daftar
export function emptyNote(text) {
  const p = document.createElement("p");
  p.className = "empty-note";
  p.textContent = text;
  return p;
}

// Tampilkan pesan gagal-muat di dalam elemen 
export function showError(el, err) {
  const p = document.createElement("p");
  p.className = "form-message";
  p.style.color = "#b3261e";
  p.textContent = err?.message ?? String(err);
  el.replaceChildren(p);
  applyLanguage(el);
}

// login / sesi 
export const HOME = { mahasiswa: "/dashboard/mahasiswa", dosen: "/dashboard/dosen", admin: "/admin/data" };
export const LOGIN = { mahasiswa: "/login/mahasiswa", dosen: "/login/dosen", admin: "/" };

let currentRole = null;

export async function requireRole(role) {
  currentRole = role;
  document.documentElement.style.visibility = "hidden"; 
  window.addEventListener("pageshow", (event) => {
    if (event.persisted) window.location.reload();
  });

  let me = null;
  try {
    me = await api.get("/api/me", { noAuthRedirect: true });
  } catch {
    me = null;
  }
  if (!me?.authenticated) {
    window.location.replace(LOGIN[role]);
    return new Promise(() => {}); // hentikan script halaman ini; browser sedang berpindah
  }
  if (me.peran !== role) {
    window.location.replace(HOME[me.peran] ?? "/");
    return new Promise(() => {});
  }

  // sesi habis di tengah pemakaian (API membalas 401) -> kembali ke login
  setUnauthorizedHandler(() => window.location.replace(LOGIN[role]));
  document.documentElement.style.visibility = "";
  return me;
}

export async function logout() {
  try {
    await api.post("/api/logout", undefined, { noAuthRedirect: true });
  } catch {
    
  }
  window.location.replace(LOGIN[currentRole] ?? "/");
}

// inisialisasi 
export function initPage() {
  document.addEventListener("click", (event) => {
    const nav = event.target.closest("[data-nav]");
    if (nav) {
      navigate(nav.dataset.nav);
      return;
    }
    if (event.target.closest('[data-action="logout"]')) {
      logout();
      return;
    }
    if (event.target.closest('[data-action="toggle-lang"]')) {
      setLanguage(state.language === "id" ? "en" : "id");
      applyLanguage();
      document.dispatchEvent(new Event("apjtpb:languagechange")); // untuk bagian halaman yang teksnya dibuat JS
    }
  });

  // dropdown navigasi dosen
  document.addEventListener("change", (event) => {
    if (event.target.dataset?.change === "nav-select") navigate(event.target.value);
  });

  applyLanguage();
}
