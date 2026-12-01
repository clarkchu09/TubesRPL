// =====================================================================
// ENTRY POINT (VERSI AKHIR / tahap 6): semua halaman tersambung
// Pemilik: Bryan. Gantikan app.js versi awal setelah semua paket masuk.
// =====================================================================
import { state } from "./data.js";
import { translateVisibleDocument } from "./i18n.js";
import { ctx } from "./pages/shared.js";
import { loginPage } from "./pages/login.js";
import { routes } from "./routes.js";                       // Alfon: gabungan route semua halaman
import { clickActions as bahasaClick } from "./actions/bahasa.js";                                   // Alfon
import { clickActions as mhsClick, changeHandlers as mhsChange } from "./actions/mahasiswa.js";       // Jamie
import { clickActions as dosenClick, changeHandlers as dosenChange } from "./actions/dosen-kelompok.js"; // Roy
import { clickActions as jadwalClick, changeHandlers as jadwalChange, updateScheduleField } from "./actions/dosen-jadwal.js"; // Clark
import { clickActions as adminClick, changeHandlers as adminChange } from "./actions/admin.js";       // Alfon

const actions = { ...bahasaClick, ...mhsClick, ...dosenClick, ...jadwalClick, ...adminClick };
const changeHandlers = { ...mhsChange, ...dosenChange, ...jadwalChange, ...adminChange };

const app = document.getElementById("app");

// ---------- render ----------
function render() {
  const focusKey = document.activeElement?.dataset?.key;
  const pageFn = routes[window.location.pathname];
  const html = pageFn ? pageFn() : loginPage(window.location.pathname);
  app.innerHTML = `<div class="language-root">${html}</div>`;
  translateVisibleDocument(state.language, app);
  if (focusKey) app.querySelector(`[data-key="${CSS.escape(focusKey)}"]`)?.focus();
}

function navigate(url) {
  window.history.pushState({}, "", url);
  ctx.local = {};
  render();
  window.scrollTo({ top: 0, behavior: "instant" });
}

ctx.rerender = render;
ctx.navigate = navigate;
window.addEventListener("popstate", () => {
  ctx.local = {};
  render();
});

// ---------- aksi klik ----------
document.addEventListener("click", (event) => {
  const nav = event.target.closest("[data-nav]");
  if (nav) {
    navigate(nav.dataset.nav);
    return;
  }
  const el = event.target.closest("[data-action]");
  if (el && el.tagName !== "INPUT" && actions[el.dataset.action]) actions[el.dataset.action](el, event);
});

// klik pada input tanggal membuka date picker (seperti versi React)
document.addEventListener("click", (event) => {
  const el = event.target;
  if (el.matches?.('input[data-action="show-picker"]')) actions["show-picker"](el);
});

// ---------- aksi change / input ----------
document.addEventListener("change", (event) => {
  const el = event.target;
  if (el.dataset?.field) return updateScheduleField(el);
  const handler = changeHandlers[el.dataset?.change];
  if (handler) handler(el);
});

document.addEventListener("input", (event) => {
  const el = event.target;
  if (el.dataset?.field && el.tagName === "INPUT") updateScheduleField(el);
});

// ---------- submit login ----------
document.addEventListener("submit", (event) => {
  const form = event.target;
  if (form.dataset.form !== "login") return;
  event.preventDefault();
  if (!form.checkValidity()) {
    form.reportValidity();
    return;
  }
  // TODO: autentikasi ke backend (POST /api/login) setelah PostgreSQL terpasang
  const role = form.dataset.role;
  navigate(role === "student" ? "/dashboard/mahasiswa" : role === "lecturer" ? "/dashboard/dosen" : "/admin/data");
});

render();
