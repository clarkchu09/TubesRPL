-- 00_reset.sql: hapus database lama dan buat database kosong.
-- Dijalankan lewat reset-db.bat (terhubung ke database "postgres", bukan ke database yang dihapus).
-- PERINGATAN: DROP DATABASE menghapus semua data di dalamnya secara permanen.

DROP DATABASE IF EXISTS tubesrpl WITH (FORCE);
DROP DATABASE IF EXISTS "TubesRPL" WITH (FORCE);

-- Nama persis sama dengan spring.datasource.url di application.properties (huruf besar/kecil dibedakan)
CREATE DATABASE "TubesRPL" OWNER postgres ENCODING 'UTF8';
