export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

let onUnauthorized = () => {};
export function setUnauthorizedHandler(fn) {
  onUnauthorized = fn;
}

const PESAN_DEFAULT = {
  400: "Permintaan tidak valid.",
  401: "Sesi berakhir, silakan login kembali.",
  403: "Anda tidak berhak mengakses data ini.",
  404: "Data tidak ditemukan.",
  409: "Data bentrok dengan data yang sudah ada.",
};

async function request(method, url, body, opts = {}) {
  let res;
  try {
    res = await fetch(url, {
      method,
      credentials: "same-origin",
      headers: body === undefined ? {} : { "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, "Tidak dapat terhubung ke server.");
  }

  let payload = null;
  if ((res.headers.get("content-type") || "").includes("json")) {
    try {
      payload = await res.json();
    } catch {
      /* body kosong / bukan JSON */
    }
  }

  if (!res.ok) {
    const pesan =
      payload?.message || payload?.detail || PESAN_DEFAULT[res.status] ||
      (res.status >= 500 ? "Terjadi kesalahan di server." : "Permintaan gagal.");
    // login yang salah juga 401, tapi bukan "sesi berakhir" -> noAuthRedirect
    if (res.status === 401 && !opts.noAuthRedirect) onUnauthorized();
    throw new ApiError(res.status, pesan);
  }
  return res.status === 204 ? null : payload;
}

export const api = {
  get: (url, opts) => request("GET", url, undefined, opts),
  post: (url, body, opts) => request("POST", url, body, opts),
  put: (url, body, opts) => request("PUT", url, body, opts),
  del: (url, opts) => request("DELETE", url, undefined, opts),
};