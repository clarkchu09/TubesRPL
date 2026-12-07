// =====================================================================
// HALAMAN: Isi Tugas Besar / pilih kelompok (tugas-besar-mahasiswa.html)
// Pemilik: Jamie
// URL: /tugas-besar/mahasiswa
// Backend: GET /api/mahasiswa/tugas-besar
//          GET /api/mahasiswa/tugas-besar/{id}/kelompok
//          POST /api/mahasiswa/kelompok/{id}/join
// =====================================================================
import { initPage, applyLanguage, cloneTpl, fill, pad2, navigate, requireRole, setMessage, emptyNote } from "../common.js";
import { api } from "../api.js";

await requireRole("mahasiswa");

const taskSelect = document.getElementById("task-select");
const grid = document.getElementById("group-grid");
const message = document.getElementById("page-message");

let detail = null; // { kelompok: [...], kelompokSaya, tersedia }

function renderGroups() {
  const mine = detail.kelompokSaya ?? null;
  grid.replaceChildren();
  if (detail.kelompok.length === 0) grid.append(emptyNote("Dosen belum membuat kelompok untuk tugas besar ini."));
  for (const k of detail.kelompok) {
    const isJoined = mine === k.id;
    const isFull = k.anggota.length >= k.kuota;
    const isDisabled = mine !== null ? !isJoined : isFull;

    const card = fill(cloneTpl("tpl-group-card"), { title: `Kelompok ${pad2(k.nomor)}` });
    card.classList.toggle("group-card--disabled", isDisabled);

    const button = card.querySelector("button");
    button.classList.toggle("group-button--edit", isJoined);
    button.disabled = isDisabled;
    button.dataset.id = k.id;
    button.textContent = isJoined ? "EDIT" : isFull ? "PENUH" : "JOIN";

    button.before(...k.anggota.map((a) => fill(cloneTpl("tpl-group-member"), { name: a.label })));
    grid.append(card);
  }
  applyLanguage();
}

// keepMessage = true: jangan hapus pesan error yang baru saja ditampilkan (mis. kuota penuh)
async function loadGroups(keepMessage = false) {
  if (!keepMessage) setMessage(message, "");
  try {
    detail = await api.get(`/api/mahasiswa/tugas-besar/${taskSelect.value}/kelompok`);
    renderGroups();
  } catch (err) {
    grid.replaceChildren();
    setMessage(message, err.message);
  }
}

async function loadTasks() {
  let tasks;
  try {
    tasks = await api.get("/api/mahasiswa/tugas-besar");
  } catch (err) {
    setMessage(message, err.message);
    return;
  }
  if (tasks.length === 0) {
    taskSelect.disabled = true;
    grid.append(emptyNote("Anda belum mengambil kelas yang memiliki tugas besar. Isi Jadwal Mahasiswa terlebih dahulu."));
    applyLanguage();
    return;
  }
  taskSelect.replaceChildren(...tasks.map((t) => new Option(t.judul, t.id)));
  const wanted = new URLSearchParams(window.location.search).get("task");
  if (tasks.some((t) => String(t.id) === wanted)) taskSelect.value = wanted;
  await loadGroups();
}

taskSelect.addEventListener("change", () => loadGroups());

grid.addEventListener("click", async (event) => {
  const button = event.target.closest("button[data-id]");
  if (!button) return;
  const id = Number(button.dataset.id);
  if (detail.kelompokSaya === id) {
    navigate(`/tugas-besar/edit?task=${taskSelect.value}&group=${id}`);
    return;
  }
  if (detail.kelompokSaya !== null) return;
  button.disabled = true;
  setMessage(message, "");
  let failed = false;
  try {
    await api.post(`/api/mahasiswa/kelompok/${id}/join`);
  } catch (err) {
    failed = true;
    setMessage(message, err.message); // mis. kuota penuh
  }
  await loadGroups(failed); // selalu ambil ulang supaya tampilan sama dengan database
});

await loadTasks();
initPage();
