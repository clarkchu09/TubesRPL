package com.example.TubesRPL.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Helper untuk membaca dan memvalidasi sesi login. */
public final class Sesi {

	public static final String KEY = "user";

	private Sesi() {
	}

	/** Mengembalikan pengguna login, atau null bila belum login. */
	public static SessionUser saatIni(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session == null ? null : (SessionUser) session.getAttribute(KEY);
	}

	/** Wajib login dengan peran tertentu; kalau tidak, lempar 401 / 403. */
	public static SessionUser wajib(HttpServletRequest request, String peran) {
		SessionUser user = saatIni(request);
		if (user == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login");
		}
		if (peran != null && !peran.equals(user.peran())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tidak berhak mengakses");
		}
		return user;
	}
}
