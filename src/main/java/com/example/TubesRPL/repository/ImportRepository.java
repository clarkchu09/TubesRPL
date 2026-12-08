package com.example.TubesRPL.repository;

import java.time.DateTimeException;
import java.time.LocalDate;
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
	// format tanggal untuk import jadwal ujian
	private static final Pattern TGL_ISO = Pattern.compile("^(\\d{4})-(\\d{1,2})-(\\d{1,2})");
	private static final Pattern TGL_ANGKA = Pattern.compile("^(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{2}|\\d{4})$");
	private static final Pattern TGL_TEKS = Pattern.compile("^(?:[a-z]+,\\s*)?(\\d{1,2})\\s+([a-z]+)\\.?\\s+(\\d{4})$");
	private static final Map<String, Integer> BULAN = Map.ofEntries(
			Map.entry("jan", 1), Map.entry("januari", 1), Map.entry("january", 1),
			Map.entry("feb", 2), Map.entry("februari", 2), Map.entry("february", 2),
			Map.entry("mar", 3), Map.entry("maret", 3), Map.entry("march", 3),
			Map.entry("apr", 4), Map.entry("april", 4),
			Map.entry("mei", 5), Map.entry("may", 5),
			Map.entry("jun", 6), Map.entry("juni", 6), Map.entry("june", 6),
			Map.entry("jul", 7), Map.entry("juli", 7), Map.entry("july", 7),
			Map.entry("agu", 8), Map.entry("agt", 8), Map.entry("agustus", 8), Map.entry("aug", 8), Map.entry("august", 8),
			Map.entry("sep", 9), Map.entry("sept", 9), Map.entry("september", 9),
			Map.entry("okt", 10), Map.entry("oktober", 10), Map.entry("oct", 10), Map.entry("october", 10),
			Map.entry("nov", 11), Map.entry("november", 11),
			Map.entry("des", 12), Map.entry("desember", 12), Map.entry("dec", 12), Map.entry("december", 12));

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
	/** Hasil import mahasiswa/dosen: jumlah akun yang ditambah dan yang diperbarui. */
	public record Hasil(int baru, int diperbarui) {
		public int total() {
			return baru + diperbarui;
		}
	}

	private static final int PASSWORD_MIN = 8;

	/**
	 * Hash password dari kolom opsional "password". Kosong = null (akun lama: password tidak diubah,
	 * akun baru: password awal). Password yang sama dalam satu file cukup di-hash sekali.
	 */
	private String hashPassword(Map<String, String> r, int no, Map<String, String> cache) {
		String pw = r.getOrDefault("password", "");
		if (pw.isEmpty()) {
			return null;
		}
		if (pw.length() < PASSWORD_MIN) {
			throw salah(no, "kolom 'password' minimal " + PASSWORD_MIN + " karakter (kosongkan jika tidak diganti)");
		}
		return cache.computeIfAbsent(pw, encoder::encode);
	}

	/** pengguna_id hasil query pertama yang menemukan sesuatu, atau null. */
	private Long cariPengguna(String sql, String nilai) {
		if (nilai.isEmpty()) {
			return null;
		}
		List<Long> ada = jdbc.query(sql, (rs, i) -> rs.getLong(1), nilai);
		return ada.isEmpty() ? null : ada.get(0);
	}

	/**
	 * Kolom: nama, email, npm, [angkatan], [program_studi], [password].
	 * Mahasiswa yang sudah terdaftar (dicari lewat NPM, lalu lewat email) DIPERBARUI, bukan ditolak:
	 * nama, email, NPM, dan password (jika kolom password diisi) diganti; angkatan & program studi
	 * diganti jika diisi. Yang belum terdaftar ditambahkan dengan password dari kolom password,
	 * atau password awal (app.password-awal) jika kosong.
	 */
	@Transactional
	public Hasil mahasiswa(List<Map<String, Object>> baris) {
		String hashAwal = encoder.encode(passwordAwal);
		Map<String, String> cache = new HashMap<>();
		int no = 0;
		int baru = 0;
		int diperbarui = 0;
		for (Map<String, Object> b : baris) {
			no++;
			Map<String, String> r = normal(b);
			String nama = wajib(r, no, "nama");
			String email = wajib(r, no, "email");
			String npm = wajib(r, no, "npm");
			String hash = hashPassword(r, no, cache);
			Long pid = cariPengguna("SELECT pengguna_id FROM mahasiswa WHERE npm = ?", npm);
			if (pid == null) {
				pid = cariPengguna("""
						SELECT m.pengguna_id FROM mahasiswa m JOIN pengguna p ON p.id = m.pengguna_id
						WHERE lower(p.email) = lower(?)
						""", email);
			}
			try {
				if (pid == null) {
					Long id = jdbc.queryForObject(
							"INSERT INTO pengguna (email, password_hash, nama, peran) VALUES (?, ?, ?, 'mahasiswa') RETURNING id",
							Long.class, email, hash != null ? hash : hashAwal, nama);
					jdbc.update("""
							INSERT INTO mahasiswa (pengguna_id, npm, program_studi, angkatan)
							VALUES (?, ?, COALESCE(NULLIF(?, ''), 'Sarjana Informatika'), NULLIF(?, '')::smallint)
							""", id, npm, r.getOrDefault("program_studi", ""), r.getOrDefault("angkatan", ""));
					baru++;
				} else {
					jdbc.update("""
							UPDATE pengguna SET nama = ?, email = ?, password_hash = COALESCE(?, password_hash)
							WHERE id = ?
							""", nama, email, hash, pid);
					jdbc.update("""
							UPDATE mahasiswa SET npm = ?,
							       program_studi = COALESCE(NULLIF(?, ''), program_studi),
							       angkatan = COALESCE(NULLIF(?, '')::smallint, angkatan)
							WHERE pengguna_id = ?
							""", npm, r.getOrDefault("program_studi", ""), r.getOrDefault("angkatan", ""), pid);
					diperbarui++;
				}
			} catch (DataIntegrityViolationException e) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Baris data ke-" + no
						+ ": email/NPM sudah dipakai akun lain atau formatnya tidak valid (NPM 8-15 digit, angkatan berupa angka)");
			}
		}
		return new Hasil(baru, diperbarui);
	}

	/**
	 * Kolom: nama, email, [nidn], [tahun_kurikulum], [program_studi], [password].
	 * Dosen yang sudah terdaftar (dicari lewat NIDN jika diisi, lalu lewat email) DIPERBARUI:
	 * nama, email, dan password (jika diisi) diganti; NIDN, tahun kurikulum & program studi diganti
	 * jika diisi. Yang belum terdaftar ditambahkan.
	 */
	@Transactional
	public Hasil dosen(List<Map<String, Object>> baris) {
		String hashAwal = encoder.encode(passwordAwal);
		Map<String, String> cache = new HashMap<>();
		int no = 0;
		int baru = 0;
		int diperbarui = 0;
		for (Map<String, Object> b : baris) {
			no++;
			Map<String, String> r = normal(b);
			String nama = wajib(r, no, "nama");
			String email = wajib(r, no, "email");
			String nidn = r.getOrDefault("nidn", "");
			String hash = hashPassword(r, no, cache);
			Long pid = cariPengguna("SELECT pengguna_id FROM dosen WHERE nidn = ?", nidn);
			if (pid == null) {
				pid = cariPengguna("""
						SELECT d.pengguna_id FROM dosen d JOIN pengguna p ON p.id = d.pengguna_id
						WHERE lower(p.email) = lower(?)
						""", email);
			}
			try {
				if (pid == null) {
					Long id = jdbc.queryForObject(
							"INSERT INTO pengguna (email, password_hash, nama, peran) VALUES (?, ?, ?, 'dosen') RETURNING id",
							Long.class, email, hash != null ? hash : hashAwal, nama);
					jdbc.update("""
							INSERT INTO dosen (pengguna_id, nidn, program_studi, tahun_kurikulum)
							VALUES (?, NULLIF(?, ''), COALESCE(NULLIF(?, ''), 'Sarjana Informatika'), NULLIF(?, '')::smallint)
							""", id, nidn, r.getOrDefault("program_studi", ""), r.getOrDefault("tahun_kurikulum", ""));
					baru++;
				} else {
					jdbc.update("""
							UPDATE pengguna SET nama = ?, email = ?, password_hash = COALESCE(?, password_hash)
							WHERE id = ?
							""", nama, email, hash, pid);
					jdbc.update("""
							UPDATE dosen SET nidn = COALESCE(NULLIF(?, ''), nidn),
							       program_studi = COALESCE(NULLIF(?, ''), program_studi),
							       tahun_kurikulum = COALESCE(NULLIF(?, '')::smallint, tahun_kurikulum)
							WHERE pengguna_id = ?
							""", nidn, r.getOrDefault("program_studi", ""), r.getOrDefault("tahun_kurikulum", ""), pid);
					diperbarui++;
				}
			} catch (DataIntegrityViolationException e) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Baris data ke-" + no
						+ ": email/NIDN sudah dipakai akun lain atau formatnya tidak valid (tahun kurikulum berupa angka)");
			}
		}
		return new Hasil(baru, diperbarui);
	}

	/**
	 * Kolom wajib: kode_mk, kelas, hari, jam_mulai, jam_selesai.
	 * Kolom opsional: ruangan.
	 * Kolom untuk membuat mata kuliah/kelas yang belum ada (periode aktif): nama_mk, semester, dosen, [sks].
	 * "dosen" diisi email (atau nama lengkap) dosen yang sudah diimpor.
	 * Jadwal lama kelas yang ada di file diganti.
	 */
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

			long kelasId = kelasId(r, no, kode, namaKelas);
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

	private static int angka(String teks, int no, String kolom) {
		try {
			return Integer.parseInt(teks.trim());
		} catch (NumberFormatException e) {
			throw salah(no, "kolom '" + kolom + "' harus berupa angka bulat");
		}
	}

	/** id kelas (kode mata kuliah + nama kelas) di periode aktif, atau null bila belum ada. */
	private Long cariKelas(String kode, String namaKelas) {
		List<Long> kelas = jdbc.query("""
				SELECT kk.id FROM kelas_kuliah kk JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				WHERE mk.kode = ? AND upper(kk.nama_kelas) = upper(?)
				  AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				""", (rs, i) -> rs.getLong(1), kode, namaKelas);
		return kelas.isEmpty() ? null : kelas.get(0);
	}

	/** id dosen dari email atau nama lengkapnya (dosen harus sudah diimpor). */
	private long cariDosen(String dosen, int no) {
		List<Long> dosenIds = jdbc.query(
				"SELECT id FROM v_dosen WHERE lower(email) = lower(?) OR lower(nama) = lower(?)",
				(rs, i) -> rs.getLong(1), dosen, dosen);
		if (dosenIds.isEmpty()) {
			throw salah(no, "dosen '" + dosen + "' tidak ditemukan (import data dosen dulu)");
		}
		if (dosenIds.size() > 1) {
			throw salah(no, "dosen '" + dosen + "' cocok dengan lebih dari satu orang; pakai email");
		}
		return dosenIds.get(0);
	}

	/** Cari kelas di periode aktif; kalau belum ada, buat (beserta mata kuliahnya bila perlu). */
	private long kelasId(Map<String, String> r, int no, String kode, String namaKelas) {
		Long ada = cariKelas(kode, namaKelas);
		if (ada != null) {
			return ada;
		}

		String namaMk = r.getOrDefault("nama_mk", "");
		String dosen = r.getOrDefault("dosen", "");
		if (namaMk.isEmpty() || dosen.isEmpty()) {
			throw salah(no, "kelas " + kode + " " + namaKelas + " belum ada di periode aktif; "
					+ "isi kolom 'nama_mk', 'semester', dan 'dosen' agar dibuat otomatis");
		}
		Integer periode = jdbc.query("SELECT id FROM periode_akademik WHERE aktif", rs -> rs.next() ? rs.getInt(1) : null);
		if (periode == null) {
			throw salah(no, "belum ada periode akademik yang aktif");
		}

		long dosenId = cariDosen(dosen, no);

		int semester = angka(wajib(r, no, "semester"), no, "semester");
		int sks = r.getOrDefault("sks", "").isEmpty() ? 3 : angka(r.get("sks"), no, "sks");
		try {
			List<Long> mk = jdbc.query("SELECT id FROM mata_kuliah WHERE kode = ?", (rs, i) -> rs.getLong(1), kode);
			long mkId = !mk.isEmpty() ? mk.get(0)
					: jdbc.queryForObject("""
							INSERT INTO mata_kuliah (kode, nama, sks, semester_paket)
							VALUES (?, ?, ?, ?) RETURNING id
							""", Long.class, kode, namaMk, sks, semester);
			return jdbc.queryForObject("""
					INSERT INTO kelas_kuliah (periode_id, mata_kuliah_id, dosen_id, nama_kelas)
					VALUES (?, ?, ?, upper(?)) RETURNING id
					""", Long.class, periode, mkId, dosenId, namaKelas);
		} catch (DataIntegrityViolationException e) {
			throw salah(no, "data mata kuliah/kelas tidak valid (kode maks 10 karakter, semester 1-14, "
					+ "sks > 0, nama kelas maks 10 karakter)");
		}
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

	/**
	 * Tanggal ujian. Diterima: 2026-12-15, 15/12/2026, 15-12-2026, 15.12.2026, 15/12/26,
	 * "15 Des 2026", "Selasa, 15 Desember 2026". Format angka dibaca hari/bulan/tahun.
	 * (Sel tanggal di Excel sudah dikirim sebagai yyyy-mm-dd oleh js/upload.js.)
	 */
	private static LocalDate tanggal(String teks, int no) {
		String t = teks.trim().toLowerCase();
		try {
			Matcher m = TGL_ISO.matcher(t);
			if (m.find()) {
				return LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
			}
			m = TGL_ANGKA.matcher(t);
			if (m.matches()) {
				int tahun = Integer.parseInt(m.group(3));
				return LocalDate.of(tahun < 100 ? 2000 + tahun : tahun, Integer.parseInt(m.group(2)),
						Integer.parseInt(m.group(1)));
			}
			m = TGL_TEKS.matcher(t);
			if (m.matches() && BULAN.containsKey(m.group(2))) {
				return LocalDate.of(Integer.parseInt(m.group(3)), BULAN.get(m.group(2)), Integer.parseInt(m.group(1)));
			}
		} catch (DateTimeException e) {
			throw salah(no, "kolom 'tanggal' berisi tanggal yang tidak ada: " + teks);
		}
		throw salah(no, "kolom 'tanggal' tidak dikenali (contoh 2026-12-15 atau 15/12/2026)");
	}

	/**
	 * Kolom wajib: kode_mk, kelas, jenis (UTS/UAS), tanggal, jam_mulai, jam_selesai.
	 * Kolom opsional: ruangan, pengawas (email atau nama lengkap dosen; lebih dari satu dipisah ";").
	 * Kelas harus sudah ada di periode aktif (import jadwal mata kuliah dulu).
	 * Jadwal ujian lama dengan kelas + jenis yang sama dengan isi file diganti (pengawasnya ikut terhapus).
	 * Mahasiswa tidak memilih jadwal ujian: ujian melekat pada kelas, jadi otomatis berlaku untuk semua
	 * mahasiswa yang mengambil kelas itu (dipakai matriks ketersediaan & cek bentrok penjadwalan).
	 */
	@Transactional
	public int ujian(List<Map<String, Object>> baris) {
		Set<String> sudahDihapus = new HashSet<>();
		int no = 0;
		for (Map<String, Object> b : baris) {
			no++;
			Map<String, String> r = normal(b);
			String kode = wajib(r, no, "kode_mk");
			String namaKelas = wajib(r, no, "kelas");
			String jenis = wajib(r, no, "jenis").toUpperCase();
			if (!jenis.equals("UTS") && !jenis.equals("UAS")) {
				throw salah(no, "kolom 'jenis' harus UTS atau UAS");
			}
			LocalDate tgl = tanggal(wajib(r, no, "tanggal"), no);
			LocalTime mulai = waktu(r.get("jam_mulai"), no, "jam_mulai");
			LocalTime selesai = waktu(r.get("jam_selesai"), no, "jam_selesai");
			if (!selesai.isAfter(mulai)) {
				throw salah(no, "jam selesai harus setelah jam mulai");
			}

			Long kelasId = cariKelas(kode, namaKelas);
			if (kelasId == null) {
				throw salah(no, "kelas " + kode + " " + namaKelas
						+ " tidak ditemukan di periode aktif (import jadwal mata kuliah dulu)");
			}
			if (sudahDihapus.add(kelasId + "|" + jenis)) {
				jdbc.update("DELETE FROM jadwal_ujian WHERE kelas_id = ? AND jenis = ?::jenis_ujian", kelasId, jenis);
			}
			Long ruanganId = cariRuangan(r.getOrDefault("ruangan", ""));
			Long ujianId = jdbc.queryForObject("""
					INSERT INTO jadwal_ujian (kelas_id, jenis, tanggal, jam_mulai, jam_selesai, ruangan_id)
					VALUES (?, ?::jenis_ujian, ?, ?, ?, ?) RETURNING id
					""", Long.class, kelasId, jenis, tgl, mulai, selesai, ruanganId);

			for (String pengawas : r.getOrDefault("pengawas", "").split("[;\\r\\n]+")) {
				if (pengawas.isBlank()) {
					continue;
				}
				jdbc.update("""
						INSERT INTO pengawas_ujian (jadwal_ujian_id, dosen_id) VALUES (?, ?)
						ON CONFLICT DO NOTHING
						""", ujianId, cariDosen(pengawas.trim(), no));
			}
		}
		return no;
	}

	/** Dipanggil di luar transaksi import, supaya catatan "gagal" tetap tersimpan. */
	public void catat(String jenis, String namaFile, int jumlah, String status, String pesan, long penggunaId) {
		jdbc.update("""
				INSERT INTO riwayat_import (jenis, nama_file, jumlah_baris, status, pesan, diimpor_oleh)
				VALUES (?::jenis_import, ?, ?, ?, ?, ?)
				""", jenis, namaFile, jumlah, status, pesan, penggunaId);
	}
}