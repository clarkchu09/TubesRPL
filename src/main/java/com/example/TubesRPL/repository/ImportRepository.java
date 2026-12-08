package com.example.TubesRPL.repository;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class ImportRepository {

	private static final Map<String, Integer> HARI = Map.of("senin", 1, "selasa", 2, "rabu", 3, "kamis", 4,
			"jumat", 5, "sabtu", 6, "minggu", 7);
	private static final Pattern JAM = Pattern.compile("^(\\d{1,2})[:.](\\d{2})");

	private final JdbcTemplate jdbc;
	private final PasswordEncoder encoder;
	private final String passwordAwal;

	public ImportRepository(JdbcTemplate jdbc, PasswordEncoder encoder,
			@Value("${app.password-awal:Ganti-Saya-123}") String passwordAwal) {
		this.jdbc = jdbc;
		this.encoder = encoder;
		this.passwordAwal = passwordAwal;
	}

	// ---------- helper ----------
	private static ResponseStatusException salah(int no, String pesan) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Baris data ke-" + no + ": " + pesan);
	}

	/** Nama kolom dibuat huruf kecil, spasi -> "_" ("Program Studi" -> "program_studi"). */
	private static Map<String, String> normal(Map<String, Object> b) {
		Map<String, String> m = new HashMap<>();
		b.forEach((k, v) -> m.put(k.trim().toLowerCase().replaceAll("\\s+", "_"), v == null ? "" : String.valueOf(v).trim()));
		return m;
	}

	private static String wajib(Map<String, String> r, int no, String kolom) {
		String v = r.getOrDefault(kolom, "");
		if (v.isEmpty()) {
			throw salah(no, "kolom '" + kolom + "' kosong");
		}
		return v;
	}

	private static LocalTime waktu(String teks, int no, String kolom) {
		Matcher m = JAM.matcher(teks == null ? "" : teks.trim());
		if (!m.find()) {
			throw salah(no, "kolom '" + kolom + "' bukan jam yang valid (contoh 13:00)");
		}
		try {
			return LocalTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
		} catch (DateTimeException e) {
			throw salah(no, "kolom '" + kolom + "' bukan jam yang valid");
		}
	}

	private static int hari(String teks, int no) {
		String t = teks.trim().toLowerCase();
		Integer h = HARI.get(t);
		if (h == null && t.matches("[1-7]")) {
			h = Integer.parseInt(t);
		}
		if (h == null) {
			throw salah(no, "kolom 'hari' harus Senin..Minggu atau 1..7");
		}
		return h;
	}

	// ---------- import ----------
	/** Kolom: nama, email, npm, [angkatan], [program_studi] */
	@Transactional
	public int mahasiswa(List<Map<String, Object>> baris) {
		String hash = encoder.encode(passwordAwal);
		int no = 0;
		for (Map<String, Object> b : baris) {
			no++;
			Map<String, String> r = normal(b);
			String nama = wajib(r, no, "nama");
			String email = wajib(r, no, "email");
			String npm = wajib(r, no, "npm");
			try {
				Long pid = jdbc.queryForObject(
						"INSERT INTO pengguna (email, password_hash, nama, peran) VALUES (?, ?, ?, 'mahasiswa') RETURNING id",
						Long.class, email, hash, nama);
				jdbc.update("""
						INSERT INTO mahasiswa (pengguna_id, npm, program_studi, angkatan)
						VALUES (?, ?, COALESCE(NULLIF(?, ''), 'Sarjana Informatika'), NULLIF(?, '')::smallint)
						""", pid, npm, r.getOrDefault("program_studi", ""), r.getOrDefault("angkatan", ""));
			} catch (DataIntegrityViolationException e) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Baris data ke-" + no + ": email/NPM sudah terdaftar atau formatnya tidak valid");
			}
		}
		return no;
	}

	/** Kolom: nama, email, [nidn], [tahun_kurikulum], [program_studi] */
	@Transactional
	public int dosen(List<Map<String, Object>> baris) {
		String hash = encoder.encode(passwordAwal);
		int no = 0;
		for (Map<String, Object> b : baris) {
			no++;
			Map<String, String> r = normal(b);
			String nama = wajib(r, no, "nama");
			String email = wajib(r, no, "email");
			try {
				Long pid = jdbc.queryForObject(
						"INSERT INTO pengguna (email, password_hash, nama, peran) VALUES (?, ?, ?, 'dosen') RETURNING id",
						Long.class, email, hash, nama);
				jdbc.update("""
						INSERT INTO dosen (pengguna_id, nidn, program_studi, tahun_kurikulum)
						VALUES (?, NULLIF(?, ''), COALESCE(NULLIF(?, ''), 'Sarjana Informatika'), NULLIF(?, '')::smallint)
						""", pid, r.getOrDefault("nidn", ""), r.getOrDefault("program_studi", ""),
						r.getOrDefault("tahun_kurikulum", ""));
			} catch (DataIntegrityViolationException e) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Baris data ke-" + no + ": email/NIDN sudah terdaftar atau formatnya tidak valid");
			}
		}
		return no;
	}

	/** Kolom: kode_mk, kelas, hari, jam_mulai, jam_selesai, ruangan. Jadwal lama kelas yang ada di file diganti. */
	@Transactional
	public int jadwal(List<Map<String, Object>> baris) {
		Set<Long> sudahDihapus = new HashSet<>();
		int no = 0;
		for (Map<String, Object> b : baris) {
			no++;
			Map<String, String> r = normal(b);
			String kode = wajib(r, no, "kode_mk");
			String namaKelas = wajib(r, no, "kelas");
			int h = hari(wajib(r, no, "hari"), no);
			LocalTime mulai = waktu(r.get("jam_mulai"), no, "jam_mulai");
			LocalTime selesai = waktu(r.get("jam_selesai"), no, "jam_selesai");

			List<Long> kelas = jdbc.query("""
					SELECT kk.id FROM kelas_kuliah kk JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
					WHERE mk.kode = ? AND upper(kk.nama_kelas) = upper(?)
					  AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
					""", (rs, i) -> rs.getLong(1), kode, namaKelas);
			if (kelas.isEmpty()) {
				throw salah(no, "kelas " + kode + " " + namaKelas + " tidak ditemukan di periode aktif");
			}
			long kelasId = kelas.get(0);
			if (sudahDihapus.add(kelasId)) {
				jdbc.update("DELETE FROM jadwal_kuliah WHERE kelas_id = ?", kelasId);
			}
			Long ruanganId = cariRuangan(r.getOrDefault("ruangan", ""));
			try {
				jdbc.update("""
						INSERT INTO jadwal_kuliah (kelas_id, hari, jam_mulai, jam_selesai, ruangan_id)
						VALUES (?, ?, ?, ?, ?)
						""", kelasId, h, mulai, selesai, ruanganId);
			} catch (DataIntegrityViolationException e) {
				throw salah(no, "jam selesai harus setelah jam mulai");
			}
		}
		return no;
	}

	private Long cariRuangan(String nama) {
		if (nama.isEmpty()) {
			return null;
		}
		List<Long> ada = jdbc.query("SELECT id FROM ruangan WHERE lower(nama) = lower(?)", (rs, i) -> rs.getLong(1), nama);
		if (!ada.isEmpty()) {
			return ada.get(0);
		}
		return jdbc.queryForObject("INSERT INTO ruangan (nama) VALUES (?) RETURNING id", Long.class, nama);
	}

	/** Dipanggil di luar transaksi import, supaya catatan "gagal" tetap tersimpan. */
	public void catat(String jenis, String namaFile, int jumlah, String status, String pesan, long penggunaId) {
		jdbc.update("""
				INSERT INTO riwayat_import (jenis, nama_file, jumlah_baris, status, pesan, diimpor_oleh)
				VALUES (?::jenis_import, ?, ?, ?, ?, ?)
				""", jenis, namaFile, jumlah, status, pesan, penggunaId);
	}
}