package com.example.TubesRPL.repository;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Query untuk dashboard mahasiswa dan dosen (memakai view v_jadwal_presentasi). */
@Repository
public class JadwalRepository {

	private static final String KOLOM = """
			v.kelompok_nomor, v.kode_mk, v.nama_mk, v.judul, v.tanggal, v.jam_mulai,
			v.jam_selesai, v.durasi_menit, v.ruangan, v.nama_dosen, v.anggota
			""";

	private final JdbcTemplate jdbc;

	public JadwalRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public Optional<Map<String, Object>> profilMahasiswa(long mahasiswaId) {
		return jdbc.query("SELECT nama, npm, program_studi FROM v_mahasiswa WHERE id = ?", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("nama", rs.getString("nama"));
			m.put("npm", rs.getString("npm"));
			m.put("programStudi", rs.getString("program_studi"));
			return m;
		}, mahasiswaId).stream().findFirst();
	}

	public Optional<Map<String, Object>> profilDosen(long dosenId) {
		return jdbc.query("SELECT nama, program_studi, tahun_kurikulum FROM v_dosen WHERE id = ?", (rs, i) -> {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("nama", rs.getString("nama"));
			m.put("programStudi", rs.getString("program_studi"));
			m.put("tahunKurikulum", rs.getObject("tahun_kurikulum"));
			return m;
		}, dosenId).stream().findFirst();
	}

	/** Jadwal presentasi hari ini dan mendatang milik satu mahasiswa. */
	public List<Map<String, Object>> jadwalMahasiswa(long mahasiswaId) {
		return jdbc.query("""
				SELECT %s
				FROM v_jadwal_presentasi v
				WHERE v.tanggal >= current_date
				  AND EXISTS (SELECT 1 FROM anggota_kelompok ak
				              WHERE ak.kelompok_id = v.kelompok_id AND ak.mahasiswa_id = ?)
				ORDER BY v.tanggal, v.jam_mulai
				""".formatted(KOLOM), (rs, i) -> petaJadwal(rs), mahasiswaId);
	}

	public int hitungJadwalDosen(long dosenId) {
		Integer n = jdbc.queryForObject("SELECT count(*) FROM v_jadwal_presentasi WHERE dosen_id = ?",
				Integer.class, dosenId);
		return n == null ? 0 : n;
	}

	public List<Map<String, Object>> jadwalDosen(long dosenId, int limit, int offset) {
		return jdbc.query("""
				SELECT %s
				FROM v_jadwal_presentasi v
				WHERE v.dosen_id = ?
				ORDER BY v.tanggal, v.jam_mulai
				LIMIT ? OFFSET ?
				""".formatted(KOLOM), (rs, i) -> petaJadwal(rs), dosenId, limit, offset);
	}

	private static Map<String, Object> petaJadwal(ResultSet rs) throws SQLException {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("kelompok", rs.getInt("kelompok_nomor"));
		m.put("kodeMk", rs.getString("kode_mk"));
		m.put("namaMk", rs.getString("nama_mk"));
		m.put("judul", rs.getString("judul"));
		m.put("tanggal", rs.getObject("tanggal", LocalDate.class).toString());      // 2026-12-17
		m.put("jamMulai", rs.getObject("jam_mulai", LocalTime.class).toString());   // 13:30
		m.put("jamSelesai", rs.getObject("jam_selesai", LocalTime.class).toString());
		m.put("durasiMenit", rs.getInt("durasi_menit"));
		m.put("ruangan", rs.getString("ruangan"));
		m.put("namaDosen", rs.getString("nama_dosen"));
		Array anggota = rs.getArray("anggota");
		m.put("anggota", anggota == null ? List.of() : Arrays.asList((String[]) anggota.getArray()));
		return m;
	}
}
