package com.example.TubesRPL.controller;

import com.example.TubesRPL.repository.PenggunaRepository;
import com.example.TubesRPL.security.SessionUser;
import com.example.TubesRPL.security.Sesi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AuthController {

	/** Peran di front-end -> nilai enum peran_pengguna di database. */
	private static final Map<String, String> PERAN = Map.of(
			"student", "mahasiswa",
			"lecturer", "dosen",
			"admin", "admin");

	public record LoginRequest(String email, String password, String peran) {
	}

	private final PenggunaRepository repo;
	private final PasswordEncoder encoder;
	/** Hash palsu agar waktu respons tetap mirip walau email tidak ditemukan. */
	private final String hashPalsu;

	public AuthController(PenggunaRepository repo, PasswordEncoder encoder) {
		this.repo = repo;
		this.encoder = encoder;
		this.hashPalsu = encoder.encode("tidak-dipakai");
	}

	@PostMapping("/login")
	public Map<String, Object> login(@RequestBody LoginRequest body, HttpServletRequest request) {
		String peran = body.peran() == null ? null : PERAN.get(body.peran());
		if (peran == null || body.email() == null || body.password() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data login tidak lengkap");
		}

		Optional<PenggunaRepository.Row> row = repo.cariByEmail(body.email().trim());
		boolean passwordCocok = encoder.matches(body.password(), row.map(PenggunaRepository.Row::passwordHash).orElse(hashPalsu));
		// pesan sengaja sama untuk email salah, password salah, maupun peran salah
		if (row.isEmpty() || !passwordCocok || !row.get().peran().equals(peran)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email atau password salah");
		}

		PenggunaRepository.Row p = row.get();
		SessionUser user = new SessionUser(p.id(), p.nama(), p.peran(), repo.cariProfilId(p.peran(), p.id()));

		// sesi baru setiap login (mencegah session fixation)
		HttpSession lama = request.getSession(false);
		if (lama != null) {
			lama.invalidate();
		}
		HttpSession session = request.getSession(true);
		session.setMaxInactiveInterval(2 * 60 * 60);
		session.setAttribute(Sesi.KEY, user);

		return infoPengguna(user);
	}

	/** Dipanggil front-end saat halaman dibuka untuk mengetahui apakah sesi masih berlaku. */
	@GetMapping("/me")
	public Map<String, Object> me(HttpServletRequest request) {
		SessionUser user = Sesi.saatIni(request);
		if (user == null) {
			return Map.of("authenticated", false);
		}
		return infoPengguna(user);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return ResponseEntity.noContent().build();
	}

	private static Map<String, Object> infoPengguna(SessionUser user) {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("authenticated", true);
		m.put("nama", user.nama());
		m.put("peran", user.peran());
		return m;
	}
}
