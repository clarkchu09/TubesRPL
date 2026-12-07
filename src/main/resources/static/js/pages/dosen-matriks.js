import { initPage, applyLanguage, cloneTpl, fill, pad2, requireRole, setMessage, emptyNote, isoLokal, seninMinggu, tambahHari, namaHari, tanggalPendek } from "../common.js";
import { api } from "../api.js";

await requireRole("dosen");

const labels = {
  free: "",
  student: "Kuliah Mhs Bentrok",
  exam: "Jadwal Ujian Bentrok",
  teach: "Mengajar Dosen",
  guard: "Dosen Mengawas",
};

const matrix = document.getElementById("matrix");
const groupSelect = document.getElementById("matrix-group");
const message = document.getElementById("page-message");
const weekLabel = document.getElementById("week-label");
const prevButton = document.getElementById("week-prev");
const nextButton = document.getElementById("week-next");

const params = new URLSearchParams(window.location.search);
let senin = seninMinggu(/^\d{4}-\d{2}-\d{2}$/.test(params.get("senin") ?? "") ? params.get("senin") : undefined);
let data = null; // jawaban terakhir dari backend

function renderMatrix() {
  matrix.querySelectorAll(".matrix-day, .matrix-row").forEach((el) => el.remove());
  const today = isoLokal(new Date());
  weekLabel.textContent = `${tanggalPendek(senin)} – ${tanggalPendek(tambahHari(senin, 4))} ${senin.slice(0, 4)}`;
  if (!data) return;

  //header hari
  for (const iso of data.hari) {
    const header = fill(cloneTpl("tpl-matrix-day"), { day: namaHari(iso), date: tanggalPendek(iso) });
    header.classList.toggle("matrix-day--focus", iso === today);
    matrix.append(header);
  }
  //baris jam dan sel ketersediaan
  data.jam.forEach((time, row) => {
    const rowEl = fill(cloneTpl("tpl-matrix-row"), { time });
    for (const type of data.slot[row]) {
      const kind = type in labels ? type : "free";
      const cell = cloneTpl("tpl-matrix-cell");
      cell.classList.add(`matrix-cell--${kind}`);
      cell.textContent = labels[kind];
      rowEl.append(cell);
    }
    matrix.append(rowEl);
  });
  applyLanguage(matrix);
}

async function loadMatrix() {
  setMessage(message, "");
  weekLabel.textContent = "";
  if (!groupSelect.value) return;
  prevButton.disabled = nextButton.disabled = true;
  try {
    data = await api.get(`/api/dosen/matriks?kelompokId=${groupSelect.value}&senin=${senin}`);
  } catch (err) {
    data = null;
    setMessage(message, err.message);
  }
  prevButton.disabled = nextButton.disabled = false;
  renderMatrix();
  //simpan pilihan di url supaya tetap sama setelah halaman dimuat ulang
  window.history.replaceState(null, "", `?kelompok=${groupSelect.value}&senin=${senin}`);
}

groupSelect.addEventListener("change", loadMatrix);
prevButton.addEventListener("click", () => {
  senin = tambahHari(senin, -7);
  loadMatrix();
});
nextButton.addEventListener("click", () => {
  senin = tambahHari(senin, 7);
  loadMatrix();
});
//nama hari dan tanggal dibuat oleh JS, jadi digambar ulang saat bahasa diganti
document.addEventListener("apjtpb:languagechange", renderMatrix);

try {
  const opsi = await api.get("/api/dosen/kelompok-opsi");
  if (opsi.length === 0) {
    groupSelect.disabled = prevButton.disabled = nextButton.disabled = true;
    matrix.after(emptyNote("Belum ada kelompok yang berisi mahasiswa."));
  } else {
    const banyakTugas = new Set(opsi.map((o) => o.judul)).size > 1;
    groupSelect.replaceChildren(
      ...opsi.map((o) => {
        const nama = `Kelompok ${pad2(o.nomor)} (${o.anggota.join(", ")})`;
        return new Option(banyakTugas ? `${nama} — ${o.judul}` : nama, o.id);
      }),
    );
    const wanted = params.get("kelompok");
    if (opsi.some((o) => String(o.id) === wanted)) groupSelect.value = wanted;
    await loadMatrix();
  }
} catch (err) {
  setMessage(message, err.message);
}

initPage();
