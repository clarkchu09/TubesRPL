// Backend: GET /api/dosen/tugas-besar   (pilihan "Mata Kuliah Tugas Besar", sama dengan halaman Kelola Kelompok)
//          GET /api/dosen/kelompok-opsi (semua kelompok + anggotanya; kelompok kosong tidak bisa dipilih)
//          GET /api/dosen/jadwal/cek    (REQ-DSN-05: daftar jadwal yang bentrok dengan slot terpilih)
//          GET /api/dosen/ruangan, POST /api/dosen/jadwal (backend juga menolak slot yang bentrok)
import { initPage, applyLanguage, isEn, setLeadingText, navigate, requireRole, setMessage, pad2, isoLokal, seninMinggu } from "../common.js";
import { api } from "../api.js";

await requireRole("dosen");

const fields = Object.fromEntries([...document.querySelectorAll("[data-field]")].map((el) => [el.dataset.field, el]));
const summary = document.getElementById("schedule-summary");
const message = document.getElementById("page-message");
const createButton = document.getElementById("create-schedule");
const $ = (id) => document.getElementById(id);

const conflictBox = document.getElementById("schedule-conflict");
const conflictList = document.getElementById("schedule-conflict-list");

let tugas = []; // semua tugas besar dosen pada periode aktif: [{ id, judul, kode, nama }]
let opsi = []; // semua kelompok dosen: [{ id, nomor, tugasBesarId, judul, namaMk, anggota: [nama] }]
let bentrok = []; // hasil cek bentrok terakhir untuk slot yang sedang dipilih
let cekKe = 0; // nomor pengecekan terakhir (jawaban lama yang datang terlambat diabaikan)
let cekTimer;

const adaAnggota = (o) => o.anggota.length > 0;
// hanya kelompok yang sudah berisi mahasiswa yang boleh dijadwalkan
const selectedGroup = () => opsi.find((o) => String(o.id) === fields.group.value && adaAnggota(o));

// Tombol "Buat Jadwal" hanya aktif bila ada kelompok siap dan slotnya tidak bentrok (REQ-DSN-05)
function updateButton() {
  createButton.disabled = !selectedGroup() || bentrok.length > 0;
}

function renderConflicts() {
  conflictList.replaceChildren(
    ...bentrok.map((teks) => {
      const li = document.createElement("li");
      li.textContent = teks;
      return li;
    }),
  );
  conflictBox.hidden = bentrok.length === 0;
  applyLanguage(conflictBox);
}

// REQ-DSN-05: tanya backend apakah slot (tanggal + jam) bentrok dengan jadwal anggota atau dosen
async function cekBentrok() {
  const ke = ++cekKe;
  const g = selectedGroup();
  const { date, start, end } = { date: fields.date.value, start: fields.start.value, end: fields.end.value };
  let hasil = [];
  if (g && date && start && end && end > start) {
    try {
      const q = new URLSearchParams({ kelompokId: g.id, tanggal: date, jamMulai: start, jamSelesai: end });
      hasil = (await api.get(`/api/dosen/jadwal/cek?${q}`)).bentrok;
    } catch {
      hasil = []; // gagal cek: backend tetap memeriksa lagi saat tombol ditekan
    }
  }
  if (ke !== cekKe) return; // sudah ada pengecekan yang lebih baru
  bentrok = hasil;
  renderConflicts();
  updateButton();
}

function jadwalkanCek() {
  clearTimeout(cekTimer);
  cekTimer = setTimeout(cekBentrok, 250);
}

// Isi dropdown kelompok sesuai tugas besar terpilih (dicocokkan lewat id, bukan judul).
// Kelompok kosong tetap ditampilkan tapi tidak bisa dipilih, supaya dosen tahu tugas besarnya sudah terbaca.
function fillGroups() {
  setMessage(message, "");
  const list = opsi.filter((o) => String(o.tugasBesarId) === fields.course.value);
  const siap = list.filter(adaAnggota);
  const kosong = isEn() ? "(no members yet)" : "(belum ada anggota)";

  if (list.length === 0) {
    fields.group.replaceChildren(new Option(isEn() ? "No groups yet" : "Belum ada kelompok", ""));
    setMessage(message, "Tugas besar ini belum memiliki kelompok. Buat slot kelompok di halaman Kelola Kelompok.");
  } else {
    fields.group.replaceChildren(
      ...list.map((o) => {
        const option = new Option(`${o.nomor} - ${adaAnggota(o) ? o.anggota.join(", ") : kosong}`, o.id);
        option.disabled = !adaAnggota(o);
        return option;
      }),
    );
    if (siap.length > 0) fields.group.value = String(siap[0].id);
    else setMessage(message, "Kelompok pada tugas besar ini belum berisi mahasiswa. Tambahkan anggota di halaman Kelola Kelompok.");
  }
  bentrok = []; // hasil cek lama milik kelompok lain; dicek ulang oleh jadwalkanCek()
  renderConflicts();
  updateButton();
}

function updateSummary() {
  const { date, start, end } = Object.fromEntries(Object.entries(fields).map(([key, el]) => [key, el.value]));
  const g = selectedGroup();
  const locale = isEn() ? "en-US" : "id-ID";
  const d = new Date(`${date}T00:00:00`);
  const minutes =
    Number(end.slice(0, 2)) * 60 + Number(end.slice(3, 5)) - (Number(start.slice(0, 2)) * 60 + Number(start.slice(3, 5)));
  const valid = !Number.isNaN(d.getTime());

  $("sum-month").textContent = valid ? d.toLocaleDateString(locale, { month: "short" }).replace(".", "").toUpperCase() : "";
  $("sum-day").textContent = valid ? d.getDate() : "";
  setLeadingText($("sum-date"), valid ? d.toLocaleDateString(locale, { weekday: "long", day: "numeric", month: "short" }) : "");
  $("sum-time").textContent = `${start.replace(":", ".")}–${end.replace(":", ".")} WIB`;
  $("sum-group").textContent = g ? `Kelompok ${pad2(g.nomor)}` : "";
  $("sum-members").textContent = g ? g.anggota.join(", ") : "";
  $("sum-course").textContent = g ? g.namaMk : "";
  $("sum-duration").textContent = `${Math.max(minutes || 0, 0)} Menit`;
  $("sum-room").textContent = fields.room.selectedOptions[0]?.textContent ?? "";
  applyLanguage(summary);
}

fields.course.addEventListener("change", () => {
  fillGroups();
  updateSummary();
});
//"input" = saat mengetik / memilih, "change" = saat selesai
$("schedule-form").addEventListener("input", updateSummary);
$("schedule-form").addEventListener("change", updateSummary);
// cek bentrok setiap tanggal/jam/kelompok berubah (ditunda sebentar supaya tidak memanggil API tiap ketikan)
$("schedule-form").addEventListener("input", jadwalkanCek);
$("schedule-form").addEventListener("change", jadwalkanCek);
document.addEventListener("apjtpb:languagechange", updateSummary); // format tanggal ikut bahasa

//klik di mana saja pada input tanggal membuka date picker
fields.date.addEventListener("click", () => fields.date.showPicker?.());

createButton.addEventListener("click", async () => {
  setMessage(message, "");
  const g = selectedGroup();
  if (!g || !fields.room.value || !fields.date.value) {
    setMessage(message, "Lengkapi tanggal, kelompok, dan ruangan terlebih dahulu.");
    return;
  }
  if (fields.end.value <= fields.start.value) {
    setMessage(message, "Waktu selesai harus setelah waktu mulai.");
    return;
  }
  createButton.disabled = true;
  try {
    await api.post("/api/dosen/jadwal", {
      kelompokId: g.id,
      tanggal: fields.date.value,
      jamMulai: fields.start.value,
      jamSelesai: fields.end.value,
      ruanganId: Number(fields.room.value),
    });
    navigate("/dashboard/dosen");
  } catch (err) {
    setMessage(message, err.message); // mis. ruangan sudah dipakai, atau jadwal bentrok
    updateButton();
    if (err.status === 409) cekBentrok(); // tampilkan ulang daftar bentrok terbaru
  }
});

try {
  // Daftar tugas besar diambil dari endpoint yang sama dengan halaman Kelola Kelompok,
  // jadi tugas besar yang baru dibuat langsung muncul di sini walaupun kelompoknya belum berisi mahasiswa.
  const [tugasBesar, kelompok, ruangan] = await Promise.all([
    api.get("/api/dosen/tugas-besar"),
    api.get("/api/dosen/kelompok-opsi"),
    api.get("/api/dosen/ruangan"),
  ]);
  tugas = tugasBesar;
  opsi = kelompok;
  fields.room.replaceChildren(...ruangan.map((r) => new Option(r.nama, r.id)));
  fields.date.value = seninMinggu(isoLokal(new Date())) > isoLokal(new Date()) ? seninMinggu() : isoLokal(new Date());
  if (tugas.length === 0) {
    createButton.disabled = true;
    setMessage(message, "Anda belum memiliki tugas besar pada periode akademik aktif.");
  } else {
    fields.course.replaceChildren(...tugas.map((t) => new Option(t.judul, t.id)));
    // pilih otomatis tugas besar pertama yang sudah punya kelompok berisi mahasiswa
    const siap = tugas.find((t) => opsi.some((o) => o.tugasBesarId === t.id && adaAnggota(o)));
    if (siap) fields.course.value = String(siap.id);
    fillGroups();
    await cekBentrok();
  }
} catch (err) {
  createButton.disabled = true;
  setMessage(message, err.message);
}

updateSummary();
initPage();
