-- =====================================================================
-- 01_schema.sql  -  Skema PostgreSQL untuk APJTPB
-- (Aplikasi Pengaturan Jadwal Presentasi Tugas Besar)
--
-- Dijalankan sekali pada database kosong:
--   psql -v ON_ERROR_STOP=1 -U tubesrpl_app -d tubesrpl -f 01_schema.sql
--
-- Minimal PostgreSQL 13 (extension btree_gist bersifat "trusted",
-- jadi pemilik database boleh memasangnya tanpa superuser).
-- =====================================================================

BEGIN;

CREATE EXTENSION IF NOT EXISTS btree_gist;   -- dipakai untuk anti-bentrok ruangan

-- ---------------------------------------------------------------------
-- TIPE ENUM
-- ---------------------------------------------------------------------
CREATE TYPE peran_pengguna AS ENUM ('mahasiswa', 'dosen', 'admin');
CREATE TYPE jenis_ujian    AS ENUM ('UTS', 'UAS');
CREATE TYPE jenis_import   AS ENUM ('mahasiswa', 'dosen', 'jadwal');

-- ---------------------------------------------------------------------
-- 1. AKUN & PROFIL
--    Halaman: login (3 peran), banner profil dashboard mahasiswa/dosen
-- ---------------------------------------------------------------------
CREATE TABLE pengguna (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255)   NOT NULL,
    password_hash VARCHAR(100)   NOT NULL,            -- BCrypt, JANGAN simpan password asli
    nama          VARCHAR(150)   NOT NULL,
    peran         peran_pengguna NOT NULL,
    bahasa        CHAR(2)        NOT NULL DEFAULT 'id' CHECK (bahasa IN ('id', 'en')),
    aktif         BOOLEAN        NOT NULL DEFAULT TRUE,
    dibuat_pada   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_pengguna_email CHECK (position('@' IN email) > 1),
    CONSTRAINT uq_pengguna_id_peran UNIQUE (id, peran)  -- target FK komposit di bawah
);
-- email tidak peka huruf besar/kecil
CREATE UNIQUE INDEX ux_pengguna_email ON pengguna (lower(email));

CREATE TABLE mahasiswa (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pengguna_id   BIGINT         NOT NULL UNIQUE,
    peran         peran_pengguna NOT NULL DEFAULT 'mahasiswa' CHECK (peran = 'mahasiswa'),
    npm           VARCHAR(15)    NOT NULL UNIQUE,
    program_studi VARCHAR(100)   NOT NULL DEFAULT 'Sarjana Informatika',
    angkatan      SMALLINT,
    CONSTRAINT ck_mahasiswa_npm CHECK (npm ~ '^[0-9]{8,15}$'),
    -- menjamin pengguna yang ditautkan memang berperan 'mahasiswa'
    FOREIGN KEY (pengguna_id, peran) REFERENCES pengguna (id, peran) ON DELETE CASCADE
);

CREATE TABLE dosen (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pengguna_id     BIGINT         NOT NULL UNIQUE,
    peran           peran_pengguna NOT NULL DEFAULT 'dosen' CHECK (peran = 'dosen'),
    nidn            VARCHAR(20)    UNIQUE,
    program_studi   VARCHAR(100)   NOT NULL DEFAULT 'Sarjana Informatika',
    tahun_kurikulum SMALLINT,                       -- "Program Studi Sarjana Informatika (2024)"
    FOREIGN KEY (pengguna_id, peran) REFERENCES pengguna (id, peran) ON DELETE CASCADE
);
-- Admin cukup baris di tabel pengguna dengan peran = 'admin'.

-- ---------------------------------------------------------------------
-- 2. AKADEMIK
--    Halaman: Isi Jadwal Mahasiswa (pilih semester & mata kuliah),
--             Pengelolaan Jadwal (admin)
-- ---------------------------------------------------------------------
CREATE TABLE periode_akademik (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama  VARCHAR(30) NOT NULL UNIQUE,              -- mis. '2026/2027 Ganjil'
    aktif BOOLEAN     NOT NULL DEFAULT FALSE
);
-- hanya boleh ada satu periode aktif
CREATE UNIQUE INDEX ux_periode_satu_aktif ON periode_akademik (aktif) WHERE aktif;

CREATE TABLE mata_kuliah (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kode           VARCHAR(10)  NOT NULL UNIQUE,    -- AIF6767
    nama           VARCHAR(150) NOT NULL,
    sks            SMALLINT     NOT NULL DEFAULT 3 CHECK (sks > 0),
    semester_paket SMALLINT     NOT NULL CHECK (semester_paket BETWEEN 1 AND 14)
);

CREATE TABLE ruangan (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama      VARCHAR(100) NOT NULL UNIQUE,         -- 'R. Kuliah 09.00.0035 SB Gd.9'
    kapasitas INT CHECK (kapasitas > 0)
);

-- Mata kuliah yang DIBUKA pada suatu periode: matkul + dosen pengampu + kelas
CREATE TABLE kelas_kuliah (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    periode_id     BIGINT      NOT NULL REFERENCES periode_akademik (id),
    mata_kuliah_id BIGINT      NOT NULL REFERENCES mata_kuliah (id),
    dosen_id       BIGINT      NOT NULL REFERENCES dosen (id),
    nama_kelas     VARCHAR(10) NOT NULL,            -- 'A', 'B'
    UNIQUE (periode_id, mata_kuliah_id, nama_kelas)
);
CREATE INDEX ix_kelas_dosen ON kelas_kuliah (dosen_id);

-- Mata kuliah yang dipilih mahasiswa (tombol "Simpan Jadwal")
CREATE TABLE pengambilan_kelas (
    mahasiswa_id BIGINT      NOT NULL REFERENCES mahasiswa (id)    ON DELETE CASCADE,
    kelas_id     BIGINT      NOT NULL REFERENCES kelas_kuliah (id) ON DELETE CASCADE,
    dipilih_pada TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (mahasiswa_id, kelas_id)
);
CREATE INDEX ix_pengambilan_kelas ON pengambilan_kelas (kelas_id);

-- Jadwal kuliah mingguan (hasil upload admin "Data Jadwal Mata Kuliah")
CREATE TABLE jadwal_kuliah (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kelas_id    BIGINT   NOT NULL REFERENCES kelas_kuliah (id) ON DELETE CASCADE,
    hari        SMALLINT NOT NULL CHECK (hari BETWEEN 1 AND 7),   -- ISO: 1=Senin ... 7=Minggu
    jam_mulai   TIME     NOT NULL,
    jam_selesai TIME     NOT NULL,
    ruangan_id  BIGINT   REFERENCES ruangan (id),
    CONSTRAINT ck_jadwal_kuliah_jam CHECK (jam_selesai > jam_mulai)
);
CREATE INDEX ix_jadwal_kuliah ON jadwal_kuliah (kelas_id, hari);

-- Jadwal ujian + pengawas (sumber status 'exam' & 'guard' pada matriks dosen)
CREATE TABLE jadwal_ujian (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kelas_id    BIGINT       NOT NULL REFERENCES kelas_kuliah (id) ON DELETE CASCADE,
    jenis       jenis_ujian  NOT NULL,
    tanggal     DATE         NOT NULL,
    jam_mulai   TIME         NOT NULL,
    jam_selesai TIME         NOT NULL,
    ruangan_id  BIGINT       REFERENCES ruangan (id),
    CONSTRAINT ck_jadwal_ujian_jam CHECK (jam_selesai > jam_mulai)
);
CREATE INDEX ix_jadwal_ujian_tanggal ON jadwal_ujian (tanggal);

CREATE TABLE pengawas_ujian (
    jadwal_ujian_id BIGINT NOT NULL REFERENCES jadwal_ujian (id) ON DELETE CASCADE,
    dosen_id        BIGINT NOT NULL REFERENCES dosen (id),
    PRIMARY KEY (jadwal_ujian_id, dosen_id)
);

-- ---------------------------------------------------------------------
-- 3. TUGAS BESAR, KELOMPOK, ANGGOTA
--    Halaman: Isi Tugas Besar (JOIN/EDIT), Edit Kelompok (mahasiswa),
--             Kelola Kelompok (dosen)
-- ---------------------------------------------------------------------
CREATE TABLE tugas_besar (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kelas_id    BIGINT       NOT NULL REFERENCES kelas_kuliah (id) ON DELETE CASCADE,
    judul       VARCHAR(200) NOT NULL,      -- 'Presentasi Tugas Besar Manajemen Proyek Kelas A'
    dibuat_pada TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (kelas_id, judul)
);

CREATE TABLE kelompok (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tugas_besar_id  BIGINT   NOT NULL REFERENCES tugas_besar (id) ON DELETE CASCADE,
    nomor           SMALLINT NOT NULL CHECK (nomor > 0),           -- 'Kelompok 01'
    kuota           SMALLINT NOT NULL DEFAULT 4 CHECK (kuota BETWEEN 1 AND 10),
    UNIQUE (tugas_besar_id, nomor),
    UNIQUE (id, tugas_besar_id)             -- target FK komposit anggota_kelompok
);

CREATE TABLE anggota_kelompok (
    kelompok_id    BIGINT      NOT NULL,
    tugas_besar_id BIGINT      NOT NULL,    -- salinan dari kelompok, untuk aturan "1 kelompok per tugas besar"
    mahasiswa_id   BIGINT      NOT NULL REFERENCES mahasiswa (id) ON DELETE CASCADE,
    bergabung_pada TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (kelompok_id, mahasiswa_id),
    -- satu mahasiswa hanya boleh di SATU kelompok untuk setiap tugas besar
    CONSTRAINT uq_satu_kelompok_per_tugas UNIQUE (tugas_besar_id, mahasiswa_id),
    FOREIGN KEY (kelompok_id, tugas_besar_id)
        REFERENCES kelompok (id, tugas_besar_id) ON DELETE CASCADE
);
CREATE INDEX ix_anggota_mahasiswa ON anggota_kelompok (mahasiswa_id);

-- Kuota: anggota tidak boleh melebihi kuota kelompok
CREATE OR REPLACE FUNCTION fn_cek_kuota_anggota() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_kuota  SMALLINT;
    v_terisi INT;
BEGIN
    -- kunci baris kelompok agar dua mahasiswa yang JOIN bersamaan tidak sama-sama lolos
    SELECT kuota INTO v_kuota FROM kelompok WHERE id = NEW.kelompok_id FOR UPDATE;
    SELECT count(*) INTO v_terisi FROM anggota_kelompok WHERE kelompok_id = NEW.kelompok_id;
    IF v_terisi >= v_kuota THEN
        RAISE EXCEPTION 'Kuota kelompok % sudah penuh (% / %)', NEW.kelompok_id, v_terisi, v_kuota
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_kuota_anggota
    BEFORE INSERT ON anggota_kelompok
    FOR EACH ROW EXECUTE FUNCTION fn_cek_kuota_anggota();

-- Kuota tidak boleh diturunkan di bawah jumlah anggota saat ini
CREATE OR REPLACE FUNCTION fn_cek_kuota_turun() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_terisi INT;
BEGIN
    SELECT count(*) INTO v_terisi FROM anggota_kelompok WHERE kelompok_id = NEW.id;
    IF v_terisi > NEW.kuota THEN
        RAISE EXCEPTION 'Kuota % lebih kecil dari jumlah anggota saat ini (%)', NEW.kuota, v_terisi
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_kuota_turun
    BEFORE UPDATE OF kuota ON kelompok
    FOR EACH ROW EXECUTE FUNCTION fn_cek_kuota_turun();

-- ---------------------------------------------------------------------
-- 4. JADWAL PRESENTASI
--    Halaman: Penjadwalan Presentasi (dosen), dashboard mahasiswa & dosen
-- ---------------------------------------------------------------------
CREATE TABLE jadwal_presentasi (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kelompok_id          BIGINT      NOT NULL UNIQUE REFERENCES kelompok (id) ON DELETE CASCADE,
    tanggal              DATE        NOT NULL,
    jam_mulai            TIME        NOT NULL,
    jam_selesai          TIME        NOT NULL,
    ruangan_id           BIGINT      NOT NULL REFERENCES ruangan (id),
    dibuat_oleh_dosen_id BIGINT      NOT NULL REFERENCES dosen (id),
    dibuat_pada          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_presentasi_jam CHECK (jam_selesai > jam_mulai),
    -- satu ruangan tidak boleh dipakai dua presentasi pada waktu yang beririsan
    CONSTRAINT ex_presentasi_ruangan EXCLUDE USING gist (
        ruangan_id WITH =,
        (tsrange(tanggal + jam_mulai, tanggal + jam_selesai)) WITH &&
    )
);
CREATE INDEX ix_presentasi_tanggal ON jadwal_presentasi (tanggal);

-- ---------------------------------------------------------------------
-- 5. RIWAYAT IMPORT EXCEL (halaman Pengelolaan Data & Jadwal - admin)
-- ---------------------------------------------------------------------
CREATE TABLE riwayat_import (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    jenis        jenis_import NOT NULL,
    nama_file    VARCHAR(255) NOT NULL,
    jumlah_baris INT          NOT NULL DEFAULT 0,
    status       VARCHAR(10)  NOT NULL CHECK (status IN ('berhasil', 'gagal')),
    pesan        TEXT,
    diimpor_oleh BIGINT       REFERENCES pengguna (id) ON DELETE SET NULL,
    waktu        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- 6. VIEW untuk mempermudah query di backend
-- ---------------------------------------------------------------------
CREATE VIEW v_mahasiswa AS
SELECT m.id, m.pengguna_id, m.npm, p.nama, p.email, m.program_studi, m.angkatan
FROM mahasiswa m
JOIN pengguna p ON p.id = m.pengguna_id;

CREATE VIEW v_dosen AS
SELECT d.id, d.pengguna_id, d.nidn, p.nama, p.email, d.program_studi, d.tahun_kurikulum
FROM dosen d
JOIN pengguna p ON p.id = d.pengguna_id;

-- Satu baris per jadwal presentasi, lengkap dengan anggota kelompok.
-- Dipakai: dashboard mahasiswa (filter anggota) & dashboard dosen (filter dosen_id).
CREATE VIEW v_jadwal_presentasi AS
SELECT jp.id            AS jadwal_id,
       k.id             AS kelompok_id,
       k.nomor          AS kelompok_nomor,
       tb.id            AS tugas_besar_id,
       tb.judul,
       kk.id            AS kelas_id,
       mk.kode          AS kode_mk,
       mk.nama          AS nama_mk,
       kk.nama_kelas,
       d.id             AS dosen_id,
       pd.nama          AS nama_dosen,
       jp.tanggal,
       jp.jam_mulai,
       jp.jam_selesai,
       (EXTRACT(EPOCH FROM (jp.jam_selesai - jp.jam_mulai)) / 60)::INT AS durasi_menit,
       r.nama           AS ruangan,
       ARRAY(
           SELECT p.nama || ' (' || m.npm || ')'
           FROM anggota_kelompok ak
           JOIN mahasiswa m ON m.id = ak.mahasiswa_id
           JOIN pengguna  p ON p.id = m.pengguna_id
           WHERE ak.kelompok_id = k.id
           ORDER BY p.nama
       ) AS anggota
FROM jadwal_presentasi jp
JOIN kelompok     k  ON k.id  = jp.kelompok_id
JOIN tugas_besar  tb ON tb.id = k.tugas_besar_id
JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
JOIN mata_kuliah  mk ON mk.id = kk.mata_kuliah_id
JOIN dosen        d  ON d.id  = kk.dosen_id
JOIN pengguna     pd ON pd.id = d.pengguna_id
JOIN ruangan      r  ON r.id  = jp.ruangan_id;

-- ---------------------------------------------------------------------
-- 7. MATRIKS KETERSEDIAAN WAKTU (halaman /dosen/matriks)
--    Mengembalikan 5 hari (Senin-Jumat) x slot 1 jam (08.00 - 18.00)
--    status: 'free' | 'student' | 'exam' | 'teach' | 'guard'
--    (sama dengan nilai matrixSlots di js/data/dosen-jadwal.js)
--    Prioritas bila beririsan: exam > student > guard > teach
--    p_senin = tanggal hari Senin pada minggu yang dianalisis
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_matriks_ketersediaan(p_kelompok_id BIGINT, p_senin DATE)
RETURNS TABLE (tgl DATE, mulai TIME, selesai TIME, status TEXT)
LANGUAGE sql STABLE AS $$
    WITH info AS (
        SELECT kk.dosen_id, kk.periode_id
        FROM kelompok k
        JOIN tugas_besar  tb ON tb.id = k.tugas_besar_id
        JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
        WHERE k.id = p_kelompok_id
    ),
    anggota AS (
        SELECT mahasiswa_id FROM anggota_kelompok WHERE kelompok_id = p_kelompok_id
    ),
    slot AS (
        SELECT p_senin + d AS tanggal,
               make_time(h, 0, 0)     AS jam_mulai,
               make_time(h + 1, 0, 0) AS jam_selesai
        FROM generate_series(0, 4) AS d,
             generate_series(8, 17) AS h
    )
    SELECT s.tanggal, s.jam_mulai, s.jam_selesai,
           CASE
               WHEN EXISTS (  -- mahasiswa kelompok punya ujian
                    SELECT 1 FROM jadwal_ujian ju
                    JOIN pengambilan_kelas pk ON pk.kelas_id = ju.kelas_id
                    WHERE pk.mahasiswa_id IN (SELECT mahasiswa_id FROM anggota)
                      AND ju.tanggal = s.tanggal
                      AND ju.jam_mulai < s.jam_selesai AND ju.jam_selesai > s.jam_mulai
               ) THEN 'exam'
               WHEN EXISTS (  -- mahasiswa kelompok sedang kuliah
                    SELECT 1 FROM jadwal_kuliah jk
                    JOIN kelas_kuliah kk ON kk.id = jk.kelas_id
                    JOIN pengambilan_kelas pk ON pk.kelas_id = kk.id
                    WHERE pk.mahasiswa_id IN (SELECT mahasiswa_id FROM anggota)
                      AND kk.periode_id = (SELECT periode_id FROM info)
                      AND jk.hari = EXTRACT(ISODOW FROM s.tanggal)::INT
                      AND jk.jam_mulai < s.jam_selesai AND jk.jam_selesai > s.jam_mulai
               ) THEN 'student'
               WHEN EXISTS (  -- dosen mengawas ujian
                    SELECT 1 FROM pengawas_ujian pu
                    JOIN jadwal_ujian ju ON ju.id = pu.jadwal_ujian_id
                    WHERE pu.dosen_id = (SELECT dosen_id FROM info)
                      AND ju.tanggal = s.tanggal
                      AND ju.jam_mulai < s.jam_selesai AND ju.jam_selesai > s.jam_mulai
               ) THEN 'guard'
               WHEN EXISTS (  -- dosen mengajar
                    SELECT 1 FROM jadwal_kuliah jk
                    JOIN kelas_kuliah kk ON kk.id = jk.kelas_id
                    WHERE kk.dosen_id = (SELECT dosen_id FROM info)
                      AND kk.periode_id = (SELECT periode_id FROM info)
                      AND jk.hari = EXTRACT(ISODOW FROM s.tanggal)::INT
                      AND jk.jam_mulai < s.jam_selesai AND jk.jam_selesai > s.jam_mulai
               ) THEN 'teach'
               ELSE 'free'
           END AS status
    FROM slot s
    ORDER BY s.tanggal, s.jam_mulai;
$$;

COMMIT;
