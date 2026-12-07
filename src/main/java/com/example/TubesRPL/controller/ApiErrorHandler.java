package com.example.TubesRPL.controller;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Semua error API dikembalikan sebagai JSON {"message": "..."} supaya front-end (js/api.js)
 * selalu bisa menampilkan pesannya.
 */
@RestControllerAdvice
public class ApiErrorHandler {

	/** Error yang sengaja dilempar controller/repository (400, 401, 403, 404, ...). */
	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
		String pesan = e.getReason() == null ? "Permintaan gagal." : e.getReason();
		return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", pesan));
	}

	/** Aturan di database yang dilanggar (kuota penuh, ruangan bentrok, sudah punya kelompok, dst). */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, String>> basisData(DataIntegrityViolationException e) {
		String detail = e.getMostSpecificCause().getMessage();
		detail = detail == null ? "" : detail;
		String pesan;
		if (detail.contains("Kuota kelompok")) {
			pesan = "Kuota kelompok sudah penuh.";
		} else if (detail.contains("lebih kecil dari jumlah anggota")) {
			pesan = "Kuota tidak boleh lebih kecil dari jumlah anggota saat ini.";
		} else if (detail.contains("uq_satu_kelompok_per_tugas")) {
			pesan = "Mahasiswa sudah memiliki kelompok pada tugas besar ini.";
		} else if (detail.contains("ex_presentasi_ruangan")) {
			pesan = "Ruangan sudah dipakai presentasi lain pada waktu tersebut.";
		} else {
			pesan = "Data bentrok dengan data yang sudah ada.";
		}
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", pesan));
	}
}
