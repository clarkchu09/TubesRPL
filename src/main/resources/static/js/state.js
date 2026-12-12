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
