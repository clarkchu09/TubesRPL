import { initPage, applyLanguage, isEn, setLeadingText, navigate, requireRole, setMessage, pad2, isoLokal, seninMinggu } from "../common.js";
import { api } from "../api.js";

await requireRole("dosen");

const fields = Object.fromEntries([...document.querySelectorAll("[data-field]")].map((el) => [el.dataset.field, el]));
const summary = document.getElementById("schedule-summary");
const message = document.getElementById("page-message");
const createButton = document.getElementById("create-schedule");
const $ = (id) => document.getElementById(id);

let opsi = [];

const selectedGroup = () => opsi.find((o) => String(o.id) === fields.group.value);

function fillGroups() {
  const list = opsi.filter((o) => o.judul === fields.course.value);
  fields.group.replaceChildren(...list.map((o) => new Option(`${o.nomor} - ${o.anggota.join(", ")}`, o.id)));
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
    setMessage(message, err.message); // mis. ruangan sudah dipakai
    createButton.disabled = false;
  }
});

try {
  const [kelompok, ruangan] = await Promise.all([api.get("/api/dosen/kelompok-opsi"), api.get("/api/dosen/ruangan")]);
  opsi = kelompok;
  fields.room.replaceChildren(...ruangan.map((r) => new Option(r.nama, r.id)));
  fields.date.value = seninMinggu(isoLokal(new Date())) > isoLokal(new Date()) ? seninMinggu() : isoLokal(new Date());
  if (opsi.length === 0) {
    createButton.disabled = true;
    setMessage(message, "Belum ada kelompok yang berisi mahasiswa, jadi belum ada yang bisa dijadwalkan.");
  } else {
    fields.course.replaceChildren(...[...new Set(opsi.map((o) => o.judul))].map((j) => new Option(j, j)));
    fillGroups();
  }
} catch (err) {
  createButton.disabled = true;
  setMessage(message, err.message);
}

updateSummary();
initPage();
