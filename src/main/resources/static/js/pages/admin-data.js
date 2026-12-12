import { initPage, requireRole } from "../common.js";
import { initUploadPanel } from "../upload.js";

await requireRole("admin");

document.querySelectorAll(".upload-section").forEach(initUploadPanel);

initPage();
