// =====================================================================
// HALAMAN ADMIN: admin-jadwal.html
// Pemilik: Alfon
// Upload & baca file Excel ada di js/upload.js
// =====================================================================
import { initPage, requireRole } from "../common.js";
import { initUploadPanel } from "../upload.js";

await requireRole("admin");

document.querySelectorAll(".upload-section").forEach(initUploadPanel);

initPage();
