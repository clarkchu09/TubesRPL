// =====================================================================
// DATA / STATE UTAMA (versi akhir, setelah data tiap modul dipindah)
// Pemilik: Alfon.
//   data/mahasiswa.js       -> Jamie   (schedules, semesterCourses, taskOptions, groupMembers, availableStudents)
//   data/dosen-kelompok.js  -> Roy     (lecturerStudents, lecturerRows)
//   data/dosen-jadwal.js    -> Clark   (matrixDays, matrixTimes, matrixSlots)
// Nanti, bagian ini diganti pemanggilan fetch("/api/...") ke Spring Boot.
// =====================================================================

import { taskOptions, groupMembers } from "./data/mahasiswa.js";

export const roles = [
  { id: "student", label: "Mahasiswa", icon: "/assets/bfc3b.svg", iconClass: "role-icon--student", path: "/login/mahasiswa" },
  { id: "lecturer", label: "Dosen", icon: "/assets/a6017.svg", iconClass: "role-icon--lecturer", path: "/login/dosen" },
  { id: "admin", label: "Admin", icon: "/assets/5219e.svg", iconClass: "role-icon--admin", path: "/" },
];

// State aplikasi (disimpan di memori selama halaman terbuka)
export const state = {
  language: localStorage.getItem("app-language") === "en" ? "en" : "id",
  selectedCourses: new Set(),
  joinedGroups: { [taskOptions[0]]: 1 },
  members: [...groupMembers[0]],
};
