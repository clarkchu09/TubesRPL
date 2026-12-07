// =====================================================================
// HALAMAN LOGIN (login.html)
// Pemilik: Bryan
// URL: /login/mahasiswa, /login/dosen, dan / (admin)
// Login memanggil POST /api/login; sesi disimpan backend lewat cookie.
// =====================================================================
import { initPage, applyLanguage, navigate, HOME } from "../common.js";
import { api } from "../api.js";

function roleFromPath(pathname) {
  if (pathname === "/login/mahasiswa") return "student";
  if (pathname === "/login/dosen") return "lecturer";
  return "admin";
}

// "student" | "lecturer" | "admin" -> nilai yang dikirim ke backend (AuthController menerjemahkannya)
const role = roleFromPath(window.location.pathname);

// tandai peran yang sedang dipilih
document.querySelectorAll(".role-option").forEach((button) => {
  const active = button.dataset.role === role;
  button.classList.toggle("role-option--active", active);
  button.setAttribute("aria-pressed", String(active));
});

const form = document.getElementById("login-form");
const message = form.querySelector(".form-message");
const submitButton = form.querySelector(".submit-button");

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (!form.checkValidity()) {
    form.reportValidity();
    return;
  }
  message.textContent = "";
  submitButton.disabled = true;
  try {
    const data = new FormData(form);
    // noAuthRedirect: 401 di sini artinya "email/password salah", bukan "sesi habis"
    const info = await api.post(
      "/api/login",
      { email: data.get("email"), password: data.get("password"), peran: role },
      { noAuthRedirect: true },
    );
    navigate(HOME[info.peran] ?? "/");
  } catch (err) {
    message.style.color = "#b3261e";
    message.textContent = err.message;
    applyLanguage(message);
    submitButton.disabled = false;
  }
});

initPage();

// sudah login? langsung ke dashboard perannya
api
  .get("/api/me", { noAuthRedirect: true })
  .then((me) => {
    if (me?.authenticated) window.location.replace(HOME[me.peran] ?? "/");
  })
  .catch(() => {});
