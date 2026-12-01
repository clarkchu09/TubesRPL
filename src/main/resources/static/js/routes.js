import { routes as mahasiswaRoutes } from "./pages/mahasiswa.js";
import { routes as dosenKelompokRoutes } from "./pages/dosen-kelompok.js";
import { routes as dosenJadwalRoutes } from "./pages/dosen-jadwal.js";
import { routes as adminRoutes } from "./pages/admin.js";

export const routes = {
  ...mahasiswaRoutes,
  ...dosenKelompokRoutes,
  ...dosenJadwalRoutes,
  ...adminRoutes,
};