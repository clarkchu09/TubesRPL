// Terjemahan Indonesia -> Inggris. Teks pada halaman diterjemahkan setelah halaman dimuat
// (dan setiap kali bagian dinamisnya digambar ulang). Teks asli (Indonesia) diingat,
// jadi tombol ID/EN bisa bolak-balik tanpa memuat ulang halaman.

const englishTranslations = {
  "Login ke Akun Anda": "Login to Your Account",
  "Aplikasi Pengaturan Jadwal Presentasi Tugas Besar": "Final Project Presentation Scheduling Application",
  "Pilih peran Anda": "Choose your role",
  Mahasiswa: "Student",
  Dosen: "Lecturer",
  Admin: "Administrator",
  "Masuk ke Aplikasi": "Enter Application",
  "Dashboard Mahasiswa": "Student Dashboard",
  "Isi Jadwal Mahasiswa": "Set Student Schedule",
  "Isi Tugas Besar": "Final Project",
  "Jadwal Presentasi Hari Ini & Mendatang": "Today's & Upcoming Presentations",
  "Waktu & Durasi": "Time & Duration",
  Ruangan: "Room",
  "Anggota Tim Pengembang:": "Development Team Members:",
  "Pilih mata kuliah": "Choose courses",
  Semester: "Semester",
  "Simpan Jadwal": "Save Schedule",
  "Mata kuliah yang dibuka pada semester ini": "Courses available this semester",
  "Kode & Mata Kuliah": "Code & Course",
  "Dosen Pengampu": "Lecturer",
  Kelas: "Class",
  "Pilih Tugas besar": "Choose Final Project",
  "Nama Tugas Besar": "Final Project Name",
  "Kelompok yang tersedia": "Available groups",
  "Edit kelompok": "Edit group",
  "Tambah anggota": "Add members",
  Nama: "Name",
  "+ Cari & tambah Mahasiswa": "+ Search & add Student",
  "Simpan perubahan": "Save changes",
  "Anggota yang sudah tersimpan, termasuk Anda, tidak bisa dihapus. Hubungi dosen jika ada anggota yang perlu dikeluarkan.":
    "Saved members, including you, cannot be removed. Contact your lecturer if a member needs to be removed.",
  "Mahasiswa tidak boleh menghapus anggota kelompok, termasuk dirinya sendiri. Hubungi dosen untuk mengeluarkan anggota.":
    "Students cannot remove group members, including themselves. Contact your lecturer to remove a member.",
  "Dashboard Dosen": "Lecturer Dashboard",
  "Kelola Kelompok": "Manage Groups",
  "Matriks Ketersediaan Waktu": "Availability Matrix",
  "Penjadwalan Presentasi": "Presentation Scheduling",
  "Program Studi Sarjana Informatika (2024": "Bachelor of Informatics Program (2024",
  "Jadwal Presentasi": "Presentation Schedule",
  "Mata kuliah": "Course",
  Kelompok: "Group",
  "Nama Mata kuliah": "Course Name",
  "Daftar Mahasiswa (Terdaftar)": "Registered Students",
  "Kuota Anggota": "Member Quota",
  "+ Cari & Tambah Mahasiswa": "+ Search & Add Student",
  Simpan: "Save",
  Tersimpan: "Saved",
  "Buat Slot Kelompok": "Create Group Slot",
  "Matriks Pemetaan Ketersediaan Waktu (Heatmap Slot Availability)": "Availability Mapping Matrix (Slot Availability Heatmap)",
  "Analisis Kelompok:": "Group Analysis:",
  "Legenda Matriks:": "Matrix Legend:",
  "Kuliah Mahasiswa Bentrok": "Student Class Conflict",
  "Jadwal Ujian / Dosen Mengawas": "Exam / Invigilation Schedule",
  "Jadwal Mengajar Dosen": "Lecturer Teaching Schedule",
  "Waktu (WIB)": "Time (WIB)",
  "Kuliah Mhs Bentrok": "Student Class Conflict",
  "Jadwal Ujian Bentrok": "Exam Schedule Conflict",
  "Mengajar Dosen": "Lecturer Teaching",
  "Dosen Mengawas": "Lecturer Invigilating",
  "Presentasi Kelompok Ini": "This Group's Presentation",
  "Presentasi Lain Bentrok": "Other Presentation Conflict",
  "Presentasi Lain (Anggota / Dosen)": "Other Presentation (Member / Lecturer)",
  "Buat Jadwal": "Create Schedule",
  Tanggal: "Date",
  "Waktu Mulai": "Start Time",
  "Waktu Selesai": "End Time",
  "Mata Kuliah Tugas Besar": "Final Project Course",
  "Ringkasan jadwal": "Schedule summary",
  Anggota: "Members",
  "Durasi presentasi": "Presentation duration",
  "Dipilih dari matriks ketersediaan waktu.": "Selected from the availability matrix.",
  "Pengelolaan Data": "Data Management",
  "Pengelolaan Jadwal": "Schedule Management",
  "Data Mahasiswa": "Student Data",
  "Data Dosen": "Lecturer Data",
  "Data Jadwal Mata Kuliah": "Course Schedule Data",
  "Data Jadwal Ujian & Pengawas": "Exam & Invigilator Schedule Data",
  "Kolom: kode_mk, kelas, hari, jam_mulai, jam_selesai, ruangan (opsional). Kelas baru: tambah nama_mk, semester, dosen.":
    "Columns: kode_mk, kelas, hari, jam_mulai, jam_selesai, ruangan (optional). New class: add nama_mk, semester, dosen.",
  "Kolom: kode_mk, kelas, jenis (UTS/UAS), tanggal, jam_mulai, jam_selesai, ruangan (opsional), pengawas (email/nama dosen, pisahkan dengan ;).":
    "Columns: kode_mk, kelas, jenis (UTS/UAS), tanggal, jam_mulai, jam_selesai, ruangan (optional), pengawas (lecturer email/name, separate with ;).",
  "Kolom: nama, email, npm, angkatan, program_studi, password (3 terakhir opsional). NPM/email yang sudah terdaftar diperbarui. Password kosong = tidak diganti.":
    "Columns: nama, email, npm, angkatan, program_studi, password (last 3 optional). Registered NPM/email are updated. Empty password = unchanged.",
  "Kolom: nama, email, nidn, tahun_kurikulum, program_studi, password (4 terakhir opsional). NIDN/email yang sudah terdaftar diperbarui. Password kosong = tidak diganti.":
    "Columns: nama, email, nidn, tahun_kurikulum, program_studi, password (last 4 optional). Registered NIDN/email are updated. Empty password = unchanged.",
  "Slot ini bentrok, pilih waktu lain:": "This slot conflicts, choose another time:",
  "Masukan file": "Upload file",
  Menampilkan: "Showing",
  dari: "of",
  Data: "records",
  Senin: "Monday",
  Selasa: "Tuesday",
  Rabu: "Wednesday",
  "Kamis (Fokus)": "Thursday (Focus)",
  Jumat: "Friday",
  "Kamis, 19 Des 2026": "Thursday, 19 Dec 2026",
  "Selasa, 24 Des 2026": "Tuesday, 24 Dec 2026",
  "Kamis, 19 Des": "Thursday, 19 Dec",
  DES: "DEC",
  "Presentasi Tugas Besar Manajemen Proyek Kelas A": "Project Management Final Project Presentation Class A",
  "Presentasi Tugas Besar Rekayasa Perangkat Lunak Kelas B": "Software Engineering Final Project Presentation Class B",
  "Manajemen Proyek": "Project Management",
  "Rekayasa Perangkat Lunak": "Software Engineering",
  "Dasar Pemrograman": "Programming Fundamentals",
  "Struktur Data": "Data Structures",
  "Basis Data": "Database",
  "Pemrograman Web": "Web Programming",
  "Jaringan Komputer": "Computer Networks",
  "Kecerdasan Buatan": "Artificial Intelligence",
  "Interaksi Manusia Komputer": "Human-Computer Interaction",
  "Program Studi Sarjana Informatika (2024)": "Bachelor of Informatics Program (2024)",
  "Analisis instan komputasi irisan slot waktu luang antara anggota kelompok terpilih dan dosen pengampu.":
    "Instant computation of overlapping free time slots between the selected group members and the course lecturer.",
  "Mata Kuliah": "Course",
  Pilih: "Select",
  "Gagal membaca file. Pastikan formatnya .xlsx, .xls, atau .csv.":
    "Failed to read the file. Make sure the format is .xlsx, .xls, or .csv.",
  "Belum ada mata kuliah yang dibuka pada semester ini.": "No courses are open for this semester yet.",
  "Dosen belum membuat kelompok untuk tugas besar ini.": "The lecturer has not created groups for this final project yet.",
  "Anda belum mengambil kelas yang memiliki tugas besar. Isi Jadwal Mahasiswa terlebih dahulu.":
    "You have not taken any class that has a final project. Fill in your student schedule first.",
  PENUH: "FULL",
  "Anda hanya dapat mengedit kelompok Anda sendiri.": "You can only edit your own group.",
  'Belum ada kelompok. Tekan "Buat Slot Kelompok" untuk membuatnya.': 'No groups yet. Press "Create Group Slot" to create one.',
  "Anda belum memiliki tugas besar pada periode akademik aktif.": "You have no final projects in the active academic period.",
  "Belum ada kelompok yang berisi mahasiswa.": "There are no groups with students yet.",
  "Belum ada kelompok yang berisi mahasiswa, jadi belum ada yang bisa dijadwalkan.":
    "There are no groups with students yet, so nothing can be scheduled.",
  "Waktu selesai harus setelah waktu mulai.": "End time must be after start time.",
  "Lengkapi tanggal, kelompok, dan ruangan terlebih dahulu.": "Please complete the date, group, and room first.",
  "Tugas besar ini belum memiliki kelompok. Buat slot kelompok di halaman Kelola Kelompok.":
    "This final project has no groups yet. Create a group slot on the Manage Groups page.",
  "Kelompok pada tugas besar ini belum berisi mahasiswa. Tambahkan anggota di halaman Kelola Kelompok.":
    "The groups in this final project have no students yet. Add members on the Manage Groups page.",
  "+ Buat Tugas Besar": "+ Create Final Project",
  "Judul Tugas Besar": "Final Project Title",
  Batal: "Cancel",
  "Pilih kelas dan isi judul tugas besar.": "Choose a class and enter the final project title.",
  "Anda belum mengampu kelas pada periode akademik aktif.": "You have no classes in the active academic period.",
  "Tugas besar dengan judul ini sudah ada di kelas tersebut": "A final project with this title already exists in that class",
  "Judul tugas besar maksimal 200 karakter": "The final project title may not exceed 200 characters",
  "Kelas ini bukan milik Anda": "This class does not belong to you",
  "Kuota kelompok sudah penuh.": "The group quota is already full.",
  "Kuota tidak boleh lebih kecil dari jumlah anggota saat ini.": "The quota cannot be smaller than the current number of members.",
  "Mahasiswa sudah memiliki kelompok pada tugas besar ini.": "The student already has a group for this final project.",
  "Ruangan sudah dipakai presentasi lain pada waktu tersebut.": "The room is already used by another presentation at that time.",
  "Data bentrok dengan data yang sudah ada.": "The data conflicts with existing data.",
  Keluar: "Logout",
  "Belum ada jadwal presentasi.": "No presentation schedule yet.",
  "Menyimpan...": "Saving...",
  "Email atau password salah": "Incorrect email or password",
  "Data login tidak lengkap": "Login details are incomplete",
  "Tidak dapat terhubung ke server.": "Cannot connect to the server.",
  "Sesi berakhir, silakan login kembali.": "Session expired, please log in again.",
  "Anda tidak berhak mengakses data ini.": "You are not allowed to access this data.",
  "Data tidak ditemukan.": "Data not found.",
  "Terjadi kesalahan di server.": "A server error occurred.",
  "Permintaan gagal.": "The request failed.",
};

// Kalimat bentrok jadwal dari backend (REQ-DSN-05), mis. "kuliah AIF7777 ... 09.00-11.00 (Bibii Andiani)".
// Pesan gabungan berbentuk "Jadwal bentrok: <bagian>; <bagian>; ...".
const conflictPrefixes = [
  [/^Dosen mengawas ujian /, "Lecturer invigilating exam "],
  [/^Dosen mengajar /, "Lecturer teaching "],
  [/^Dosen presentasi /, "Lecturer at presentation "],
  [/^kuliah /, "class "],
  [/^ujian /, "exam "],
  [/^presentasi /, "presentation "],
];

function translateConflictPart(part) {
  const rule = conflictPrefixes.find(([pattern]) => pattern.test(part));
  return part.replace(rule[0], rule[1]).replace(/ Kelas ([A-Z0-9]+)/g, " Class $1").replace(/ Kelompok (\d+)/g, " Group $1");
}

function translateConflict(value) {
  if (!/\d{2}\.\d{2}-\d{2}\.\d{2}/.test(value)) return value;
  const head = "Jadwal bentrok: ";
  const body = value.startsWith(head) ? value.slice(head.length) : value;
  const parts = body.split("; ");
  if (!parts.every((p) => conflictPrefixes.some(([pattern]) => pattern.test(p)))) return value;
  return (body === value ? "" : "Schedule conflict: ") + parts.map(translateConflictPart).join("; ");
}

function translate(value) {
  if (englishTranslations[value]) return englishTranslations[value];
  if (translateConflict(value) !== value) return translateConflict(value);
  if (/^Semester \d+$/.test(value)) return value;
  if (/^Kelompok \d+$/.test(value)) return value.replace("Kelompok", "Group");
  if (/^Kelas [A-Z]$/.test(value)) return value.replace("Kelas", "Class");
  if (/^\d+ Orang$/.test(value)) return value.replace("Orang", "People");
  if (/^\d+ Menit$/.test(value)) return value.replace("Menit", "Minutes");
  if (/^\d+ \/ \d+ Anggota Terisi$/.test(value)) return value.replace("Anggota Terisi", "Members Filled");
  if (/^dari \d+ Data$/.test(value)) return value.replace("dari", "of").replace("Data", "records");
  if (/^Menampilkan /.test(value)) return value.replace("Menampilkan", "Showing").replace("dari", "of");
  return value;
}

// Teks yang dipecah <br> (mis. "Pengelolaan<br>Data") menjadi beberapa text node, sehingga
// pencarian per-node di kamus gagal ("Pengelolaan" tidak ada, "Data" malah jadi "records").
// Fungsi ini menggabungkan node-node itu (dipisah spasi), mencari terjemahannya sebagai SATU kalimat,
// lalu membagi hasilnya kembali ke jumlah baris yang sama supaya tata letak dua baris tetap terjaga.
function splitIntoLines(text, count) {
  const words = text.split(" ");
  if (count <= 1 || words.length <= 1) return [text];
  if (count === 2) {
    let best = 1;
    let bestMax = Infinity;
    for (let i = 1; i < words.length; i++) {
      const max = Math.max(words.slice(0, i).join(" ").length, words.slice(i).join(" ").length);
      if (max < bestMax) {
        bestMax = max;
        best = i;
      }
    }
    return [words.slice(0, best).join(" "), words.slice(best).join(" ")];
  }
  const per = Math.ceil(words.length / count);
  return Array.from({ length: count }, (_, i) => words.slice(i * per, (i + 1) * per).join(" "));
}

// Teks asli (Indonesia) tiap text node / placeholder yang pernah diterjemahkan.
// "shown" = teks hasil terjemahan; dipakai untuk memastikan kita hanya memulihkan
// node yang belum diubah oleh kode lain.
const originalText = new WeakMap(); // Text node -> { original, shown }
const originalPlaceholder = new WeakMap(); // <input> -> { original, shown }

function setText(node, value, done) {
  const known = originalText.get(node);
  originalText.set(node, { original: known ? known.original : node.nodeValue, shown: value });
  node.nodeValue = value;
  done?.add(node);
}

function textNodes(root) {
  const nodes = [];
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  for (let node = walker.nextNode(); node; node = walker.nextNode()) nodes.push(node);
  return nodes;
}

function translateLineBrokenGroups(root, done) {
  const parents = new Set([...root.querySelectorAll("br")].map((br) => br.parentNode));
  for (const parent of parents) {
    const nodes = [...parent.childNodes];
    if (!nodes.every((n) => n.nodeType === 3 || n.nodeName === "BR")) continue; // hanya teks + <br>
    const lines = nodes.filter((n) => n.nodeType === 3 && n.nodeValue.trim());
    if (lines.length < 2) continue;
    const joined = lines.map((n) => n.nodeValue.trim()).join(" ");
    const translated = translate(joined);
    if (translated === joined) continue;
    const parts = splitIntoLines(translated, lines.length);
    // jangan diterjemahkan lagi per-node (mis. "Data" -> "records")
    lines.forEach((n, i) => setText(n, parts[i] ?? "", done));
  }
}

function restoreIndonesian(root) {
  for (const node of textNodes(root)) {
    const known = originalText.get(node);
    if (known && node.nodeValue === known.shown) node.nodeValue = known.original;
    originalText.delete(node);
  }
  root.querySelectorAll("input[placeholder]").forEach((input) => {
    const known = originalPlaceholder.get(input);
    if (known && input.placeholder === known.shown) input.placeholder = known.original;
    originalPlaceholder.delete(input);
  });
}

export function translateVisibleDocument(language, root = document.body) {
  document.documentElement.lang = language === "en" ? "en" : "id";
  restoreIndonesian(root); // mulai selalu dari teks Indonesia
  if (language === "id") return;

  const done = new WeakSet();
  translateLineBrokenGroups(root, done);

  for (const node of textNodes(root)) {
    if (done.has(node)) continue;
    const text = node.nodeValue ?? "";
    const trimmed = text.trim();
    const translated = translate(trimmed);
    if (trimmed && translated !== trimmed) setText(node, text.replace(trimmed, translated));
  }

  root.querySelectorAll("input[placeholder]").forEach((input) => {
    const translated = translate(input.placeholder);
    if (translated !== input.placeholder) {
      originalPlaceholder.set(input, { original: input.placeholder, shown: translated });
      input.placeholder = translated;
    }
  });
}
