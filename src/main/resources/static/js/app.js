import { state } from "./data.js";
import { translateVisibleDocument } from "./i18n.js";
import { api, setUnauthorizedHandler } from "./api.js";
import { loaders } from "./loaders.js";
import { ctx, esc } from "./pages/shared.js";
import { loginPage } from "./pages/login.js";
import { routes } from "./routes.js";
import { clickActions as bahasaClick } from "./actions/bahasa.js";
import { clickActions as mhsClick, changeHandlers as mhsChange } from "./actions/mahasiswa.js";
import { clickActions as dosenClick, changeHandlers as dosenChange } from "./actions/dosen-kelompok.js";
import { clickActions as jadwalClick, changeHandlers as jadwalChange, updateScheduleField } from "./actions/dosen-jadwal.js";
import { clickActions as adminClick, changeHandlers as adminChange } from "./actions/admin.js";

const actions = { ...bahasaClick, ...mhsClick, ...dosenClick, ...jadwalClick, ...adminClick };
const changeHandlers = { ...mhsChange, ...dosenChange, ...jadwalChange, ...adminChange };

const app = document.getElementById("app");

// ---------- peran & halaman ----------
// Nilai peran mengikuti backend: "mahasiswa" | "dosen" | "admin"
const HOME = { mahasiswa: "/dashboard/mahasiswa", dosen: "/dashboard/dosen", admin: "/admin/data" };
const LOGIN = { mahasiswa: "/login/mahasiswa", dosen: "/login/dosen", admin: "/" };

/** Peran yang wajib untuk membuka path ini; null = halaman publik. */
function perluPeran(path) {
  if (path === "/dashboard/mahasiswa" || path === "/jadwal/mahasiswa" || path.startsWith("/tugas-besar/")) return "mahasiswa";
  if (path === "/dashboard/dosen" || path.startsWith("/dosen/")) return "dosen";
  if (path.startsWith("/admin/")) return "admin";
  return null;
}

const halamanLogin = (path) => path === "/" || path.startsWith("/login/");

// ---------- render (sinkron: menggambar ctx.data yang sudah dimuat) ----------
function render() {
  const focusKey = document.activeElement?.dataset?.key;
  const pageFn = routes[window.location.pathname];
  const html = pageFn ? pageFn() : loginPage(window.location.pathname);
  app.innerHTML = `<div class="language-root">${html}</div>`;
  translateVisibleDocument(state.language, app);
  if (focusKey) app.querySelector(`[data-key="${CSS.escape(focusKey)}"]`)?.focus();
}

function renderError(err) {
  app.innerHTML = `<div class="language-root">
    <main class="login-page"><section class="login-card">
      <p class="form-message" style="color:#b3261e">${esc(err.message)}</p>
      <button class="submit-button" data-action="retry-load" type="button"><span>Coba lagi</span></button>
    </section></main></div>`;
}

// ---------- muat halaman: penjaga akses -> loader data -> render ----------
let loadToken = 0;

function alihkan(url) {
  window.history.replaceState({}, "", url);
  ctx.local = {};
  return load();
}

async function load() {
  const token = ++loadToken; // abaikan hasil load lama bila pengguna sudah pindah halaman
  const path = window.location.pathname;
  const butuh = perluPeran(path);
  const peran = ctx.user?.peran;

  if (butuh) {
    if (!peran) return alihkan(LOGIN[butuh]);                    // belum login
    if (peran !== butuh) return alihkan(HOME[peran] ?? "/");     // salah peran
  } else if (peran && halamanLogin(path)) {
    return alihkan(HOME[peran] ?? "/");                          // sudah login
  }

  let data = {};
  const loader = loaders[path];
  if (loader) {
    try {
      data = (await loader()) ?? {};
    } catch (err) {
      if (token !== loadToken || err.status === 401) return;     // 401 sudah ditangani handler
      return renderError(err);
    }
  }
  if (token !== loadToken) return;
  ctx.data = data;
  render();
}

function navigate(url) {
  window.history.pushState({}, "", url);
  ctx.local = {};
  load();
  window.scrollTo({ top: 0, behavior: "instant" });
}

ctx.rerender = render;   // gambar ulang dari ctx.data / ctx.local (tanpa fetch)
ctx.reload = load;       // ambil data ulang dari backend (ctx.local tetap)
ctx.navigate = navigate;

window.addEventListener("popstate", () => {
  ctx.local = {};
  load();
});

// 401 di mana pun -> sesi habis, kembali ke halaman login perannya
setUnauthorizedHandler(() => {
  const login = LOGIN[ctx.user?.peran] ?? "/login/mahasiswa";
  ctx.user = null;
  navigate(login);
});

// ---------- aksi klik ----------
actions["logout"] = async () => {
  const login = LOGIN[ctx.user?.peran] ?? "/";
  try {
    await api.post("/api/logout");
  } catch {
    /* tetap keluar di sisi browser */
  }
  ctx.user = null;
  navigate(login);
};
actions["retry-load"] = () => load();

document.addEventListener("click", (event) => {
  const nav = event.target.closest("[data-nav]");
  if (nav) {
    navigate(nav.dataset.nav);
    return;
  }
  const el = event.target.closest("[data-action]");
  if (el && el.tagName !== "INPUT" && actions[el.dataset.action]) actions[el.dataset.action](el, event);
});

// klik pada input tanggal membuka date picker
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
document.addEventListener("submit", async (event) => {
  const form = event.target;
  if (form.dataset.form !== "login") return;
  event.preventDefault();
  if (!form.checkValidity()) {
    form.reportValidity();
    return;
  }
  const pesan = form.querySelector(".form-message");
  const tombol = form.querySelector(".submit-button");
  pesan.textContent = "";
  tombol.disabled = true;
  try {
    const data = new FormData(form);
    const info = await api.post(
      "/api/login",
      { email: data.get("email"), password: data.get("password"), peran: form.dataset.role },
      { noAuthRedirect: true },
    );
    ctx.user = info;
    navigate(HOME[info.peran] ?? "/");
  } catch (err) {
    pesan.style.color = "#b3261e";
    pesan.textContent = err.message;
    tombol.disabled = false;
  }
});

// ---------- start: cek sesi dulu, baru gambar halaman ----------
(async function start() {
  try {
    const me = await api.get("/api/me");
    ctx.user = me?.authenticated ? me : null;
  } catch {
    ctx.user = null;
  }
  load();
})();