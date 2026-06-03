import type {
  ApiResponse,
  AdminAuditLog,
  AuthResponse,
  Club,
  Complaint,
  EventItem,
  PagedResponse,
  Post,
  PostComment,
  PostLikeUser,
  PremiumPurchase,
  PremiumSubscription,
  Reservation,
  Review,
  User,
  VenueItem,
  AdminCategory,
  CreateCategoryPayload,
  UpdateCategoryPayload,
  AdminPostComment,
  AdminMotorRideStats,
  AdminFootActivityStats,
  MotorRideLiveStatus,
  FootActivityLiveStatus,
  MotorRideParticipantProfile,
  FootActivityParticipantProfile,
  MotorRideLocationPing,
  FootActivityLocationPing,
  MotorRideGeofenceEvent,
  FootActivityGeofenceEvent
  ,AdminPaymentTransaction,AdminPaymentDetail,TrustScoreAppeal
} from "./types";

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

async function requestBlob(path: string, retryOnUnauthorized = true): Promise<Blob> {
  const session = await ensureFreshSession();
  const headers = new Headers();
  if (session?.accessToken) {
    headers.set("Authorization", `Bearer ${session.accessToken}`);
  }

  const response = await safeFetch(path, { headers });
  if (response.status === 401 && retryOnUnauthorized && session) {
    try {
      await refreshSession(session);
      return requestBlob(path, false);
    } catch (error) {
      clearSession();
      throw error;
    }
  }

  if (!response.ok) {
    throw new ApiError("Sahiplik belgesi açılamadı.", response.status);
  }

  return response.blob();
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

function mapAdminCategory(item: CategoryDto, index = 0): AdminCategory {
  return {
    id: item.id,
    name: item.name,
    slug: item.slug,
    type: item.type,
    iconName: item.iconName,
    displayOrder: item.displayOrder ?? index + 1,
    isActive: item.isActive ?? true
  };
}

type CategoryDto = {
  id: string;
  name: string;
  slug: string;
  type: string;
  iconName: string;
  displayOrder?: number;
  isActive?: boolean;
};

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
  paymentTransactions: (page:number,pageSize:number) => request<PagedResponse<AdminPaymentTransaction>>(withPagination("/api/admin/insights/payments",page,pageSize)),
  paymentTransaction: (id:string) => request<AdminPaymentDetail>(`/api/admin/insights/payments/${id}`),
  refreshPaymentTransaction: (id:string) => request<AdminPaymentDetail>(`/api/admin/insights/payments/${id}/refresh-provider`,{method:"POST"}),
  trustAppeals: (page:number,pageSize:number,status?:string) => request<PagedResponse<TrustScoreAppeal>>(withPagination("/api/admin/insights/trust-appeals",page,pageSize,{status})),
  resolveTrustAppeal: (id:string,status:string,note?:string) => request<TrustScoreAppeal>(`/api/admin/insights/trust-appeals/${id}/resolve`,{method:"POST",body:JSON.stringify({status,note})}),
  adjustTrustScore: (userId:string,delta:number,reason:string) => request<void>(`/api/admin/insights/users/${userId}/trust-score`,{method:"POST",body:JSON.stringify({delta,reason})}),
  socialFeed: (page: number, pageSize: number, scope = "all") =>
    request<PagedResponse<Post>>(withPagination("/api/social/feed", page, pageSize, { scope })),
  postComments: (postId: string, page = 1, pageSize = 50) =>
    request<PagedResponse<PostComment>>(withPagination(`/api/social/posts/${postId}/comments`, page, pageSize)),
  postLikes: (postId: string, page = 1, pageSize = 50) =>
    request<PagedResponse<PostLikeUser>>(withPagination(`/api/social/posts/${postId}/likes`, page, pageSize)),
  clubs: (page: number, pageSize: number) => request<PagedResponse<Club>>(withPagination("/api/social/clubs", page, pageSize)),
  complaints: (page: number, pageSize: number, status?: string, targetType?: string) =>
    request<PagedResponse<Complaint>>(withPagination("/api/admin/complaints", page, pageSize, { status, targetType })),
  updateComplaintStatus: (id: string, status: string, note?: string) =>
    request<Complaint>(`/api/admin/complaints/${id}/status`, {
      method: "POST",
      body: JSON.stringify({ status, note })
    }),
  removePost: (id: string, reason?: string) =>
    request<void>(`/api/admin/posts/${id}/remove`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  removeComment: (id: string, reason?: string) =>
    request<void>(`/api/admin/comments/${id}/remove`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  removeMessage: (id: string, reason?: string) =>
    request<void>(`/api/admin/messages/${id}/remove`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  suspendClub: (id: string, reason?: string) =>
    request<void>(`/api/admin/clubs/${id}/suspend`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  auditLogs: (page: number, pageSize: number, action?: string, targetType?: string) =>
    request<PagedResponse<AdminAuditLog>>(withPagination("/api/admin/audit-logs", page, pageSize, { action, targetType })),
  venueReviews: (venueId: string) => request<Review[]>(`/api/reviews/venue/${venueId}`),
  userReviews: (userId: string) => request<Review[]>(`/api/reviews/user/${userId}`),
  approveVenue: (id: string) =>
    request<void>(`/api/admin/venues/${id}/approve`, {
      method: "POST"
    }),
  rejectVenue: (id: string, reason: string) =>
    request<void>(`/api/admin/venues/${id}/reject`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  async openVenueOwnershipProof(id: string) {
    const preview = window.open("", "_blank");
    try {
      const blob = await requestBlob(`/api/venues/${id}/ownership-proof`);
      const url = URL.createObjectURL(blob);
      if (preview) {
        preview.opener = null;
        preview.location.href = url;
      } else {
        window.open(url, "_blank", "noopener,noreferrer");
      }
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000);
    } catch (error) {
      preview?.close();
      throw error;
    }
  },
  blockUser: (id: string) =>
    request<void>(`/api/admin/users/${id}/block`, {
      method: "POST"
    }),
  premiumSubscriptions: () => request<PremiumSubscription[]>("/api/admin/premium/subscriptions"),
  premiumPurchases: (page = 1, pageSize = 20) =>
    request<PremiumPurchase[]>(withPagination("/api/admin/premium/purchases", page, pageSize)),
  assignUserPremium: (userId: string, planCode: string, endsAt?: string) =>
    request<void>(`/api/admin/premium/users/${userId}/subscription`, {
      method: "POST",
      body: JSON.stringify({ planCode, endsAt: endsAt ?? null })
    }),
  assignClubPremium: (clubId: string, planCode: string, endsAt?: string) =>
    request<void>(`/api/admin/premium/clubs/${clubId}/subscription`, {
      method: "POST",
      body: JSON.stringify({ planCode, endsAt: endsAt ?? null })
    }),
  createFeatureOverride: (payload: {
    targetType: string;
    targetId: string;
    featureCode: string;
    isEnabled?: boolean;
    limitValue?: number;
    limitPeriod?: string;
    endsAt?: string;
    reason?: string;
  }) =>
    request<void>("/api/admin/premium/feature-overrides", {
      method: "POST",
      body: JSON.stringify(payload)
    }),
  premiumPlans: () => request<Array<{ code: string; name: string; priceMonthly?: number; currency: string }>>("/api/premium/plans"),
  categories: async () => {
    try {
      const items = await request<CategoryDto[]>("/api/admin/categories");
      return (items ?? []).map(mapAdminCategory);
    } catch (error) {
      if (error instanceof ApiError && error.status === 404) {
        const items = await request<CategoryDto[]>("/api/categories");
        return (items ?? []).map(mapAdminCategory);
      }
      throw error;
    }
  },
  createCategory: (payload: CreateCategoryPayload) =>
    request<AdminCategory>("/api/admin/categories", {
      method: "POST",
      body: JSON.stringify(payload)
    }),
  updateCategory: (id: string, payload: UpdateCategoryPayload) =>
    request<AdminCategory>(`/api/admin/categories/${id}`, {
      method: "PUT",
      body: JSON.stringify(payload)
    }),
  deactivateCategory: (id: string) =>
    request<void>(`/api/admin/categories/${id}/deactivate`, {
      method: "POST"
    }),
  adminReviews: (page: number, pageSize: number, targetType?: string, targetId?: string) =>
    request<PagedResponse<Review>>(withPagination("/api/admin/reviews", page, pageSize, { targetType, targetId })),
  adminPostComments: (page: number, pageSize: number) =>
    request<PagedResponse<AdminPostComment>>(withPagination("/api/admin/post-comments", page, pageSize)),
  motorRideStats: () => request<AdminMotorRideStats>("/api/admin/motor-rides/stats"),
  motorRides: (page: number, pageSize: number, sessionStatus?: string) =>
    request<PagedResponse<EventItem>>(withPagination("/api/admin/motor-rides", page, pageSize, { sessionStatus })),
  motorRideLive: (eventId: string) => request<MotorRideLiveStatus>(`/api/admin/motor-rides/${eventId}/live`),
  motorRideParticipants: (eventId: string) => request<MotorRideParticipantProfile[]>(`/api/admin/motor-rides/${eventId}/participants`),
  motorRideLocationPings: (eventId: string, userId?: string, limit = 500) => {
    const params = new URLSearchParams({ limit: String(limit) });
    if (userId) params.set("userId", userId);
    return request<MotorRideLocationPing[]>(`/api/admin/motor-rides/${eventId}/location-pings?${params.toString()}`);
  },
  motorRideGeofenceEvents: (eventId: string, userId?: string) => {
    const params = new URLSearchParams();
    if (userId) params.set("userId", userId);
    const query = params.toString();
    return request<MotorRideGeofenceEvent[]>(`/api/admin/motor-rides/${eventId}/geofence-events${query ? `?${query}` : ""}`);
  },
  completeMotorRide: (eventId: string, force = false) =>
    request<void>(`/api/admin/motor-rides/${eventId}/complete`, {
      method: "POST",
      body: JSON.stringify({ force })
    }),
  cancelMotorRide: (eventId: string) =>
    request<void>(`/api/admin/motor-rides/${eventId}/cancel`, {
      method: "POST"
    }),
  footActivityStats: () => request<AdminFootActivityStats>("/api/admin/foot-activities/stats"),
  footActivities: (page: number, pageSize: number, sessionStatus?: string, mode?: string) =>
    request<PagedResponse<EventItem>>(withPagination("/api/admin/foot-activities", page, pageSize, { sessionStatus, mode })),
  footActivityLive: (eventId: string) => request<FootActivityLiveStatus>(`/api/admin/foot-activities/${eventId}/live`),
  footActivityParticipants: (eventId: string) => request<FootActivityParticipantProfile[]>(`/api/admin/foot-activities/${eventId}/participants`),
  footActivityLocationPings: (eventId: string, userId?: string, limit = 500) => {
    const params = new URLSearchParams({ limit: String(limit) });
    if (userId) params.set("userId", userId);
    return request<FootActivityLocationPing[]>(`/api/admin/foot-activities/${eventId}/location-pings?${params.toString()}`);
  },
  footActivityGeofenceEvents: (eventId: string, userId?: string) => {
    const params = new URLSearchParams();
    if (userId) params.set("userId", userId);
    const query = params.toString();
    return request<FootActivityGeofenceEvent[]>(`/api/admin/foot-activities/${eventId}/geofence-events${query ? `?${query}` : ""}`);
  },
  completeFootActivity: (eventId: string, force = false) =>
    request<void>(`/api/admin/foot-activities/${eventId}/complete`, {
      method: "POST",
      body: JSON.stringify({ force })
    }),
  cancelFootActivity: (eventId: string) =>
    request<void>(`/api/admin/foot-activities/${eventId}/cancel`, {
      method: "POST"
    }),
  removeReview: (id: string, reason?: string) =>
    request<void>(`/api/admin/reviews/${id}/remove`, {
      method: "POST",
      body: JSON.stringify({ reason })
    })
};
