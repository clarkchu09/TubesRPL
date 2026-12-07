// =====================================================================
// HALAMAN: Dashboard Mahasiswa (dashboard-mahasiswa.html)
// Pemilik: Jamie
// URL: /dashboard/mahasiswa
// Data dari backend: GET /api/mahasiswa/dashboard
// Markup kartu jadwal ada di <template> pada HTML; file ini hanya mengisi datanya.
// =====================================================================
import { initPage, applyLanguage, cloneTpl, fill, pad2, requireRole, initials, formatTanggal, formatWaktu, showError } from "../common.js";
import { api } from "../api.js";

await requireRole("mahasiswa");

const list = document.getElementById("schedule-list");
let data = null;

function render() {
  document.getElementById("profile-avatar").textContent = initials(data.nama);
  document.getElementById("profile-name").textContent = data.nama ?? "";
  document.getElementById("profile-npm").textContent = data.npm ?? "";

  list.replaceChildren();
  const jadwal = data.jadwal ?? [];
  if (jadwal.length === 0) {
    const empty = document.createElement("p");
    empty.textContent = "Belum ada jadwal presentasi.";
    list.append(empty);
  }
  for (const s of jadwal) {
    const card = fill(cloneTpl("tpl-schedule-card"), {
      group: `Kelompok ${pad2(s.kelompok)}`,
      course: `${s.kodeMk} • ${s.namaMk}`,
      title: s.judul,
      date: formatTanggal(s.tanggal),
      time: formatWaktu(s.jamMulai, s.jamSelesai, s.durasiMenit),
      room: s.ruangan,
      lecturer: s.namaDosen,
    });
    card.querySelector("[data-members]").append(...(s.anggota ?? []).map((name) => fill(cloneTpl("tpl-member-chip"), { name })));
    list.append(card);
  }
  applyLanguage();
}

try {
  data = await api.get("/api/mahasiswa/dashboard");
  render();
  // tanggal & durasi dibuat oleh JS, jadi perlu dibuat ulang saat bahasa diganti
  document.addEventListener("apjtpb:languagechange", render);
} catch (err) {
  showError(list, err);
}

initPage();
