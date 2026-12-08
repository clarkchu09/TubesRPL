// =====================================================================
// HALAMAN: Kelola Kelompok (dosen) (dosen-kelola-kelompok.html)
// Pemilik: Roy
// URL: /dosen/kelola-kelompok
// Backend: GET /api/dosen/tugas-besar
//          POST /api/dosen/tugas-besar                     (buat tugas besar baru untuk satu kelas)
//          GET /api/dosen/kelas                            (kelas yang diampu, untuk form buat tugas besar)
//          GET/POST /api/dosen/tugas-besar/{id}/kelompok   (POST = buat slot kelompok baru)
//          PUT /api/dosen/kelompok/{id}                    (simpan anggota + kuota)
// Perubahan anggota/kuota baru masuk database setelah tombol "Simpan" di kelompok itu ditekan.
// =====================================================================
import { initPage, applyLanguage, cloneTpl, fill, pad2, keepFocus, requireRole, setMessage, emptyNote } from "../common.js";
import { api } from "../api.js";

await requireRole("dosen");

const container = document.getElementById("managed-groups");
const taskSelect = document.getElementById("course-select");
const message = document.getElementById("page-message");
const addSlotButton = document.getElementById("add-group-slot");
const newTaskToggle = document.getElementById("new-task-toggle");
const newTaskForm = document.getElementById("new-task-form");
const newTaskClass = document.getElementById("new-task-class");
const newTaskTitle = document.getElementById("new-task-title");
const newTaskSave = document.getElementById("new-task-save");
const newTaskCancel = document.getElementById("new-task-cancel");

let groups = []; // { id, nomor, kuota, members: [{id,label}], dirty, saved }
let tersedia = []; // mahasiswa yang belum punya kelompok di tugas besar ini (menurut database)

const findGroup = (el) => groups.find((g) => g.id === Number(el.closest("article").dataset.id));

// Gabungkan data terbaru dari backend. Kelompok yang sedang diedit (dirty) dibiarkan agar editan tidak hilang.
function applyServer(resp, keepDirty) {
  const old = new Map(groups.map((g) => [g.id, g]));
  groups = resp.kelompok.map((k) => {
    const o = old.get(k.id);
    if (keepDirty && o?.dirty) return o;
    // kelompok yang tidak sedang diedit: pakai data terbaru dari backend, tanda "Tersimpan" tetap dipertahankan
    return { id: k.id, nomor: k.nomor, kuota: k.kuota, members: k.anggota.map((a) => ({ ...a })), dirty: false, saved: keepDirty && !!o?.saved };
  });
  tersedia = resp.tersedia;
}

const fetchGroups = () => api.get(`/api/dosen/tugas-besar/${taskSelect.value}/kelompok`);

function buildGroup(g) {
  const card = cloneTpl("tpl-managed-group");
  card.dataset.id = g.id;
  fill(card, {
    name: `Kelompok ${pad2(g.nomor)}`,
    filled: `${g.members.length} / ${g.kuota} Anggota Terisi`,
  });

  // dropdown tambah anggota: hanya mahasiswa yang belum masuk kelompok mana pun
  const used = new Set(groups.flatMap((cg) => cg.members.map((m) => m.id)));
  const addSelect = card.querySelector('[data-select="add"]');
  addSelect.dataset.key = `group-add-${g.id}`;
  addSelect.setAttribute("aria-label", `Tambah anggota Kelompok ${g.nomor}`);
  for (const s of tersedia.filter((s) => !used.has(s.id))) addSelect.add(new Option(s.label, s.id));

  // daftar anggota (sebelum dropdown)
  addSelect.before(
    ...g.members.map((m, index) => {
      const row = fill(cloneTpl("tpl-managed-member"), { name: m.label });
      const remove = row.querySelector("button");
      remove.setAttribute("aria-label", `Hapus ${m.label}`);
      remove.dataset.index = index;
      return row;
    }),
  );

  const quotaSelect = card.querySelector('[data-select="quota"]');
  quotaSelect.dataset.key = `group-quota-${g.id}`;
  quotaSelect.setAttribute("aria-label", `Kuota Kelompok ${g.nomor}`);
  if (![...quotaSelect.options].some((o) => Number(o.value) === g.kuota)) quotaSelect.add(new Option(`${g.kuota} Orang`, g.kuota));
  quotaSelect.value = g.kuota;

  card.querySelector(".managed-save").textContent = g.saved ? "Tersimpan" : "Simpan";
  return card;
}

function render() {
  container.replaceChildren(...groups.map(buildGroup));
  if (groups.length === 0) container.append(emptyNote("Belum ada kelompok. Tekan \"Buat Slot Kelompok\" untuk membuatnya."));
  applyLanguage();
}

async function loadGroups() {
  setMessage(message, "");
  try {
    groups = [];
    applyServer(await fetchGroups(), false);
  } catch (err) {
    setMessage(message, err.message);
  }
  render();
}

container.addEventListener("click", async (event) => {
  const button = event.target.closest("button[data-action]");
  if (!button) return;
  const g = findGroup(button);
  setMessage(message, "");

  if (button.dataset.action === "remove-group-member") {
    g.members.splice(Number(button.dataset.index), 1);
    g.dirty = true;
    g.saved = false;
    render();
  }

  if (button.dataset.action === "save-group") {
    if (g.members.length > g.kuota) {
      setMessage(message, `Kelompok ${pad2(g.nomor)}: jumlah anggota melebihi kuota.`);
      return;
    }
    button.disabled = true;
    try {
      await api.put(`/api/dosen/kelompok/${g.id}`, { mahasiswaIds: g.members.map((m) => m.id), kuota: g.kuota });
      g.dirty = false;
      applyServer(await fetchGroups(), true);
      const saved = groups.find((x) => x.id === g.id);
      if (saved) saved.saved = true;
    } catch (err) {
      setMessage(message, `Kelompok ${pad2(g.nomor)}: ${err.message}`);
    }
    render();
  }
});

container.addEventListener("change", (event) => {
  const select = event.target.closest("select[data-action]");
  if (!select) return;
  const g = findGroup(select);
  setMessage(message, "");

  if (select.dataset.action === "group-add" && select.value) {
    const student = tersedia.find((s) => String(s.id) === select.value);
    if (student && g.members.length < g.kuota) {
      g.members.push(student);
      g.dirty = true;
      g.saved = false;
    } else if (student) {
      setMessage(message, `Kelompok ${pad2(g.nomor)}: kuota sudah penuh.`);
    }
  }
  if (select.dataset.action === "group-quota") {
    g.kuota = Number(select.value);
    g.dirty = true;
    g.saved = false;
  }
  keepFocus(render);
});

addSlotButton.addEventListener("click", async () => {
  setMessage(message, "");
  try {
    await api.post(`/api/dosen/tugas-besar/${taskSelect.value}/kelompok`);
    applyServer(await fetchGroups(), true);
  } catch (err) {
    setMessage(message, err.message);
  }
  render();
});

taskSelect.addEventListener("change", loadGroups);

// Isi pilihan tugas besar. selectId (opsional): tugas besar yang langsung dipilih, mis. yang baru dibuat.
async function loadTasks(selectId) {
  const tasks = await api.get("/api/dosen/tugas-besar");
  const none = tasks.length === 0;
  taskSelect.disabled = none;
  addSlotButton.disabled = none;
  if (none) {
    taskSelect.replaceChildren();
    groups = [];
    container.replaceChildren(emptyNote("Anda belum memiliki tugas besar pada periode akademik aktif."));
    return;
  }
  taskSelect.replaceChildren(...tasks.map((t) => new Option(t.judul, t.id)));
  if (selectId) taskSelect.value = String(selectId);
  await loadGroups();
}

// ---------- Buat Tugas Besar ----------
let kelasDosen = []; // [{ id, kode, nama, kelas }]

// Judul disarankan otomatis selama belum diubah dosen (data-auto="1")
function suggestTitle() {
  if (newTaskTitle.value && newTaskTitle.dataset.auto !== "1") return;
  const k = kelasDosen.find((x) => String(x.id) === newTaskClass.value);
  newTaskTitle.value = k ? `Presentasi Tugas Besar ${k.nama} Kelas ${k.kelas}` : "";
  newTaskTitle.dataset.auto = "1";
}

newTaskToggle.addEventListener("click", async () => {
  setMessage(message, "");
  if (!newTaskForm.hidden) {
    newTaskForm.hidden = true;
    return;
  }
  try {
    kelasDosen = await api.get("/api/dosen/kelas");
    if (kelasDosen.length === 0) {
      setMessage(message, "Anda belum mengampu kelas pada periode akademik aktif.");
      return;
    }
    newTaskClass.replaceChildren(...kelasDosen.map((k) => new Option(`${k.kode} ${k.nama} - Kelas ${k.kelas}`, k.id)));
    newTaskTitle.value = "";
    suggestTitle();
    newTaskForm.hidden = false;
    applyLanguage(newTaskForm);
    newTaskTitle.focus();
  } catch (err) {
    setMessage(message, err.message);
  }
});

newTaskClass.addEventListener("change", suggestTitle);
newTaskTitle.addEventListener("input", () => (newTaskTitle.dataset.auto = "0"));
newTaskCancel.addEventListener("click", () => {
  newTaskForm.hidden = true;
  setMessage(message, "");
});

newTaskForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  setMessage(message, "");
  const judul = newTaskTitle.value.trim();
  if (!newTaskClass.value || !judul) {
    setMessage(message, "Pilih kelas dan isi judul tugas besar.");
    return;
  }
  newTaskSave.disabled = true;
  try {
    const hasil = await api.post("/api/dosen/tugas-besar", { kelasId: Number(newTaskClass.value), judul });
    newTaskForm.hidden = true;
    await loadTasks(hasil?.id);
  } catch (err) {
    setMessage(message, err.message);
  }
  newTaskSave.disabled = false;
});

try {
  await loadTasks();
} catch (err) {
  setMessage(message, err.message);
}

initPage();
