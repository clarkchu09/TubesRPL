-- =====================================================================
-- 03_query_contoh.sql  -  Query per halaman aplikasi (bahan untuk backend)
-- sekaligus uji verifikasi setelah 01_schema.sql dan 02_seed.sql dijalankan.
--
--   psql -U tubesrpl_app -d tubesrpl -f 03_query_contoh.sql
--
-- Query yang mengubah data dibungkus BEGIN ... ROLLBACK sehingga aman
-- dijalankan berulang kali. Nilai pada WHERE (email, NPM, dst.) di backend
-- diganti parameter "?" pada JdbcTemplate.
-- =====================================================================

\echo '=== 1. LOGIN (semua peran): ambil hash lalu cocokkan dengan BCrypt di Java'
SELECT id, nama, peran, password_hash
FROM pengguna
WHERE lower(email) = lower('bibii.andiani@example.com')
  AND peran = 'mahasiswa'          -- peran dari URL /login/mahasiswa | /login/dosen | admin
  AND aktif;

\echo '=== 2. DASHBOARD MAHASISWA: banner profil'
SELECT nama, npm, program_studi
FROM v_mahasiswa
WHERE email = 'bibii.andiani@example.com';

\echo '=== 3. DASHBOARD MAHASISWA: jadwal presentasi hari ini & mendatang'
SELECT v.kelompok_nomor, v.kode_mk, v.nama_mk, v.judul,
       v.tanggal, v.jam_mulai, v.jam_selesai, v.durasi_menit,
       v.ruangan, v.nama_dosen, v.anggota
FROM v_jadwal_presentasi v
WHERE v.tanggal >= current_date
  AND EXISTS (SELECT 1
              FROM anggota_kelompok ak
              JOIN mahasiswa m ON m.id = ak.mahasiswa_id
              WHERE ak.kelompok_id = v.kelompok_id AND m.npm = '6182401088')
ORDER BY v.tanggal, v.jam_mulai;

\echo '=== 4. ISI JADWAL MAHASISWA: daftar kelas semester 5 + status tercentang'
SELECT mk.kode, mk.nama AS mata_kuliah, pd.nama AS dosen_pengampu, kk.nama_kelas,
       kk.id AS kelas_id,
       EXISTS (SELECT 1 FROM pengambilan_kelas pk
               WHERE pk.kelas_id = kk.id
                 AND pk.mahasiswa_id = (SELECT id FROM mahasiswa WHERE npm = '6182401088')) AS dipilih
FROM kelas_kuliah kk
JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
JOIN dosen d        ON d.id  = kk.dosen_id
JOIN pengguna pd    ON pd.id = d.pengguna_id
WHERE kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
  AND mk.semester_paket = 5
ORDER BY mk.kode, kk.nama_kelas;

\echo '=== 5. ISI JADWAL MAHASISWA: tombol "Simpan Jadwal" (hapus lalu simpan ulang satu semester)'
BEGIN;
DELETE FROM pengambilan_kelas
WHERE mahasiswa_id = (SELECT id FROM mahasiswa WHERE npm = '6182401088')
  AND kelas_id IN (SELECT kk.id FROM kelas_kuliah kk
                   JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
                   WHERE mk.semester_paket = 5);
INSERT INTO pengambilan_kelas (mahasiswa_id, kelas_id)
SELECT (SELECT id FROM mahasiswa WHERE npm = '6182401088'), kk.id
FROM kelas_kuliah kk JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
WHERE mk.kode = 'AIF6767' AND kk.nama_kelas = 'A'
ON CONFLICT DO NOTHING;
SELECT count(*) AS kelas_diambil_setelah_simpan
FROM pengambilan_kelas
WHERE mahasiswa_id = (SELECT id FROM mahasiswa WHERE npm = '6182401088');
ROLLBACK;

\echo '=== 6. ISI TUGAS BESAR: dropdown tugas besar yang bisa dipilih mahasiswa'
SELECT tb.id, tb.judul
FROM tugas_besar tb
JOIN pengambilan_kelas pk ON pk.kelas_id = tb.kelas_id
WHERE pk.mahasiswa_id = (SELECT id FROM mahasiswa WHERE npm = '6182401088')
ORDER BY tb.judul;

\echo '=== 7. ISI TUGAS BESAR: kartu kelompok tersedia (JOIN / EDIT / disabled)'
SELECT k.id AS kelompok_id, k.nomor, k.kuota,
       ARRAY(SELECT p.nama || ' (' || m.npm || ')'
             FROM anggota_kelompok a
             JOIN mahasiswa m ON m.id = a.mahasiswa_id
             JOIN pengguna  p ON p.id = m.pengguna_id
             WHERE a.kelompok_id = k.id ORDER BY p.nama) AS anggota,
       EXISTS (SELECT 1 FROM anggota_kelompok a
               WHERE a.kelompok_id = k.id
                 AND a.mahasiswa_id = (SELECT id FROM mahasiswa WHERE npm = '6182401088')) AS saya_di_sini,
       EXISTS (SELECT 1 FROM anggota_kelompok a
               WHERE a.tugas_besar_id = tb.id
                 AND a.mahasiswa_id = (SELECT id FROM mahasiswa WHERE npm = '6182401088')) AS saya_sudah_join
FROM tugas_besar tb
JOIN kelompok k ON k.tugas_besar_id = tb.id
WHERE tb.judul = 'Presentasi Tugas Besar Manajemen Proyek Kelas A'
ORDER BY k.nomor;

\echo '=== 8. ISI TUGAS BESAR: tombol JOIN (Nadia masuk Kelompok 02 Manajemen Proyek)'
BEGIN;
INSERT INTO anggota_kelompok (kelompok_id, tugas_besar_id, mahasiswa_id)
SELECT k.id, k.tugas_besar_id, (SELECT id FROM mahasiswa WHERE npm = '6182401066')
FROM kelompok k
JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
WHERE tb.judul = 'Presentasi Tugas Besar Manajemen Proyek Kelas A' AND k.nomor = 2;
SELECT k.nomor, count(*) AS terisi, k.kuota
FROM kelompok k JOIN anggota_kelompok a ON a.kelompok_id = k.id
WHERE k.nomor = 2 GROUP BY k.id;
ROLLBACK;
-- Uji manual (harus GAGAL): JOIN kelompok lain pada tugas besar yang sama
-- => melanggar uq_satu_kelompok_per_tugas; JOIN kelompok penuh => 'Kuota kelompok ... sudah penuh'.

\echo '=== 9. DASHBOARD DOSEN: jadwal presentasi dengan pagination (3 baris/halaman)'
SELECT kode_mk || ' • ' || nama_mk AS mata_kuliah, judul, ruangan,
       'Kelompok ' || lpad(kelompok_nomor::TEXT, 2, '0') AS kelompok,
       tanggal, jam_mulai, jam_selesai, durasi_menit
FROM v_jadwal_presentasi
WHERE nama_dosen = 'Veronica Sri Moertini'
ORDER BY tanggal, jam_mulai
LIMIT 3 OFFSET 0;          -- OFFSET = (halaman - 1) * 3

SELECT count(*) AS total_data
FROM v_jadwal_presentasi WHERE nama_dosen = 'Veronica Sri Moertini';

\echo '=== 10. KELOLA KELOMPOK (dosen): kelompok + anggota + kuota untuk satu tugas besar'
SELECT k.nomor, k.kuota, count(a.mahasiswa_id) AS terisi,
       coalesce(array_agg(p.nama || ' (' || m.npm || ')' ORDER BY p.nama)
                FILTER (WHERE m.id IS NOT NULL), '{}') AS anggota
FROM tugas_besar tb
JOIN kelompok k              ON k.tugas_besar_id = tb.id
LEFT JOIN anggota_kelompok a ON a.kelompok_id = k.id
LEFT JOIN mahasiswa m        ON m.id = a.mahasiswa_id
LEFT JOIN pengguna p         ON p.id = m.pengguna_id
WHERE tb.judul = 'Presentasi Tugas Besar Manajemen Proyek Kelas A'
GROUP BY k.id
ORDER BY k.nomor;

\echo '=== 11. KELOLA KELOMPOK: dropdown "+ Cari & Tambah Mahasiswa" (belum punya kelompok)'
SELECT v.npm, v.nama
FROM v_mahasiswa v
JOIN pengambilan_kelas pk ON pk.mahasiswa_id = v.id
JOIN tugas_besar tb       ON tb.kelas_id = pk.kelas_id
WHERE tb.judul = 'Presentasi Tugas Besar Manajemen Proyek Kelas A'
  AND NOT EXISTS (SELECT 1 FROM anggota_kelompok a
                  WHERE a.tugas_besar_id = tb.id AND a.mahasiswa_id = v.id)
ORDER BY v.nama;

\echo '=== 12. KELOLA KELOMPOK: "Buat Slot Kelompok" & ubah kuota'
BEGIN;
INSERT INTO kelompok (tugas_besar_id, nomor, kuota)
SELECT tb.id, coalesce(max(k.nomor), 0) + 1, 4
FROM tugas_besar tb LEFT JOIN kelompok k ON k.tugas_besar_id = tb.id
WHERE tb.judul = 'Presentasi Tugas Besar Manajemen Proyek Kelas A'
GROUP BY tb.id;
SELECT nomor, kuota FROM kelompok
WHERE tugas_besar_id = (SELECT id FROM tugas_besar WHERE judul LIKE '%Manajemen Proyek%')
ORDER BY nomor;
ROLLBACK;
-- Uji manual (harus GAGAL): UPDATE kelompok SET kuota = 1 WHERE nomor = 1 ...
-- => 'Kuota 1 lebih kecil dari jumlah anggota saat ini'.

\echo '=== 13. MATRIKS KETERSEDIAAN: hasil mentah untuk Kelompok 01 pekan 14 Des 2026'
SELECT * FROM fn_matriks_ketersediaan(
    (SELECT k.id FROM kelompok k JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
     WHERE tb.judul LIKE '%Manajemen Proyek%' AND k.nomor = 1),
    DATE '2026-12-14')
WHERE status <> 'free';

\echo '=== 14. MATRIKS KETERSEDIAAN: bentuk tabel (baris = jam, kolom = hari)'
SELECT mulai, selesai,
       max(status) FILTER (WHERE EXTRACT(ISODOW FROM tgl) = 1) AS senin,
       max(status) FILTER (WHERE EXTRACT(ISODOW FROM tgl) = 2) AS selasa,
       max(status) FILTER (WHERE EXTRACT(ISODOW FROM tgl) = 3) AS rabu,
       max(status) FILTER (WHERE EXTRACT(ISODOW FROM tgl) = 4) AS kamis,
       max(status) FILTER (WHERE EXTRACT(ISODOW FROM tgl) = 5) AS jumat
FROM fn_matriks_ketersediaan(
    (SELECT k.id FROM kelompok k JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
     WHERE tb.judul LIKE '%Manajemen Proyek%' AND k.nomor = 1),
    DATE '2026-12-14')
GROUP BY mulai, selesai
ORDER BY mulai;

\echo '=== 15. PENJADWALAN PRESENTASI: tombol "Buat Jadwal" (Kelompok 02 RPL)'
BEGIN;
INSERT INTO jadwal_presentasi (kelompok_id, tanggal, jam_mulai, jam_selesai, ruangan_id, dibuat_oleh_dosen_id)
SELECT k.id, DATE '2026-12-24', TIME '13:30', TIME '14:30',
       (SELECT id FROM ruangan WHERE nama = 'AG2U.06.05-06'),
       kk.dosen_id
FROM kelompok k
JOIN tugas_besar tb  ON tb.id = k.tugas_besar_id
JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
WHERE tb.judul LIKE '%Rekayasa Perangkat Lunak%' AND k.nomor = 2;
SELECT kelompok_nomor, tanggal, jam_mulai, jam_selesai, ruangan
FROM v_jadwal_presentasi WHERE kode_mk = 'AIF7777' ORDER BY tanggal, jam_mulai;
ROLLBACK;
-- Uji manual (harus GAGAL): jadwalkan dua kelompok di ruangan & jam yang beririsan
-- => melanggar ex_presentasi_ruangan.

\echo '=== 16. ADMIN: contoh upsert hasil import Excel "Data Mahasiswa"'
-- Kolom Excel yang disarankan: npm, nama, email, angkatan. Backend mengirim tiap baris
-- (sudah terbaca SheetJS) lalu menjalankan ini dalam satu transaksi.
BEGIN;
WITH baris (npm, nama, email, angkatan, password_hash) AS (
    VALUES ('6182401099', 'Mahasiswa Baru', 'mahasiswa.baru@example.com', 2024,
            crypt('password123', gen_salt('bf', 10)))
),
akun AS (
    INSERT INTO pengguna (email, password_hash, nama, peran)
    SELECT email, password_hash, nama, 'mahasiswa'::peran_pengguna FROM baris
    ON CONFLICT ((lower(email))) DO UPDATE SET nama = EXCLUDED.nama
    RETURNING id, email
)
INSERT INTO mahasiswa (pengguna_id, npm, angkatan)
SELECT akun.id, b.npm, b.angkatan FROM akun JOIN baris b ON b.email = akun.email
ON CONFLICT (npm) DO UPDATE SET angkatan = EXCLUDED.angkatan;

INSERT INTO riwayat_import (jenis, nama_file, jumlah_baris, status, diimpor_oleh)
VALUES ('mahasiswa', 'data_mahasiswa.xlsx', 1, 'berhasil',
        (SELECT id FROM pengguna WHERE email = 'admin@example.com'));
SELECT npm, nama FROM v_mahasiswa WHERE npm = '6182401099';
ROLLBACK;
