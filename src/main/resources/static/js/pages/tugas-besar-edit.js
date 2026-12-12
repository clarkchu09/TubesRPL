import { initPage, applyLanguage, cloneTpl, fill, keepFocus, navigate, requireRole, setMessage, showError } from "../common.js";
import { api } from "../api.js";

await requireRole("mahasiswa");

const params = new URLSearchParams(window.location.search);
const taskId = params.get("task");
const groupId = Number(params.get("group"));

const addSelect = document.getElementById("add-member");
const list = document.getElementById("member-list");
const message = document.getElementById("page-message");
const quotaInfo = document.getElementById("quota-info");
const saveButton = document.getElementById("save-edit");

let group = null;
let draft = []; // anggota sementara [{ id, label }] 
let candidates = []; // mahasiswa yang belum berkelompok 
let saved = new Set(); // id anggota yang sudah tersimpan

function renderMembers() {
  const addable = candidates.filter((c) => !draft.some((d) => d.id === c.id));
  const full = draft.length >= group.kuota;

  // pilihan mahasiswa 
  [...addSelect.options].slice(1).forEach((option) => option.remove());
  for (const c of addable) addSelect.add(new Option(c.label, c.id));
  addSelect.value = "";
  addSelect.disabled = full;
  quotaInfo.textContent = `${draft.length} / ${group.kuota} Anggota Terisi`;

  list.replaceChildren(
    ...draft.map((m, index) => {
      const row = fill(cloneTpl("tpl-member-row"), { name: m.label });
      const remove = row.querySelector("button");
      if (saved.has(m.id)) {
        // anggota lama dikunci
        remove.remove();
        row.classList.add("member-row--saved");
        return row;
      }
      remove.setAttribute("aria-label", `Hapus ${m.label}`);
      remove.dataset.index = index;
      return row;
    }),
  );
  applyLanguage();
}

addSelect.addEventListener("change", () => {
  const c = candidates.find((x) => String(x.id) === addSelect.value);
  if (c && !draft.some((d) => d.id === c.id) && draft.length < group.kuota) draft.push(c);
  keepFocus(renderMembers);
});

list.addEventListener("click", (event) => {
  const remove = event.target.closest("button[data-index]");
  if (!remove) return;
  const index = Number(remove.dataset.index);
  if (saved.has(draft[index]?.id)) return; // anggota tersimpan tidak bisa dihapus
  draft.splice(index, 1);
  renderMembers();
});

saveButton.addEventListener("click", async () => {
  saveButton.disabled = true;
  setMessage(message, "");
  try {
    await api.put(`/api/mahasiswa/kelompok/${groupId}/anggota`, { mahasiswaIds: draft.map((m) => m.id) });
    navigate("/dashboard/mahasiswa");
  } catch (err) {
    setMessage(message, err.message);
    saveButton.disabled = false;
  }
});

try {
  const [tasks, detail] = await Promise.all([
    api.get("/api/mahasiswa/tugas-besar"),
    api.get(`/api/mahasiswa/tugas-besar/${taskId}/kelompok`),
  ]);
  const task = tasks.find((t) => String(t.id) === taskId);
  group = detail.kelompok.find((k) => k.id === groupId);
  if (!task || !group || detail.kelompokSaya !== groupId) {
    throw new Error("Anda hanya dapat mengedit kelompok Anda sendiri.");
  }
  document.getElementById("task-title").textContent = task.judul;
  document.getElementById("task-course").textContent = `${task.kode} • ${task.nama}`;
  draft = group.anggota.map((a) => ({ ...a }));
  saved = new Set(group.anggota.map((a) => a.id));
  candidates = [...detail.tersedia].sort((a, b) => a.label.localeCompare(b.label));
  renderMembers();
} catch (err) {
  showError(document.querySelector(".edit-content"), err);
}

initPage();
