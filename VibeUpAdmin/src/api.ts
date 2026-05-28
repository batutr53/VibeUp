import type { ApiResponse, AuthResponse, EventItem, PagedResponse, Reservation, User, VenueItem } from "./types";

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? "http://localhost:5023").replace(/\/$/, "");
const ACCESS_TOKEN_KEY = "vibeup_admin_access_token";
const REFRESH_TOKEN_KEY = "vibeup_admin_refresh_token";
const EXPIRES_AT_KEY = "vibeup_admin_expires_at";

export type Credentials = {
  emailOrPhone: string;
  password: string;
};

export type StoredSession = {
  accessToken: string;
  refreshToken: string;
  expiresAt: string;
};

export class ApiError extends Error {
  status?: number;
  errors: string[];

  constructor(message: string, status?: number, errors: string[] = []) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.errors = errors;
  }
}

export function getStoredSession(): StoredSession | null {
  const accessToken = localStorage.getItem(ACCESS_TOKEN_KEY);
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
  const expiresAt = localStorage.getItem(EXPIRES_AT_KEY);

  if (!accessToken || !refreshToken || !expiresAt) {
    return null;
  }

  return { accessToken, refreshToken, expiresAt };
}

export function saveSession(auth: AuthResponse): StoredSession {
  localStorage.setItem(ACCESS_TOKEN_KEY, auth.accessToken);
  localStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
  localStorage.setItem(EXPIRES_AT_KEY, auth.expiresAt);
  return {
    accessToken: auth.accessToken,
    refreshToken: auth.refreshToken,
    expiresAt: auth.expiresAt
  };
}

export function clearSession() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
  localStorage.removeItem(EXPIRES_AT_KEY);
}

function isExpiringSoon(session: StoredSession) {
  const expiresAt = new Date(session.expiresAt).getTime();
  return Number.isFinite(expiresAt) && expiresAt - Date.now() < 60_000;
}

async function parseApiResponse<T>(response: Response): Promise<T> {
  let payload: ApiResponse<T> | null = null;

  try {
    payload = (await response.json()) as ApiResponse<T>;
  } catch {
    throw new ApiError("Sunucudan okunabilir bir yanıt alınamadı.", response.status);
  }

  if (!response.ok || !payload.success) {
    throw new ApiError(payload.message || "İşlem tamamlanamadı.", response.status, payload.errors ?? []);
  }

  if (payload.data === null || payload.data === undefined) {
    return undefined as T;
  }

  return payload.data;
}

async function refreshSession(session: StoredSession): Promise<StoredSession> {
  const response = await safeFetch("/api/auth/refresh-token", {
    method: "POST",
    body: JSON.stringify({ refreshToken: session.refreshToken })
  });
  const auth = await parseApiResponse<AuthResponse>(response);
  return saveSession(auth);
}

async function ensureFreshSession() {
  const session = getStoredSession();
  if (!session) {
    return null;
  }

  if (!isExpiringSoon(session)) {
    return session;
  }

  return refreshSession(session);
}

async function request<T>(path: string, options: RequestInit = {}, retryOnUnauthorized = true): Promise<T> {
  const session = await ensureFreshSession();
  const headers = new Headers(options.headers);

  headers.set("Accept", "application/json");
  headers.set("Content-Type", "application/json");
  if (session?.accessToken) {
    headers.set("Authorization", `Bearer ${session.accessToken}`);
  }

  const response = await safeFetch(path, {
    ...options,
    headers
  });

  if (response.status === 401 && retryOnUnauthorized && session) {
    try {
      await refreshSession(session);
      return request<T>(path, options, false);
    } catch (error) {
      clearSession();
      throw error;
    }
  }

  return parseApiResponse<T>(response);
}

async function safeFetch(path: string, options: RequestInit) {
  try {
    return await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers: withJsonHeaders(options.headers)
    });
  } catch (error) {
    if (error instanceof TypeError) {
      throw new ApiError(`VibeUp API'ye ulaşılamıyor (${API_BASE_URL}). Backend çalışıyor mu ve CORS açık mı kontrol edin.`);
    }
    throw error;
  }
}

function withJsonHeaders(headersInit?: HeadersInit) {
  const headers = new Headers(headersInit);
  headers.set("Accept", "application/json");
  headers.set("Content-Type", "application/json");
  return headers;
}

function withPagination(path: string, page: number, pageSize: number, extraParams: Record<string, string | number | undefined> = {}) {
  const params = new URLSearchParams({
    page: String(page),
    pageSize: String(pageSize)
  });

  for (const [key, value] of Object.entries(extraParams)) {
    if (value !== undefined && value !== "") {
      params.set(key, String(value));
    }
  }

  return `${path}?${params.toString()}`;
}

export const api = {
  baseUrl: API_BASE_URL,
  async login(credentials: Credentials) {
    const auth = await request<AuthResponse>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(credentials)
    });
    saveSession(auth);
    return auth;
  },
  async logout() {
    const session = getStoredSession();
    if (!session) {
      clearSession();
      return;
    }

    try {
      await request<void>("/api/auth/logout", {
        method: "POST",
        body: JSON.stringify({ refreshToken: session.refreshToken })
      });
    } finally {
      clearSession();
    }
  },
  me: () => request<User>("/api/auth/me"),
  users: (page: number, pageSize: number) => request<PagedResponse<User>>(withPagination("/api/admin/users", page, pageSize)),
  events: (page: number, pageSize: number) => request<PagedResponse<EventItem>>(withPagination("/api/admin/events", page, pageSize)),
  venues: (page: number, pageSize: number, status?: string) =>
    request<PagedResponse<VenueItem>>(withPagination("/api/admin/venues", page, pageSize, { status })),
  reservations: (page: number, pageSize: number) =>
    request<PagedResponse<Reservation>>(withPagination("/api/admin/reservations", page, pageSize)),
  approveVenue: (id: string) =>
    request<void>(`/api/admin/venues/${id}/approve`, {
      method: "POST"
    }),
  rejectVenue: (id: string, reason: string) =>
    request<void>(`/api/admin/venues/${id}/reject`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  blockUser: (id: string) =>
    request<void>(`/api/admin/users/${id}/block`, {
      method: "POST"
    })
};
