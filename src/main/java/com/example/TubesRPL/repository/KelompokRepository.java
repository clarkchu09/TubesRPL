package com.example.TubesRPL.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class KelompokRepository {

	private final JdbcTemplate jdbc;

	public KelompokRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	//klompok dalam tubes dan isi klmpoknya
	public List<Map<String, Object>> daftar(long tugasId) {
		List<Map<String, Object>> anggota = jdbc.query("""
				SELECT ak.kelompok_id, m.id AS mahasiswa_id, p.nama || ' (' || m.npm || ')' AS label
				FROM anggota_kelompok ak
				JOIN mahasiswa m ON m.id = ak.mahasiswa_id
				JOIN pengguna p ON p.id = m.pengguna_id
				WHERE ak.tugas_besar_id = ?
				ORDER BY p.nama
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("kelompokId", rs.getLong("kelompok_id"));
			m.put("id", rs.getLong("mahasiswa_id"));
			m.put("label", rs.getString("label"));
			return m;
		}, tugasId);

		return jdbc.query("SELECT id, nomor, kuota FROM kelompok WHERE tugas_besar_id = ? ORDER BY nomor", (rs, i) -> {
			long id = rs.getLong("id");
			Map<String, Object> k = new LinkedHashMap<>();
			k.put("id", id);
			k.put("nomor", rs.getInt("nomor"));
			k.put("kuota", rs.getInt("kuota"));
			List<Map<String, Object>> isi = new ArrayList<>();
			for (Map<String, Object> a : anggota) {
				if (((Long) a.get("kelompokId")).longValue() == id) {
					Map<String, Object> o = new LinkedHashMap<>();
					o.put("id", a.get("id"));
					o.put("label", a.get("label"));
					isi.add(o);
				}
			}
			k.put("anggota", isi);
			return k;
		}, tugasId);
	}

	//mhs yang tdak ad klompok
	public List<Map<String, Object>> tersedia(long tugasId) {
		return jdbc.query("""
				SELECT m.id, p.nama || ' (' || m.npm || ')' AS label
				FROM tugas_besar tb
				JOIN pengambilan_kelas pk ON pk.kelas_id = tb.kelas_id
				JOIN mahasiswa m ON m.id = pk.mahasiswa_id
				JOIN pengguna p ON p.id = m.pengguna_id
				WHERE tb.id = ?
				  AND NOT EXISTS (SELECT 1 FROM anggota_kelompok ak
				                  WHERE ak.tugas_besar_id = tb.id AND ak.mahasiswa_id = m.id)
				ORDER BY p.nama
				""", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", rs.getLong("id"));
			m.put("label", rs.getString("label"));
			return m;
		}, tugasId);
	}

	//id klompok dari mhs
	public Long kelompokDari(long tugasId, long mhsId) {
		List<Long> r = jdbc.query("SELECT kelompok_id FROM anggota_kelompok WHERE tugas_besar_id = ? AND mahasiswa_id = ?",
				(rs, i) -> rs.getLong(1), tugasId, mhsId);
		return r.isEmpty() ? null : r.get(0);
	}

	public boolean adaAnggota(long kelompokId, long mhsId) {
		Integer n = jdbc.queryForObject("SELECT count(*) FROM anggota_kelompok WHERE kelompok_id = ? AND mahasiswa_id = ?",
				Integer.class, kelompokId, mhsId);
		return n != null && n > 0;
	}

	public void gabung(long kelompokId, long mhsId) {
		int n = jdbc.update("""
				INSERT INTO anggota_kelompok (kelompok_id, tugas_besar_id, mahasiswa_id)
				SELECT k.id, k.tugas_besar_id, ?
				FROM kelompok k JOIN tugas_besar tb ON tb.id = k.tugas_besar_id
				WHERE k.id = ?
				  AND EXISTS (SELECT 1 FROM pengambilan_kelas pk
				              WHERE pk.kelas_id = tb.kelas_id AND pk.mahasiswa_id = ?)
				""", mhsId, kelompokId, mhsId);
		if (n == 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Kelompok tidak ditemukan atau mahasiswa tidak mengambil kelas ini");
		}
	}

	//mengsinkronkan anggota kelompok dengan daftar baru
	//jika kuota null berarti tidak diubah
	@Transactional
	public void ubahAnggota(long kelompokId, List<Long> daftarBaru, Integer kuota) {
		List<Long> baru = new ArrayList<>(new LinkedHashSet<>(daftarBaru));
		List<Long> lama = jdbc.query("SELECT mahasiswa_id FROM anggota_kelompok WHERE kelompok_id = ?",
				(rs, i) -> rs.getLong(1), kelompokId);
		for (Long id : lama) {
			if (!baru.contains(id)) {
				jdbc.update("DELETE FROM anggota_kelompok WHERE kelompok_id = ? AND mahasiswa_id = ?", kelompokId, id);
			}
		}
		if (kuota != null) {
			jdbc.update("UPDATE kelompok SET kuota = ? WHERE id = ?", kuota, kelompokId);
		}
		for (Long id : baru) {
			if (!lama.contains(id)) {
				gabung(kelompokId, id);
			}
		}
	}

	/**
	 * Edit kelompok oleh MAHASISWA: hanya boleh menambah anggota.
	 * Anggota yang sudah tersimpan (termasuk dirinya sendiri) tidak boleh dihapus;
	 * mengeluarkan anggota hanya bisa dilakukan dosen lewat Kelola Kelompok (ubahAnggota).
	 * daftarBaru = seluruh anggota setelah diedit (anggota lama + anggota tambahan).
	 */
	@Transactional
	public void tambahAnggota(long kelompokId, List<Long> daftarBaru) {
		LinkedHashSet<Long> baru = new LinkedHashSet<>(daftarBaru);
		List<Long> lama = jdbc.query("SELECT mahasiswa_id FROM anggota_kelompok WHERE kelompok_id = ?",
				(rs, i) -> rs.getLong(1), kelompokId);
		if (!baru.containsAll(lama)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Mahasiswa tidak boleh menghapus anggota kelompok, termasuk dirinya sendiri. Hubungi dosen untuk mengeluarkan anggota.");
		}
		for (Long id : baru) {
			if (!lama.contains(id)) {
				gabung(kelompokId, id);
			}
		}
	}

	public void tambahSlot(long tugasId) {
		jdbc.update("""
				INSERT INTO kelompok (tugas_besar_id, nomor)
				SELECT ?, COALESCE(MAX(nomor), 0) + 1 FROM kelompok WHERE tugas_besar_id = ?
				""", tugasId, tugasId);
	}
}