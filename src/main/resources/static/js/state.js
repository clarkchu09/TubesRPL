// =====================================================================
// STATE BERSAMA ANTAR HALAMAN
// Setiap halaman adalah file HTML sendiri (pindah halaman = muat ulang), jadi hanya
// pilihan bahasa yang disimpan di browser (localStorage "app-language").
// Semua data lain (jadwal, kelompok, dst) berasal dari backend lewat js/api.js.
// =====================================================================
function readLanguage() {
  try {
    return localStorage.getItem("app-language") === "en" ? "en" : "id";
  } catch {
    return "id";
  }
}

export const state = {
  language: readLanguage(),
};

export function setLanguage(language) {
  state.language = language;
  try {
    localStorage.setItem("app-language", language);
  } catch {
    /* abaikan */
  }
}
