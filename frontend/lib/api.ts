import type {
  AuthResponse, CatalogItem, Category, ContinueWatching, LibraryEntry, LibraryStatus,
  MediaType, SeasonDetail, Stats, TitleDetail, UpcomingItem, User,
  AppNotification, CalendarItem, HistoryItem, CustomList,
} from "./types";
import { mediaPath } from "./types";

const API_URL = (process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api").replace(/\/$/, "");
const TOKEN_KEY = "minha-lista-token";

export const getToken = () => (typeof window === "undefined" ? null : localStorage.getItem(TOKEN_KEY));
export const setToken = (t: string) => localStorage.setItem(TOKEN_KEY, t);
export const clearToken = () => localStorage.removeItem(TOKEN_KEY);

// Aviso de servidor acordando: se alguma chamada passar de 4s, quem estiver
// mostrando carregamento pode trocar o texto (ver componente Loading).
let slowCount = 0;
const slowListeners = new Set<(slow: boolean) => void>();
export const isApiSlow = () => slowCount > 0;
export function subscribeSlowApi(listener: (slow: boolean) => void): () => void {
  slowListeners.add(listener);
  return () => { slowListeners.delete(listener); };
}
function trackSlow<T>(promise: Promise<T>): Promise<T> {
  let counted = false;
  const timer = setTimeout(() => {
    counted = true;
    slowCount++;
    if (slowCount === 1) slowListeners.forEach((l) => l(true));
  }, 4000);
  const done = () => {
    clearTimeout(timer);
    if (counted) {
      slowCount = Math.max(0, slowCount - 1);
      if (slowCount === 0) slowListeners.forEach((l) => l(false));
    }
  };
  return promise.then((v) => { done(); return v; }, (e) => { done(); throw e; });
}

export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) { super(message); this.status = status; }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken();
  let res: Response;
  try {
    res = await trackSlow(fetch(`${API_URL}${path}`, {
      ...options,
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.headers || {}),
      },
    }));
  } catch {
    throw new ApiError("Não foi possível conectar ao servidor. Confira se a API está rodando e tente de novo.", 0);
  }
  if (res.status === 401 && !path.startsWith("/auth/")) {
    clearToken();
    if (typeof window !== "undefined" && window.location.pathname !== "/login") window.location.href = "/login";
  }
  if (!res.ok) {
    let message = `Erro ${res.status}. Tente de novo.`;
    try { const data = await res.json(); if (data?.message) message = data.message; } catch { /* mantém padrão */ }
    throw new ApiError(message, res.status);
  }
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

const body = (data: unknown): RequestInit => ({ method: "POST", body: JSON.stringify(data) });

export const api = {
  register: (name: string, email: string, password: string) =>
    request<{ email: string; message: string }>("/auth/register", body({ name, email, password })),
  verifyEmail: (email: string, code: string) =>
    request<AuthResponse>("/auth/verify-email", body({ email, code })),
  resendCode: (email: string) =>
    request<{ email: string; message: string }>("/auth/resend-code", body({ email })),
  forgotPassword: (email: string) =>
    request<{ email: string; message: string }>("/auth/forgot-password", body({ email })),
  resetPassword: (email: string, code: string, newPassword: string) =>
    request<AuthResponse>("/auth/reset-password", body({ email, code, newPassword })),
  login: (email: string, password: string) =>
    request<AuthResponse>("/auth/login", body({ email, password })),
  me: () => request<User>("/auth/me"),

  search: (q: string, category?: Category | "", filters?: { genre?: string; year?: string; minRating?: string }) => {
    const params = new URLSearchParams();
    if (q.trim()) params.set("q", q.trim());
    if (category) params.set("category", category);
    if (filters?.genre) params.set("genre", filters.genre);
    if (filters?.year) params.set("year", filters.year);
    if (filters?.minRating) params.set("minRating", filters.minRating);
    const qs = params.toString();
    return request<CatalogItem[]>(`/catalog/search${qs ? `?${qs}` : ""}`);
  },
  suggestions: (category?: Category | "") =>
    request<CatalogItem[]>(`/catalog/suggestions${category ? `?category=${category}` : ""}`),
  title: (mediaType: MediaType, tmdbId: number) =>
    request<TitleDetail>(`/catalog/titles/${mediaPath(mediaType)}/${tmdbId}`),
  season: (tmdbId: number, season: number) =>
    request<SeasonDetail>(`/catalog/titles/tv/${tmdbId}/seasons/${season}`),

  library: (status?: LibraryStatus) =>
    request<LibraryEntry[]>(`/library${status ? `?status=${status}` : ""}`),
  addToLibrary: (tmdbId: number, mediaType: MediaType, status: LibraryStatus) =>
    request<LibraryEntry>("/library", body({ tmdbId, mediaType, status })),
  updateLibrary: (id: number, data: { status?: LibraryStatus; rating?: number; favorite?: boolean }) =>
    request<LibraryEntry>(`/library/${id}`, { method: "PATCH", body: JSON.stringify(data) }),
  removeFromLibrary: (id: number) => request<void>(`/library/${id}`, { method: "DELETE" }),

  setEpisodeWatched: (id: number, season: number, episode: number, watched: boolean) =>
    request<unknown>(`/library/${id}/episodes/${season}/${episode}/watched`, { method: watched ? "POST" : "DELETE" }),
  markWatchedUpTo: (id: number, season: number, episode: number) =>
    request<void>(`/library/${id}/episodes/${season}/${episode}/watched-up-to`, { method: "POST" }),
  setSeasonWatched: (id: number, season: number, watched: boolean) =>
    request<unknown>(`/library/${id}/seasons/${season}/watched`, { method: watched ? "POST" : "DELETE" }),

  continueWatching: () => request<ContinueWatching[]>("/home/continue-watching"),
  upcoming: () => request<UpcomingItem[]>("/upcoming"),
  stats: () => request<Stats>("/stats"),

  async exportCsv(): Promise<void> {
    const token = getToken();
    let res: Response;
    try {
      res = await trackSlow(fetch(`${API_URL}/export.csv`, { headers: token ? { Authorization: `Bearer ${token}` } : {} }));
    } catch { throw new ApiError("Não foi possível conectar ao servidor para exportar.", 0); }
    if (!res.ok) {
      let message = `Erro ${res.status} ao exportar.`;
      try { const d = await res.json(); if (d?.message) message = d.message; } catch { /* padrão */ }
      throw new ApiError(message, res.status);
    }
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url; a.download = "minha-lista.csv";
    document.body.appendChild(a); a.click(); a.remove();
    URL.revokeObjectURL(url);
  },

  recommendations: () => request<CatalogItem[]>("/catalog/recommendations"),
  notifications: () => request<AppNotification[]>("/notifications"),
  unreadCount: () => request<{ count: number }>("/notifications/unread"),
  markNotificationRead: (id: number) => request<unknown>(`/notifications/${id}/read`, { method: "POST" }),
  markAllNotificationsRead: () => request<unknown>("/notifications/read-all", { method: "POST" }),
  calendar: () => request<CalendarItem[]>("/calendar"),
  history: () => request<HistoryItem[]>("/history"),
  lists: () => request<CustomList[]>("/lists"),
  createList: (name: string) => request<CustomList>("/lists", body({ name })),
  deleteList: (id: number) => request<unknown>(`/lists/${id}`, { method: "DELETE" }),
  addToList: (id: number, tmdbId: number, mediaType: MediaType) => request<unknown>(`/lists/${id}/items`, body({ tmdbId, mediaType })),
  removeFromList: (id: number, tmdbId: number, mediaType: MediaType) =>
    request<unknown>(`/lists/${id}/items/${mediaType}/${tmdbId}`, { method: "DELETE" }),
  extraStats: () => request<{ episodesByMonth: Record<string, number>; moviesByMonth?: Record<string, number>; titlesByCategory: Record<string, number> }>("/stats/extra"),
  importTitles: (names: string[]) => request<{ imported: number; notFound: string[] }>("/import", body({ names })),
  deleteAccountData: () =>
    request<void>("/account/data", { method: "DELETE", body: JSON.stringify({ confirmation: "APAGAR" }) }),
};

export function errorMessage(err: unknown): string {
  return err instanceof Error ? err.message : "Algo deu errado. Tente de novo.";
}
