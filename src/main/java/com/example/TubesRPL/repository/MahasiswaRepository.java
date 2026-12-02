package com.example.TubesRPL.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MahasiswaRepository {

	private final JdbcTemplate jdbc;

	public MahasiswaRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public List<Map<String, Object>> kelasSemester(long mhsId, int semester) {
		return jdbc.query("""
				SELECT kk.id, mk.kode, mk.nama, pd.nama AS dosen, kk.nama_kelas,
				       EXISTS (SELECT 1 FROM pengambilan_kelas pk
				               WHERE pk.kelas_id = kk.id AND pk.mahasiswa_id = ?) AS dipilih
				FROM kelas_kuliah kk
				JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				JOIN dosen d ON d.id = kk.dosen_id
				JOIN pengguna pd ON pd.id = d.pengguna_id
				WHERE kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				  AND mk.semester_paket = ?
				ORDER BY mk.kode, kk.nama_kelas
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("kelasId", rs.getLong("id"));
			m.put("kode", rs.getString("kode"));
			m.put("nama", rs.getString("nama"));
			m.put("dosen", rs.getString("dosen"));
			m.put("kelas", rs.getString("nama_kelas"));
			m.put("dipilih", rs.getBoolean("dipilih"));
			return m;
		}, mhsId, semester);
	}

	/** Ganti pilihan kelas pada satu semester (hapus lalu simpan ulang, satu transaksi). */
	@Transactional
	public void simpanKelas(long mhsId, int semester, List<Long> kelasIds) {
		jdbc.update("""
				DELETE FROM pengambilan_kelas
				WHERE mahasiswa_id = ?
				  AND kelas_id IN (SELECT kk.id FROM kelas_kuliah kk
				                   JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				                   WHERE mk.semester_paket = ?
				                     AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif))
				""", mhsId, semester);
		for (Long id : kelasIds) {
			jdbc.update("""
					INSERT INTO pengambilan_kelas (mahasiswa_id, kelas_id)
					SELECT ?, kk.id FROM kelas_kuliah kk
					JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
					WHERE kk.id = ? AND mk.semester_paket = ?
					  AND kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
					ON CONFLICT DO NOTHING
					""", mhsId, id, semester);
		}
	}

	public List<Map<String, Object>> daftarTugasBesar(long mhsId) {
		return jdbc.query("""
				SELECT tb.id, tb.judul, mk.kode, mk.nama
				FROM tugas_besar tb
				JOIN kelas_kuliah kk ON kk.id = tb.kelas_id
				JOIN mata_kuliah mk ON mk.id = kk.mata_kuliah_id
				WHERE kk.periode_id = (SELECT id FROM periode_akademik WHERE aktif)
				  AND EXISTS (SELECT 1 FROM pengambilan_kelas pk
				              WHERE pk.kelas_id = kk.id AND pk.mahasiswa_id = ?)
				ORDER BY tb.judul
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("judul", rs.getString("judul"));
			m.put("kode", rs.getString("kode"));
			m.put("nama", rs.getString("nama"));
			return m;
		}, mhsId);
	}

	public boolean mengambilTugasBesar(long mhsId, long tugasId) {
		Integer n = jdbc.queryForObject("""
				SELECT count(*) FROM tugas_besar tb
				JOIN pengambilan_kelas pk ON pk.kelas_id = tb.kelas_id
				WHERE tb.id = ? AND pk.mahasiswa_id = ?
				""", Integer.class, tugasId, mhsId);
		return n != null && n > 0;
	}
}