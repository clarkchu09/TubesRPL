package com.example.TubesRPL.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

	//login
	@GetMapping({ "/", "/login/mahasiswa", "/login/dosen" })
	public String login() {
		return "forward:/login.html";
	}

	//mahasiswa
	@GetMapping("/dashboard/mahasiswa")
	public String dashboardMahasiswa() {
		return "forward:/dashboard-mahasiswa.html";
	}

	@GetMapping("/jadwal/mahasiswa")
	public String jadwalMahasiswa() {
		return "forward:/jadwal-mahasiswa.html";
	}

	@GetMapping("/tugas-besar/mahasiswa")
	public String tugasBesarMahasiswa() {
		return "forward:/tugas-besar-mahasiswa.html";
	}

	@GetMapping("/tugas-besar/edit")
	public String tugasBesarEdit() {
		return "forward:/tugas-besar-edit.html";
	}

	//dosen
	@GetMapping("/dashboard/dosen")
	public String dashboardDosen() {
		return "forward:/dashboard-dosen.html";
	}

	@GetMapping("/dosen/kelola-kelompok")
	public String dosenKelolaKelompok() {
		return "forward:/dosen-kelola-kelompok.html";
	}

	@GetMapping("/dosen/matriks")
	public String dosenMatriks() {
		return "forward:/dosen-matriks.html";
	}

	@GetMapping("/dosen/penjadwalan")
	public String dosenPenjadwalan() {
		return "forward:/dosen-penjadwalan.html";
	}

	// ---------- Admin ----------
	@GetMapping("/admin/data")
	public String adminData() {
		return "forward:/admin-data.html";
	}

	@GetMapping("/admin/jadwal")
	public String adminJadwal() {
		return "forward:/admin-jadwal.html";
	}
}
