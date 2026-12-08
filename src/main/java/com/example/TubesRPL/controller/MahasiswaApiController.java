package com.example.TubesRPL.controller;

import com.example.TubesRPL.repository.JadwalRepository;
import com.example.TubesRPL.repository.KelompokRepository;
import com.example.TubesRPL.repository.MahasiswaRepository;
import com.example.TubesRPL.security.SessionUser;
import com.example.TubesRPL.security.Sesi;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/api/mahasiswa")
public class MahasiswaApiController {

	public record SimpanKelas(int semester, List<Long> kelasIds) {
	}

	public record UbahAnggota(List<Long> mahasiswaIds) {
	}

	private final JadwalRepository repo;
	private final MahasiswaRepository mhs;
	private final KelompokRepository kel;

	public MahasiswaApiController(JadwalRepository repo, MahasiswaRepository mhs, KelompokRepository kel) {
		this.repo = repo;
		this.mhs = mhs;
		this.kel = kel;
	}

	/** id mahasiswa dari sesi (BUKAN dari request, supaya tidak bisa dipalsukan). */
	private long profil(HttpServletRequest request) {
		SessionUser user = Sesi.wajib(request, "mahasiswa");
		if (user.profilId() == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil mahasiswa tidak ditemukan");
		}
		return user.profilId();
	}

	@GetMapping("/dashboard")
	public Map<String, Object> dashboard(HttpServletRequest request) {
		long id = profil(request);
		Map<String, Object> hasil = new LinkedHashMap<>(repo.profilMahasiswa(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil mahasiswa tidak ditemukan")));
		hasil.put("jadwal", repo.jadwalMahasiswa(id));
		return hasil;
	}

	// ---------- Isi Jadwal ----------
	@GetMapping("/kelas")
	public List<Map<String, Object>> kelas(@RequestParam int semester, HttpServletRequest request) {
		return mhs.kelasSemester(profil(request), semester);
	}

	@PutMapping("/kelas")
	public ResponseEntity<Void> simpanKelas(@RequestBody SimpanKelas body, HttpServletRequest request) {
		mhs.simpanKelas(profil(request), body.semester(), body.kelasIds() == null ? List.of() : body.kelasIds());
		return ResponseEntity.noContent().build();
	}

	// ---------- Isi Tugas Besar ----------
	@GetMapping("/tugas-besar")
	public List<Map<String, Object>> daftarTugas(HttpServletRequest request) {
		return mhs.daftarTugasBesar(profil(request));
	}

	@GetMapping("/tugas-besar/{id}/kelompok")
	public Map<String, Object> detailKelompok(@PathVariable long id, HttpServletRequest request) {
		long saya = profil(request);
		if (!mhs.mengambilTugasBesar(saya, id)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Anda tidak mengambil kelas ini");
		}
		Map<String, Object> hasil = new LinkedHashMap<>();
		hasil.put("kelompok", kel.daftar(id));
		hasil.put("kelompokSaya", kel.kelompokDari(id, saya));
		hasil.put("tersedia", kel.tersedia(id));
		return hasil;
	}

	@PostMapping("/kelompok/{id}/join")
	public ResponseEntity<Void> join(@PathVariable long id, HttpServletRequest request) {
		kel.gabung(id, profil(request));
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/kelompok/{id}/anggota")
	public ResponseEntity<Void> ubahAnggota(@PathVariable long id, @RequestBody UbahAnggota body,
			HttpServletRequest request) {
		if (!kel.adaAnggota(id, profil(request))) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hanya anggota kelompok yang boleh mengubahnya");
		}
		// mahasiswa hanya boleh menambah anggota; anggota lama (termasuk dirinya) tidak bisa dihapus
		kel.tambahAnggota(id, body.mahasiswaIds() == null ? List.of() : body.mahasiswaIds());
		return ResponseEntity.noContent().build();
	}
}