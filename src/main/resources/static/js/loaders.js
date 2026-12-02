import { api } from "./api.js";
import { ctx } from "./pages/shared.js";

export const loaders = {
  "/dashboard/mahasiswa": () => api.get("/api/mahasiswa/dashboard"),
  "/dashboard/dosen": () => api.get(`/api/dosen/dashboard?page=${ctx.local.page ?? 1}`),
};