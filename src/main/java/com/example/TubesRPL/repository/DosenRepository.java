package com.example.TubesRPL.repository;

import java.sql.Array;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DosenRepository {

	private final JdbcTemplate jdbc;
	/** Untuk query dengan parameter bernama (:tgl, :mulai, ...) yang dipakai berkali-kali. */
	private final NamedParameterJdbcTemplate named;

	public DosenRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
		this.named = new NamedParameterJdbcTemplate(jdbc);
	}

	private boolean ada(String sql, Object... args) {
		Integer n = jdbc.queryForObject(sql, Integer.class, args);
		return n != null && n > 0;
	}

	public List<Map<String, Object>> tugasBesar(long dosenId) {
		return jdbc.query("""
				SELECT tb.id, tb.judul, mk.kode, mk.nama
				FROM tugas_besar tb
				JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.dosen_id = ? AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				ORDER BY tb.judul
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("judul", rs.getString("judul"));
			m.put("kode", rs.getString("kode"));
			m.put("nama", rs.getString("nama"));
			return m;
		}, dosenId);
	}

	/** Kelas yang diampu dosen pada periode aktif (pilihan kelas saat membuat tugas besar). */
	public List<Map<String, Object>> kelasDosen(long dosenId) {
		return jdbc.query("""
				SELECT kk.id, mk.kode, mk.nama, kk.nama_kelas
				FROM kelas_kuliah kk
				JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.dosen_id = ? AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				ORDER BY mk.kode, kk.nama_kelas
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("kode", rs.getString("kode"));
			m.put("nama", rs.getString("nama"));
			m.put("kelas", rs.getString("nama_kelas"));
			return m;
		}, dosenId);
	}

	/** Kelas ini diampu dosen tersebut dan termasuk periode aktif? */
	public boolean kelasMilik(long dosenId, long kelasId) {
		return ada("""
				SELECT count(*) FROM kelas_kuliah
				WHERE id = ? AND dosen_id = ? AND periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				""", kelasId, dosenId);
	}

	/** Sudah ada tugas besar dengan judul yang sama (huruf besar/kecil diabaikan) di kelas ini? */
	public boolean tugasAda(long kelasId, String judul) {
		return ada("SELECT count(*) FROM tugas_besar WHERE kelas_id = ? AND lower(judul) = lower(?)", kelasId, judul);
	}

	/** Buat tugas besar baru untuk satu kelas; mengembalikan id-nya. */
	public long tambahTugasBesar(long kelasId, String judul) {
		Long id = jdbc.queryForObject("INSERT INTO tugas_besar (kelas_id, judul) VALUES (?, ?) RETURNING id", Long.class,
				kelasId, judul);
		return id == null ? 0L : id;
	}

	public boolean tugasMilik(long dosenId, long tugasId) {
		return ada("""
				SELECT count(*) FROM tugas_besar tb JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				WHERE tb.id = ? AND kk.dosen_id = ?
				""", tugasId, dosenId);
	}

	public boolean kelompokMilik(long dosenId, long kelompokId) {
		return ada("""
				SELECT count(*) FROM kelompok k
				JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
				JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				WHERE k.id = ? AND kk.dosen_id = ?
				""", kelompokId, dosenId);
	}

	/**
	 * Semua kelompok milik dosen pada periode aktif, untuk dropdown matriks & penjadwalan.
	 * Kelompok yang belum berisi mahasiswa ikut dikirim (anggota = []), supaya tugas besar yang baru dibuat
	 * tetap muncul di halaman penjadwalan. Front-end yang menyaring kelompok kosong.
	 */
	public List<Map<String, Object>> opsiKelompok(long dosenId) {
		return jdbc.query("""
				SELECT k.id, k.nomor, tb.id AS tugas_besar_id, tb.judul, mk.nama AS nama_mk,
				       ARRAY(SELECT p.nama FROM anggota_kelompok ak
				             JOIN mahasiswa m ON m.id = ak.mahasiswa_id
				             JOIN pengguna p ON p.id = m.pengguna_id
				             WHERE ak.kelompok_id = k.id ORDER BY p.nama) AS anggota
				FROM kelompok k
				JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
				JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.dosen_id = ? AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				ORDER BY tb.judul, k.nomor
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("nomor", rs.getInt("nomor"));
			m.put("tugasBesarId", rs.getLong("tugas_besar_id"));
			m.put("judul", rs.getString("judul"));
			m.put("namaMk", rs.getString("nama_mk"));
			Array a = rs.getArray("anggota");
			m.put("anggota", a == null ? List.of() : Arrays.asList((String[]) a.getArray()));
			return m;
		}, dosenId);
	}

	public List<Map<String, Object>> ruangan() {
		return jdbc.query("SELECT id, nama FROM ruangan ORDER BY nama", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("nama", rs.getString("nama"));
			return m;
		});
	}

	/** Satu sel hasil fungsi SQL fn_matriks_ketersediaan. */
	private record SelMatriks(LocalDate tgl, LocalTime mulai, LocalTime selesai, String status) {
	}

	/** Jadwal presentasi yang sudah dibuat dan ikut memblokir matriks. */
	private record Presentasi(long kelompokId, int nomor, String judul, LocalDate tanggal, LocalTime mulai,
			LocalTime selesai, String ruangan, List<String> anggota) {
	}

	private static String jamTitik(LocalTime t) {
		return t.toString().replace(':', '.');
	}

	/**
	 * Jadwal presentasi pada rentang tanggal [dari, sampai] yang menyangkut kelompok ini:
	 * presentasi kelompok ini sendiri, presentasi kelompok lain (tugas besar mana pun) yang salah satu
	 * anggotanya juga anggota kelompok ini, dan presentasi lain milik dosen pengampu kelompok ini.
	 * "anggota" = nama anggota kelompok ini yang ikut di presentasi tersebut (kosong = hanya dosennya yang sama).
	 */
	private List<Presentasi> presentasiTerkait(long kelompokId, LocalDate dari, LocalDate sampai) {
		return jdbc.query("""
				SELECT v.kelompok_id, v.kelompok_nomor, v.judul, v.tanggal, v.jam_mulai, v.jam_selesai, v.ruangan,
				       ARRAY(SELECT p.nama
				             FROM anggota_kelompok a1
				             JOIN anggota_kelompok a2 ON a2.mahasiswa_id = a1.mahasiswa_id AND a2.kelompok_id = ?
				             JOIN mahasiswa m ON m.id = a1.mahasiswa_id
				             JOIN pengguna p ON p.id = m.pengguna_id
				             WHERE a1.kelompok_id = v.kelompok_id
				             ORDER BY p.nama) AS anggota
				FROM v_jadwal_presentasi v
				WHERE v.tanggal BETWEEN ? AND ?
				  AND (v.kelompok_id = ?
				       OR v.dosen_id = (SELECT kk.dosen_id FROM kelompok k
				                        JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
				                        JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				                        WHERE k.id = ?)
				       OR EXISTS (SELECT 1 FROM anggota_kelompok a1
				                  JOIN anggota_kelompok a2 ON a2.mahasiswa_id = a1.mahasiswa_id
				                  WHERE a1.kelompok_id = v.kelompok_id AND a2.kelompok_id = ?))
				ORDER BY (v.kelompok_id = ?) DESC, v.tanggal, v.jam_mulai
				""", (rs, i) -> {
			Array a = rs.getArray("anggota");
			return new Presentasi(rs.getLong("kelompok_id"), rs.getInt("kelompok_nomor"), rs.getString("judul"),
					rs.getObject("tanggal", LocalDate.class), rs.getObject("jam_mulai", LocalTime.class),
					rs.getObject("jam_selesai", LocalTime.class), rs.getString("ruangan"),
					a == null ? List.of() : Arrays.asList((String[]) a.getArray()));
		}, kelompokId, dari, sampai, kelompokId, kelompokId, kelompokId, kelompokId);
	}

	/**
	 * Matriks 5 hari x 10 slot dari fungsi SQL fn_matriks_ketersediaan, lalu ditimpa jadwal presentasi
	 * yang sudah dibuat: "present" = presentasi kelompok ini, "present-other" = presentasi lain yang
	 * melibatkan anggota kelompok ini atau dosen pengampunya. Detail presentasi dikirim di "info"
	 * (ukurannya sama dengan "slot"; null bila sel itu bukan presentasi).
	 */
	public Map<String, Object> matriks(long kelompokId, LocalDate senin) {
		List<SelMatriks> baris = jdbc.query("SELECT tgl, mulai, selesai, status FROM fn_matriks_ketersediaan(?, ?)",
				(rs, i) -> new SelMatriks(rs.getObject("tgl", LocalDate.class), rs.getObject("mulai", LocalTime.class),
						rs.getObject("selesai", LocalTime.class), rs.getString("status")),
				kelompokId, senin);

		Set<LocalDate> hari = new LinkedHashSet<>();
		Map<LocalTime, LocalTime> jam = new LinkedHashMap<>(); // jam mulai -> jam selesai
		Map<String, String> sel = new HashMap<>();
		for (SelMatriks b : baris) {
			hari.add(b.tgl());
			jam.put(b.mulai(), b.selesai());
			sel.put(b.tgl() + "|" + b.mulai(), b.status());
		}

		List<Presentasi> presentasi = presentasiTerkait(kelompokId, senin, senin.plusDays(4));

		List<List<String>> slot = new ArrayList<>();
		List<List<Map<String, Object>>> info = new ArrayList<>();
		for (Map.Entry<LocalTime, LocalTime> j : jam.entrySet()) {
			List<String> row = new ArrayList<>();
			List<Map<String, Object>> rowInfo = new ArrayList<>();
			for (LocalDate h : hari) {
				String status = sel.get(h + "|" + j.getKey());
				Map<String, Object> detail = null;
				// presentasi kelompok ini diurutkan paling depan, jadi yang pertama cocok sudah tepat
				for (Presentasi p : presentasi) {
					if (p.tanggal().equals(h) && p.mulai().isBefore(j.getValue()) && p.selesai().isAfter(j.getKey())) {
						status = p.kelompokId() == kelompokId ? "present" : "present-other";
						detail = new LinkedHashMap<>();
						detail.put("judul", p.judul());
						detail.put("kelompok", p.nomor());
						detail.put("jam", jamTitik(p.mulai()) + " - " + jamTitik(p.selesai()));
						detail.put("ruangan", p.ruangan());
						detail.put("anggota", p.anggota());
						break;
					}
				}
				row.add(status);
				rowInfo.add(detail);
			}
			slot.add(row);
			info.add(rowInfo);
		}

		Map<String, Object> hasil = new LinkedHashMap<>();
		hasil.put("hari", hari.stream().map(LocalDate::toString).toList());
		hasil.put("jam", jam.entrySet().stream().map(e -> jamTitik(e.getKey()) + " - " + jamTitik(e.getValue())).toList());
		hasil.put("slot", slot);
		hasil.put("info", info);
		return hasil;
	}

	/**
	 * REQ-DSN-05: cari semua jadwal yang bertabrakan dengan rencana presentasi kelompok ini pada
	 * [tanggal, mulai-selesai]. Yang diperiksa (sama dengan isi matriks ketersediaan):
	 * ujian & kuliah setiap anggota, presentasi lain yang diikuti anggota, serta jadwal mengawas,
	 * mengajar, dan presentasi lain milik dosen pengampu. Jadwal presentasi kelompok ini sendiri
	 * tidak dihitung (karena akan diganti).
	 * Hasil: daftar kalimat siap tampil, mis. "kuliah AIF7777 Rekayasa Perangkat Lunak Kelas B
	 * 09.00-11.00 (Bibii Andiani, Roy Dilon)". Kosong = tidak ada bentrok.
	 */
	public List<String> cekBentrok(long kelompokId, LocalDate tanggal, LocalTime mulai, LocalTime selesai) {
		MapSqlParameterSource p = new MapSqlParameterSource()
				.addValue("k", kelompokId)
				.addValue("tgl", tanggal)
				.addValue("mulai", mulai)
				.addValue("selesai", selesai);
		List<Object[]> baris = named.query("""
				WITH info AS (
				    SELECT kk.dosen_id, kk.periode_id
				    FROM kelompok k
				    JOIN tugas_besar  tb ON tb.id = k.tugas_besar_id
				    JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				    WHERE k.id = :k
				),
				anggota AS (
				    SELECT ak.mahasiswa_id, p.nama
				    FROM anggota_kelompok ak
				    JOIN mahasiswa m ON m.id = ak.mahasiswa_id
				    JOIN pengguna  p ON p.id = m.pengguna_id
				    WHERE ak.kelompok_id = :k
				)
				SELECT 1 AS urut, FALSE AS dosen, a.nama,
				       'ujian ' || ju.jenis || ' ' || mk.kode || ' ' || mk.nama AS apa, ju.jam_mulai, ju.jam_selesai
				FROM anggota a
				JOIN pengambilan_kelas pk ON pk.mahasiswa_id = a.mahasiswa_id
				JOIN jadwal_ujian      ju ON ju.kelas_id = pk.kelas_id
				JOIN kelas_kuliah      kk ON kk.id = ju.kelas_id
				JOIN mata_kuliah       mk ON mk.id = kk.mata_kuliah_id
				WHERE ju.tanggal = :tgl AND ju.jam_mulai < :selesai AND ju.jam_selesai > :mulai
				UNION ALL
				SELECT 2, FALSE, a.nama,
				       'kuliah ' || mk.kode || ' ' || mk.nama || ' Kelas ' || kk.nama_kelas, jk.jam_mulai, jk.jam_selesai
				FROM anggota a
				JOIN pengambilan_kelas pk ON pk.mahasiswa_id = a.mahasiswa_id
				JOIN kelas_kuliah      kk ON kk.id = pk.kelas_id
				JOIN jadwal_kuliah     jk ON jk.kelas_id = kk.id
				JOIN mata_kuliah       mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.periode_id = (SELECT periode_id FROM info)
				  AND jk.hari = EXTRACT(ISODOW FROM CAST(:tgl AS DATE))::INT
				  AND jk.jam_mulai < :selesai AND jk.jam_selesai > :mulai
				UNION ALL
				SELECT 3, FALSE, a.nama,
				       'presentasi ' || v.judul || ' Kelompok ' || lpad(v.kelompok_nomor::TEXT, 2, '0'), v.jam_mulai, v.jam_selesai
				FROM anggota a
				JOIN anggota_kelompok    ak ON ak.mahasiswa_id = a.mahasiswa_id AND ak.kelompok_id <> :k
				JOIN v_jadwal_presentasi v  ON v.kelompok_id = ak.kelompok_id
				WHERE v.tanggal = :tgl AND v.jam_mulai < :selesai AND v.jam_selesai > :mulai
				UNION ALL
				SELECT 4, TRUE, NULL,
				       'mengawas ujian ' || ju.jenis || ' ' || mk.kode || ' ' || mk.nama, ju.jam_mulai, ju.jam_selesai
				FROM pengawas_ujian pu
				JOIN jadwal_ujian  ju ON ju.id = pu.jadwal_ujian_id
				JOIN kelas_kuliah  kk ON kk.id = ju.kelas_id
				JOIN mata_kuliah   mk ON mk.id = kk.mata_kuliah_id
				WHERE pu.dosen_id = (SELECT dosen_id FROM info)
				  AND ju.tanggal = :tgl AND ju.jam_mulai < :selesai AND ju.jam_selesai > :mulai
				UNION ALL
				SELECT 5, TRUE, NULL,
				       'mengajar ' || mk.kode || ' ' || mk.nama || ' Kelas ' || kk.nama_kelas, jk.jam_mulai, jk.jam_selesai
				FROM jadwal_kuliah jk
				JOIN kelas_kuliah  kk ON kk.id = jk.kelas_id
				JOIN mata_kuliah   mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.dosen_id = (SELECT dosen_id FROM info)
				  AND kk.periode_id = (SELECT periode_id FROM info)
				  AND jk.hari = EXTRACT(ISODOW FROM CAST(:tgl AS DATE))::INT
				  AND jk.jam_mulai < :selesai AND jk.jam_selesai > :mulai
				UNION ALL
				SELECT 6, TRUE, NULL,
				       'presentasi ' || v.judul || ' Kelompok ' || lpad(v.kelompok_nomor::TEXT, 2, '0'), v.jam_mulai, v.jam_selesai
				FROM v_jadwal_presentasi v
				WHERE v.dosen_id = (SELECT dosen_id FROM info) AND v.kelompok_id <> :k
				  AND v.tanggal = :tgl AND v.jam_mulai < :selesai AND v.jam_selesai > :mulai
				ORDER BY 1, 5, 4, 3
				""", p, (rs, i) -> new Object[] {
				rs.getBoolean("dosen"),
				rs.getString("nama"),
				rs.getString("apa") + " " + jamTitik(rs.getObject("jam_mulai", LocalTime.class)) + "-"
						+ jamTitik(rs.getObject("jam_selesai", LocalTime.class)) });

		// gabungkan anggota yang bentrok dengan jadwal yang sama: "kuliah X 09.00-11.00 (Ana, Budi)"
		Map<String, List<String>> mahasiswa = new LinkedHashMap<>();
		List<String> dosen = new ArrayList<>();
		for (Object[] b : baris) {
			String apa = (String) b[2];
			if ((Boolean) b[0]) {
				if (!dosen.contains("Dosen " + apa)) {
					dosen.add("Dosen " + apa);
				}
			} else {
				List<String> nama = mahasiswa.computeIfAbsent(apa, x -> new ArrayList<>());
				if (!nama.contains((String) b[1])) {
					nama.add((String) b[1]);
				}
			}
		}
		List<String> hasil = new ArrayList<>();
		mahasiswa.forEach((apa, nama) -> hasil.add(apa + " (" + String.join(", ", nama) + ")"));
		hasil.addAll(dosen);
		return hasil;
	}

	/** Buat jadwal presentasi; kalau kelompok sudah punya jadwal, jadwalnya diganti. */
	public void buatJadwal(long dosenId, long kelompokId, LocalDate tanggal, LocalTime mulai, LocalTime selesai,
			long ruanganId) {
		jdbc.update("""
				INSERT INTO jadwal_presentasi (kelompok_id, tanggal, jam_mulai, jam_selesai, ruangan_id, dibuat_oleh_dosen_id)
				VALUES (?, ?, ?, ?, ?, ?)
				ON CONFLICT (kelompok_id) DO UPDATE
				SET tanggal = EXCLUDED.tanggal, jam_mulai = EXCLUDED.jam_mulai,
				    jam_selesai = EXCLUDED.jam_selesai, ruangan_id = EXCLUDED.ruangan_id
				""", kelompokId, tanggal, mulai, selesai, ruanganId, dosenId);
	}
}