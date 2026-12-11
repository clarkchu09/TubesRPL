package com.example.TubesRPL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.TubesRPL.controller.DosenApiController;
import com.example.TubesRPL.repository.DosenRepository;
import com.example.TubesRPL.repository.JadwalRepository;
import com.example.TubesRPL.repository.KelompokRepository;
import com.example.TubesRPL.security.SessionUser;
import com.example.TubesRPL.security.Sesi;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

class DosenApiControllerTest {

	private static final long DOSEN_ID = 10L;
	private static final long KELOMPOK_ID = 5L;
	private static final long RUANGAN_ID = 3L;
	private static final LocalDate TANGGAL = LocalDate.of(2026, 12, 17);
	private static final LocalTime MULAI = LocalTime.of(9, 0);
	private static final LocalTime SELESAI = LocalTime.of(10, 0);

	private DosenRepository dosenRepo;
	private DosenApiController controller;

	@BeforeEach
	void setUp() {
		dosenRepo = mock(DosenRepository.class);
		controller = new DosenApiController(mock(JadwalRepository.class), dosenRepo,
				mock(KelompokRepository.class));
	}

	//fungsi bantu 

	private MockHttpServletRequest requestDosen() {
		return requestDengan("dosen", DOSEN_ID);
	}

	private MockHttpServletRequest requestDengan(String peran, Long profilId) {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.getSession(true).setAttribute(Sesi.KEY, new SessionUser(1L, "Uji", peran, profilId));
		return request;
	}

	private DosenApiController.BuatJadwal data(Long kelompokId, LocalDate tanggal, LocalTime mulai,
			LocalTime selesai, Long ruanganId) {
		return new DosenApiController.BuatJadwal(kelompokId, tanggal, mulai, selesai, ruanganId);
	}

	private DosenApiController.BuatJadwal dataValid() {
		return data(KELOMPOK_ID, TANGGAL, MULAI, SELESAI, RUANGAN_ID);
	}

	private void cekError(HttpStatus status, String pesan, Executable aksi) {
		ResponseStatusException e = assertThrows(ResponseStatusException.class, aksi);
		assertEquals(status.value(), e.getStatusCode().value());
		assertEquals(pesan, e.getReason());
	}

	private void cekDataKosong(DosenApiController.BuatJadwal b) {
		cekError(HttpStatus.BAD_REQUEST, "Data jadwal belum lengkap",
				() -> controller.buatJadwal(b, requestDosen()));
		verifyNoInteractions(dosenRepo);
	}

	//login & peran 

	@Test
	void testBelumLogin() {
		cekError(HttpStatus.UNAUTHORIZED, "Belum login",
				() -> controller.buatJadwal(dataValid(), new MockHttpServletRequest()));
		verifyNoInteractions(dosenRepo);
	}

	@Test
	void testBukanDosen() {
		cekError(HttpStatus.FORBIDDEN, "Tidak berhak mengakses",
				() -> controller.buatJadwal(dataValid(), requestDengan("mahasiswa", 99L)));
		verifyNoInteractions(dosenRepo);
	}

	@Test
	void testProfilDosenKosong() {
		cekError(HttpStatus.NOT_FOUND, "Profil dosen tidak ditemukan",
				() -> controller.buatJadwal(dataValid(), requestDengan("dosen", null)));
		verifyNoInteractions(dosenRepo);
	}

	//data kosong 

	@Test
	void testKelompokIdKosong() {
		cekDataKosong(data(null, TANGGAL, MULAI, SELESAI, RUANGAN_ID));
	}

	@Test
	void testTanggalKosong() {
		cekDataKosong(data(KELOMPOK_ID, null, MULAI, SELESAI, RUANGAN_ID));
	}

	@Test
	void testJamMulaiKosong() {
		cekDataKosong(data(KELOMPOK_ID, TANGGAL, null, SELESAI, RUANGAN_ID));
	}

	@Test
	void testJamSelesaiKosong() {
		cekDataKosong(data(KELOMPOK_ID, TANGGAL, MULAI, null, RUANGAN_ID));
	}

	@Test
	void testRuanganIdKosong() {
		cekDataKosong(data(KELOMPOK_ID, TANGGAL, MULAI, SELESAI, null));
	}

	//jam 

	@Test
	void testJamSelesaiSebelumMulai() {
		DosenApiController.BuatJadwal b = data(KELOMPOK_ID, TANGGAL, SELESAI, MULAI, RUANGAN_ID);
		cekError(HttpStatus.BAD_REQUEST, "Waktu selesai harus setelah waktu mulai",
				() -> controller.buatJadwal(b, requestDosen()));
		verifyNoInteractions(dosenRepo);
	}

	@Test
	void testJamSelesaiSamaDenganMulai() {
		DosenApiController.BuatJadwal b = data(KELOMPOK_ID, TANGGAL, MULAI, MULAI, RUANGAN_ID);
		cekError(HttpStatus.BAD_REQUEST, "Waktu selesai harus setelah waktu mulai",
				() -> controller.buatJadwal(b, requestDosen()));
		verifyNoInteractions(dosenRepo);
	}

	@Test
	void testSelisihSatuMenit() {
		LocalTime selesai = MULAI.plusMinutes(1);
		when(dosenRepo.kelompokMilik(DOSEN_ID, KELOMPOK_ID)).thenReturn(true);
		when(dosenRepo.cekBentrok(KELOMPOK_ID, TANGGAL, MULAI, selesai)).thenReturn(List.of());

		ResponseEntity<Void> hasil = controller
				.buatJadwal(data(KELOMPOK_ID, TANGGAL, MULAI, selesai, RUANGAN_ID), requestDosen());

		assertEquals(HttpStatus.NO_CONTENT.value(), hasil.getStatusCode().value());
	}

	//kepemilikan kelompok 

	@Test
	void testKelompokBukanMilikDosen() {
		when(dosenRepo.kelompokMilik(DOSEN_ID, KELOMPOK_ID)).thenReturn(false);

		cekError(HttpStatus.FORBIDDEN, "Kelompok ini bukan milik Anda",
				() -> controller.buatJadwal(dataValid(), requestDosen()));

		verify(dosenRepo, never()).cekBentrok(anyLong(), any(), any(), any());
		verify(dosenRepo, never()).buatJadwal(anyLong(), anyLong(), any(), any(), any(), anyLong());
	}

	//bentrok 

	@Test
	void testJadwalBentrok() {
		when(dosenRepo.kelompokMilik(DOSEN_ID, KELOMPOK_ID)).thenReturn(true);
		when(dosenRepo.cekBentrok(KELOMPOK_ID, TANGGAL, MULAI, SELESAI))
				.thenReturn(List.of("kuliah A", "ujian B"));

		cekError(HttpStatus.CONFLICT, "Jadwal bentrok: kuliah A; ujian B",
				() -> controller.buatJadwal(dataValid(), requestDosen()));

		verify(dosenRepo, never()).buatJadwal(anyLong(), anyLong(), any(), any(), any(), anyLong());
	}

	//berhasil 

	@Test
	void testBuatJadwalBerhasil() {
		when(dosenRepo.kelompokMilik(DOSEN_ID, KELOMPOK_ID)).thenReturn(true);
		when(dosenRepo.cekBentrok(KELOMPOK_ID, TANGGAL, MULAI, SELESAI)).thenReturn(List.of());

		ResponseEntity<Void> hasil = controller.buatJadwal(dataValid(), requestDosen());

		assertEquals(HttpStatus.NO_CONTENT.value(), hasil.getStatusCode().value());
		verify(dosenRepo).buatJadwal(DOSEN_ID, KELOMPOK_ID, TANGGAL, MULAI, SELESAI, RUANGAN_ID);
	}

	//error database 

	@Test
	void testErrorDatabaseDiteruskan() {
		when(dosenRepo.kelompokMilik(DOSEN_ID, KELOMPOK_ID)).thenReturn(true);
		when(dosenRepo.cekBentrok(KELOMPOK_ID, TANGGAL, MULAI, SELESAI)).thenReturn(List.of());
		doThrow(new DataIntegrityViolationException("ruangan bentrok")).when(dosenRepo)
				.buatJadwal(DOSEN_ID, KELOMPOK_ID, TANGGAL, MULAI, SELESAI, RUANGAN_ID);

		assertThrows(DataIntegrityViolationException.class,
				() -> controller.buatJadwal(dataValid(), requestDosen()));
	}
}
