package com.example.TubesRPL.security;

import java.io.Serializable;

/**
 * Data pengguna yang disimpan di HttpSession setelah login.
 *
 * @param penggunaId id di tabel pengguna
 * @param nama       nama tampilan
 * @param peran      "mahasiswa" | "dosen" | "admin"
 * @param profilId   id di tabel mahasiswa / dosen (null untuk admin)
 */
public record SessionUser(long penggunaId, String nama, String peran, Long profilId) implements Serializable {
}
