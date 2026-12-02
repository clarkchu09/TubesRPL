package com.example.TubesRPL.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PenggunaRepository {

	public record Row(long id, String nama, String peran, String passwordHash, String bahasa) {
	}

	private final JdbcTemplate jdbc;

	public PenggunaRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public Optional<Row> cariByEmail(String email) {
		List<Row> hasil = jdbc.query(
				"""
				SELECT id, nama, peran::text AS peran, password_hash, bahasa
				FROM pengguna
				WHERE lower(email) = lower(?) AND aktif
				""",
				(rs, i) -> new Row(rs.getLong("id"), rs.getString("nama"), rs.getString("peran"),
						rs.getString("password_hash"), rs.getString("bahasa")),
				email);
		return hasil.stream().findFirst();
	}

	/** id di tabel mahasiswa / dosen untuk pengguna ini; null untuk admin. */
	public Long cariProfilId(String peran, long penggunaId) {
		String tabel = switch (peran) {
			case "mahasiswa" -> "mahasiswa";
			case "dosen" -> "dosen";
			default -> null;
		};
		if (tabel == null) {
			return null;
		}
		// nama tabel berasal dari switch di atas (bukan input pengguna)
		List<Long> ids = jdbc.query("SELECT id FROM " + tabel + " WHERE pengguna_id = ?",
				(rs, i) -> rs.getLong(1), penggunaId);
		return ids.isEmpty() ? null : ids.get(0);
	}
}
