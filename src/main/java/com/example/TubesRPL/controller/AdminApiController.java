package com.example.TubesRPL.controller;

import com.example.TubesRPL.repository.ImportRepository;
import com.example.TubesRPL.security.SessionUser;
import com.example.TubesRPL.security.Sesi;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

	private static final int MAKS_BARIS = 5000;

	public record ImportRequest(String namaFile, List<Map<String, Object>> baris) {
	}

	private final ImportRepository imp;

	public AdminApiController(ImportRepository imp) {
		this.imp = imp;
	}

	@PostMapping("/import/{jenis}")
	public Map<String, Object> impor(@PathVariable String jenis, @RequestBody ImportRequest body,
			HttpServletRequest request) {
		SessionUser admin = Sesi.wajib(request, "admin");
		if (!List.of("mahasiswa", "dosen", "jadwal").contains(jenis)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Jenis import tidak dikenal");
		}
		if (body.baris() == null || body.baris().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File tidak berisi data");
		}
		if (body.baris().size() > MAKS_BARIS) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maksimal " + MAKS_BARIS + " baris per file");
		}
		String namaFile = body.namaFile() == null ? "(tanpa nama)" : body.namaFile();
		try {
			int n = switch (jenis) {
				case "mahasiswa" -> imp.mahasiswa(body.baris());
				case "dosen" -> imp.dosen(body.baris());
				default -> imp.jadwal(body.baris());
			};
			imp.catat(jenis, namaFile, n, "berhasil", null, admin.penggunaId());
			return Map.of("jumlah", n);
		} catch (ResponseStatusException e) {
			imp.catat(jenis, namaFile, 0, "gagal", e.getReason(), admin.penggunaId());
			throw e;
		}
	}
}