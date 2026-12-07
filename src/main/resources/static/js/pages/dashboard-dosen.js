// =====================================================================
// HALAMAN: Dashboard Dosen (dashboard-dosen.html)
// Pemilik: Roy
// URL: /dashboard/dosen
// Data dari backend: GET /api/dosen/dashboard?page=N (paginasi dilakukan backend)
// Markup baris tabel & tombol halaman ada di <template> pada HTML.
// =====================================================================
import { initPage, applyLanguage, cloneTpl, fill, pad2, requireRole, initials, formatTanggal, formatWaktu, showError } from "../common.js";
import { api } from "../api.js";

await requireRole("dosen");

let data = null;
let page = 1;

const tableFill = document.querySelector(".lecturer-table-fill");
const pagination = document.getElementById("pagination");

function render() {
  document.getElementById("profile-avatar").textContent = initials(data.nama);
  document.getElementById("profile-name").textContent = data.nama ?? "";
  document.getElementById("profile-prodi").textContent =
    `Program Studi ${data.programStudi ?? ""}${data.tahunKurikulum ? ` (${data.tahunKurikulum})` : ""}`;

  const rows = (data.jadwal ?? []).map((r) => ({
    course: r.judul,
    room: r.ruangan,
    group: `Kelompok ${pad2(r.kelompok)}`,
    date: formatTanggal(r.tanggal),
    time: formatWaktu(r.jamMulai, r.jamSelesai, r.durasiMenit),
  }));
  const totalPages = data.totalPages ?? 1;
  const total = data.total ?? 0;
  const pageSize = data.pageSize ?? 3;
  page = data.page ?? 1;
  const first = total === 0 ? 0 : (page - 1) * pageSize + 1;
  const last = Math.min(page * pageSize, total);

  // baris tabel (course, room, group, date, time)
  document.querySelectorAll(".lecturer-row").forEach((row) => row.remove());
  tableFill.before(...rows.map((row) => fill(cloneTpl("tpl-lecturer-row"), row)));

  // ringkasan "Menampilkan 1 - 3 dari 3 Data"
  document.getElementById("page-range").textContent = `${first} - ${last}`;
  document.getElementById("page-total").textContent = total;

  // tombol halaman
  const buttons = [];
  if (totalPages > 1) {
    const prev = cloneTpl("tpl-page-prev");
    prev.disabled = page === 1;
    buttons.push(prev);
  }
  for (let p = 1; p <= totalPages; p++) {
    const button = cloneTpl("tpl-page-number");
    button.textContent = p;
    button.dataset.page = p;
    if (p === page) {
      button.classList.add("pagination-active");
      button.setAttribute("aria-current", "page");
    }
    buttons.push(button);
  }
  if (totalPages > 1) {
    const next = cloneTpl("tpl-page-next");
    next.disabled = page === totalPages;
    buttons.push(next);
  }
  pagination.replaceChildren(...buttons);
  applyLanguage();
}

async function load(p) {
  try {
    data = await api.get(`/api/dosen/dashboard?page=${p}`);
    render();
  } catch (err) {
    showError(document.querySelector(".lecturer-content"), err);
  }
}

pagination.addEventListener("click", (event) => {
  const button = event.target.closest("[data-action]");
  if (!button) return;
  if (button.dataset.action === "page-prev") load(Math.max(1, page - 1));
  if (button.dataset.action === "page-next") load(page + 1);
  if (button.dataset.action === "page-go") load(Number(button.dataset.page));
});

// tanggal & durasi dibuat oleh JS, jadi perlu dibuat ulang saat bahasa diganti
document.addEventListener("apjtpb:languagechange", () => data && render());

await load(1);
initPage();
