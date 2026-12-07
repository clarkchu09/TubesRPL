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
import org.springframework.stereotype.Repository;

@Repository
public class DosenRepository {

	private final JdbcTemplate jdbc;

	public DosenRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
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

	/** Kelompok berisi milik dosen, untuk dropdown matriks & penjadwalan. */
	public List<Map<String, Object>> opsiKelompok(long dosenId) {
		return jdbc.query("""
				SELECT k.id, k.nomor, tb.judul, mk.nama AS nama_mk,
				       ARRAY(SELECT p.nama FROM anggota_kelompok ak
				             JOIN mahasiswa m ON m.id = ak.mahasiswa_id
				             JOIN pengguna p ON p.id = m.pengguna_id
				             WHERE ak.kelompok_id = k.id ORDER BY p.nama) AS anggota
				FROM kelompok k
				JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
				JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.dosen_id = ? AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				  AND EXISTS (SELECT 1 FROM anggota_kelompok ak WHERE ak.kelompok_id = k.id)
				ORDER BY tb.judul, k.nomor
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("nomor", rs.getInt("nomor"));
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

	/** Matriks 5 hari x 10 slot dari fungsi SQL fn_matriks_ketersediaan. */
	public Map<String, Object> matriks(long kelompokId, LocalDate senin) {
		List<String[]> baris = jdbc.query("SELECT tgl, mulai, selesai, status FROM fn_matriks_ketersediaan(?, ?)",
				(rs, i) -> new String[] {
						rs.getObject("tgl", LocalDate.class).toString(),
						rs.getObject("mulai", LocalTime.class).toString().replace(':', '.') + " - "
								+ rs.getObject("selesai", LocalTime.class).toString().replace(':', '.'),
						rs.getString("status") },
				kelompokId, senin);

		Set<String> hari = new LinkedHashSet<>();
		Set<String> jam = new LinkedHashSet<>();
		Map<String, String> sel = new HashMap<>();
		for (String[] b : baris) {
			hari.add(b[0]);
			jam.add(b[1]);
			sel.put(b[0] + "|" + b[1], b[2]);
		}
		List<List<String>> slot = new ArrayList<>();
		for (String j : jam) {
			List<String> row = new ArrayList<>();
			for (String h : hari) {
				row.add(sel.get(h + "|" + j));
			}
			slot.add(row);
		}
		Map<String, Object> hasil = new LinkedHashMap<>();
		hasil.put("hari", new ArrayList<>(hari));
		hasil.put("jam", new ArrayList<>(jam));
		hasil.put("slot", slot);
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