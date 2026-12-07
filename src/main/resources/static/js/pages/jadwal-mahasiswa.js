// =====================================================================
// HALAMAN: Isi Jadwal Mahasiswa / pilih mata kuliah (jadwal-mahasiswa.html)
// Pemilik: Jamie
// URL: /jadwal/mahasiswa
// Backend: GET /api/mahasiswa/kelas?semester=N  dan  PUT /api/mahasiswa/kelas
// =====================================================================
import { initPage, applyLanguage, cloneTpl, fill, navigate, requireRole, setMessage, emptyNote } from "../common.js";
import { api } from "../api.js";

await requireRole("mahasiswa");

const semesterSelect = document.getElementById("semester-select");
const table = document.getElementById("course-table");
const message = document.getElementById("page-message");
const saveButton = document.getElementById("save-courses");

const loaded = new Map(); // semester -> daftar kelas dari backend
const drafts = new Map(); // semester -> Set id kelas yang dicentang (sementara, sebelum "Simpan Jadwal")
let semester = semesterSelect.value;

const namaKelas = (k) => (/^kelas\s/i.test(k) ? k : `Kelas ${k}`);

function renderCourses() {
  table.querySelectorAll(".course-row, .empty-note").forEach((el) => el.remove());
  const rows = loaded.get(semester);
  const draft = drafts.get(semester);
  if (rows.length === 0) table.append(emptyNote("Belum ada mata kuliah yang dibuka pada semester ini."));
  for (const k of rows) {
    const row = fill(cloneTpl("tpl-course-row"), { code: k.kode, course: k.nama, lecturer: k.dosen, className: namaKelas(k.kelas) });
    const checkbox = row.querySelector("input");
    checkbox.checked = draft.has(k.kelasId);
    checkbox.addEventListener("change", () => (checkbox.checked ? draft.add(k.kelasId) : draft.delete(k.kelasId)));
    table.append(row);
  }
  applyLanguage();
}

async function showSemester() {
  setMessage(message, "");
  if (!loaded.has(semester)) {
    try {
      const rows = await api.get(`/api/mahasiswa/kelas?semester=${semester}`);
      loaded.set(semester, rows);
      drafts.set(semester, new Set(rows.filter((k) => k.dipilih).map((k) => k.kelasId)));
    } catch (err) {
      setMessage(message, err.message);
      return;
    }
  }
  renderCourses();
}

semesterSelect.addEventListener("change", () => {
  semester = semesterSelect.value;
  showSemester();
});

saveButton.addEventListener("click", async () => {
  saveButton.disabled = true;
  setMessage(message, "");
  try {
    // simpan semua semester yang sudah dibuka (pilihan semester lain tidak hilang)
    for (const [sem, set] of drafts) {
      await api.put("/api/mahasiswa/kelas", { semester: Number(sem), kelasIds: [...set] });
    }
    navigate("/dashboard/mahasiswa");
  } catch (err) {
    setMessage(message, err.message);
    saveButton.disabled = false;
  }
});

await showSemester();
initPage();
