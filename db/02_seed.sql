-- =====================================================================
-- 02_seed.sql  -  Data awal untuk pengembangan, diambil dari data dummy
-- di src/main/resources/static/js/data/*.js
--
--   psql -v ON_ERROR_STOP=1 -U tubesrpl_app -d tubesrpl -f 02_seed.sql
--
-- Semua akun memakai password:  password123   (HANYA UNTUK DEVELOPMENT)
-- Hash dibuat oleh pgcrypto (BCrypt, prefix $2a$) dan kompatibel dengan
-- BCryptPasswordEncoder milik Spring Security.
--
-- Catatan: tanggal pada dummy (mis. "Kamis, 19 Des 2026") sebenarnya jatuh
-- pada hari Sabtu. Seed ini memakai tanggal yang harinya sesuai kalender:
-- Kamis 17 Des 2026 dan Kamis 24 Des 2026.
-- =====================================================================

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ---------------------------------------------------------------------
-- Periode & ruangan
-- ---------------------------------------------------------------------
INSERT INTO periode_akademik (nama, aktif) VALUES ('2026/2027 Ganjil', TRUE);

INSERT INTO ruangan (nama, kapasitas) VALUES
    ('R. Kuliah 09.00.0035 SB Gd.9', 40),
    ('R. Kuliah 09.00.0034 SB Gd.9', 40),
    ('AG2U.06.05-06',                30),
    ('Laboratorium Informatika',     30);

-- ---------------------------------------------------------------------
-- Admin
-- ---------------------------------------------------------------------
INSERT INTO pengguna (email, password_hash, nama, peran)
VALUES ('admin@example.com', crypt('password123', gen_salt('bf', 10)), 'Administrator', 'admin');

-- ---------------------------------------------------------------------
-- Dosen  (nama diambil dari semesterCourses & schedules)
-- ---------------------------------------------------------------------
WITH data (nama, email) AS (
    VALUES
    ('Veronica Sri Moertini',  'veronica.moertini@example.com'),
    ('Pascal Alfadian Nugroho','pascal.nugroho@example.com'),
    ('Rizky Pradana',          'rizky.pradana@example.com'),
    ('Maria Christina',        'maria.christina@example.com'),
    ('Daniel Saputra',         'daniel.saputra@example.com'),
    ('Yulius Harjono',         'yulius.harjono@example.com'),
    ('Bambang Riyanto',        'bambang.riyanto@example.com'),
    ('Nathanael Wirawan',      'nathanael.wirawan@example.com'),
    ('Clara Wijaya',           'clara.wijaya@example.com')
),
ins AS (
    INSERT INTO pengguna (email, password_hash, nama, peran)
    SELECT email, crypt('password123', gen_salt('bf', 10)), nama, 'dosen'::peran_pengguna
    FROM data
    RETURNING id, email
)
INSERT INTO dosen (pengguna_id, tahun_kurikulum)
SELECT ins.id, 2024 FROM ins;

-- ---------------------------------------------------------------------
-- Mahasiswa  (gabungan groupMembers, availableStudents, schedules)
-- NPM memakai deret 6182401xxx seperti di data/mahasiswa.js
-- ---------------------------------------------------------------------
WITH data (npm, nama, email) AS (
    VALUES
    ('6182401088', 'Bibii Andiani',          'bibii.andiani@example.com'),
    ('6182401083', 'Roy Dilon',              'roy.dilon@example.com'),
    ('6182401055', 'Thomas Wilbert Alfontra','thomas.alfontra@example.com'),
    ('6182401077', 'Clark',                  'clark@example.com'),
    ('6182401044', 'Bryan',                  'bryan@example.com'),
    ('6182401024', 'Ignatius Vilbert',       'ignatius.vilbert@example.com'),
    ('6182401001', 'Mikael Graffias',        'mikael.graffias@example.com'),
    ('6182401017', 'Angela Putri',           'angela.putri@example.com'),
    ('6182401029', 'Kevin Jonathan',         'kevin.jonathan@example.com'),
    ('6182401066', 'Nadia Maharani',         'nadia.maharani@example.com')
),
ins AS (
    INSERT INTO pengguna (email, password_hash, nama, peran)
    SELECT email, crypt('password123', gen_salt('bf', 10)), nama, 'mahasiswa'::peran_pengguna
    FROM data
    RETURNING id, email
)
INSERT INTO mahasiswa (pengguna_id, npm, angkatan)
SELECT ins.id, d.npm, 2024
FROM ins
JOIN data d ON d.email = ins.email;

-- ---------------------------------------------------------------------
-- Mata kuliah (semesterCourses)
-- ---------------------------------------------------------------------
INSERT INTO mata_kuliah (kode, nama, semester_paket) VALUES
    ('AIF1101', 'Dasar Pemrograman',          1),
    ('AIF2202', 'Struktur Data',              2),
    ('AIF2203', 'Basis Data',                 2),
    ('AIF3301', 'Pemrograman Web',            3),
    ('AIF3302', 'Jaringan Komputer',          3),
    ('AIF4401', 'Kecerdasan Buatan',          4),
    ('AIF4402', 'Interaksi Manusia Komputer', 4),
    ('AIF6767', 'Manajemen Proyek',           5),
    ('AIF7777', 'Rekayasa Perangkat Lunak',   5);

-- Kelas yang dibuka pada periode aktif (kode, dosen pengampu, kelas)
INSERT INTO kelas_kuliah (periode_id, mata_kuliah_id, dosen_id, nama_kelas)
SELECT (SELECT id FROM periode_akademik WHERE aktif), mk.id, vd.id, v.kelas
FROM (VALUES
    ('AIF1101', 'Rizky Pradana',           'A'),
    ('AIF1101', 'Rizky Pradana',           'B'),
    ('AIF2202', 'Maria Christina',         'A'),
    ('AIF2203', 'Daniel Saputra',          'A'),
    ('AIF3301', 'Yulius Harjono',          'A'),
    ('AIF3302', 'Bambang Riyanto',         'B'),
    ('AIF4401', 'Nathanael Wirawan',       'A'),
    ('AIF4402', 'Clara Wijaya',            'A'),
    ('AIF6767', 'Veronica Sri Moertini',   'A'),
    ('AIF6767', 'Veronica Sri Moertini',   'B'),
    ('AIF7777', 'Pascal Alfadian Nugroho', 'A'),
    ('AIF7777', 'Pascal Alfadian Nugroho', 'B')
) AS v (kode, dosen, kelas)
JOIN mata_kuliah mk ON mk.kode = v.kode
JOIN v_dosen     vd ON vd.nama = v.dosen;

-- ---------------------------------------------------------------------
-- Mata kuliah yang diambil mahasiswa
-- ---------------------------------------------------------------------
INSERT INTO pengambilan_kelas (mahasiswa_id, kelas_id)
SELECT m.id, kk.id
FROM (VALUES
    ('6182401088', 'AIF6767', 'A'), ('6182401083', 'AIF6767', 'A'),
    ('6182401055', 'AIF6767', 'A'), ('6182401077', 'AIF6767', 'A'),
    ('6182401044', 'AIF6767', 'A'), ('6182401024', 'AIF6767', 'A'),
    ('6182401001', 'AIF6767', 'A'),
    ('6182401088', 'AIF7777', 'B'), ('6182401083', 'AIF7777', 'B'),
    ('6182401055', 'AIF7777', 'B'), ('6182401066', 'AIF7777', 'B')
) AS v (npm, kode, kelas)
JOIN mahasiswa    m  ON m.npm = v.npm
JOIN mata_kuliah  mk ON mk.kode = v.kode
JOIN kelas_kuliah kk ON kk.mata_kuliah_id = mk.id AND kk.nama_kelas = v.kelas;

-- ---------------------------------------------------------------------
-- Jadwal kuliah mingguan & jadwal ujian (contoh agar matriks terisi)
-- hari: 1=Senin ... 5=Jumat
-- ---------------------------------------------------------------------
INSERT INTO jadwal_kuliah (kelas_id, hari, jam_mulai, jam_selesai, ruangan_id)
SELECT kk.id, v.hari, v.mulai::TIME, v.selesai::TIME, r.id
FROM (VALUES
    ('AIF6767', 'A', 1, '13:00', '15:00', 'R. Kuliah 09.00.0035 SB Gd.9'),
    ('AIF6767', 'B', 2, '13:00', '15:00', 'R. Kuliah 09.00.0035 SB Gd.9'),
    ('AIF7777', 'A', 3, '10:00', '12:00', 'R. Kuliah 09.00.0034 SB Gd.9'),
    ('AIF7777', 'B', 1, '09:00', '11:00', 'R. Kuliah 09.00.0034 SB Gd.9')
) AS v (kode, kelas, hari, mulai, selesai, ruang)
JOIN mata_kuliah  mk ON mk.kode = v.kode
JOIN kelas_kuliah kk ON kk.mata_kuliah_id = mk.id AND kk.nama_kelas = v.kelas
JOIN ruangan      r  ON r.nama = v.ruang;

INSERT INTO jadwal_ujian (kelas_id, jenis, tanggal, jam_mulai, jam_selesai, ruangan_id)
SELECT kk.id, 'UAS'::jenis_ujian, DATE '2026-12-15', TIME '08:00', TIME '10:00', r.id
FROM mata_kuliah mk
JOIN kelas_kuliah kk ON kk.mata_kuliah_id = mk.id AND kk.nama_kelas = 'B'
JOIN ruangan r ON r.nama = 'R. Kuliah 09.00.0034 SB Gd.9'
WHERE mk.kode = 'AIF7777';

INSERT INTO pengawas_ujian (jadwal_ujian_id, dosen_id)
SELECT ju.id, vd.id
FROM jadwal_ujian ju
CROSS JOIN v_dosen vd
WHERE vd.nama = 'Veronica Sri Moertini';

-- ---------------------------------------------------------------------
-- Tugas besar (taskOptions), kelompok, dan anggota (groupMembers)
-- ---------------------------------------------------------------------
INSERT INTO tugas_besar (kelas_id, judul)
SELECT kk.id, v.judul
FROM (VALUES
    ('AIF6767', 'A', 'Presentasi Tugas Besar Manajemen Proyek Kelas A'),
    ('AIF7777', 'B', 'Presentasi Tugas Besar Rekayasa Perangkat Lunak Kelas B')
) AS v (kode, kelas, judul)
JOIN mata_kuliah  mk ON mk.kode = v.kode
JOIN kelas_kuliah kk ON kk.mata_kuliah_id = mk.id AND kk.nama_kelas = v.kelas;

-- 3 slot kelompok per tugas besar, kuota 4 orang
INSERT INTO kelompok (tugas_besar_id, nomor, kuota)
SELECT tb.id, n, 4
FROM tugas_besar tb
CROSS JOIN generate_series(1, 3) AS n;

INSERT INTO anggota_kelompok (kelompok_id, tugas_besar_id, mahasiswa_id)
SELECT k.id, k.tugas_besar_id, m.id
FROM (VALUES
    ('AIF6767', 1, '6182401088'), ('AIF6767', 1, '6182401083'), ('AIF6767', 1, '6182401055'),
    ('AIF6767', 2, '6182401077'), ('AIF6767', 2, '6182401044'),
    ('AIF6767', 3, '6182401024'), ('AIF6767', 3, '6182401001'),
    ('AIF7777', 3, '6182401088'), ('AIF7777', 3, '6182401083'), ('AIF7777', 3, '6182401055')
) AS v (kode, nomor, npm)
JOIN mata_kuliah  mk ON mk.kode = v.kode
JOIN kelas_kuliah kk ON kk.mata_kuliah_id = mk.id
JOIN tugas_besar  tb ON tb.kelas_id = kk.id          -- hanya kelas yang punya tugas besar
JOIN kelompok     k  ON k.tugas_besar_id = tb.id AND k.nomor = v.nomor
JOIN mahasiswa    m  ON m.npm = v.npm;

-- ---------------------------------------------------------------------
-- Jadwal presentasi (schedules & lecturerRows)
-- ---------------------------------------------------------------------
INSERT INTO jadwal_presentasi (kelompok_id, tanggal, jam_mulai, jam_selesai, ruangan_id, dibuat_oleh_dosen_id)
SELECT k.id, v.tgl::DATE, v.mulai::TIME, v.selesai::TIME, r.id, kk.dosen_id
FROM (VALUES
    ('AIF6767', 1, '2026-12-17', '13:30', '14:30', 'R. Kuliah 09.00.0035 SB Gd.9'),
    ('AIF6767', 2, '2026-12-17', '14:30', '15:30', 'R. Kuliah 09.00.0035 SB Gd.9'),
    ('AIF6767', 3, '2026-12-17', '15:30', '16:30', 'R. Kuliah 09.00.0035 SB Gd.9'),
    ('AIF7777', 3, '2026-12-24', '10:00', '11:00', 'R. Kuliah 09.00.0034 SB Gd.9')
) AS v (kode, nomor, tgl, mulai, selesai, ruang)
JOIN mata_kuliah  mk ON mk.kode = v.kode
JOIN kelas_kuliah kk ON kk.mata_kuliah_id = mk.id
JOIN tugas_besar  tb ON tb.kelas_id = kk.id
JOIN kelompok     k  ON k.tugas_besar_id = tb.id AND k.nomor = v.nomor
JOIN ruangan      r  ON r.nama = v.ruang;

COMMIT;
