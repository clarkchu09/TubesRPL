package com.example.TubesRPL.controller;

import com.example.TubesRPL.repository.DosenRepository;
import com.example.TubesRPL.repository.JadwalRepository;
import com.example.TubesRPL.repository.KelompokRepository;
import com.example.TubesRPL.security.SessionUser;
import com.example.TubesRPL.security.Sesi;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/dosen")
public class DosenApiController {

	private static final int UKURAN_HALAMAN = 3;

	public record UbahKelompok(List<Long> mahasiswaIds, Integer kuota) {
	}

	public record BuatTugasBesar(Long kelasId, String judul) {
	}

	public record BuatJadwal(Long kelompokId, LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai,
			Long ruanganId) {
	}

	private final JadwalRepository repo;
	private final DosenRepository dosen;
	private final KelompokRepository kel;

	public DosenApiController(JadwalRepository repo, DosenRepository dosen, KelompokRepository kel) {
		this.repo = repo;
		this.dosen = dosen;
		this.kel = kel;
	}

	private long dosenId(HttpServletRequest request) {
		SessionUser user = Sesi.wajib(request, "dosen");
		if (user.profilId() == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil dosen tidak ditemukan");
		}
		return user.profilId();
	}

	private void wajibTugasMilik(long dosenId, long tugasId) {
		if (!dosen.tugasMilik(dosenId, tugasId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tugas besar ini bukan milik Anda");
		}
	}

	private void wajibKelompokMilik(long dosenId, long kelompokId) {
		if (!dosen.kelompokMilik(dosenId, kelompokId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Kelompok ini bukan milik Anda");
		}
	}

	@GetMapping("/dashboard")
	public Map<String, Object> dashboard(@RequestParam(defaultValue = "1") int page, HttpServletRequest request) {
		long id = dosenId(request);
		int total = repo.hitungJadwalDosen(id);
		int totalHalaman = Math.max(1, (int) Math.ceil(total / (double) UKURAN_HALAMAN));
		int halaman = Math.min(Math.max(page, 1), totalHalaman);

		Map<String, Object> hasil = new LinkedHashMap<>(repo.profilDosen(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil dosen tidak ditemukan")));
		hasil.put("total", total);
		hasil.put("page", halaman);
		hasil.put("pageSize", UKURAN_HALAMAN);
		hasil.put("totalPages", totalHalaman);
		hasil.put("jadwal", repo.jadwalDosen(id, UKURAN_HALAMAN, (halaman - 1) * UKURAN_HALAMAN));
		return hasil;
	}

	// ---------- Kelola Kelompok ----------
	@GetMapping("/tugas-besar")
	public List<Map<String, Object>> tugasBesar(HttpServletRequest request) {
		return dosen.tugasBesar(dosenId(request));
	}

	/** Kelas yang diampu dosen pada periode aktif, untuk form "Buat Tugas Besar". */
	@GetMapping("/kelas")
	public List<Map<String, Object>> kelas(HttpServletRequest request) {
		return dosen.kelasDosen(dosenId(request));
	}

	@PostMapping("/tugas-besar")
	public ResponseEntity<Map<String, Object>> buatTugasBesar(@RequestBody BuatTugasBesar b,
			HttpServletRequest request) {
		long id = dosenId(request);
		String judul = b.judul() == null ? "" : b.judul().trim();
		if (b.kelasId() == null || judul.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pilih kelas dan isi judul tugas besar");
		}
		if (judul.length() > 200) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Judul tugas besar maksimal 200 karakter");
		}
		if (!dosen.kelasMilik(id, b.kelasId())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Kelas ini bukan milik Anda");
		}
		if (dosen.tugasAda(b.kelasId(), judul)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Tugas besar dengan judul ini sudah ada di kelas tersebut");
		}
		long baru = dosen.tambahTugasBesar(b.kelasId(), judul);
		return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", baru));
	}

	@GetMapping("/tugas-besar/{id}/kelompok")
	public Map<String, Object> kelompok(@PathVariable long id, HttpServletRequest request) {
		wajibTugasMilik(dosenId(request), id);
		Map<String, Object> hasil = new LinkedHashMap<>();
		hasil.put("kelompok", kel.daftar(id));
		hasil.put("tersedia", kel.tersedia(id));
		return hasil;
	}

	@PostMapping("/tugas-besar/{id}/kelompok")
	public ResponseEntity<Void> tambahSlot(@PathVariable long id, HttpServletRequest request) {
		wajibTugasMilik(dosenId(request), id);
		kel.tambahSlot(id);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/kelompok/{id}")
	public ResponseEntity<Void> ubahKelompok(@PathVariable long id, @RequestBody UbahKelompok body,
			HttpServletRequest request) {
		wajibKelompokMilik(dosenId(request), id);
		kel.ubahAnggota(id, body.mahasiswaIds() == null ? List.of() : body.mahasiswaIds(), body.kuota());
		return ResponseEntity.noContent().build();
	}

	// ---------- Matriks & Penjadwalan ----------
	@GetMapping("/kelompok-opsi")
	public List<Map<String, Object>> opsiKelompok(HttpServletRequest request) {
		return dosen.opsiKelompok(dosenId(request));
	}

	@GetMapping("/ruangan")
	public List<Map<String, Object>> ruangan(HttpServletRequest request) {
		dosenId(request);
		return dosen.ruangan();
	}

	@GetMapping("/matriks")
	public Map<String, Object> matriks(@RequestParam long kelompokId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate senin, HttpServletRequest request) {
		wajibKelompokMilik(dosenId(request), kelompokId);
		return dosen.matriks(kelompokId, senin);
	}

	/**
	 * REQ-DSN-05: cek bentrok sebelum jadwal dibuat (dipanggil halaman penjadwalan setiap kali
	 * tanggal/jam/kelompok diganti). Jawaban: {"bentrok": ["...", ...]}; daftar kosong = slot boleh dipakai.
	 */
	@GetMapping("/jadwal/cek")
	public Map<String, Object> cekJadwal(@RequestParam long kelompokId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tanggal,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime jamMulai,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime jamSelesai,
			HttpServletRequest request) {
		wajibKelompokMilik(dosenId(request), kelompokId);
		if (!jamSelesai.isAfter(jamMulai)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Waktu selesai harus setelah waktu mulai");
		}
		return Map.of("bentrok", dosen.cekBentrok(kelompokId, tanggal, jamMulai, jamSelesai));
	}

	@PostMapping("/jadwal")
	public ResponseEntity<Void> buatJadwal(@RequestBody BuatJadwal b, HttpServletRequest request) {
		long id = dosenId(request);
		if (b.kelompokId() == null || b.tanggal() == null || b.jamMulai() == null || b.jamSelesai() == null
				|| b.ruanganId() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data jadwal belum lengkap");
		}
		if (!b.jamSelesai().isAfter(b.jamMulai())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Waktu selesai harus setelah waktu mulai");
		}
		wajibKelompokMilik(id, b.kelompokId());
		// REQ-DSN-05: slot yang bentrok dengan jadwal anggota/dosen tidak boleh dipakai
		List<String> bentrok = dosen.cekBentrok(b.kelompokId(), b.tanggal(), b.jamMulai(), b.jamSelesai());
		if (!bentrok.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Jadwal bentrok: " + String.join("; ", bentrok));
		}
		dosen.buatJadwal(id, b.kelompokId(), b.tanggal(), b.jamMulai(), b.jamSelesai(), b.ruanganId());
		return ResponseEntity.noContent().build();
	}
}